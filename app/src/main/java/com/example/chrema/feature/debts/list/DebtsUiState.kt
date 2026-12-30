package com.example.chrema.feature.debts.list

import androidx.compose.runtime.Immutable
import com.example.chrema.feature.debts.analytics.DebtDirectionFilter
import com.example.chrema.feature.debts.analytics.DebtSortDirection
import com.example.chrema.feature.debts.analytics.DebtSortField
import com.example.chrema.feature.debts.analytics.DebtStatusFilter
import com.example.chrema.feature.debts.analytics.DebtSummary
import com.example.chrema.feature.debts.analytics.DebtsPortfolioSummary

@Immutable
data class DebtsUiState(
    val isLoading: Boolean = true,
    val isValuesVisible: Boolean = true,
    val portfolio: DebtsPortfolioSummary = DebtsPortfolioSummary(),
    val visibleDebts: List<DebtSummary> = emptyList(),
    val selectedDirection: DebtDirectionFilter = DebtDirectionFilter.ALL,
    val selectedStatus: DebtStatusFilter = DebtStatusFilter.OPEN,
    val selectedPersonKey: String? = null,
    val sortField: DebtSortField = DebtSortField.DUE_DATE,
    val sortDirection: DebtSortDirection = DebtSortField.DUE_DATE.defaultDirection,
) {
    val hasDebts: Boolean
        get() = portfolio.hasDebts

    val hasActiveFilters: Boolean
        get() = (selectedDirection != DebtDirectionFilter.ALL) ||
            (selectedStatus != DebtStatusFilter.OPEN) ||
            (selectedPersonKey != null)
}
