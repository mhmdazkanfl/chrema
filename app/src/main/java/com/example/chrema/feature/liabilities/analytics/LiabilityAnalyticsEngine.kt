package com.example.chrema.feature.liabilities.analytics

import com.example.chrema.data.local.entity.LiabilityCategory
import com.example.chrema.data.local.entity.LiabilityEntryType
import com.example.chrema.data.local.entity.LiabilityType
import com.example.chrema.data.repository.Liability
import com.example.chrema.data.repository.localDate
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.abs

private const val MAX_AMORTIZATION_MONTHS = 600
private const val MONTHS_PER_YEAR = 12.0
private const val DOMAIN_PADDING_RATIO = 0.12
private const val FLAT_DOMAIN_BUFFER_RATIO = 0.05
private val HUNDRED = BigDecimal("100")
private val TWELVE = BigDecimal("12")

internal fun calculateLiabilityPortfolioAnalytics(
    liabilities: List<Liability>,
    today: LocalDate = LocalDate.now(),
): LiabilityPortfolioAnalytics {
    if (liabilities.isEmpty()) {
        return LiabilityPortfolioAnalytics()
    }

    var totalBalance = BigDecimal.ZERO
    var includedBalance = BigDecimal.ZERO
    var excludedBalance = BigDecimal.ZERO
    var activeCount = 0
    var paidOffCount = 0
    var includedCount = 0
    var excludedCount = 0
    var totalMonthlyMinimum = BigDecimal.ZERO
    var hasMonthlyMinimum = false
    var weightedAprNumerator = BigDecimal.ZERO
    var weightedAprDenominator = BigDecimal.ZERO
    var estimatedMonthlyInterest = BigDecimal.ZERO
    var installmentOriginalTotal = BigDecimal.ZERO
    var installmentPaidTotal = BigDecimal.ZERO
    var hasInstallmentProgress = false
    var totalCreditUsed = BigDecimal.ZERO
    var totalCreditLimit = BigDecimal.ZERO

    val categoryTotals = LinkedHashMap<LiabilityCategory, BigDecimal>()
    val categoryCounts = LinkedHashMap<LiabilityCategory, Int>()

    for (i in liabilities.indices) {
        val liability = liabilities[i]
        val balance = liability.currentBalance.coerceAtLeast(BigDecimal.ZERO)
        val isActive = balance > BigDecimal.ZERO
        totalBalance = totalBalance.add(balance)

        if (isActive) {
            activeCount++
        } else {
            paidOffCount++
        }

        if (liability.includeInNetWorth) {
            includedBalance = includedBalance.add(balance)
            includedCount++
        } else {
            excludedBalance = excludedBalance.add(balance)
            excludedCount++
        }

        if (isActive) {
            val minPayment = liability.minimumPayment
            if ((minPayment != null) && (minPayment > BigDecimal.ZERO)) {
                totalMonthlyMinimum = totalMonthlyMinimum.add(minPayment)
                hasMonthlyMinimum = true
            }

            val apr = liability.interestRateApr
            if ((apr != null) && (apr >= BigDecimal.ZERO)) {
                weightedAprNumerator = weightedAprNumerator.add(balance.multiply(apr))
                weightedAprDenominator = weightedAprDenominator.add(balance)
                if (apr > BigDecimal.ZERO) {
                    estimatedMonthlyInterest = estimatedMonthlyInterest.add(
                        estimateMonthlyInterest(balance = balance, aprPercent = apr),
                    )
                }
            }
        }

        val original = liability.originalAmount
        if ((liability.type != LiabilityType.REVOLVING) && (original != null) && (original > BigDecimal.ZERO)) {
            hasInstallmentProgress = true
            installmentOriginalTotal = installmentOriginalTotal.add(original)
            installmentPaidTotal = installmentPaidTotal.add(
                original.subtract(balance).coerceAtLeast(BigDecimal.ZERO),
            )
        }

        val limit = liability.creditLimit
        if ((liability.type == LiabilityType.REVOLVING) && (limit != null) && (limit > BigDecimal.ZERO)) {
            totalCreditUsed = totalCreditUsed.add(balance)
            totalCreditLimit = totalCreditLimit.add(limit)
        }

        if (balance > BigDecimal.ZERO) {
            categoryTotals[liability.category] =
                (categoryTotals[liability.category] ?: BigDecimal.ZERO).add(balance)
            categoryCounts[liability.category] = (categoryCounts[liability.category] ?: 0) + 1
        }
    }

    val totalBalanceDouble = totalBalance.toDouble()
    val allocations = categoryTotals.entries
        .map { (category, catTotal) ->
            val share = if (totalBalanceDouble > 0.0) {
                (catTotal.toDouble() / totalBalanceDouble).toFloat().coerceIn(0f, 1f)
            } else {
                0f
            }
            LiabilityCategoryAllocation(
                category = category,
                totalBalance = catTotal,
                liabilityCount = categoryCounts[category] ?: 0,
                shareFraction = share,
            )
        }
        .sortedWith(
            compareByDescending<LiabilityCategoryAllocation> { it.totalBalance }
                .thenBy { it.category.ordinal },
        )

    val summaries = liabilities.map { liability ->
        buildLiabilitySummary(
            liability = liability,
            totalPortfolioBalance = totalBalance,
            today = today,
        )
    }

    val weightedAverageApr = if (weightedAprDenominator > BigDecimal.ZERO) {
        weightedAprNumerator.divide(weightedAprDenominator, 2, RoundingMode.HALF_UP)
    } else {
        null
    }

    val overallPayoffProgress = if (hasInstallmentProgress && (installmentOriginalTotal > BigDecimal.ZERO)) {
        (installmentPaidTotal.toDouble() / installmentOriginalTotal.toDouble()).toFloat().coerceIn(0f, 1f)
    } else {
        null
    }

    val overallCreditUtilization = if (totalCreditLimit > BigDecimal.ZERO) {
        (totalCreditUsed.toDouble() / totalCreditLimit.toDouble()).toFloat().coerceAtLeast(0f)
    } else {
        null
    }

    val nextDue = summaries
        .asSequence()
        .filter { !it.isPaidOff && (it.nextDueDate != null) && (it.daysUntilDue != null) }
        .minWithOrNull(
            compareBy<LiabilitySummary> { it.daysUntilDue ?: Long.MAX_VALUE }
                .thenByDescending { it.liability.currentBalance },
        )
        ?.let { summary ->
            UpcomingDueSummary(
                liabilityId = summary.liability.id,
                name = summary.liability.name,
                dueDate = checkNotNull(summary.nextDueDate),
                daysUntilDue = checkNotNull(summary.daysUntilDue),
                minimumPayment = summary.liability.minimumPayment,
            )
        }

    val strategyInsight = buildPayoffStrategyInsight(summaries)

    val portfolioSummary = LiabilitiesPortfolioSummary(
        totalBalance = totalBalance,
        netWorthIncludedBalance = includedBalance,
        excludedBalance = excludedBalance,
        totalCount = liabilities.size,
        activeCount = activeCount,
        paidOffCount = paidOffCount,
        includedCount = includedCount,
        excludedCount = excludedCount,
        totalMonthlyMinimum = totalMonthlyMinimum,
        hasMonthlyMinimum = hasMonthlyMinimum,
        weightedAverageApr = weightedAverageApr,
        estimatedMonthlyInterest = estimatedMonthlyInterest,
        totalPaidOffAmount = if (hasInstallmentProgress) installmentPaidTotal else null,
        overallPayoffProgress = overallPayoffProgress,
        totalCreditUsed = totalCreditUsed,
        totalCreditLimit = totalCreditLimit,
        overallCreditUtilization = overallCreditUtilization,
        nextDue = nextDue,
        strategyInsight = strategyInsight,
        allocations = allocations,
    )

    return LiabilityPortfolioAnalytics(
        portfolio = portfolioSummary,
        summaries = summaries,
    )
}

