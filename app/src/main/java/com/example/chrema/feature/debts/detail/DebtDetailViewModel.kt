package com.example.chrema.feature.debts.detail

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
import com.example.chrema.data.local.entity.DebtDirection
import com.example.chrema.data.local.entity.DebtEntryType
import com.example.chrema.data.local.entity.DebtStatus
import com.example.chrema.data.repository.Account
import com.example.chrema.data.repository.AccountsRepository
import com.example.chrema.data.repository.DebtRecord
import com.example.chrema.data.repository.DebtsRepository
import com.example.chrema.feature.debts.analytics.buildDebtSummary
import com.example.chrema.feature.debts.analytics.normalizeCounterpartyKey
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
import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale

private data class DetailInteractionState(
    val isSettlementSheetOpen: Boolean = false,
    val settlementDate: LocalDate = LocalDate.now(),
    val settlementAccountId: Long? = null,
    val hasSettlementAmountError: Boolean = false,
    val isSavingSettlement: Boolean = false,
    val isAdjustSheetOpen: Boolean = false,
    val adjustMode: AdjustDebtMode = AdjustDebtMode.ADD_MORE,
    val adjustDate: LocalDate = LocalDate.now(),
    val adjustAccountId: Long? = null,
    val hasAdjustAmountError: Boolean = false,
    val isSavingAdjust: Boolean = false,
    val isDeleteDialogOpen: Boolean = false,
    val isDeleting: Boolean = false,
    val isDeleted: Boolean = false,
)

private data class ComputedDetailSnapshot(
    val summary: com.example.chrema.feature.debts.analytics.DebtSummary?,
    val history: List<DebtHistoryItem>,
    val peerSummary: CounterpartyPeerSummary?,
    val availableAccounts: List<Account>,
)

