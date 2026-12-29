package com.example.chrema.feature.assets.list

import androidx.compose.runtime.Immutable
import com.example.chrema.data.local.entity.AssetCategory
import com.example.chrema.feature.assets.analytics.AssetSortDirection
import com.example.chrema.feature.assets.analytics.AssetSortField
import com.example.chrema.feature.assets.analytics.AssetSummary
import com.example.chrema.feature.assets.analytics.AssetsPortfolioSummary

@Immutable
data class AssetsUiState(
    val isLoading: Boolean = true,
    val isValuesVisible: Boolean = true,
    val portfolio: AssetsPortfolioSummary = AssetsPortfolioSummary(),
    val visibleAssets: List<AssetSummary> = emptyList(),
    val selectedCategory: AssetCategory? = null,
    val sortField: AssetSortField = AssetSortField.VALUE,
    val sortDirection: AssetSortDirection = AssetSortField.VALUE.defaultDirection,
) {
    val hasAssets: Boolean
        get() = portfolio.totalCount > 0
}
