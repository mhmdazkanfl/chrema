package com.example.chrema.feature.assets.analytics

import androidx.compose.runtime.Immutable
import com.example.chrema.data.local.entity.AssetCategory
import com.example.chrema.data.repository.Asset
import java.math.BigDecimal
import java.time.LocalDate

enum class AssetSortDirection {
    ASCENDING,
    DESCENDING,
}

enum class AssetSortField(
    val defaultDirection: AssetSortDirection,
) {
    VALUE(AssetSortDirection.DESCENDING),
    GAIN_LOSS(AssetSortDirection.DESCENDING),
    NAME(AssetSortDirection.ASCENDING),
    UPDATED(AssetSortDirection.DESCENDING),
}

@Immutable
data class AssetCategoryAllocation(
    val category: AssetCategory,
    val totalValue: BigDecimal,
    val assetCount: Int,
    val shareFraction: Float,
)

@Immutable
data class AssetSummary(
    val asset: Asset,
    val portfolioShare: Float,
    val gainLoss: BigDecimal?,
    val gainLossPercent: Double?,
    val latestDelta: BigDecimal?,
    val latestDeltaPercent: Double?,
    val valuationCount: Int,
    val daysSinceValuation: Long,
    val isStaleValuation: Boolean,
)

@Immutable
data class AssetsPortfolioSummary(
    val totalValue: BigDecimal = BigDecimal.ZERO,
    val netWorthIncludedValue: BigDecimal = BigDecimal.ZERO,
    val excludedValue: BigDecimal = BigDecimal.ZERO,
    val totalCount: Int = 0,
    val includedCount: Int = 0,
    val excludedCount: Int = 0,
    val trackedCostBasis: BigDecimal? = null,
    val totalGainLoss: BigDecimal? = null,
    val totalGainLossPercent: Double? = null,
    val accessibleValue: BigDecimal = BigDecimal.ZERO,
    val accessibleShare: Float = 0f,
    val allocations: List<AssetCategoryAllocation> = emptyList(),
    val staleValuationCount: Int = 0,
) {
    val categoryCount: Int
        get() = allocations.size
}

@Immutable
data class AssetPortfolioAnalytics(
    val portfolio: AssetsPortfolioSummary = AssetsPortfolioSummary(),
    val summaries: List<AssetSummary> = emptyList(),
)

@Immutable
data class AssetValuationPoint(
    val date: LocalDate,
    val value: BigDecimal,
)

@Immutable
data class AssetValuationYDomain(
    val min: Double,
    val max: Double,
    val normalizedValues: FloatArray,
    val peakIndex: Int,
    val troughIndex: Int,
    val isFlat: Boolean,
) {
    override fun equals(other: Any?): Boolean =
        (this === other) || (
            (other is AssetValuationYDomain) &&
                (min == other.min) &&
                (max == other.max) &&
                normalizedValues.contentEquals(other.normalizedValues) &&
                (peakIndex == other.peakIndex) &&
                (troughIndex == other.troughIndex) &&
                (isFlat == other.isFlat)
            )

    override fun hashCode(): Int {
        var result = min.hashCode()
        result = (31 * result) + max.hashCode()
        result = (31 * result) + normalizedValues.contentHashCode()
        result = (31 * result) + peakIndex
        result = (31 * result) + troughIndex
        result = (31 * result) + isFlat.hashCode()
        return result
    }
}

@Immutable
data class PreparedValuationSeries(
    val points: List<AssetValuationPoint> = emptyList(),
    val yDomain: AssetValuationYDomain = EMPTY_VALUATION_Y_DOMAIN,
    val axisSkeleton: String = "MMMd",
)

internal val EMPTY_VALUATION_Y_DOMAIN = AssetValuationYDomain(
    min = 0.0,
    max = 1.0,
    normalizedValues = FloatArray(0),
    peakIndex = 0,
    troughIndex = 0,
    isFlat = true,
)
