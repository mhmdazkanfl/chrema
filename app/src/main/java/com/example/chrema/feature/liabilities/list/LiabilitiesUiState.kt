package com.example.chrema.feature.liabilities.list

import androidx.compose.runtime.Immutable
import com.example.chrema.data.local.entity.LiabilityCategory
import com.example.chrema.feature.liabilities.analytics.LiabilitiesPortfolioSummary
import com.example.chrema.feature.liabilities.analytics.LiabilitySortDirection
import com.example.chrema.feature.liabilities.analytics.LiabilitySortField
import com.example.chrema.feature.liabilities.analytics.LiabilityStatusFilter
import com.example.chrema.feature.liabilities.analytics.LiabilitySummary
import com.example.chrema.feature.liabilities.analytics.PayoffStrategyMode

@Immutable
data class LiabilitiesUiState(
    val isLoading: Boolean = true,
    val isValuesVisible: Boolean = true,
    val portfolio: LiabilitiesPortfolioSummary = LiabilitiesPortfolioSummary(),
    val visibleLiabilities: List<LiabilitySummary> = emptyList(),
    val availableCategories: List<LiabilityCategory> = emptyList(),
    val selectedCategory: LiabilityCategory? = null,
    val selectedStatus: LiabilityStatusFilter = LiabilityStatusFilter.ALL,
    val selectedStrategy: PayoffStrategyMode = PayoffStrategyMode.AVALANCHE,
    val sortField: LiabilitySortField = LiabilitySortField.BALANCE,
    val sortDirection: LiabilitySortDirection = LiabilitySortField.BALANCE.defaultDirection,
) {
    val hasLiabilities: Boolean
        get() = portfolio.totalCount > 0
}
