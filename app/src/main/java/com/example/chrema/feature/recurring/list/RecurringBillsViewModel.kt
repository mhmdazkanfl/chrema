package com.example.chrema.feature.recurring.list

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.chrema.SHARING_STOP_TIMEOUT_MILLIS
import com.example.chrema.chremaViewModelFactory
import com.example.chrema.core.format.LocaleCurrencyFormatSpec
import com.example.chrema.core.format.parseCurrencyInput
import com.example.chrema.core.format.toCurrencyInputString
import com.example.chrema.data.local.entity.RecurringKind
import com.example.chrema.data.repository.Account
import com.example.chrema.data.repository.AccountsOverview
import com.example.chrema.data.repository.AccountsRepository
import com.example.chrema.data.repository.RecurringRepository
import com.example.chrema.data.repository.RecurringRule
import com.example.chrema.feature.recurring.analytics.RecurringKindFilter
import com.example.chrema.feature.recurring.analytics.RecurringSortDirection
import com.example.chrema.feature.recurring.analytics.RecurringSortField
import com.example.chrema.feature.recurring.analytics.RecurringStatusFilter
import com.example.chrema.feature.recurring.analytics.RecurringViewMode
import com.example.chrema.feature.recurring.analytics.buildCalendarMonthData
import com.example.chrema.feature.recurring.analytics.buildRecurringOverviewMetrics
import com.example.chrema.feature.recurring.analytics.buildRecurringRuleSummary
import com.example.chrema.feature.recurring.analytics.buildSpotlightItems
import com.example.chrema.feature.recurring.analytics.filterAndSortRecurringSummaries
import com.example.chrema.feature.recurring.analytics.groupRecurringIntoTimelineSections
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale

private data class RecurringFilterParams(
    val viewMode: RecurringViewMode = RecurringViewMode.UPCOMING,
    val kindFilter: RecurringKindFilter = RecurringKindFilter.ALL,
    val statusFilter: RecurringStatusFilter = RecurringStatusFilter.ACTIVE,
    val sortField: RecurringSortField = RecurringSortField.NEXT_DUE,
    val sortDirection: RecurringSortDirection = RecurringSortDirection.ASCENDING,
    val calendarMonth: YearMonth = YearMonth.now(),
    val calendarDate: LocalDate = LocalDate.now(),
)

private data class RecurringUiChromeState(
    val isValuesVisible: Boolean = true,
    val autoPostedBannerCount: Int = 0,
    val quickRecordSheet: QuickRecordSheetState? = null,
)

