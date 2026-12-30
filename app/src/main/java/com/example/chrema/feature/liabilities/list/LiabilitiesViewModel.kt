package com.example.chrema.feature.liabilities.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.chrema.SHARING_STOP_TIMEOUT_MILLIS
import com.example.chrema.chremaViewModelFactory
import com.example.chrema.data.local.entity.LiabilityCategory
import com.example.chrema.data.repository.LiabilitiesRepository
import com.example.chrema.feature.liabilities.analytics.LiabilitySortDirection
import com.example.chrema.feature.liabilities.analytics.LiabilitySortField
import com.example.chrema.feature.liabilities.analytics.LiabilityStatusFilter
import com.example.chrema.feature.liabilities.analytics.PayoffStrategyMode
import com.example.chrema.feature.liabilities.analytics.calculateLiabilityPortfolioAnalytics
import com.example.chrema.feature.liabilities.analytics.sortLiabilitySummaries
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

private data class LiabilityControlsState(
    val selectedCategory: LiabilityCategory? = null,
    val selectedStatus: LiabilityStatusFilter = LiabilityStatusFilter.ALL,
    val selectedStrategy: PayoffStrategyMode = PayoffStrategyMode.AVALANCHE,
    val sortField: LiabilitySortField = LiabilitySortField.BALANCE,
    val sortDirection: LiabilitySortDirection = LiabilitySortField.BALANCE.defaultDirection,
)

private data class FilteredLiabilitySnapshot(
    val portfolio: com.example.chrema.feature.liabilities.analytics.LiabilitiesPortfolioSummary,
    val availableCategories: List<LiabilityCategory>,
    val visibleLiabilities: List<com.example.chrema.feature.liabilities.analytics.LiabilitySummary>,
    val controls: LiabilityControlsState,
)

class LiabilitiesViewModel(
    liabilitiesRepository: LiabilitiesRepository,
) : ViewModel() {

    private val isValuesVisible = MutableStateFlow(true)
    private val controls = MutableStateFlow(LiabilityControlsState())

    private val analyticsFlow = liabilitiesRepository.observeLiabilities()
        .map { liabilities ->
            calculateLiabilityPortfolioAnalytics(
                liabilities = liabilities,
                today = LocalDate.now(),
            )
        }
        .flowOn(Dispatchers.Default)

    private val filteredFlow = combine(
        analyticsFlow,
        controls,
    ) { analytics, control ->
        val availableCategories = analytics.summaries
            .map { it.liability.category }
            .distinct()
            .sortedBy { it.ordinal }
        val activeCategory = control.selectedCategory?.takeIf { it in availableCategories }
        val activeStatus = if (analytics.portfolio.paidOffCount == 0) {
            LiabilityStatusFilter.ALL
        } else {
            control.selectedStatus
        }
        val filtered = analytics.summaries.filter { summary ->
            val categoryMatch = (activeCategory == null) || (summary.liability.category == activeCategory)
            val statusMatch = when (activeStatus) {
                LiabilityStatusFilter.ALL -> true
                LiabilityStatusFilter.ACTIVE -> !summary.isPaidOff
                LiabilityStatusFilter.PAID_OFF -> summary.isPaidOff
            }
            categoryMatch && statusMatch
        }
        val sorted = sortLiabilitySummaries(
            items = filtered,
            field = control.sortField,
            direction = control.sortDirection,
        )
        FilteredLiabilitySnapshot(
            portfolio = analytics.portfolio,
            availableCategories = availableCategories,
            visibleLiabilities = sorted,
            controls = control.copy(
                selectedCategory = activeCategory,
                selectedStatus = activeStatus,
            ),
        )
    }.flowOn(Dispatchers.Default)

    val uiState: StateFlow<LiabilitiesUiState> = combine(
        filteredFlow,
        isValuesVisible,
    ) { snapshot, visible ->
        LiabilitiesUiState(
            isLoading = false,
            isValuesVisible = visible,
            portfolio = snapshot.portfolio,
            visibleLiabilities = snapshot.visibleLiabilities,
            availableCategories = snapshot.availableCategories,
            selectedCategory = snapshot.controls.selectedCategory,
            selectedStatus = snapshot.controls.selectedStatus,
            selectedStrategy = snapshot.controls.selectedStrategy,
            sortField = snapshot.controls.sortField,
            sortDirection = snapshot.controls.sortDirection,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(SHARING_STOP_TIMEOUT_MILLIS),
        initialValue = LiabilitiesUiState(isLoading = true),
    )

    fun onToggleValuesVisibility() {
        isValuesVisible.update { !it }
    }

    fun onSelectCategory(category: LiabilityCategory?) {
        controls.update { current ->
            current.copy(
                selectedCategory = if (current.selectedCategory == category) null else category,
            )
        }
    }

    fun onSelectStatus(status: LiabilityStatusFilter) {
        controls.update { it.copy(selectedStatus = status) }
    }

    fun onClearFilters() {
        controls.update {
            it.copy(
                selectedCategory = null,
                selectedStatus = LiabilityStatusFilter.ALL,
            )
        }
    }

    fun onSelectStrategy(strategy: PayoffStrategyMode) {
        controls.update { it.copy(selectedStrategy = strategy) }
    }

    fun onSelectSortField(field: LiabilitySortField) {
        controls.update { current ->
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
        controls.update { current ->
            val toggled = if (current.sortDirection == LiabilitySortDirection.ASCENDING) {
                LiabilitySortDirection.DESCENDING
            } else {
                LiabilitySortDirection.ASCENDING
            }
            current.copy(sortDirection = toggled)
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = chremaViewModelFactory { container ->
            LiabilitiesViewModel(
                liabilitiesRepository = container.liabilitiesRepository,
            )
        }
    }
}
