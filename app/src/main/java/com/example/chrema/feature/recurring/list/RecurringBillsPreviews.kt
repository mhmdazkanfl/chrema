package com.example.chrema.feature.recurring.list

import android.content.res.Configuration
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.chrema.data.local.entity.RecurringFrequencyUnit
import com.example.chrema.data.local.entity.RecurringKind
import com.example.chrema.data.local.entity.RecurringOccurrenceAction
import com.example.chrema.data.local.entity.RecurringStatus
import com.example.chrema.data.repository.RecurringOccurrence
import com.example.chrema.data.repository.RecurringRule
import com.example.chrema.data.repository.TransactionAccountRef
import com.example.chrema.data.repository.TransactionCategory
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.data.repository.toStartOfDayEpochMillis
import com.example.chrema.feature.recurring.analytics.RecurringViewMode
import com.example.chrema.feature.recurring.analytics.buildCalendarMonthData
import com.example.chrema.feature.recurring.analytics.buildRecurringOverviewMetrics
import com.example.chrema.feature.recurring.analytics.buildRecurringRuleSummary
import com.example.chrema.feature.recurring.analytics.buildSpotlightItems
import com.example.chrema.feature.recurring.analytics.groupRecurringIntoTimelineSections
import com.example.chrema.ui.theme.ChremaTheme
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

private val PREVIEW_TODAY: LocalDate = LocalDate.of(2026, 12, 30)