class RecurringBillsViewModel(
    private val recurringRepository: RecurringRepository,
    accountsRepository: AccountsRepository,
) : ViewModel() {

    val quickAmountState: TextFieldState = TextFieldState()
    val quickNoteState: TextFieldState = TextFieldState()

    private val filterParams = MutableStateFlow(RecurringFilterParams())
    private val chromeState = MutableStateFlow(RecurringUiChromeState())

    private var cachedRules: List<RecurringRule> = emptyList()

    init {
        viewModelScope.launch {
            val posted = recurringRepository.processDueAutoPay()
            if (posted > 0) {
                chromeState.update { it.copy(autoPostedBannerCount = posted) }
            }
        }
    }

    private val rulesFlow = recurringRepository.observeRecurringRules()
    private val accountsFlow = accountsRepository.observeAccountsOverview()

    private val derivedListFlow = combine(
        rulesFlow,
        accountsFlow,
        filterParams,
    ) { rules, accountsOverview, params ->
        cachedRules = rules
        val today = LocalDate.now()
        val zoneId = ZoneId.systemDefault()
        val summaries = rules.map { rule ->
            buildRecurringRuleSummary(rule = rule, today = today, zoneId = zoneId)
        }
        val metrics = buildRecurringOverviewMetrics(
            summaries = summaries,
            today = today,
            zoneId = zoneId,
        )
        val spotlight = buildSpotlightItems(summaries = summaries)
        val filtered = filterAndSortRecurringSummaries(
            summaries = summaries,
            kindFilter = params.kindFilter,
            statusFilter = params.statusFilter,
            sortField = params.sortField,
            sortDirection = params.sortDirection,
        )
        val sections = groupRecurringIntoTimelineSections(
            summaries = filtered,
            today = today,
        )
        val calendarData = buildCalendarMonthData(
            rules = rules,
            yearMonth = params.calendarMonth,
            kindFilter = params.kindFilter,
            zoneId = zoneId,
        )
        RecurringBillsUiState(
            isLoading = false,
            viewMode = params.viewMode,
            selectedKind = params.kindFilter,
            selectedStatus = params.statusFilter,
            sortField = params.sortField,
            sortDirection = params.sortDirection,
            hasAnyRules = rules.isNotEmpty(),
            metrics = metrics,
            spotlightItems = spotlight,
            timelineSections = sections,
            flatSortedItems = filtered,
            selectedCalendarMonth = params.calendarMonth,
            selectedCalendarDate = params.calendarDate,
            calendarData = calendarData,
            availableAccounts = accountsOverview.flattenAccounts(),
        )
    }.flowOn(Dispatchers.Default)

    val uiState: StateFlow<RecurringBillsUiState> = combine(
        derivedListFlow,
        chromeState,
    ) { base, chrome ->
        base.copy(
            isValuesVisible = chrome.isValuesVisible,
            autoPostedBannerCount = chrome.autoPostedBannerCount,
            quickRecordSheet = chrome.quickRecordSheet,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(SHARING_STOP_TIMEOUT_MILLIS),
        initialValue = RecurringBillsUiState(isLoading = true),
    )

    fun onToggleValuesVisibility() {
        chromeState.update { it.copy(isValuesVisible = !it.isValuesVisible) }
    }

    fun onDismissAutoPayBanner() {
        chromeState.update { it.copy(autoPostedBannerCount = 0) }
    }

    fun onSelectViewMode(mode: RecurringViewMode) {
        filterParams.update { it.copy(viewMode = mode) }
    }

    fun onSelectKind(kind: RecurringKindFilter) {
        filterParams.update { it.copy(kindFilter = kind) }
    }

    fun onSelectStatus(status: RecurringStatusFilter) {
        filterParams.update { it.copy(statusFilter = status) }
    }

    fun onClearFilters() {
        filterParams.update {
            it.copy(
                kindFilter = RecurringKindFilter.ALL,
                statusFilter = RecurringStatusFilter.ACTIVE,
            )
        }
    }

    fun onSelectSortField(field: RecurringSortField) {
        filterParams.update { current ->
            val defaultDirection = when (field) {
                RecurringSortField.MONTHLY_AMOUNT -> RecurringSortDirection.DESCENDING
                RecurringSortField.NEXT_DUE, RecurringSortField.NAME -> RecurringSortDirection.ASCENDING
            }
            current.copy(sortField = field, sortDirection = defaultDirection)
        }
    }

    fun onToggleSortDirection() {
        filterParams.update { current ->
            val toggled = if (current.sortDirection == RecurringSortDirection.ASCENDING) {
                RecurringSortDirection.DESCENDING
            } else {
                RecurringSortDirection.ASCENDING
            }
            current.copy(sortDirection = toggled)
        }
    }

    fun onStepCalendarMonth(deltaMonths: Int) {
        filterParams.update { current ->
            val nextMonth = current.calendarMonth.plusMonths(deltaMonths.toLong())
            val today = LocalDate.now()
            val nextSelectedDate = if (YearMonth.from(today) == nextMonth) {
                today
            } else {
                nextMonth.atDay(1)
            }
            current.copy(
                calendarMonth = nextMonth,
                calendarDate = nextSelectedDate,
            )
        }
    }

    fun onSelectCalendarDate(date: LocalDate) {
        filterParams.update { it.copy(calendarDate = date) }
    }

    fun onOpenQuickRecordById(recurringId: Long) {
        val rule = cachedRules.firstOrNull { it.id == recurringId } ?: return
        onOpenQuickRecord(rule)
    }

    fun onOpenQuickRecord(rule: RecurringRule) {
        val spec = LocaleCurrencyFormatSpec.forLocale(Locale.getDefault())
        quickAmountState.setTextAndPlaceCursorAtEnd(rule.amount.toCurrencyInputString(spec))
        quickNoteState.setTextAndPlaceCursorAtEnd("")
        chromeState.update {
            it.copy(
                quickRecordSheet = QuickRecordSheetState(
                    rule = rule,
                    processedDate = LocalDate.now(),
                    selectedAccountId = rule.account?.id,
                    selectedDestinationAccountId = rule.destinationAccount?.id,
                ),
            )
        }
    }

    fun onDismissQuickRecord() {
        chromeState.update { it.copy(quickRecordSheet = null) }
    }

    fun onQuickRecordDateSelected(date: LocalDate) {
        chromeState.update { state ->
            state.copy(quickRecordSheet = state.quickRecordSheet?.copy(processedDate = date))
        }
    }

    fun onQuickRecordAccountSelected(accountId: Long?) {
        chromeState.update { state ->
            state.copy(
                quickRecordSheet = state.quickRecordSheet?.copy(
                    selectedAccountId = accountId,
                    hasSameTransferAccountError = false,
                ),
            )
        }
    }

    fun onQuickRecordDestinationAccountSelected(accountId: Long?) {
        chromeState.update { state ->
            state.copy(
                quickRecordSheet = state.quickRecordSheet?.copy(
                    selectedDestinationAccountId = accountId,
                    hasSameTransferAccountError = false,
                ),
            )
        }
    }

    fun onConfirmQuickRecord() {
        val sheet = chromeState.value.quickRecordSheet ?: return
        if (sheet.isSaving) return
        val amount = parseCurrencyInput(quickAmountState.text.toString())
        val isAmountInvalid = (amount == null) || (amount <= BigDecimal.ZERO)
        val isSameTransferAccount = (sheet.rule.kind == RecurringKind.TRANSFER) &&
            (sheet.selectedAccountId != null) &&
            (sheet.selectedDestinationAccountId != null) &&
            (sheet.selectedAccountId == sheet.selectedDestinationAccountId)

        if (isAmountInvalid || isSameTransferAccount) {
            chromeState.update {
                it.copy(
                    quickRecordSheet = sheet.copy(
                        hasAmountError = isAmountInvalid,
                        hasSameTransferAccountError = isSameTransferAccount,
                    ),
                )
            }
            return
        }

        chromeState.update { it.copy(quickRecordSheet = sheet.copy(isSaving = true)) }
        viewModelScope.launch {
            recurringRepository.recordOccurrence(
                recurringId = sheet.rule.id,
                amount = amount,
                processedDate = sheet.processedDate,
                accountId = sheet.selectedAccountId,
                destinationAccountId = sheet.selectedDestinationAccountId,
                note = quickNoteState.text.toString(),
            )
            chromeState.update { it.copy(quickRecordSheet = null) }
        }
    }

    fun onSkipQuickRecordCycle() {
        val sheet = chromeState.value.quickRecordSheet ?: return
        if (sheet.isSaving) return
        chromeState.update { it.copy(quickRecordSheet = sheet.copy(isSaving = true)) }
        viewModelScope.launch {
            recurringRepository.skipNextOccurrence(
                recurringId = sheet.rule.id,
                note = quickNoteState.text.toString(),
            )
            chromeState.update { it.copy(quickRecordSheet = null) }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = chremaViewModelFactory { container ->
            RecurringBillsViewModel(
                recurringRepository = container.recurringRepository,
                accountsRepository = container.accountsRepository,
            )
        }
    }
}

private fun AccountsOverview.flattenAccounts(): List<Account> = buildList {
    groupedSections.forEach { section -> addAll(section.accounts) }
    addAll(ungroupedAccounts)
}
