package com.example.chrema.feature.assets.analytics

import com.example.chrema.data.local.entity.AssetCategory
import com.example.chrema.data.local.entity.AssetLiquidity
import com.example.chrema.data.repository.Asset
import com.example.chrema.data.repository.localDate
import com.example.chrema.data.repository.valuedDate
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.abs

private const val STALE_VALUATION_THRESHOLD_DAYS = 90L
private const val DOMAIN_PADDING_RATIO = 0.12
private const val FLAT_DOMAIN_BUFFER_RATIO = 0.05

internal fun calculateAssetPortfolioAnalytics(
    assets: List<Asset>,
    today: LocalDate = LocalDate.now(),
    zoneId: ZoneId = ZoneId.systemDefault(),
): AssetPortfolioAnalytics {
    if (assets.isEmpty()) {
        return AssetPortfolioAnalytics()
    }

    var totalValue = BigDecimal.ZERO
    var includedValue = BigDecimal.ZERO
    var excludedValue = BigDecimal.ZERO
    var includedCount = 0
    var excludedCount = 0
    var accessibleValue = BigDecimal.ZERO
    var trackedCostBasisSum = BigDecimal.ZERO
    var trackedCurrentSum = BigDecimal.ZERO
    var hasTrackedCostBasis = false
    var staleCount = 0

    val categoryTotals = LinkedHashMap<AssetCategory, BigDecimal>()
    val categoryCounts = LinkedHashMap<AssetCategory, Int>()

    for (i in assets.indices) {
        val asset = assets[i]
        val value = asset.currentValue.coerceAtLeast(BigDecimal.ZERO)
        totalValue = totalValue.add(value)

        if (asset.includeInNetWorth) {
            includedValue = includedValue.add(value)
            includedCount++
        } else {
            excludedValue = excludedValue.add(value)
            excludedCount++
        }

        if ((asset.liquidity == AssetLiquidity.LIQUID) || (asset.liquidity == AssetLiquidity.SEMI_LIQUID)) {
            accessibleValue = accessibleValue.add(value)
        }

        val purchaseValue = asset.purchaseValue
        if ((purchaseValue != null) && (purchaseValue > BigDecimal.ZERO)) {
            hasTrackedCostBasis = true
            trackedCostBasisSum = trackedCostBasisSum.add(purchaseValue)
            trackedCurrentSum = trackedCurrentSum.add(value)
        }

        categoryTotals[asset.category] = (categoryTotals[asset.category] ?: BigDecimal.ZERO).add(value)
        categoryCounts[asset.category] = (categoryCounts[asset.category] ?: 0) + 1
    }

    val totalValueDouble = totalValue.toDouble()
    val accessibleShare = if (totalValueDouble > 0.0) {
        (accessibleValue.toDouble() / totalValueDouble).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }

    val allocations = categoryTotals.entries
        .map { (category, catTotal) ->
            val share = if (totalValueDouble > 0.0) {
                (catTotal.toDouble() / totalValueDouble).toFloat().coerceIn(0f, 1f)
            } else {
                0f
            }
            AssetCategoryAllocation(
                category = category,
                totalValue = catTotal,
                assetCount = categoryCounts[category] ?: 0,
                shareFraction = share,
            )
        }
        .sortedWith(
            compareByDescending<AssetCategoryAllocation> { it.totalValue }
                .thenBy { it.category.ordinal },
        )

    val summaries = assets.map { asset ->
        val summary = buildAssetSummary(
            asset = asset,
            totalPortfolioValue = totalValue,
            today = today,
            zoneId = zoneId,
        )
        if (summary.isStaleValuation) staleCount++
        summary
    }

    val totalGainLoss = if (hasTrackedCostBasis) {
        trackedCurrentSum.subtract(trackedCostBasisSum)
    } else {
        null
    }
    val totalGainLossPercent = if (hasTrackedCostBasis) {
        calculatePercentChange(start = trackedCostBasisSum, end = trackedCurrentSum)
    } else {
        null
    }

    val portfolioSummary = AssetsPortfolioSummary(
        totalValue = totalValue,
        netWorthIncludedValue = includedValue,
        excludedValue = excludedValue,
        totalCount = assets.size,
        includedCount = includedCount,
        excludedCount = excludedCount,
        trackedCostBasis = if (hasTrackedCostBasis) trackedCostBasisSum else null,
        totalGainLoss = totalGainLoss,
        totalGainLossPercent = totalGainLossPercent,
        accessibleValue = accessibleValue,
        accessibleShare = accessibleShare,
        allocations = allocations,
        staleValuationCount = staleCount,
    )

    return AssetPortfolioAnalytics(
        portfolio = portfolioSummary,
        summaries = summaries,
    )
}

