package com.example.chrema.feature.home

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.example.chrema.R
import com.example.chrema.core.format.formatDateSkeleton
import com.example.chrema.data.local.entity.DebtDirection
import com.example.chrema.data.repository.Account
import com.example.chrema.data.repository.Asset
import com.example.chrema.data.repository.DebtRecord
import com.example.chrema.data.repository.Liability
import com.example.chrema.data.repository.TransactionRecord
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.data.repository.acquiredDate
import com.example.chrema.data.repository.localDate
import com.example.chrema.data.repository.occurredDate
import com.example.chrema.data.repository.startedDate
import com.example.chrema.ui.chart.ChartAxisTick
import com.example.chrema.ui.chart.selectUniformAxisIndices
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs

private const val MAX_STATIC_DOT_POINTS = 12
private const val DOMAIN_PADDING_RATIO = 0.10
private const val FLAT_DOMAIN_BUFFER_RATIO = 0.05

@Immutable
data class NetWorthPoint(
    val date: LocalDate,
    val amount: BigDecimal,
)

enum class NetWorthRange(
    @param:StringRes val labelRes: Int,
    @param:StringRes val contentDescriptionRes: Int,
    @param:StringRes val periodLabelRes: Int,
) {
    ONE_WEEK(
        labelRes = R.string.home_net_worth_range_1w,
        contentDescriptionRes = R.string.home_net_worth_range_1w_description,
        periodLabelRes = R.string.home_net_worth_period_1w,
    ),
    ONE_MONTH(
        labelRes = R.string.home_net_worth_range_1m,
        contentDescriptionRes = R.string.home_net_worth_range_1m_description,
        periodLabelRes = R.string.home_net_worth_period_1m,
    ),
    SIX_MONTHS(
        labelRes = R.string.home_net_worth_range_6m,
        contentDescriptionRes = R.string.home_net_worth_range_6m_description,
        periodLabelRes = R.string.home_net_worth_period_6m,
    ),
    ONE_YEAR(
        labelRes = R.string.home_net_worth_range_1y,
        contentDescriptionRes = R.string.home_net_worth_range_1y_description,
        periodLabelRes = R.string.home_net_worth_period_1y,
    ),
    MAX(
        labelRes = R.string.home_net_worth_range_max,
        contentDescriptionRes = R.string.home_net_worth_range_max_description,
        periodLabelRes = R.string.home_net_worth_period_max,
    ),
}

@Immutable
data class ChartYDomain(
    val min: Double,
    val max: Double,
    val normalizedValues: FloatArray,
    val peakIndex: Int,
    val troughIndex: Int,
    val isFlat: Boolean,
    val zeroFraction: Float?,
) {
    override fun equals(other: Any?): Boolean =
        (this === other) || (
            (other is ChartYDomain) &&
                (min == other.min) &&
                (max == other.max) &&
                normalizedValues.contentEquals(other.normalizedValues) &&
                (peakIndex == other.peakIndex) &&
                (troughIndex == other.troughIndex) &&
                (isFlat == other.isFlat) &&
                (zeroFraction == other.zeroFraction)
            )

    override fun hashCode(): Int {
        var result = min.hashCode()
        result = (31 * result) + max.hashCode()
        result = (31 * result) + normalizedValues.contentHashCode()
        result = (31 * result) + peakIndex
        result = (31 * result) + troughIndex
        result = (31 * result) + isFlat.hashCode()
        result = (31 * result) + (zeroFraction?.hashCode() ?: 0)
        return result
    }
}

@Immutable
data class PreparedNetWorthSeries(
    val points: List<NetWorthPoint> = emptyList(),
    val yDomain: ChartYDomain = EMPTY_Y_DOMAIN,
    val axisSkeleton: String = "MMMd",
)

private val EMPTY_Y_DOMAIN = ChartYDomain(
    min = 0.0,
    max = 1.0,
    normalizedValues = FloatArray(0),
    peakIndex = 0,
    troughIndex = 0,
    isFlat = true,
    zeroFraction = null,
)

