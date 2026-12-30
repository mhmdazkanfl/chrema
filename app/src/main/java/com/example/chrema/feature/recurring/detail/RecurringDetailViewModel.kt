package com.example.chrema.feature.recurring.detail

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
import com.example.chrema.data.local.entity.RecurringOccurrenceAction
import com.example.chrema.data.repository.Account
import com.example.chrema.data.repository.AccountsOverview
import com.example.chrema.data.repository.AccountsRepository
import com.example.chrema.data.repository.RecurringRepository
import com.example.chrema.data.repository.RecurringRule
import com.example.chrema.data.repository.projectUpcomingDates
import com.example.chrema.feature.recurring.analytics.buildRecurringRuleSummary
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
import java.math.RoundingMode
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

private data class RecurringDetailInteractions(
    val isRecordSheetOpen: Boolean = false,
    val recordDate: LocalDate = LocalDate.now(),
    val recordAccountId: Long? = null,
    val recordDestinationAccountId: Long? = null,
    val hasRecordAmountError: Boolean = false,
    val hasSameTransferAccountError: Boolean = false,
    val isSavingRecord: Boolean = false,
    val isDeleteDialogOpen: Boolean = false,
    val isDeleting: Boolean = false,
    val isDeleted: Boolean = false,
)

class RecurringDetailViewModel(
    private val recurringId: Long,
    private val recurringRepository: RecurringRepository,
    accountsRepository: AccountsRepository,
) : ViewModel() {

    val recordAmountState: TextFieldState = TextFieldState()
    val recordNoteState: TextFieldState = TextFieldState()

    private val interactions = MutableStateFlow(RecurringDetailInteractions())
    private var latestRule: RecurringRule? = null

    private val baseFlow = combine(
        recurringRepository.observeRecurringRule(recurringId),
        accountsRepository.observeAccountsOverview(),
    ) { rule, accountsOverview ->
        latestRule = rule
        val today = LocalDate.now()
        val zoneId = ZoneId.systemDefault()
        val summary = rule?.let { buildRecurringRuleSummary(it, today = today, zoneId = zoneId) }
        val upcoming = rule?.let { projectUpcomingDates(it, maxCount = 4, zoneId = zoneId) }.orEmpty()
        val stats = rule?.let(::computeStats) ?: RecurringDetailStats()
        RecurringDetailUiState(
            isLoading = false,
            summary = summary,
            upcomingDates = upcoming,
            stats = stats,
            availableAccounts = accountsOverview.flattenAccounts(),
        )
    }.flowOn(Dispatchers.Default)

    val uiState: StateFlow<RecurringDetailUiState> = combine(
        baseFlow,
        interactions,
    ) { base, ui ->
        base.copy(
            isRecordSheetOpen = ui.isRecordSheetOpen,
            recordDate = ui.recordDate,
            recordAccountId = ui.recordAccountId,
            recordDestinationAccountId = ui.recordDestinationAccountId,
            hasRecordAmountError = ui.hasRecordAmountError,
            hasSameTransferAccountError = ui.hasSameTransferAccountError,
            isSavingRecord = ui.isSavingRecord,
            isDeleteDialogOpen = ui.isDeleteDialogOpen,
            isDeleting = ui.isDeleting,
            isDeleted = ui.isDeleted,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(SHARING_STOP_TIMEOUT_MILLIS),
        initialValue = RecurringDetailUiState(isLoading = true),
    )

    fun onOpenRecordSheet() {
        val rule = latestRule ?: return
        val spec = LocaleCurrencyFormatSpec.forLocale(Locale.getDefault())
        recordAmountState.setTextAndPlaceCursorAtEnd(rule.amount.toCurrencyInputString(spec))
        recordNoteState.setTextAndPlaceCursorAtEnd("")
        interactions.update {
            it.copy(
                isRecordSheetOpen = true,
                recordDate = LocalDate.now(),
                recordAccountId = rule.account?.id,
                recordDestinationAccountId = rule.destinationAccount?.id,
                hasRecordAmountError = false,
                hasSameTransferAccountError = false,
                isSavingRecord = false,
            )
        }
    }

    fun onDismissRecordSheet() {
        interactions.update { it.copy(isRecordSheetOpen = false) }
    }

    fun onRecordDateSelected(date: LocalDate) {
        interactions.update { it.copy(recordDate = date) }
    }

    fun onRecordAccountSelected(accountId: Long?) {
        interactions.update {
            it.copy(recordAccountId = accountId, hasSameTransferAccountError = false)
        }
    }

    fun onRecordDestinationAccountSelected(accountId: Long?) {
        interactions.update {
            it.copy(recordDestinationAccountId = accountId, hasSameTransferAccountError = false)
        }
    }

    fun onConfirmRecord() {
        val rule = latestRule ?: return
        val current = interactions.value
        if (current.isSavingRecord) return

        val amount = parseCurrencyInput(recordAmountState.text.toString())
        val isAmountInvalid = (amount == null) || (amount <= BigDecimal.ZERO)
        val isSameTransfer = (rule.kind == RecurringKind.TRANSFER) &&
            (current.recordAccountId != null) &&
            (current.recordDestinationAccountId != null) &&
            (current.recordAccountId == current.recordDestinationAccountId)

        if (isAmountInvalid || isSameTransfer) {
            interactions.update {
                it.copy(
                    hasRecordAmountError = isAmountInvalid,
                    hasSameTransferAccountError = isSameTransfer,
                )
            }
            return
        }

        interactions.update { it.copy(isSavingRecord = true) }
        viewModelScope.launch {
            recurringRepository.recordOccurrence(
                recurringId = recurringId,
                amount = amount,
                processedDate = current.recordDate,
                accountId = current.recordAccountId,
                destinationAccountId = current.recordDestinationAccountId,
                note = recordNoteState.text.toString(),
            )
            interactions.update { it.copy(isRecordSheetOpen = false, isSavingRecord = false) }
        }
    }

    fun onSkipNextCycle() {
        viewModelScope.launch {
            recurringRepository.skipNextOccurrence(recurringId = recurringId)
            interactions.update { it.copy(isRecordSheetOpen = false, isSavingRecord = false) }
        }
    }

    fun onPause() {
        viewModelScope.launch {
            recurringRepository.pauseRecurringRule(recurringId)
        }
    }

    fun onResume() {
        viewModelScope.launch {
            recurringRepository.resumeRecurringRule(recurringId)
        }
    }

    fun onToggleAutoPay(enabled: Boolean) {
        viewModelScope.launch {
            recurringRepository.setAutoPay(recurringId = recurringId, enabled = enabled)
        }
    }

    fun onDeleteOccurrence(occurrenceId: Long) {
        viewModelScope.launch {
            recurringRepository.deleteOccurrence(
                recurringId = recurringId,
                occurrenceId = occurrenceId,
            )
        }
    }

    fun onOpenDeleteDialog() {
        interactions.update { it.copy(isDeleteDialogOpen = true) }
    }

    fun onDismissDeleteDialog() {
        interactions.update { it.copy(isDeleteDialogOpen = false) }
    }

    fun onConfirmDelete() {
        if (interactions.value.isDeleting) return
        interactions.update { it.copy(isDeleting = true) }
        viewModelScope.launch {
            recurringRepository.deleteRecurringRule(recurringId)
            interactions.update {
                it.copy(
                    isDeleteDialogOpen = false,
                    isDeleting = false,
                    isDeleted = true,
                )
            }
        }
    }

    companion object {
        fun factory(recurringId: Long): ViewModelProvider.Factory = chremaViewModelFactory { container ->
            RecurringDetailViewModel(
                recurringId = recurringId,
                recurringRepository = container.recurringRepository,
                accountsRepository = container.accountsRepository,
            )
        }
    }
}

private fun computeStats(rule: RecurringRule): RecurringDetailStats {
    var total = BigDecimal.ZERO
    var paidCount = 0
    var skippedCount = 0
    for (occ in rule.occurrences) {
        when (occ.action) {
            RecurringOccurrenceAction.PAID, RecurringOccurrenceAction.AUTO_POSTED -> {
                total = total.add(occ.amount)
                paidCount++
            }
            RecurringOccurrenceAction.SKIPPED -> skippedCount++
        }
    }
    val average = if (paidCount > 0) {
        total.divide(BigDecimal.valueOf(paidCount.toLong()), 2, RoundingMode.HALF_UP)
    } else {
        null
    }
    return RecurringDetailStats(
        totalLoggedAmount = total,
        averageLoggedAmount = average,
        paidCount = paidCount,
        skippedCount = skippedCount,
    )
}

private fun AccountsOverview.flattenAccounts(): List<Account> = buildList {
    groupedSections.forEach { section -> addAll(section.accounts) }
    addAll(ungroupedAccounts)
}