internal fun buildAssetSummary(
    asset: Asset,
    totalPortfolioValue: BigDecimal,
    today: LocalDate = LocalDate.now(),
    zoneId: ZoneId = ZoneId.systemDefault(),
): AssetSummary {
    val value = asset.currentValue.coerceAtLeast(BigDecimal.ZERO)
    val share = if (totalPortfolioValue > BigDecimal.ZERO) {
        (value.toDouble() / totalPortfolioValue.toDouble()).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }

    val purchaseValue = asset.purchaseValue
    val gainLoss = purchaseValue?.let { cost -> value.subtract(cost) }
    val gainLossPercent = purchaseValue?.let { cost ->
        calculatePercentChange(start = cost, end = value)
    }

    val valuations = asset.valuations
    val latestDelta: BigDecimal?
    val latestDeltaPercent: Double?
    if (valuations.size >= 2) {
        val prev = valuations[valuations.lastIndex - 1].value
        val latest = valuations.last().value
        latestDelta = latest.subtract(prev)
        latestDeltaPercent = calculatePercentChange(start = prev, end = latest)
    } else {
        latestDelta = null
        latestDeltaPercent = null
    }

    val lastValuedDate = asset.valuedDate(zoneId)
    val daysSince = ChronoUnit.DAYS.between(lastValuedDate, today).coerceAtLeast(0L)

    return AssetSummary(
        asset = asset,
        portfolioShare = share,
        gainLoss = gainLoss,
        gainLossPercent = gainLossPercent,
        latestDelta = latestDelta,
        latestDeltaPercent = latestDeltaPercent,
        valuationCount = valuations.size.coerceAtLeast(1),
        daysSinceValuation = daysSince,
        isStaleValuation = daysSince >= STALE_VALUATION_THRESHOLD_DAYS,
    )
}

internal fun sortAssetSummaries(
    items: List<AssetSummary>,
    field: AssetSortField,
    direction: AssetSortDirection,
): List<AssetSummary> {
    val baseComparator: Comparator<AssetSummary> = when (field) {
        AssetSortField.VALUE -> compareBy<AssetSummary> { it.asset.currentValue }
            .thenBy { it.asset.name.lowercase() }

        AssetSortField.GAIN_LOSS -> compareBy<AssetSummary>(
            { it.gainLossPercent != null },
            { it.gainLossPercent ?: Double.NEGATIVE_INFINITY },
            { it.gainLoss ?: BigDecimal.ZERO },
            { it.asset.currentValue },
        )

        AssetSortField.NAME -> compareBy<AssetSummary> { it.asset.name.lowercase() }
            .thenByDescending { it.asset.currentValue }

        AssetSortField.UPDATED -> compareBy<AssetSummary> { it.asset.valuedAt }
            .thenBy { it.asset.currentValue }
    }

    val effectiveComparator = if (direction == AssetSortDirection.DESCENDING) {
        baseComparator.reversed()
    } else {
        baseComparator
    }
    return items.sortedWith(effectiveComparator)
}

internal fun prepareValuationSeries(
    asset: Asset,
    zoneId: ZoneId = ZoneId.systemDefault(),
): PreparedValuationSeries {
    val byDate = LinkedHashMap<LocalDate, BigDecimal>()
    for (i in asset.valuations.indices) {
        val entry = asset.valuations[i]
        byDate[entry.localDate(zoneId)] = entry.value
    }
    if (byDate.isEmpty()) {
        byDate[asset.valuedDate(zoneId)] = asset.currentValue
    }

    val points = byDate.entries
        .sortedBy { it.key }
        .map { (date, value) -> AssetValuationPoint(date = date, value = value) }

    val yDomain = computeValuationYDomain(points)
    val axisSkeleton = resolveValuationAxisSkeleton(points)

    return PreparedValuationSeries(
        points = points,
        yDomain = yDomain,
        axisSkeleton = axisSkeleton,
    )
}

internal fun calculatePercentChange(
    start: BigDecimal,
    end: BigDecimal,
): Double? {
    if (start.compareTo(BigDecimal.ZERO) == 0) return null
    return end.subtract(start)
        .divide(start.abs(), 6, RoundingMode.HALF_UP)
        .multiply(BigDecimal(100))
        .toDouble()
}

private fun resolveValuationAxisSkeleton(points: List<AssetValuationPoint>): String {
    if (points.size < 2) return "MMMd"
    val firstDate = points.first().date
    val lastDate = points.last().date
    val spansMultipleYears = firstDate.year != lastDate.year
    val spanMonths = ChronoUnit.MONTHS.between(firstDate, lastDate)
    val distinctYears = (lastDate.year - firstDate.year) + 1
    return when {
        (spanMonths >= 24L) && (distinctYears >= 3) -> "yyyy"
        spansMultipleYears -> "yyMMM"
        spanMonths >= 3L -> "MMM"
        else -> "MMMd"
    }
}

private fun computeValuationYDomain(points: List<AssetValuationPoint>): AssetValuationYDomain {
    if (points.isEmpty()) return EMPTY_VALUATION_Y_DOMAIN

    val values = DoubleArray(points.size) { index -> points[index].value.toDouble() }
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
        domainMin = (minVal - buffer).coerceAtLeast(0.0)
        domainMax = maxVal + buffer
    } else {
        val padding = rawRange * DOMAIN_PADDING_RATIO
        domainMin = (minVal - padding).coerceAtLeast(0.0)
        domainMax = maxVal + padding
    }

    val domainSpan = (domainMax - domainMin).coerceAtLeast(1e-9)
    val normalized = FloatArray(values.size) { i ->
        ((values[i] - domainMin) / domainSpan).toFloat().coerceIn(0f, 1f)
    }

    return AssetValuationYDomain(
        min = domainMin,
        max = domainMax,
        normalizedValues = normalized,
        peakIndex = peakIndex,
        troughIndex = troughIndex,
        isFlat = isFlat,
    )
}
