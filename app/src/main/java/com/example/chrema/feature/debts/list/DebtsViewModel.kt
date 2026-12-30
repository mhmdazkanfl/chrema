package com.example.chrema.feature.debts.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.chrema.SHARING_STOP_TIMEOUT_MILLIS
import com.example.chrema.chremaViewModelFactory
import com.example.chrema.data.local.entity.DebtDirection
import com.example.chrema.data.repository.DebtsRepository
import com.example.chrema.feature.debts.analytics.DebtDirectionFilter
import com.example.chrema.feature.debts.analytics.DebtSortDirection
import com.example.chrema.feature.debts.analytics.DebtSortField
import com.example.chrema.feature.debts.analytics.DebtStatusFilter
import com.example.chrema.feature.debts.analytics.DebtSummary
import com.example.chrema.feature.debts.analytics.DebtsPortfolioSummary
import com.example.chrema.feature.debts.analytics.calculateDebtsPortfolioAnalytics
import com.example.chrema.feature.debts.analytics.normalizeCounterpartyKey
import com.example.chrema.feature.debts.analytics.sortDebtSummaries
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

private data class DebtControlsState(
    val selectedDirection: DebtDirectionFilter = DebtDirectionFilter.ALL,
    val selectedStatus: DebtStatusFilter = DebtStatusFilter.OPEN,
    val selectedPersonKey: String? = null,
    val sortField: DebtSortField = DebtSortField.DUE_DATE,
    val sortDirection: DebtSortDirection = DebtSortField.DUE_DATE.defaultDirection,
)

private data class FilteredDebtsSnapshot(
    val portfolio: DebtsPortfolioSummary,
    val visibleDebts: List<DebtSummary>,
    val controls: DebtControlsState,
)

class DebtsViewModel(
    debtsRepository: DebtsRepository,
) : ViewModel() {

    private val isValuesVisible = MutableStateFlow(true)
    private val controls = MutableStateFlow(DebtControlsState())

    private val analyticsFlow = debtsRepository.observeDebts()
        .map { debts ->
            calculateDebtsPortfolioAnalytics(
                debts = debts,
                today = LocalDate.now(),
            )
        }
        .flowOn(Dispatchers.Default)

    private val filteredFlow = combine(
        analyticsFlow,
        controls,
    ) { analytics, control ->
        val portfolio = analytics.portfolio
        val activeStatus = when {
            (control.selectedStatus == DebtStatusFilter.OVERDUE) && (portfolio.overdueCount == 0) -> DebtStatusFilter.OPEN
            (control.selectedStatus == DebtStatusFilter.SETTLED) && (portfolio.closedCount == 0) -> DebtStatusFilter.OPEN
            (control.selectedStatus == DebtStatusFilter.OPEN) && (portfolio.openCount == 0) && (portfolio.closedCount > 0) -> DebtStatusFilter.ALL
            else -> control.selectedStatus
        }

        val activePersonKey = control.selectedPersonKey?.takeIf { key ->
            analytics.summaries.any { normalizeCounterpartyKey(it.debt.counterpartyName) == key }
        }

        val filtered = analytics.summaries.filter { summary ->
            val directionMatch = when (control.selectedDirection) {
                DebtDirectionFilter.ALL -> true
                DebtDirectionFilter.RECEIVABLE -> summary.debt.direction == DebtDirection.RECEIVABLE
                DebtDirectionFilter.PAYABLE -> summary.debt.direction == DebtDirection.PAYABLE
            }
            val statusMatch = when (activeStatus) {
                DebtStatusFilter.OPEN -> summary.isOpen
                DebtStatusFilter.OVERDUE -> summary.isOverdue
                DebtStatusFilter.SETTLED -> !summary.isOpen
                DebtStatusFilter.ALL -> true
            }
            val personMatch = (activePersonKey == null) ||
                (normalizeCounterpartyKey(summary.debt.counterpartyName) == activePersonKey)

            directionMatch && statusMatch && personMatch
        }

        val sorted = sortDebtSummaries(
            items = filtered,
            field = control.sortField,
            direction = control.sortDirection,
        )

        FilteredDebtsSnapshot(
            portfolio = portfolio,
            visibleDebts = sorted,
            controls = control.copy(
                selectedStatus = activeStatus,
                selectedPersonKey = activePersonKey,
            ),
        )
    }.flowOn(Dispatchers.Default)

    val uiState: StateFlow<DebtsUiState> = combine(
        filteredFlow,
        isValuesVisible,
    ) { snapshot, visible ->
        DebtsUiState(
            isLoading = false,
            isValuesVisible = visible,
            portfolio = snapshot.portfolio,
            visibleDebts = snapshot.visibleDebts,
            selectedDirection = snapshot.controls.selectedDirection,
            selectedStatus = snapshot.controls.selectedStatus,
            selectedPersonKey = snapshot.controls.selectedPersonKey,
            sortField = snapshot.controls.sortField,
            sortDirection = snapshot.controls.sortDirection,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(SHARING_STOP_TIMEOUT_MILLIS),
        initialValue = DebtsUiState(isLoading = true),
    )

    fun onToggleValuesVisibility() {
        isValuesVisible.update { !it }
    }

    fun onSelectDirection(direction: DebtDirectionFilter) {
        controls.update { it.copy(selectedDirection = direction) }
    }

    fun onSelectStatus(status: DebtStatusFilter) {
        controls.update { it.copy(selectedStatus = status) }
    }

    fun onSelectPerson(personKey: String?) {
        controls.update { current ->
            current.copy(
                selectedPersonKey = if (current.selectedPersonKey == personKey) null else personKey,
            )
        }
    }

    fun onClearFilters() {
        controls.update {
            it.copy(
                selectedDirection = DebtDirectionFilter.ALL,
                selectedStatus = DebtStatusFilter.OPEN,
                selectedPersonKey = null,
            )
        }
    }

    fun onSelectSortField(field: DebtSortField) {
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
            val toggled = if (current.sortDirection == DebtSortDirection.ASCENDING) {
                DebtSortDirection.DESCENDING
            } else {
                DebtSortDirection.ASCENDING
            }
            current.copy(sortDirection = toggled)
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = chremaViewModelFactory { container ->
            DebtsViewModel(
                debtsRepository = container.debtsRepository,
            )
        }
    }
}