private fun previewRecurringRules(): List<RecurringRule> {
    val checking = TransactionAccountRef(id = 1L, name = "Main Checking")
    val savings = TransactionAccountRef(id = 2L, name = "Emergency Fund")
    val billsCategory = TransactionCategory(1L, "Bills & Utilities", TransactionType.EXPENSE)
    val housingCategory = TransactionCategory(2L, "Housing", TransactionType.EXPENSE)
    val subCategory = TransactionCategory(3L, "Subscriptions", TransactionType.EXPENSE)
    val salaryCategory = TransactionCategory(4L, "Salary", TransactionType.INCOME)

    return listOf(
        RecurringRule(
            id = 1L,
            kind = RecurringKind.BILL,
            title = "Apartment Rent",
            amount = BigDecimal("1650.00"),
            isVariableAmount = false,
            frequencyUnit = RecurringFrequencyUnit.MONTH,
            intervalCount = 1,
            anchorDayOfMonth = 1,
            startAt = LocalDate.of(2026, 1, 1).toStartOfDayEpochMillis(),
            nextDueAt = LocalDate.of(2027, 1, 1).toStartOfDayEpochMillis(),
            endAt = null,
            totalOccurrences = null,
            completedOccurrences = 12,
            account = checking,
            destinationAccount = null,
            category = housingCategory,
            autoPay = true,
            status = RecurringStatus.ACTIVE,
            note = "Lease #204B",
            updatedAt = PREVIEW_TODAY.toStartOfDayEpochMillis(),
            createdAt = PREVIEW_TODAY.toStartOfDayEpochMillis(),
            occurrences = listOf(
                RecurringOccurrence(
                    id = 10L,
                    recurringId = 1L,
                    action = RecurringOccurrenceAction.AUTO_POSTED,
                    scheduledAt = LocalDate.of(2026, 12, 1).toStartOfDayEpochMillis(),
                    processedAt = LocalDate.of(2026, 12, 1).toStartOfDayEpochMillis(),
                    amount = BigDecimal("1650.00"),
                    accountId = 1L,
                    destinationAccountId = null,
                    transactionId = 101L,
                    note = "",
                    createdAt = PREVIEW_TODAY.toStartOfDayEpochMillis(),
                ),
            ),
        ),
        RecurringRule(
            id = 2L,
            kind = RecurringKind.BILL,
            title = "City Electricity",
            amount = BigDecimal("118.50"),
            isVariableAmount = true,
            frequencyUnit = RecurringFrequencyUnit.MONTH,
            intervalCount = 1,
            anchorDayOfMonth = 28,
            startAt = LocalDate.of(2026, 1, 28).toStartOfDayEpochMillis(),
            nextDueAt = LocalDate.of(2026, 12, 28).toStartOfDayEpochMillis(),
            endAt = null,
            totalOccurrences = null,
            completedOccurrences = 11,
            account = checking,
            destinationAccount = null,
            category = billsCategory,
            autoPay = false,
            status = RecurringStatus.ACTIVE,
            note = "",
            updatedAt = PREVIEW_TODAY.toStartOfDayEpochMillis(),
            createdAt = PREVIEW_TODAY.toStartOfDayEpochMillis(),
        ),
        RecurringRule(
            id = 3L,
            kind = RecurringKind.SUBSCRIPTION,
            title = "Cloud Storage 2TB",
            amount = BigDecimal("9.99"),
            isVariableAmount = false,
            frequencyUnit = RecurringFrequencyUnit.MONTH,
            intervalCount = 1,
            anchorDayOfMonth = 30,
            startAt = LocalDate.of(2026, 2, 28).toStartOfDayEpochMillis(),
            nextDueAt = LocalDate.of(2026, 12, 30).toStartOfDayEpochMillis(),
            endAt = null,
            totalOccurrences = null,
            completedOccurrences = 10,
            account = checking,
            destinationAccount = null,
            category = subCategory,
            autoPay = true,
            status = RecurringStatus.ACTIVE,
            note = "",
            updatedAt = PREVIEW_TODAY.toStartOfDayEpochMillis(),
            createdAt = PREVIEW_TODAY.toStartOfDayEpochMillis(),
        ),
        RecurringRule(
            id = 4L,
            kind = RecurringKind.INCOME,
            title = "Monthly Salary",
            amount = BigDecimal("5400.00"),
            isVariableAmount = false,
            frequencyUnit = RecurringFrequencyUnit.MONTH,
            intervalCount = 1,
            anchorDayOfMonth = 25,
            startAt = LocalDate.of(2026, 1, 25).toStartOfDayEpochMillis(),
            nextDueAt = LocalDate.of(2027, 1, 25).toStartOfDayEpochMillis(),
            endAt = null,
            totalOccurrences = null,
            completedOccurrences = 12,
            account = checking,
            destinationAccount = null,
            category = salaryCategory,
            autoPay = true,
            status = RecurringStatus.ACTIVE,
            note = "",
            updatedAt = PREVIEW_TODAY.toStartOfDayEpochMillis(),
            createdAt = PREVIEW_TODAY.toStartOfDayEpochMillis(),
        ),
        RecurringRule(
            id = 5L,
            kind = RecurringKind.TRANSFER,
            title = "Emergency Fund Auto-Save",
            amount = BigDecimal("400.00"),
            isVariableAmount = false,
            frequencyUnit = RecurringFrequencyUnit.MONTH,
            intervalCount = 1,
            anchorDayOfMonth = 5,
            startAt = LocalDate.of(2026, 1, 5).toStartOfDayEpochMillis(),
            nextDueAt = LocalDate.of(2027, 1, 5).toStartOfDayEpochMillis(),
            endAt = null,
            totalOccurrences = null,
            completedOccurrences = 12,
            account = checking,
            destinationAccount = savings,
            category = null,
            autoPay = true,
            status = RecurringStatus.ACTIVE,
            note = "",
            updatedAt = PREVIEW_TODAY.toStartOfDayEpochMillis(),
            createdAt = PREVIEW_TODAY.toStartOfDayEpochMillis(),
        ),
    )
}

private fun previewUiState(viewMode: RecurringViewMode): RecurringBillsUiState {
    val rules = previewRecurringRules()
    val summaries = rules.map { buildRecurringRuleSummary(it, today = PREVIEW_TODAY) }
    val ym = YearMonth.from(PREVIEW_TODAY)
    return RecurringBillsUiState(
        isLoading = false,
        viewMode = viewMode,
        hasAnyRules = true,
        metrics = buildRecurringOverviewMetrics(summaries, today = PREVIEW_TODAY),
        spotlightItems = buildSpotlightItems(summaries),
        timelineSections = groupRecurringIntoTimelineSections(summaries, today = PREVIEW_TODAY),
        flatSortedItems = summaries,
        selectedCalendarMonth = ym,
        selectedCalendarDate = PREVIEW_TODAY,
        calendarData = buildCalendarMonthData(rules = rules, yearMonth = ym),
    )
}