private data class BalanceTimelineSeries(
    val dates: List<LocalDate>,
    val values: List<BigDecimal>,
) {
    fun valueAt(date: LocalDate): BigDecimal {
        if (dates.isEmpty() || date.isBefore(dates[0])) return BigDecimal.ZERO
        var low = 0
        var high = dates.lastIndex
        var matchIndex = 0
        while (low <= high) {
            val mid = (low + high) ushr 1
            if (!dates[mid].isAfter(date)) {
                matchIndex = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        return values[matchIndex]
    }
}

internal fun buildNetWorthHistory(
    accounts: List<Account>,
    transactions: List<TransactionRecord>,
    includedAssets: List<Asset> = emptyList(),
    includedLiabilities: List<Liability> = emptyList(),
    includedDebts: List<DebtRecord> = emptyList(),
    today: LocalDate,
    zoneId: ZoneId = ZoneId.systemDefault(),
): List<NetWorthPoint> {
    val activeAssets = includedAssets.filter { it.includeInNetWorth }
    val activeLiabilities = includedLiabilities.filter { it.includeInNetWorth }
    val activeDebts = includedDebts.filter { it.includeInNetWorth }
    if (accounts.isEmpty() && transactions.isEmpty() && activeAssets.isEmpty() &&
        activeLiabilities.isEmpty() && activeDebts.isEmpty()
    ) {
        return emptyList()
    }

    val accountPoints = buildAccountBalanceHistory(
        accounts = accounts,
        transactions = transactions,
        today = today,
        zoneId = zoneId,
    )

    if (activeAssets.isEmpty() && activeLiabilities.isEmpty() && activeDebts.isEmpty()) {
        return accountPoints
    }

    val assetTimelines = buildAssetTimelines(
        assets = activeAssets,
        today = today,
        zoneId = zoneId,
    )
    val liabilityTimelines = buildLiabilityTimelines(
        liabilities = activeLiabilities,
        today = today,
        zoneId = zoneId,
    )
    val debtTimelines = buildDebtTimelines(
        debts = activeDebts,
        today = today,
        zoneId = zoneId,
    )
    if (assetTimelines.isEmpty() && liabilityTimelines.isEmpty() && debtTimelines.isEmpty()) {
        return accountPoints
    }

    val accountByDate = LinkedHashMap<LocalDate, BigDecimal>(accountPoints.size)
    for (i in accountPoints.indices) {
        accountByDate[accountPoints[i].date] = accountPoints[i].amount
    }

    val dateSet = LinkedHashSet<LocalDate>()
    accountPoints.forEach { dateSet.add(it.date) }
    assetTimelines.forEach { timeline ->
        timeline.dates.forEach { dateSet.add(it) }
    }
    liabilityTimelines.forEach { timeline ->
        timeline.dates.forEach { dateSet.add(it) }
    }
    debtTimelines.forEach { timeline ->
        timeline.dates.forEach { dateSet.add(it) }
    }
    dateSet.add(today)

    val earliestDate = dateSet.minOrNull() ?: today
    assetTimelines.forEach { timeline ->
        val firstAssetDate = timeline.dates.first()
        if (firstAssetDate.isAfter(earliestDate)) {
            dateSet.add(firstAssetDate.minusDays(1))
        }
    }
    liabilityTimelines.forEach { timeline ->
        val firstLiabilityDate = timeline.dates.first()
        if (firstLiabilityDate.isAfter(earliestDate)) {
            dateSet.add(firstLiabilityDate.minusDays(1))
        }
    }
    debtTimelines.forEach { timeline ->
        val firstDebtDate = timeline.dates.first()
        if (firstDebtDate.isAfter(earliestDate)) {
            dateSet.add(firstDebtDate.minusDays(1))
        }
    }

    val sortedDates = dateSet.sorted()
    val hasAccountHistory = accountPoints.isNotEmpty()
    var lastKnownAccountBalance = if (hasAccountHistory) accountPoints.first().amount else BigDecimal.ZERO

    return sortedDates.map { date ->
        if (hasAccountHistory) {
            accountByDate[date]?.let { lastKnownAccountBalance = it }
        }
        var assetsTotal = BigDecimal.ZERO
        for (i in assetTimelines.indices) {
            assetsTotal = assetsTotal.add(assetTimelines[i].valueAt(date))
        }
        var liabilitiesTotal = BigDecimal.ZERO
        for (i in liabilityTimelines.indices) {
            liabilitiesTotal = liabilitiesTotal.add(liabilityTimelines[i].valueAt(date))
        }
        var debtsNetTotal = BigDecimal.ZERO
        for (i in debtTimelines.indices) {
            debtsNetTotal = debtsNetTotal.add(debtTimelines[i].valueAt(date))
        }
        NetWorthPoint(
            date = date,
            amount = lastKnownAccountBalance
                .add(assetsTotal)
                .add(debtsNetTotal)
                .subtract(liabilitiesTotal),
        )
    }
}

private fun buildAccountBalanceHistory(
    accounts: List<Account>,
    transactions: List<TransactionRecord>,
    today: LocalDate,
    zoneId: ZoneId,
): List<NetWorthPoint> {
    if (accounts.isEmpty() && transactions.isEmpty()) return emptyList()

    var currentTotalBalance = BigDecimal.ZERO
    for (i in accounts.indices) {
        currentTotalBalance = currentTotalBalance.add(accounts[i].balance)
    }

    val dailyNetDelta = LinkedHashMap<LocalDate, BigDecimal>()
    for (i in transactions.indices) {
        val tx = transactions[i]
        val delta = when (tx.type) {
            TransactionType.INCOME -> tx.amount.abs()
            TransactionType.EXPENSE -> tx.amount.abs().negate()
            TransactionType.TRANSFER -> continue
        }
        val date = tx.localDate(zoneId)
        dailyNetDelta[date] = (dailyNetDelta[date] ?: BigDecimal.ZERO).add(delta)
    }

    if (dailyNetDelta.isEmpty()) {
        return listOf(NetWorthPoint(date = today, amount = currentTotalBalance))
    }

    var futureDelta = BigDecimal.ZERO
    val pastOrTodayDeltas = ArrayList<Pair<LocalDate, BigDecimal>>(dailyNetDelta.size)
    for ((date, delta) in dailyNetDelta) {
        if (date.isAfter(today)) {
            futureDelta = futureDelta.add(delta)
        } else {
            pastOrTodayDeltas.add(date to delta)
        }
    }

    val todayClosingBalance = currentTotalBalance.subtract(futureDelta)
    if (pastOrTodayDeltas.isEmpty()) {
        return listOf(NetWorthPoint(date = today, amount = todayClosingBalance))
    }

    pastOrTodayDeltas.sortByDescending { it.first }

    val pointsByDate = LinkedHashMap<LocalDate, BigDecimal>(pastOrTodayDeltas.size * 2 + 1)
    var runningBalance = todayClosingBalance
    pointsByDate[today] = runningBalance

    for (i in pastOrTodayDeltas.indices) {
        val entry = pastOrTodayDeltas[i]
        pointsByDate[entry.first] = runningBalance
        runningBalance = runningBalance.subtract(entry.second)
        pointsByDate[entry.first.minusDays(1)] = runningBalance
    }

    return pointsByDate.entries
        .sortedBy { it.key }
        .map { (date, amount) -> NetWorthPoint(date = date, amount = amount) }
}

private fun buildAssetTimelines(
    assets: List<Asset>,
    today: LocalDate,
    zoneId: ZoneId,
): List<BalanceTimelineSeries> = assets.mapNotNull { asset ->
    val byDate = LinkedHashMap<LocalDate, BigDecimal>()
    for (i in asset.valuations.indices) {
        val valuation = asset.valuations[i]
        val date = valuation.localDate(zoneId)
        if (!date.isAfter(today)) {
            byDate[date] = valuation.value.coerceAtLeast(BigDecimal.ZERO)
        }
    }
    if (byDate.isEmpty()) {
        val acquired = asset.acquiredDate(zoneId)
        if (!acquired.isAfter(today)) {
            byDate[acquired] = asset.currentValue.coerceAtLeast(BigDecimal.ZERO)
        }
    }
    if (byDate.isEmpty()) {
        null
    } else {
        val sortedEntries = byDate.entries.sortedBy { it.key }
        BalanceTimelineSeries(
            dates = sortedEntries.map { it.key },
            values = sortedEntries.map { it.value },
        )
    }
}

private fun buildLiabilityTimelines(
    liabilities: List<Liability>,
    today: LocalDate,
    zoneId: ZoneId,
): List<BalanceTimelineSeries> = liabilities.mapNotNull { liability ->
    val byDate = LinkedHashMap<LocalDate, BigDecimal>()
    for (i in liability.entries.indices) {
        val entry = liability.entries[i]
        val date = entry.localDate(zoneId)
        if (!date.isAfter(today)) {
            byDate[date] = entry.balanceAfter.coerceAtLeast(BigDecimal.ZERO)
        }
    }
    if (byDate.isEmpty()) {
        val started = liability.startedDate(zoneId)
        if (!started.isAfter(today)) {
            byDate[started] = liability.currentBalance.coerceAtLeast(BigDecimal.ZERO)
        }
    }
    if (byDate.isEmpty()) {
        null
    } else {
        val sortedEntries = byDate.entries.sortedBy { it.key }
        BalanceTimelineSeries(
            dates = sortedEntries.map { it.key },
            values = sortedEntries.map { it.value },
        )
    }
}

private fun buildDebtTimelines(
    debts: List<DebtRecord>,
    today: LocalDate,
    zoneId: ZoneId,
): List<BalanceTimelineSeries> = debts.mapNotNull { debt ->
    val isReceivable = debt.direction == DebtDirection.RECEIVABLE
    val byDate = LinkedHashMap<LocalDate, BigDecimal>()
    for (i in debt.entries.indices) {
        val entry = debt.entries[i]
        val date = entry.localDate(zoneId)
        if (!date.isAfter(today)) {
            val amount = entry.balanceAfter.coerceAtLeast(BigDecimal.ZERO)
            byDate[date] = if (isReceivable) amount else amount.negate()
        }
    }
    if (byDate.isEmpty()) {
        val occurred = debt.occurredDate(zoneId)
        if (!occurred.isAfter(today)) {
            val amount = debt.remainingAmount.coerceAtLeast(BigDecimal.ZERO)
            byDate[occurred] = if (isReceivable) amount else amount.negate()
        }
    }
    if (byDate.isEmpty()) {
        null
    } else {
        val sortedEntries = byDate.entries.sortedBy { it.key }
        BalanceTimelineSeries(
            dates = sortedEntries.map { it.key },
            values = sortedEntries.map { it.value },
        )
    }
}

internal fun prepareNetWorthSeries(
    rawPoints: List<NetWorthPoint>,
    range: NetWorthRange,
): PreparedNetWorthSeries {
    if (rawPoints.isEmpty()) return PreparedNetWorthSeries()

    val visiblePoints = if (rawPoints.size == 1) {
        rawPoints
    } else {
        val dailySnapshots = buildContinuousDailySnapshots(rawPoints)
        val latestDate = dailySnapshots.last().date
        val startDate = when (range) {
            NetWorthRange.ONE_WEEK -> latestDate.minusDays(6)
            NetWorthRange.ONE_MONTH -> latestDate.minusMonths(1)
            NetWorthRange.SIX_MONTHS -> latestDate.minusMonths(6)
            NetWorthRange.ONE_YEAR -> latestDate.minusYears(1)
            NetWorthRange.MAX -> dailySnapshots.first().date
        }
        val ranged = dailySnapshots.filter { (date) -> !date.isBefore(startDate) }
            .ifEmpty { dailySnapshots }

        when (range) {
            NetWorthRange.ONE_WEEK,
            NetWorthRange.ONE_MONTH,
            -> ranged
            NetWorthRange.SIX_MONTHS -> downsampleByStep(points = ranged, stepDays = 3)
            NetWorthRange.ONE_YEAR -> downsampleByStep(points = ranged, stepDays = 7)
            NetWorthRange.MAX -> downsampleForMaxRange(ranged)
        }
    }

    return PreparedNetWorthSeries(
        points = visiblePoints,
        yDomain = computeChartYDomain(visiblePoints),
        axisSkeleton = resolveAxisDateSkeleton(range = range, points = visiblePoints),
    )
}

internal fun buildNetWorthAxisTicks(
    points: List<NetWorthPoint>,
    skeleton: String,
    locale: Locale,
    maxTicks: Int,
): List<ChartAxisTick> {
    if (points.isEmpty() || (maxTicks <= 0)) return emptyList()
    if (points.size == 1) {
        return listOf(
            ChartAxisTick(
                index = 0,
                label = formatDateSkeleton(points[0].date, skeleton, locale),
            ),
        )
    }

    val indices = selectUniformAxisIndices(pointCount = points.size, maxLabels = maxTicks)
    val ticks = ArrayList<ChartAxisTick>(indices.size)
    val seenLabels = HashSet<String>(indices.size)
    for (i in indices.indices) {
        val index = indices[i]
        val label = formatDateSkeleton(points[index].date, skeleton, locale)
        if (seenLabels.add(label)) {
            ticks.add(ChartAxisTick(index = index, label = label))
        }
    }
    return ticks
}

internal fun calculateNetWorthChangePercent(
    start: BigDecimal,
    end: BigDecimal,
): Double? {
    if (start.compareTo(BigDecimal.ZERO) == 0) return null
    return end.subtract(start)
        .divide(start.abs(), 6, RoundingMode.HALF_UP)
        .multiply(BigDecimal(100))
        .toDouble()
}

private fun buildContinuousDailySnapshots(rawPoints: List<NetWorthPoint>): List<NetWorthPoint> {
    val sortedByDate = LinkedHashMap<LocalDate, BigDecimal>(rawPoints.size)
    rawPoints.sortedBy(NetWorthPoint::date).forEach { (date, amount) ->
        sortedByDate[date] = amount
    }
    val firstDate = sortedByDate.keys.first()
    val lastDate = sortedByDate.keys.last()
    val totalDays = ChronoUnit.DAYS.between(firstDate, lastDate).toInt()
    if (totalDays <= 0) {
        return listOf(NetWorthPoint(date = lastDate, amount = sortedByDate.getValue(lastDate)))
    }
    var carriedBalance = sortedByDate.getValue(firstDate)
    return List(totalDays + 1) { offset ->
        val date = firstDate.plusDays(offset.toLong())
        carriedBalance = sortedByDate[date] ?: carriedBalance
        NetWorthPoint(date = date, amount = carriedBalance)
    }
}

private fun downsampleByStep(
    points: List<NetWorthPoint>,
    stepDays: Int,
): List<NetWorthPoint> {
    if (points.size <= MAX_STATIC_DOT_POINTS) return points
    val result = ArrayList<NetWorthPoint>((points.size / stepDays) + 2)
    var index = 0
    while (index < points.lastIndex) {
        result.add(points[index])
        index += stepDays
    }
    result.add(points.last())
    return result
}

private fun downsampleForMaxRange(points: List<NetWorthPoint>): List<NetWorthPoint> {
    if (points.size <= 90) return points
    val monthlySnapshots = LinkedHashMap<YearMonth, NetWorthPoint>()
    for (i in points.indices) {
        val point = points[i]
        monthlySnapshots[YearMonth.from(point.date)] = point
    }
    val eomPoints = monthlySnapshots.values.toList()
    if (eomPoints.size < 12) return downsampleByStep(points = points, stepDays = 7)
    val firstPoint = points.first()
    return if (eomPoints.first().date != firstPoint.date) {
        buildList(eomPoints.size + 1) {
            add(firstPoint)
            addAll(eomPoints)
        }
    } else {
        eomPoints
    }
}

private fun resolveAxisDateSkeleton(
    range: NetWorthRange,
    points: List<NetWorthPoint>,
): String {
    if (points.size < 2) return "MMMd"
    val firstDate = points.first().date
    val lastDate = points.last().date
    val spansMultipleYears = firstDate.year != lastDate.year
    return when (range) {
        NetWorthRange.ONE_WEEK -> "EEE"
        NetWorthRange.ONE_MONTH -> "MMMd"
        NetWorthRange.SIX_MONTHS,
        NetWorthRange.ONE_YEAR,
        -> if (spansMultipleYears) "yyMMM" else "MMM"
        NetWorthRange.MAX -> {
            val spanMonths = ChronoUnit.MONTHS.between(firstDate, lastDate)
            val distinctYears = (lastDate.year - firstDate.year) + 1
            when {
                (spanMonths >= 18L) && (distinctYears >= 3) -> "yyyy"
                spansMultipleYears -> "yyMMM"
                spanMonths >= 3L -> "MMM"
                else -> "MMMd"
            }
        }
    }
}

private fun computeChartYDomain(points: List<NetWorthPoint>): ChartYDomain {
    if (points.isEmpty()) return EMPTY_Y_DOMAIN

    val values = DoubleArray(points.size) { index -> points[index].amount.toDouble() }
    var minVal = values[0]
    var maxVal = values[0]
    var peakIndex = 0
    var troughIndex = 0
    for (i in values.indices) {
        val value = values[i]
        if (value >= maxVal) {
            maxVal = value
            peakIndex = i
        }
        if (value <= minVal) {
            minVal = value
            troughIndex = i
        }
    }

    val rawRange = maxVal - minVal
    val isFlat = rawRange == 0.0
    val domainMin: Double
    val domainMax: Double
    if (isFlat) {
        val buffer = if (minVal == 0.0) 1.0 else abs(minVal) * FLAT_DOMAIN_BUFFER_RATIO
        domainMin = minVal - buffer
        domainMax = maxVal + buffer
    } else {
        val padding = rawRange * DOMAIN_PADDING_RATIO
        domainMin = minVal - padding
        domainMax = maxVal + padding
    }

    val domainSpan = (domainMax - domainMin).coerceAtLeast(1e-9)
    val normalized = FloatArray(values.size) { i ->
        ((values[i] - domainMin) / domainSpan).toFloat().coerceIn(0f, 1f)
    }
    val zeroFraction = if ((domainMin < 0.0) && (domainMax > 0.0)) {
        ((0.0 - domainMin) / domainSpan).toFloat().coerceIn(0f, 1f)
    } else {
        null
    }

    return ChartYDomain(
        min = domainMin,
        max = domainMax,
        normalizedValues = normalized,
        peakIndex = peakIndex,
        troughIndex = troughIndex,
        isFlat = isFlat,
        zeroFraction = zeroFraction,
    )
}
