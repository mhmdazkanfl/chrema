package com.example.chrema.feature.liabilities.detail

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
import com.example.chrema.data.local.entity.LiabilityEntryType
import com.example.chrema.data.repository.Account
import com.example.chrema.data.repository.AccountsOverview
import com.example.chrema.data.repository.AccountsRepository
import com.example.chrema.data.repository.LiabilitiesRepository
import com.example.chrema.data.repository.Liability
import com.example.chrema.feature.liabilities.analytics.LiabilitySummary
import com.example.chrema.feature.liabilities.analytics.PreparedLiabilityBalanceSeries
import com.example.chrema.feature.liabilities.analytics.buildLiabilitySummary
import com.example.chrema.feature.liabilities.analytics.estimateMonthlyInterest
import com.example.chrema.feature.liabilities.analytics.prepareLiabilityBalanceSeries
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

private data class LiabilityDetailComputed(
    val summary: LiabilitySummary,
    val series: PreparedLiabilityBalanceSeries,
    val historyItems: List<LiabilityHistoryItem>,
)

private data class LiabilityDetailDialogState(
    val isPaymentSheetOpen: Boolean = false,
    val paymentDate: LocalDate = LocalDate.now(),
    val selectedPaymentAccountId: Long? = null,
    val paymentAmountError: Boolean = false,
    val paymentInterestError: Boolean = false,
    val isSavingPayment: Boolean = false,
    val isAdjustSheetOpen: Boolean = false,
    val adjustMode: BalanceAdjustMode = BalanceAdjustMode.SET_BALANCE,
    val adjustDate: LocalDate = LocalDate.now(),
    val adjustAmountError: Boolean = false,
    val isSavingAdjust: Boolean = false,
    val isDeleteDialogOpen: Boolean = false,
    val isDeleting: Boolean = false,
    val isDeleted: Boolean = false,
)