@Preview(name = "Recurring Overview - Light", showBackground = true, heightDp = 1280)
@Preview(
    name = "Recurring Overview - Dark",
    showBackground = true,
    heightDp = 1280,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun RecurringBillsOverviewPreview() {
    ChremaTheme {
        Surface {
            RecurringBillsScreen(
                uiState = previewUiState(RecurringViewMode.UPCOMING),
                quickAmountState = rememberTextFieldState(),
                quickNoteState = rememberTextFieldState(),
                onAddRecurring = {},
                onRecurringClick = {},
                onToggleValuesVisibility = {},
                onDismissAutoPayBanner = {},
                onSelectViewMode = {},
                onSelectKind = {},
                onSelectStatus = {},
                onClearFilters = {},
                onSelectSortField = {},
                onToggleSortDirection = {},
                onStepCalendarMonth = {},
                onSelectCalendarDate = {},
                onOpenQuickRecord = {},
                onOpenQuickRecordById = {},
                onDismissQuickRecord = {},
                onQuickRecordDateSelected = {},
                onQuickRecordAccountSelected = {},
                onQuickRecordDestinationAccountSelected = {},
                onConfirmQuickRecord = {},
                onSkipQuickRecordCycle = {},
            )
        }
    }
}

@Preview(name = "Recurring Calendar - Light", showBackground = true, heightDp = 1280)
@Composable
private fun RecurringBillsCalendarPreview() {
    ChremaTheme {
        Surface {
            RecurringBillsScreen(
                uiState = previewUiState(RecurringViewMode.CALENDAR),
                quickAmountState = rememberTextFieldState(),
                quickNoteState = rememberTextFieldState(),
                onAddRecurring = {},
                onRecurringClick = {},
                onToggleValuesVisibility = {},
                onDismissAutoPayBanner = {},
                onSelectViewMode = {},
                onSelectKind = {},
                onSelectStatus = {},
                onClearFilters = {},
                onSelectSortField = {},
                onToggleSortDirection = {},
                onStepCalendarMonth = {},
                onSelectCalendarDate = {},
                onOpenQuickRecord = {},
                onOpenQuickRecordById = {},
                onDismissQuickRecord = {},
                onQuickRecordDateSelected = {},
                onQuickRecordAccountSelected = {},
                onQuickRecordDestinationAccountSelected = {},
                onConfirmQuickRecord = {},
                onSkipQuickRecordCycle = {},
            )
        }
    }
}

@Preview(name = "Recurring Empty - Light", showBackground = true)
@Composable
private fun RecurringBillsEmptyPreview() {
    ChremaTheme {
        Surface {
            RecurringBillsScreen(
                uiState = RecurringBillsUiState(isLoading = false, hasAnyRules = false),
                quickAmountState = rememberTextFieldState(),
                quickNoteState = rememberTextFieldState(),
                onAddRecurring = {},
                onRecurringClick = {},
                onToggleValuesVisibility = {},
                onDismissAutoPayBanner = {},
                onSelectViewMode = {},
                onSelectKind = {},
                onSelectStatus = {},
                onClearFilters = {},
                onSelectSortField = {},
                onToggleSortDirection = {},
                onStepCalendarMonth = {},
                onSelectCalendarDate = {},
                onOpenQuickRecord = {},
                onOpenQuickRecordById = {},
                onDismissQuickRecord = {},
                onQuickRecordDateSelected = {},
                onQuickRecordAccountSelected = {},
                onQuickRecordDestinationAccountSelected = {},
                onConfirmQuickRecord = {},
                onSkipQuickRecordCycle = {},
            )
        }
    }
}
