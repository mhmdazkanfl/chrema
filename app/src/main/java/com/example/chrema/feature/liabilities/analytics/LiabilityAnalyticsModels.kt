package com.example.chrema.feature.liabilities.analytics

import androidx.compose.runtime.Immutable
import com.example.chrema.data.local.entity.LiabilityCategory
import com.example.chrema.data.repository.Liability
import java.math.BigDecimal
import java.time.LocalDate

enum class LiabilitySortDirection {
    ASCENDING,
    DESCENDING,
}

enum class LiabilitySortField(
    val defaultDirection: LiabilitySortDirection,
) {
    BALANCE(LiabilitySortDirection.DESCENDING),
    APR(LiabilitySortDirection.DESCENDING),
    DUE_DATE(LiabilitySortDirection.ASCENDING),
    PROGRESS(LiabilitySortDirection.DESCENDING),
    NAME(LiabilitySortDirection.ASCENDING),
}

enum class LiabilityStatusFilter {
    ALL,
    ACTIVE,
    PAID_OFF,
}

enum class PayoffStrategyMode {
    AVALANCHE,
    SNOWBALL,
}

@Immutable
data class LiabilityPayoffProjection(
    val monthsToPayoff: Int?,
    val projectedPayoffDate: LocalDate?,
    val projectedTotalInterest: BigDecimal?,
    val isNegativeAmortization: Boolean = false,
)

@Immutable
data class LiabilitySummary(
    val liability: Liability,
    val portfolioShare: Float,
    val isPaidOff: Boolean,
    val payoffProgress: Float?,
    val paidOffAmount: BigDecimal?,
    val creditUtilization: Float?,
    val availableCredit: BigDecimal?,
    val monthlyInterestEstimate: BigDecimal?,
    val nextDueDate: LocalDate?,
    val daysUntilDue: Long?,
    val payoffProjection: LiabilityPayoffProjection?,
    val totalLoggedPayments: BigDecimal,
    val totalLoggedInterest: BigDecimal,
    val entryCount: Int,
)

@Immutable
data class LiabilityCategoryAllocation(
    val category: LiabilityCategory,
    val totalBalance: BigDecimal,
    val liabilityCount: Int,
    val shareFraction: Float,
)

@Immutable
data class UpcomingDueSummary(
    val liabilityId: Long,
    val name: String,
    val dueDate: LocalDate,
    val daysUntilDue: Long,
    val minimumPayment: BigDecimal?,
)

@Immutable
data class PayoffStrategyInsight(
    val avalancheTargetId: Long,
    val avalancheTargetName: String,
    val avalancheTargetApr: BigDecimal,
    val snowballTargetId: Long,
    val snowballTargetName: String,
    val snowballTargetBalance: BigDecimal,
    val avalancheInterestSaved: BigDecimal?,
)

@Immutable
data class LiabilitiesPortfolioSummary(
    val totalBalance: BigDecimal = BigDecimal.ZERO,
    val netWorthIncludedBalance: BigDecimal = BigDecimal.ZERO,
    val excludedBalance: BigDecimal = BigDecimal.ZERO,
    val totalCount: Int = 0,
    val activeCount: Int = 0,
    val paidOffCount: Int = 0,
    val includedCount: Int = 0,
    val excludedCount: Int = 0,
    val totalMonthlyMinimum: BigDecimal = BigDecimal.ZERO,
    val hasMonthlyMinimum: Boolean = false,
    val weightedAverageApr: BigDecimal? = null,
    val estimatedMonthlyInterest: BigDecimal = BigDecimal.ZERO,
    val totalPaidOffAmount: BigDecimal? = null,
    val overallPayoffProgress: Float? = null,
    val totalCreditUsed: BigDecimal = BigDecimal.ZERO,
    val totalCreditLimit: BigDecimal = BigDecimal.ZERO,
    val overallCreditUtilization: Float? = null,
    val nextDue: UpcomingDueSummary? = null,
    val strategyInsight: PayoffStrategyInsight? = null,
    val allocations: List<LiabilityCategoryAllocation> = emptyList(),
)

@Immutable
data class LiabilityPortfolioAnalytics(
    val portfolio: LiabilitiesPortfolioSummary = LiabilitiesPortfolioSummary(),
    val summaries: List<LiabilitySummary> = emptyList(),
)

@Immutable
data class LiabilityBalancePoint(
    val date: LocalDate,
    val balance: BigDecimal,
)

@Immutable
data class LiabilityBalanceYDomain(
    val min: Double,
    val max: Double,
    val normalizedValues: FloatArray,
    val peakIndex: Int,
    val troughIndex: Int,
    val isFlat: Boolean,
) {
    override fun equals(other: Any?): Boolean =
        (this === other) || (
            (other is LiabilityBalanceYDomain) &&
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
data class PreparedLiabilityBalanceSeries(
    val points: List<LiabilityBalancePoint> = emptyList(),
    val yDomain: LiabilityBalanceYDomain = EMPTY_LIABILITY_Y_DOMAIN,
    val axisSkeleton: String = "MMMd",
)

internal val EMPTY_LIABILITY_Y_DOMAIN = LiabilityBalanceYDomain(
    min = 0.0,
    max = 1.0,
    normalizedValues = FloatArray(0),
    peakIndex = 0,
    troughIndex = 0,
    isFlat = true,
)