internal fun buildLiabilitySummary(
    liability: Liability,
    totalPortfolioBalance: BigDecimal,
    today: LocalDate = LocalDate.now(),
): LiabilitySummary {
    val balance = liability.currentBalance.coerceAtLeast(BigDecimal.ZERO)
    val isPaidOff = balance.compareTo(BigDecimal.ZERO) == 0
    val share = if (totalPortfolioBalance > BigDecimal.ZERO) {
        (balance.toDouble() / totalPortfolioBalance.toDouble()).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }

    val original = liability.originalAmount
    val payoffProgress: Float?
    val paidOffAmount: BigDecimal?
    if ((liability.type != LiabilityType.REVOLVING) && (original != null) && (original > BigDecimal.ZERO)) {
        val paid = original.subtract(balance).coerceAtLeast(BigDecimal.ZERO)
        paidOffAmount = paid
        payoffProgress = (paid.toDouble() / original.toDouble()).toFloat().coerceIn(0f, 1f)
    } else {
        paidOffAmount = null
        payoffProgress = null
    }

    val limit = liability.creditLimit
    val creditUtilization: Float?
    val availableCredit: BigDecimal?
    if ((liability.type == LiabilityType.REVOLVING) && (limit != null) && (limit > BigDecimal.ZERO)) {
        creditUtilization = (balance.toDouble() / limit.toDouble()).toFloat().coerceAtLeast(0f)
        availableCredit = limit.subtract(balance).coerceAtLeast(BigDecimal.ZERO)
    } else {
        creditUtilization = null
        availableCredit = null
    }

    val apr = liability.interestRateApr
    val monthlyInterest = if (!isPaidOff && (apr != null) && (apr > BigDecimal.ZERO)) {
        estimateMonthlyInterest(balance = balance, aprPercent = apr)
    } else {
        null
    }

    val nextDueDate = if (!isPaidOff && (liability.dueDayOfMonth != null)) {
        computeNextDueDate(dueDayOfMonth = liability.dueDayOfMonth, today = today)
    } else {
        null
    }
    val daysUntilDue = nextDueDate?.let { ChronoUnit.DAYS.between(today, it).coerceAtLeast(0L) }

    val payoffProjection = if (!isPaidOff) {
        computeSinglePayoffProjection(
            balance = balance,
            aprPercent = apr ?: BigDecimal.ZERO,
            monthlyPayment = liability.minimumPayment,
            today = today,
        )
    } else {
        null
    }

    var totalLoggedPayments = BigDecimal.ZERO
    var totalLoggedInterest = BigDecimal.ZERO
    for (i in liability.entries.indices) {
        val entry = liability.entries[i]
        if (entry.entryType == LiabilityEntryType.PAYMENT) {
            totalLoggedPayments = totalLoggedPayments.add(entry.amount)
            entry.interestAmount?.let { interest ->
                totalLoggedInterest = totalLoggedInterest.add(interest)
            }
        } else if (entry.entryType == LiabilityEntryType.INTEREST) {
            totalLoggedInterest = totalLoggedInterest.add(entry.amount)
        }
    }

    return LiabilitySummary(
        liability = liability,
        portfolioShare = share,
        isPaidOff = isPaidOff,
        payoffProgress = payoffProgress,
        paidOffAmount = paidOffAmount,
        creditUtilization = creditUtilization,
        availableCredit = availableCredit,
        monthlyInterestEstimate = monthlyInterest,
        nextDueDate = nextDueDate,
        daysUntilDue = daysUntilDue,
        payoffProjection = payoffProjection,
        totalLoggedPayments = totalLoggedPayments,
        totalLoggedInterest = totalLoggedInterest,
        entryCount = liability.entries.size.coerceAtLeast(1),
    )
}