class LiabilityDetailViewModel(
    private val liabilityId: Long,
    private val liabilitiesRepository: LiabilitiesRepository,
    accountsRepository: AccountsRepository,
) : ViewModel() {

    val paymentAmountState: TextFieldState = TextFieldState()
    val paymentInterestState: TextFieldState = TextFieldState()
    val paymentNoteState: TextFieldState = TextFieldState()

    val adjustAmountState: TextFieldState = TextFieldState()
    val adjustNoteState: TextFieldState = TextFieldState()

    private val dialogState = MutableStateFlow(LiabilityDetailDialogState())

    private val computedFlow = combine(
        liabilitiesRepository.observeLiability(liabilityId),
        liabilitiesRepository.observeLiabilities(),
    ) { liability, allLiabilities ->
        if (liability == null) {
            null
        } else {
            val totalPortfolio = allLiabilities.fold(BigDecimal.ZERO) { acc, item ->
                acc.add(item.currentBalance.coerceAtLeast(BigDecimal.ZERO))
            }
            val zoneId = ZoneId.systemDefault()
            val today = LocalDate.now(zoneId)
            LiabilityDetailComputed(
                summary = buildLiabilitySummary(
                    liability = liability,
                    totalPortfolioBalance = totalPortfolio,
                    today = today,
                ),
                series = prepareLiabilityBalanceSeries(liability = liability, zoneId = zoneId),
                historyItems = buildHistoryItems(liability),
            )
        }
    }.flowOn(Dispatchers.Default)

    private val accountsFlow = accountsRepository.observeAccountsOverview()

    val uiState: StateFlow<LiabilityDetailUiState> = combine(
        computedFlow,
        accountsFlow,
        dialogState,
    ) { computed, accountsOverview, dialog ->
        val accounts = accountsOverview.allAccounts()
        val validSelectedAccountId = dialog.selectedPaymentAccountId
            ?.takeIf { id -> accounts.any { it.id == id } }
        LiabilityDetailUiState(
            isLoading = false,
            summary = computed?.summary,
            balanceSeries = computed?.series ?: PreparedLiabilityBalanceSeries(),
            historyItems = computed?.historyItems ?: emptyList(),
            availableAccounts = accounts,
            isPaymentSheetOpen = dialog.isPaymentSheetOpen,
            paymentDate = dialog.paymentDate,
            selectedPaymentAccountId = validSelectedAccountId,
            paymentAmountError = dialog.paymentAmountError,
            paymentInterestError = dialog.paymentInterestError,
            isSavingPayment = dialog.isSavingPayment,
            isAdjustSheetOpen = dialog.isAdjustSheetOpen,
            adjustMode = dialog.adjustMode,
            adjustDate = dialog.adjustDate,
            adjustAmountError = dialog.adjustAmountError,
            isSavingAdjust = dialog.isSavingAdjust,
            isDeleteDialogOpen = dialog.isDeleteDialogOpen,
            isDeleting = dialog.isDeleting,
            isDeleted = dialog.isDeleted,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(SHARING_STOP_TIMEOUT_MILLIS),
        initialValue = LiabilityDetailUiState(isLoading = true),
    )

    fun onOpenPaymentSheet() {
        val liability = uiState.value.summary?.liability ?: return
        val spec = LocaleCurrencyFormatSpec.forLocale(Locale.getDefault())
        val balance = liability.currentBalance.coerceAtLeast(BigDecimal.ZERO)
        val estimatedMonthlyInterest = if (balance > BigDecimal.ZERO) {
            liability.interestRateApr
                ?.takeIf { it > BigDecimal.ZERO }
                ?.let { apr -> estimateMonthlyInterest(balance = balance, aprPercent = apr) }
                ?: BigDecimal.ZERO
        } else {
            BigDecimal.ZERO
        }
        val payoffTotal = balance.add(estimatedMonthlyInterest)
        val defaultPayment = when {
            balance.compareTo(BigDecimal.ZERO) == 0 -> BigDecimal.ZERO
            (liability.minimumPayment != null) && (liability.minimumPayment > BigDecimal.ZERO) -> {
                liability.minimumPayment.coerceAtMost(payoffTotal)
            }
            else -> payoffTotal
        }
        paymentAmountState.setTextAndPlaceCursorAtEnd(
            if (defaultPayment > BigDecimal.ZERO) defaultPayment.toCurrencyInputString(spec) else "",
        )
        val prefilledInterest = estimatedMonthlyInterest.coerceAtMost(defaultPayment)
        paymentInterestState.setTextAndPlaceCursorAtEnd(
            if (prefilledInterest > BigDecimal.ZERO) {
                prefilledInterest.toCurrencyInputString(spec)
            } else {
                ""
            },
        )
        paymentNoteState.setTextAndPlaceCursorAtEnd("")
        dialogState.update {
            it.copy(
                isPaymentSheetOpen = true,
                paymentDate = LocalDate.now(),
                paymentAmountError = false,
                paymentInterestError = false,
            )
        }
    }

    fun onDismissPaymentSheet() {
        if (dialogState.value.isSavingPayment) return
        dialogState.update {
            it.copy(
                isPaymentSheetOpen = false,
                paymentAmountError = false,
                paymentInterestError = false,
            )
        }
    }

    fun onApplyPaymentPreset(preset: PaymentPreset) {
        val liability = uiState.value.summary?.liability ?: return
        val balance = liability.currentBalance.coerceAtLeast(BigDecimal.ZERO)
        if (balance.compareTo(BigDecimal.ZERO) == 0) return

        val spec = LocaleCurrencyFormatSpec.forLocale(Locale.getDefault())
        val enteredInterest = parseCurrencyInput(paymentInterestState.text.toString())
            ?.coerceAtLeast(BigDecimal.ZERO)
            ?: BigDecimal.ZERO
        val payoffWithEnteredInterest = balance.add(enteredInterest)

        val target = when (preset) {
            PaymentPreset.MINIMUM -> {
                val min = liability.minimumPayment?.takeIf { it > BigDecimal.ZERO } ?: payoffWithEnteredInterest
                min.coerceAtMost(payoffWithEnteredInterest)
            }

            PaymentPreset.DOUBLE_MINIMUM -> {
                val min = liability.minimumPayment?.takeIf { it > BigDecimal.ZERO } ?: payoffWithEnteredInterest
                min.multiply(BigDecimal("2"))
                    .setScale(2, RoundingMode.HALF_UP)
                    .coerceAtMost(payoffWithEnteredInterest)
            }

            PaymentPreset.PAY_IN_FULL -> payoffWithEnteredInterest
        }.coerceAtLeast(BigDecimal.ZERO)

        paymentAmountState.setTextAndPlaceCursorAtEnd(target.toCurrencyInputString(spec))
        if (enteredInterest > target) {
            paymentInterestState.setTextAndPlaceCursorAtEnd(target.toCurrencyInputString(spec))
        }
        dialogState.update {
            it.copy(paymentAmountError = false, paymentInterestError = false)
        }
    }

    fun onPaymentDateSelected(date: LocalDate) {
        dialogState.update { it.copy(paymentDate = date) }
    }

    fun onPaymentAccountSelected(accountId: Long?) {
        dialogState.update { it.copy(selectedPaymentAccountId = accountId) }
    }

    fun onConfirmPayment() {
        if (dialogState.value.isSavingPayment) return
        val total = parseCurrencyInput(paymentAmountState.text.toString())
        if ((total == null) || (total <= BigDecimal.ZERO)) {
            dialogState.update { it.copy(paymentAmountError = true, paymentInterestError = false) }
            return
        }

        val interestRaw = paymentInterestState.text.toString().trim()
        val interest = if (interestRaw.isEmpty()) {
            BigDecimal.ZERO
        } else {
            val parsedInterest = parseCurrencyInput(interestRaw)
            if ((parsedInterest == null) || (parsedInterest < BigDecimal.ZERO) || (parsedInterest > total)) {
                dialogState.update { it.copy(paymentAmountError = false, paymentInterestError = true) }
                return
            }
            parsedInterest
        }

        val principal = total.subtract(interest).coerceAtLeast(BigDecimal.ZERO)
        val zoneId = ZoneId.systemDefault()
        val chosenDate = dialogState.value.paymentDate
        val today = LocalDate.now(zoneId)
        val recordedAt = if (chosenDate == today) {
            System.currentTimeMillis()
        } else {
            chosenDate.atTime(LocalTime.NOON).atZone(zoneId).toInstant().toEpochMilli()
        }
        val accountId = uiState.value.selectedPaymentAccountId
        val note = paymentNoteState.text.toString().trim()

        dialogState.update {
            it.copy(
                isSavingPayment = true,
                paymentAmountError = false,
                paymentInterestError = false,
            )
        }
        viewModelScope.launch {
            liabilitiesRepository.recordPayment(
                liabilityId = liabilityId,
                totalAmount = total,
                principalAmount = principal,
                interestAmount = interest,
                recordedAt = recordedAt,
                accountId = accountId,
                note = note,
            )
            dialogState.update {
                it.copy(
                    isSavingPayment = false,
                    isPaymentSheetOpen = false,
                )
            }
        }
    }

    fun onOpenAdjustSheet() {
        val currentBalance = uiState.value.summary?.liability?.currentBalance ?: BigDecimal.ZERO
        val spec = LocaleCurrencyFormatSpec.forLocale(Locale.getDefault())
        adjustAmountState.setTextAndPlaceCursorAtEnd(currentBalance.toCurrencyInputString(spec))
        adjustNoteState.setTextAndPlaceCursorAtEnd("")
        dialogState.update {
            it.copy(
                isAdjustSheetOpen = true,
                adjustMode = BalanceAdjustMode.SET_BALANCE,
                adjustDate = LocalDate.now(),
                adjustAmountError = false,
            )
        }
    }

    fun onDismissAdjustSheet() {
        if (dialogState.value.isSavingAdjust) return
        dialogState.update {
            it.copy(
                isAdjustSheetOpen = false,
                adjustAmountError = false,
            )
        }
    }

    fun onAdjustModeSelected(mode: BalanceAdjustMode) {
        val currentBalance = uiState.value.summary?.liability?.currentBalance ?: BigDecimal.ZERO
        val spec = LocaleCurrencyFormatSpec.forLocale(Locale.getDefault())
        if (mode == BalanceAdjustMode.SET_BALANCE) {
            adjustAmountState.setTextAndPlaceCursorAtEnd(currentBalance.toCurrencyInputString(spec))
        } else {
            adjustAmountState.setTextAndPlaceCursorAtEnd("")
        }
        dialogState.update {
            it.copy(
                adjustMode = mode,
                adjustAmountError = false,
            )
        }
    }

    fun onAdjustDateSelected(date: LocalDate) {
        dialogState.update { it.copy(adjustDate = date) }
    }

    fun onConfirmAdjustBalance() {
        if (dialogState.value.isSavingAdjust) return
        val liability = uiState.value.summary?.liability ?: return
        val mode = dialogState.value.adjustMode
        val parsed = parseCurrencyInput(adjustAmountState.text.toString())
        val isValid = when (mode) {
            BalanceAdjustMode.SET_BALANCE -> (parsed != null) && (parsed >= BigDecimal.ZERO)
            BalanceAdjustMode.ADD_CHARGE,
            BalanceAdjustMode.ADD_INTEREST,
            -> (parsed != null) && (parsed > BigDecimal.ZERO)
        }
        if (!isValid || (parsed == null)) {
            dialogState.update { it.copy(adjustAmountError = true) }
            return
        }

        val entryType: LiabilityEntryType
        val amount: BigDecimal
        val newBalance: BigDecimal
        when (mode) {
            BalanceAdjustMode.SET_BALANCE -> {
                entryType = LiabilityEntryType.ADJUSTMENT
                amount = parsed.subtract(liability.currentBalance).abs()
                newBalance = parsed
            }

            BalanceAdjustMode.ADD_CHARGE -> {
                entryType = LiabilityEntryType.CHARGE
                amount = parsed
                newBalance = liability.currentBalance.add(parsed)
            }

            BalanceAdjustMode.ADD_INTEREST -> {
                entryType = LiabilityEntryType.INTEREST
                amount = parsed
                newBalance = liability.currentBalance.add(parsed)
            }
        }

        val zoneId = ZoneId.systemDefault()
        val chosenDate = dialogState.value.adjustDate
        val today = LocalDate.now(zoneId)
        val recordedAt = if (chosenDate == today) {
            System.currentTimeMillis()
        } else {
            chosenDate.atTime(LocalTime.NOON).atZone(zoneId).toInstant().toEpochMilli()
        }
        val note = adjustNoteState.text.toString().trim()

        dialogState.update { it.copy(isSavingAdjust = true, adjustAmountError = false) }
        viewModelScope.launch {
            liabilitiesRepository.recordBalanceUpdate(
                liabilityId = liabilityId,
                entryType = entryType,
                amount = amount,
                balanceAfter = newBalance,
                recordedAt = recordedAt,
                note = note,
            )
            dialogState.update {
                it.copy(
                    isSavingAdjust = false,
                    isAdjustSheetOpen = false,
                )
            }
        }
    }

    fun onDeleteHistoryEntry(entryId: Long) {
        viewModelScope.launch {
            liabilitiesRepository.deleteEntry(liabilityId = liabilityId, entryId = entryId)
        }
    }

    fun onToggleIncludeInNetWorth(include: Boolean) {
        viewModelScope.launch {
            liabilitiesRepository.setIncludeInNetWorth(
                liabilityId = liabilityId,
                includeInNetWorth = include,
            )
        }
    }

    fun onOpenDeleteDialog() {
        dialogState.update { it.copy(isDeleteDialogOpen = true) }
    }

    fun onDismissDeleteDialog() {
        if (dialogState.value.isDeleting) return
        dialogState.update { it.copy(isDeleteDialogOpen = false) }
    }

    fun onConfirmDelete() {
        if (dialogState.value.isDeleting) return
        dialogState.update { it.copy(isDeleting = true) }
        viewModelScope.launch {
            liabilitiesRepository.deleteLiability(liabilityId)
            dialogState.update {
                it.copy(
                    isDeleting = false,
                    isDeleteDialogOpen = false,
                    isDeleted = true,
                )
            }
        }
    }

    companion object {
        fun factory(liabilityId: Long): ViewModelProvider.Factory = chremaViewModelFactory { container ->
            LiabilityDetailViewModel(
                liabilityId = liabilityId,
                liabilitiesRepository = container.liabilitiesRepository,
                accountsRepository = container.accountsRepository,
            )
        }
    }
}

private fun AccountsOverview.allAccounts(): List<Account> = buildList {
    groupedSections.forEach { section -> addAll(section.accounts) }
    addAll(ungroupedAccounts)
}

private fun buildHistoryItems(liability: Liability): List<LiabilityHistoryItem> {
    val chronological = liability.entries
    if (chronological.isEmpty()) return emptyList()

    val withDeltas = chronological.mapIndexed { index, entry ->
        val previous = chronological.getOrNull(index - 1)
        val delta = previous?.let { entry.balanceAfter.subtract(it.balanceAfter) }
        LiabilityHistoryItem(
            entry = entry,
            balanceDelta = delta,
            isInitial = (index == 0) && (entry.entryType == LiabilityEntryType.INITIAL),
        )
    }
    return withDeltas.asReversed()
}