class DebtDetailViewModel(
    private val debtId: Long,
    private val debtsRepository: DebtsRepository,
    accountsRepository: AccountsRepository,
) : ViewModel() {

    val settlementAmountState: TextFieldState = TextFieldState()
    val settlementNoteState: TextFieldState = TextFieldState()
    val adjustAmountState: TextFieldState = TextFieldState()
    val adjustNoteState: TextFieldState = TextFieldState()

    private val interactions = MutableStateFlow(DetailInteractionState())
    private var latestDebt: DebtRecord? = null

    private val computedFlow = combine(
        debtsRepository.observeDebts(),
        accountsRepository.observeAccountsOverview(),
    ) { allDebts, accountsOverview ->
        val accounts = buildList {
            accountsOverview.groupedSections.forEach { addAll(it.accounts) }
            addAll(accountsOverview.ungroupedAccounts)
        }
        val accountNamesById = accounts.associate { it.id to it.name }
        val debt = allDebts.firstOrNull { it.id == debtId }
        latestDebt = debt

        if (debt == null) {
            ComputedDetailSnapshot(
                summary = null,
                history = emptyList(),
                peerSummary = null,
                availableAccounts = accounts,
            )
        } else {
            val today = LocalDate.now()
            val summary = buildDebtSummary(debt = debt, today = today)
            val history = debt.entries
                .asReversed()
                .map { entry ->
                    DebtHistoryItem(
                        entry = entry,
                        accountName = entry.accountId?.let(accountNamesById::get),
                        canDelete = (debt.entries.size > 1) && (entry.entryType != DebtEntryType.INITIAL),
                    )
                }

            val targetKey = normalizeCounterpartyKey(debt.counterpartyName)
            val samePersonOpen = allDebts.filter { candidate ->
                (normalizeCounterpartyKey(candidate.counterpartyName) == targetKey) &&
                    (candidate.status == DebtStatus.OPEN) &&
                    (candidate.remainingAmount > BigDecimal.ZERO)
            }
            val otherOpenCount = samePersonOpen.count { it.id != debt.id }
            val peerSummary = if (otherOpenCount > 0) {
                var net = BigDecimal.ZERO
                for (record in samePersonOpen) {
                    net = if (record.direction == DebtDirection.RECEIVABLE) {
                        net.add(record.remainingAmount)
                    } else {
                        net.subtract(record.remainingAmount)
                    }
                }
                CounterpartyPeerSummary(
                    counterpartyName = debt.counterpartyName,
                    otherOpenCount = otherOpenCount,
                    totalNetWithPerson = net,
                )
            } else {
                null
            }

            ComputedDetailSnapshot(
                summary = summary,
                history = history,
                peerSummary = peerSummary,
                availableAccounts = accounts,
            )
        }
    }.flowOn(Dispatchers.Default)

    val uiState: StateFlow<DebtDetailUiState> = combine(
        computedFlow,
        interactions,
    ) { computed, ui ->
        DebtDetailUiState(
            isLoading = false,
            summary = computed.summary,
            history = computed.history,
            peerSummary = computed.peerSummary,
            availableAccounts = computed.availableAccounts,
            isSettlementSheetOpen = ui.isSettlementSheetOpen,
            settlementDate = ui.settlementDate,
            settlementAccountId = ui.settlementAccountId,
            hasSettlementAmountError = ui.hasSettlementAmountError,
            isSavingSettlement = ui.isSavingSettlement,
            isAdjustSheetOpen = ui.isAdjustSheetOpen,
            adjustMode = ui.adjustMode,
            adjustDate = ui.adjustDate,
            adjustAccountId = ui.adjustAccountId,
            hasAdjustAmountError = ui.hasAdjustAmountError,
            isSavingAdjust = ui.isSavingAdjust,
            isDeleteDialogOpen = ui.isDeleteDialogOpen,
            isDeleting = ui.isDeleting,
            isDeleted = ui.isDeleted,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(SHARING_STOP_TIMEOUT_MILLIS),
        initialValue = DebtDetailUiState(isLoading = true),
    )

    fun onOpenSettlementSheet() {
        val debt = latestDebt ?: return
        val spec = LocaleCurrencyFormatSpec.forLocale(Locale.getDefault())
        val prefill = debt.remainingAmount.takeIf { it > BigDecimal.ZERO }
        settlementAmountState.setTextAndPlaceCursorAtEnd(
            prefill?.toCurrencyInputString(spec).orEmpty(),
        )
        settlementNoteState.setTextAndPlaceCursorAtEnd("")
        interactions.update {
            it.copy(
                isSettlementSheetOpen = true,
                settlementDate = LocalDate.now(),
                settlementAccountId = null,
                hasSettlementAmountError = false,
                isSavingSettlement = false,
            )
        }
    }

    fun onDismissSettlementSheet() {
        interactions.update { it.copy(isSettlementSheetOpen = false) }
    }

    fun onApplySettlementPreset(preset: SettlementPreset) {
        val remaining = latestDebt?.remainingAmount ?: return
        if (remaining <= BigDecimal.ZERO) return
        val spec = LocaleCurrencyFormatSpec.forLocale(Locale.getDefault())
        val amount = when (preset) {
            SettlementPreset.QUARTER -> remaining.multiply(BigDecimal("0.25"))
                .setScale(2, RoundingMode.HALF_UP)
            SettlementPreset.HALF -> remaining.multiply(BigDecimal("0.50"))
                .setScale(2, RoundingMode.HALF_UP)
            SettlementPreset.FULL -> remaining
        }
        settlementAmountState.setTextAndPlaceCursorAtEnd(amount.toCurrencyInputString(spec))
        interactions.update { it.copy(hasSettlementAmountError = false) }
    }

    fun onSettlementDateSelected(date: LocalDate) {
        interactions.update { it.copy(settlementDate = date) }
    }

    fun onSettlementAccountSelected(accountId: Long?) {
        interactions.update { it.copy(settlementAccountId = accountId) }
    }

    fun onConfirmSettlement() {
        val currentUi = interactions.value
        if (currentUi.isSavingSettlement) return
        val parsed = parseCurrencyInput(settlementAmountState.text.toString())
        if ((parsed == null) || (parsed <= BigDecimal.ZERO)) {
            interactions.update { it.copy(hasSettlementAmountError = true) }
            return
        }

        interactions.update {
            it.copy(
                hasSettlementAmountError = false,
                isSavingSettlement = true,
            )
        }

        viewModelScope.launch {
            debtsRepository.recordSettlement(
                debtId = debtId,
                amount = parsed,
                recordedAt = currentUi.settlementDate.toRecordedEpochMillis(),
                accountId = currentUi.settlementAccountId,
                note = settlementNoteState.text.toString(),
            )
            interactions.update {
                it.copy(
                    isSavingSettlement = false,
                    isSettlementSheetOpen = false,
                )
            }
        }
    }

    fun onOpenAdjustSheet() {
        adjustAmountState.setTextAndPlaceCursorAtEnd("")
        adjustNoteState.setTextAndPlaceCursorAtEnd("")
        interactions.update {
            it.copy(
                isAdjustSheetOpen = true,
                adjustMode = AdjustDebtMode.ADD_MORE,
                adjustDate = LocalDate.now(),
                adjustAccountId = null,
                hasAdjustAmountError = false,
                isSavingAdjust = false,
            )
        }
    }

    fun onDismissAdjustSheet() {
        interactions.update { it.copy(isAdjustSheetOpen = false) }
    }

    fun onAdjustModeSelected(mode: AdjustDebtMode) {
        val debt = latestDebt
        if (mode == AdjustDebtMode.SET_BALANCE) {
            val spec = LocaleCurrencyFormatSpec.forLocale(Locale.getDefault())
            adjustAmountState.setTextAndPlaceCursorAtEnd(
                debt?.remainingAmount?.toCurrencyInputString(spec).orEmpty(),
            )
        } else {
            adjustAmountState.setTextAndPlaceCursorAtEnd("")
        }
        interactions.update {
            it.copy(
                adjustMode = mode,
                hasAdjustAmountError = false,
            )
        }
    }

    fun onAdjustDateSelected(date: LocalDate) {
        interactions.update { it.copy(adjustDate = date) }
    }

    fun onAdjustAccountSelected(accountId: Long?) {
        interactions.update { it.copy(adjustAccountId = accountId) }
    }

    fun onConfirmAdjust() {
        val currentUi = interactions.value
        if (currentUi.isSavingAdjust) return
        val recordedAt = currentUi.adjustDate.toRecordedEpochMillis()
        val note = adjustNoteState.text.toString()

        when (currentUi.adjustMode) {
            AdjustDebtMode.ADD_MORE -> {
                val parsed = parseCurrencyInput(adjustAmountState.text.toString())
                if ((parsed == null) || (parsed <= BigDecimal.ZERO)) {
                    interactions.update { it.copy(hasAdjustAmountError = true) }
                    return
                }
                interactions.update { it.copy(hasAdjustAmountError = false, isSavingAdjust = true) }
                viewModelScope.launch {
                    debtsRepository.recordAddition(
                        debtId = debtId,
                        amount = parsed,
                        recordedAt = recordedAt,
                        accountId = currentUi.adjustAccountId,
                        note = note,
                    )
                    interactions.update { it.copy(isSavingAdjust = false, isAdjustSheetOpen = false) }
                }
            }

            AdjustDebtMode.SET_BALANCE -> {
                val parsed = parseCurrencyInput(adjustAmountState.text.toString())
                if ((parsed == null) || (parsed < BigDecimal.ZERO)) {
                    interactions.update { it.copy(hasAdjustAmountError = true) }
                    return
                }
                interactions.update { it.copy(hasAdjustAmountError = false, isSavingAdjust = true) }
                viewModelScope.launch {
                    debtsRepository.recordBalanceAdjustment(
                        debtId = debtId,
                        newBalance = parsed,
                        recordedAt = recordedAt,
                        note = note,
                    )
                    interactions.update { it.copy(isSavingAdjust = false, isAdjustSheetOpen = false) }
                }
            }

            AdjustDebtMode.FORGIVE -> {
                interactions.update { it.copy(hasAdjustAmountError = false, isSavingAdjust = true) }
                viewModelScope.launch {
                    debtsRepository.forgiveRemaining(
                        debtId = debtId,
                        recordedAt = recordedAt,
                        note = note,
                    )
                    interactions.update { it.copy(isSavingAdjust = false, isAdjustSheetOpen = false) }
                }
            }
        }
    }

    fun onDeleteHistoryEntry(entryId: Long) {
        viewModelScope.launch {
            debtsRepository.deleteEntry(
                debtId = debtId,
                entryId = entryId,
            )
        }
    }

    fun onToggleIncludeInNetWorth(include: Boolean) {
        viewModelScope.launch {
            debtsRepository.setIncludeInNetWorth(
                debtId = debtId,
                includeInNetWorth = include,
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
            debtsRepository.deleteDebt(debtId)
            interactions.update {
                it.copy(
                    isDeleting = false,
                    isDeleteDialogOpen = false,
                    isDeleted = true,
                )
            }
        }
    }

    companion object {
        fun factory(debtId: Long): ViewModelProvider.Factory = chremaViewModelFactory { container ->
            DebtDetailViewModel(
                debtId = debtId,
                debtsRepository = container.debtsRepository,
                accountsRepository = container.accountsRepository,
            )
        }
    }
}

private fun LocalDate.toRecordedEpochMillis(zoneId: ZoneId = ZoneId.systemDefault()): Long {
    val today = LocalDate.now(zoneId)
    return if (this == today) {
        System.currentTimeMillis()
    } else {
        atTime(LocalTime.NOON).atZone(zoneId).toInstant().toEpochMilli()
    }
}