internal fun estimateMonthlyInterest(
    balance: BigDecimal,
    aprPercent: BigDecimal,
): BigDecimal {
    if ((balance <= BigDecimal.ZERO) || (aprPercent <= BigDecimal.ZERO)) return BigDecimal.ZERO
    return balance
        .multiply(aprPercent)
        .divide(HUNDRED, 8, RoundingMode.HALF_UP)
        .divide(TWELVE, 2, RoundingMode.HALF_UP)
}

internal fun computeNextDueDate(
    dueDayOfMonth: Int,
    today: LocalDate,
): LocalDate {
    val clampedDay = dueDayOfMonth.coerceIn(1, 31)
    val thisMonth = YearMonth.from(today)
    val thisMonthCandidate = thisMonth.atDay(clampedDay.coerceAtMost(thisMonth.lengthOfMonth()))
    return if (!thisMonthCandidate.isBefore(today)) {
        thisMonthCandidate
    } else {
        val nextMonth = thisMonth.plusMonths(1)
        nextMonth.atDay(clampedDay.coerceAtMost(nextMonth.lengthOfMonth()))
    }
}

internal fun computeSinglePayoffProjection(
    balance: BigDecimal,
    aprPercent: BigDecimal,
    monthlyPayment: BigDecimal?,
    today: LocalDate,
): LiabilityPayoffProjection? {
    if ((balance <= BigDecimal.ZERO) || (monthlyPayment == null) || (monthlyPayment <= BigDecimal.ZERO)) {
        return null
    }
    var remaining = balance.toDouble()
    val payment = monthlyPayment.toDouble()
    val monthlyRate = (aprPercent.toDouble().coerceAtLeast(0.0) / 100.0) / MONTHS_PER_YEAR

    val firstMonthInterest = remaining * monthlyRate
    if (payment <= firstMonthInterest + 1e-6) {
        return LiabilityPayoffProjection(
            monthsToPayoff = null,
            projectedPayoffDate = null,
            projectedTotalInterest = null,
            isNegativeAmortization = true,
        )
    }

    var months = 0
    var totalInterest = 0.0
    while ((remaining > 0.005) && (months < MAX_AMORTIZATION_MONTHS)) {
        val interest = remaining * monthlyRate
        totalInterest += interest
        val principalPaid = (payment - interest).coerceAtLeast(0.0)
        if (principalPaid <= 0.0) {
            return LiabilityPayoffProjection(
                monthsToPayoff = null,
                projectedPayoffDate = null,
                projectedTotalInterest = null,
                isNegativeAmortization = true,
            )
        }
        remaining = (remaining - principalPaid).coerceAtLeast(0.0)
        months++
    }

    return if (remaining > 0.005) {
        LiabilityPayoffProjection(
            monthsToPayoff = null,
            projectedPayoffDate = null,
            projectedTotalInterest = null,
            isNegativeAmortization = false,
        )
    } else {
        LiabilityPayoffProjection(
            monthsToPayoff = months,
            projectedPayoffDate = today.plusMonths(months.toLong()),
            projectedTotalInterest = BigDecimal.valueOf(totalInterest).setScale(2, RoundingMode.HALF_UP),
            isNegativeAmortization = false,
        )
    }
}

