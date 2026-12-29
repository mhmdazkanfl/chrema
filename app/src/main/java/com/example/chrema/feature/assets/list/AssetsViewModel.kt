package com.example.chrema.feature.assets.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.chrema.SHARING_STOP_TIMEOUT_MILLIS
import com.example.chrema.chremaViewModelFactory
import com.example.chrema.data.local.entity.AssetCategory
import com.example.chrema.data.repository.AssetsRepository
import com.example.chrema.feature.assets.analytics.AssetSortDirection
import com.example.chrema.feature.assets.analytics.AssetSortField
import com.example.chrema.feature.assets.analytics.calculateAssetPortfolioAnalytics
import com.example.chrema.feature.assets.analytics.sortAssetSummaries
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import java.time.ZoneId

private data class AssetListPreferences(
    val selectedCategory: AssetCategory? = null,
    val sortField: AssetSortField = AssetSortField.VALUE,
    val sortDirection: AssetSortDirection = AssetSortField.VALUE.defaultDirection,
    val isValuesVisible: Boolean = true,
)

class AssetsViewModel(
    assetsRepository: AssetsRepository,
) : ViewModel() {

    private val preferences = MutableStateFlow(AssetListPreferences())

    private val analyticsFlow = assetsRepository.observeAssets()
        .map { assets ->
            calculateAssetPortfolioAnalytics(
                assets = assets,
                today = LocalDate.now(),
                zoneId = ZoneId.systemDefault(),
            )
        }
        .flowOn(Dispatchers.Default)

    val uiState: StateFlow<AssetsUiState> = combine(
        analyticsFlow,
        preferences,
    ) { analytics, prefs ->
        val portfolio = analytics.portfolio
        val summaries = analytics.summaries
        val effectiveCategory = prefs.selectedCategory?.takeIf { cat ->
            portfolio.allocations.any { it.category == cat }
        }
        val filtered = if (effectiveCategory == null) {
            summaries
        } else {
            summaries.filter { it.asset.category == effectiveCategory }
        }
        val sorted = sortAssetSummaries(
            items = filtered,
            field = prefs.sortField,
            direction = prefs.sortDirection,
        )
        AssetsUiState(
            isLoading = false,
            isValuesVisible = prefs.isValuesVisible,
            portfolio = portfolio,
            visibleAssets = sorted,
            selectedCategory = effectiveCategory,
            sortField = prefs.sortField,
            sortDirection = prefs.sortDirection,
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(SHARING_STOP_TIMEOUT_MILLIS),
            initialValue = AssetsUiState(isLoading = true),
        )

    fun onToggleValuesVisibility() {
        preferences.update { it.copy(isValuesVisible = !it.isValuesVisible) }
    }

    fun onSelectCategory(category: AssetCategory?) {
        preferences.update { current ->
            current.copy(selectedCategory = category)
        }
    }

    fun onSelectSortField(field: AssetSortField) {
        preferences.update { current ->
            if (current.sortField == field) {
                current
            } else {
                current.copy(
                    sortField = field,
                    sortDirection = field.defaultDirection,
                )
            }
        }
    }

    fun onToggleSortDirection() {
        preferences.update { current ->
            val toggled = if (current.sortDirection == AssetSortDirection.DESCENDING) {
                AssetSortDirection.ASCENDING
            } else {
                AssetSortDirection.DESCENDING
            }
            current.copy(sortDirection = toggled)
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = chremaViewModelFactory { container ->
            AssetsViewModel(
                assetsRepository = container.assetsRepository,
            )
        }
    }
}
