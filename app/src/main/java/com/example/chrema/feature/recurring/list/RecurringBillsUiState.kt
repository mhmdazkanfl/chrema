package com.example.chrema.feature.recurring.list

import androidx.compose.runtime.Immutable
import com.example.chrema.data.repository.Account
import com.example.chrema.data.repository.RecurringRule
import com.example.chrema.feature.recurring.analytics.RecurringCalendarMonthData
import com.example.chrema.feature.recurring.analytics.RecurringKindFilter
import com.example.chrema.feature.recurring.analytics.RecurringOverviewMetrics
import com.example.chrema.feature.recurring.analytics.RecurringRuleSummary
import com.example.chrema.feature.recurring.analytics.RecurringSortDirection
import com.example.chrema.feature.recurring.analytics.RecurringSortField
import com.example.chrema.feature.recurring.analytics.RecurringStatusFilter
import com.example.chrema.feature.recurring.analytics.RecurringTimelineSection
import com.example.chrema.feature.recurring.analytics.RecurringViewMode
import java.time.LocalDate
import java.time.YearMonth

@Immutable
data class QuickRecordSheetState(
    val rule: RecurringRule,
    val processedDate: LocalDate = LocalDate.now(),
    val selectedAccountId: Long? = null,
    val selectedDestinationAccountId: Long? = null,
    val hasAmountError: Boolean = false,
    val hasSameTransferAccountError: Boolean = false,
    val isSaving: Boolean = false,
)

@Immutable
data class RecurringBillsUiState(
    val isLoading: Boolean = true,
    val isValuesVisible: Boolean = true,
    val viewMode: RecurringViewMode = RecurringViewMode.UPCOMING,
    val selectedKind: RecurringKindFilter = RecurringKindFilter.ALL,
    val selectedStatus: RecurringStatusFilter = RecurringStatusFilter.ACTIVE,
    val sortField: RecurringSortField = RecurringSortField.NEXT_DUE,
    val sortDirection: RecurringSortDirection = RecurringSortDirection.ASCENDING,
    val hasAnyRules: Boolean = false,
    val metrics: RecurringOverviewMetrics = RecurringOverviewMetrics(),
    val spotlightItems: List<RecurringRuleSummary> = emptyList(),
    val timelineSections: List<RecurringTimelineSection> = emptyList(),
    val flatSortedItems: List<RecurringRuleSummary> = emptyList(),
    val selectedCalendarMonth: YearMonth = YearMonth.now(),
    val selectedCalendarDate: LocalDate = LocalDate.now(),
    val calendarData: RecurringCalendarMonthData = RecurringCalendarMonthData(),
    val availableAccounts: List<Account> = emptyList(),
    val autoPostedBannerCount: Int = 0,
    val quickRecordSheet: QuickRecordSheetState? = null,
) {
    val hasActiveFilters: Boolean
        get() = (selectedKind != RecurringKindFilter.ALL) ||
            (selectedStatus != RecurringStatusFilter.ACTIVE)

    val isDefaultSort: Boolean
        get() = (sortField == RecurringSortField.NEXT_DUE) &&
            (sortDirection == RecurringSortDirection.ASCENDING)
}