private fun buildPayoffStrategyInsight(
    summaries: List<LiabilitySummary>,
): PayoffStrategyInsight? {
    val active = summaries.filter { !it.isPaidOff }
    if (active.size < 2) return null

    val avalancheTarget = active.maxWithOrNull(
        compareBy<LiabilitySummary> { it.liability.interestRateApr ?: BigDecimal.ZERO }
            .thenByDescending { it.liability.currentBalance },
    ) ?: return null
    val snowballTarget = active.minWithOrNull(
        compareBy<LiabilitySummary> { it.liability.currentBalance }
            .thenByDescending { it.liability.interestRateApr ?: BigDecimal.ZERO },
    ) ?: return null

    val targetApr = avalancheTarget.liability.interestRateApr ?: BigDecimal.ZERO
    if (targetApr <= BigDecimal.ZERO) return null

    val interestSaved = simulateStrategyInterestDifference(active)

    return PayoffStrategyInsight(
        avalancheTargetId = avalancheTarget.liability.id,
        avalancheTargetName = avalancheTarget.liability.name,
        avalancheTargetApr = targetApr,
        snowballTargetId = snowballTarget.liability.id,
        snowballTargetName = snowballTarget.liability.name,
        snowballTargetBalance = snowballTarget.liability.currentBalance,
        avalancheInterestSaved = interestSaved,
    )
}

private fun simulateStrategyInterestDifference(
    active: List<LiabilitySummary>,
): BigDecimal? {
    val simulatable = active.filter {
        val minPay = it.liability.minimumPayment
        (minPay != null) && (minPay > BigDecimal.ZERO)
    }
    if (simulatable.size < 2) return null

    val totalBudget = simulatable.sumOf { (it.liability.minimumPayment ?: BigDecimal.ZERO).toDouble() }
    val avalancheInterest = simulateTotalInterest(
        items = simulatable,
        totalMonthlyBudget = totalBudget,
        priorityComparator = compareByDescending<SimDebt> { it.apr }.thenBy { it.balance },
    ) ?: return null
    val snowballInterest = simulateTotalInterest(
        items = simulatable,
        totalMonthlyBudget = totalBudget,
        priorityComparator = compareBy<SimDebt> { it.balance }.thenByDescending { it.apr },
    ) ?: return null

    val diff = snowballInterest - avalancheInterest
    return if (diff >= 1.0) {
        BigDecimal.valueOf(diff).setScale(0, RoundingMode.HALF_UP)
    } else {
        null
    }
}

private data class SimDebt(
    var balance: Double,
    val apr: Double,
    val minPayment: Double,
)

private fun simulateTotalInterest(
    items: List<LiabilitySummary>,
    totalMonthlyBudget: Double,
    priorityComparator: Comparator<SimDebt>,
): Double? {
    val debts = items.map {
        SimDebt(
            balance = it.liability.currentBalance.toDouble(),
            apr = (it.liability.interestRateApr ?: BigDecimal.ZERO).toDouble(),
            minPayment = (it.liability.minimumPayment ?: BigDecimal.ZERO).toDouble(),
        )
    }.sortedWith(priorityComparator)

    var totalInterest = 0.0
    var months = 0
    while (debts.any { it.balance > 0.005 } && (months < MAX_AMORTIZATION_MONTHS)) {
        var remainingBudget = totalMonthlyBudget
        for (debt in debts) {
            if (debt.balance <= 0.005) continue
            val interest = debt.balance * (debt.apr / 100.0 / MONTHS_PER_YEAR)
            totalInterest += interest
            debt.balance += interest
        }
        // Pay minimums first
        for (debt in debts) {
            if (debt.balance <= 0.005) continue
            val payment = minOf(debt.minPayment, debt.balance, remainingBudget)
            debt.balance -= payment
            remainingBudget -= payment
        }
        // Apply freed minimums / rollover budget in strategy priority order
        for (debt in debts) {
            if ((remainingBudget <= 0.005) || (debt.balance <= 0.005)) continue
            val extra = minOf(debt.balance, remainingBudget)
            debt.balance -= extra
            remainingBudget -= extra
        }
        months++
    }
    return if (debts.any { it.balance > 0.005 }) null else totalInterest
}

internal fun sortLiabilitySummaries(
    items: List<LiabilitySummary>,
    field: LiabilitySortField,
    direction: LiabilitySortDirection,
): List<LiabilitySummary> {
    val isDescending = direction == LiabilitySortDirection.DESCENDING
    val comparator: Comparator<LiabilitySummary> = when (field) {
        LiabilitySortField.BALANCE -> {
            val primary = if (isDescending) {
                compareByDescending<LiabilitySummary> { it.liability.currentBalance }
            } else {
                compareBy<LiabilitySummary> { it.liability.currentBalance }
            }
            primary.thenBy { it.liability.name.lowercase() }
        }

        LiabilitySortField.APR -> {
            // Always keep liabilities without an APR at the bottom regardless of sort direction.
            val base = compareBy<LiabilitySummary> { it.liability.interestRateApr == null }
            val primary = if (isDescending) {
                base.thenByDescending { it.liability.interestRateApr ?: BigDecimal.ZERO }
            } else {
                base.thenBy { it.liability.interestRateApr ?: BigDecimal.ZERO }
            }
            primary
                .thenByDescending { it.liability.currentBalance }
                .thenBy { it.liability.name.lowercase() }
        }

        LiabilitySortField.DUE_DATE -> {
            // Always keep liabilities without a due date (including paid-off) at the bottom.
            val base = compareBy<LiabilitySummary> { it.daysUntilDue == null }
            val primary = if (isDescending) {
                base.thenByDescending { it.daysUntilDue ?: Long.MIN_VALUE }
            } else {
                base.thenBy { it.daysUntilDue ?: Long.MAX_VALUE }
            }
            primary
                .thenByDescending { it.liability.currentBalance }
                .thenBy { it.liability.name.lowercase() }
        }

        LiabilitySortField.PROGRESS -> {
            // Always keep liabilities without a payoff progress metric at the bottom.
            val base = compareBy<LiabilitySummary> { (it.payoffProgress == null) && !it.isPaidOff }
            val primary = if (isDescending) {
                base.thenByDescending { if (it.isPaidOff) 1f else (it.payoffProgress ?: -1f) }
            } else {
                base.thenBy { if (it.isPaidOff) 1f else (it.payoffProgress ?: Float.MAX_VALUE) }
            }
            primary.thenBy { it.liability.name.lowercase() }
        }

        LiabilitySortField.NAME -> {
            val primary = if (isDescending) {
                compareByDescending<LiabilitySummary> { it.liability.name.lowercase() }
            } else {
                compareBy<LiabilitySummary> { it.liability.name.lowercase() }
            }
            primary.thenBy { it.liability.id }
        }
    }
    return items.sortedWith(comparator)
}

internal fun calculateBalancePercentChange(
    start: BigDecimal,
    end: BigDecimal,
): Double? {
    if (start.compareTo(BigDecimal.ZERO) == 0) return null
    return end.subtract(start)
        .divide(start.abs(), 6, RoundingMode.HALF_UP)
        .multiply(HUNDRED)
        .toDouble()
}

internal fun prepareLiabilityBalanceSeries(
    liability: Liability,
    zoneId: ZoneId = ZoneId.systemDefault(),
): PreparedLiabilityBalanceSeries {
    val byDate = LinkedHashMap<LocalDate, BigDecimal>()
    for (i in liability.entries.indices) {
        val entry = liability.entries[i]
        byDate[entry.localDate(zoneId)] = entry.balanceAfter.coerceAtLeast(BigDecimal.ZERO)
    }

    val points = byDate.entries
        .sortedBy { it.key }
        .map { (date, balance) -> LiabilityBalancePoint(date = date, balance = balance) }

    if (points.isEmpty()) return PreparedLiabilityBalanceSeries()

    val skeleton = resolveBalanceAxisSkeleton(points)
    return PreparedLiabilityBalanceSeries(
        points = points,
        yDomain = computeBalanceYDomain(points),
        axisSkeleton = skeleton,
    )
}

private fun resolveBalanceAxisSkeleton(points: List<LiabilityBalancePoint>): String {
    if (points.size < 2) return "MMMd"
    val first = points.first().date
    val last = points.last().date
    val spansYears = first.year != last.year
    val spanMonths = ChronoUnit.MONTHS.between(first, last)
    return when {
        spanMonths >= 24L -> "yyyy"
        spansYears -> "yyMMM"
        spanMonths >= 4L -> "MMM"
        else -> "MMMd"
    }
}

private fun computeBalanceYDomain(points: List<LiabilityBalancePoint>): LiabilityBalanceYDomain {
    if (points.isEmpty()) return EMPTY_LIABILITY_Y_DOMAIN

    val values = DoubleArray(points.size) { index -> points[index].balance.toDouble() }
    var minVal = values[0]
    var maxVal = values[0]
    var peakIndex = 0
    var troughIndex = 0
    for (i in values.indices) {
        val v = values[i]
        if (v >= maxVal) {
            maxVal = v
            peakIndex = i
        }
        if (v <= minVal) {
            minVal = v
            troughIndex = i
        }
    }

    val rawRange = maxVal - minVal
    val isFlat = rawRange == 0.0
    val domainMin: Double
    val domainMax: Double
    if (isFlat) {
        val buffer = if (minVal == 0.0) 1.0 else abs(minVal) * FLAT_DOMAIN_BUFFER_RATIO
        domainMin = (minVal - buffer).coerceAtLeast(0.0)
        domainMax = maxVal + buffer
    } else {
        val padding = rawRange * DOMAIN_PADDING_RATIO
        domainMin = (minVal - padding).coerceAtLeast(0.0)
        domainMax = maxVal + padding
    }

    val span = (domainMax - domainMin).coerceAtLeast(1e-9)
    val normalized = FloatArray(values.size) { i ->
        ((values[i] - domainMin) / span).toFloat().coerceIn(0f, 1f)
    }

    return LiabilityBalanceYDomain(
        min = domainMin,
        max = domainMax,
        normalizedValues = normalized,
        peakIndex = peakIndex,
        troughIndex = troughIndex,
        isFlat = isFlat,
    )
}
