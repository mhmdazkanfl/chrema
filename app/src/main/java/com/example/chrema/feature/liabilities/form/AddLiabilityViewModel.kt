package com.example.chrema.feature.liabilities.form

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.chrema.chremaViewModelFactory
import com.example.chrema.core.format.LocaleCurrencyFormatSpec
import com.example.chrema.core.format.parseCurrencyInput
import com.example.chrema.core.format.toCurrencyInputString
import com.example.chrema.data.local.entity.LiabilityCategory
import com.example.chrema.data.local.entity.LiabilityType
import com.example.chrema.data.repository.LiabilitiesRepository
import com.example.chrema.data.repository.startedDate
import com.example.chrema.data.repository.targetPayoffDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.Locale

private val MAX_APR_PERCENT = BigDecimal("100")
private val STRICT_DECIMAL_REGEX = Regex("^\\d{1,3}(\\.\\d{1,2})?$")

class AddLiabilityViewModel(
    private val editingLiabilityId: Long?,
    private val liabilitiesRepository: LiabilitiesRepository,
) : ViewModel() {

    val nameState: TextFieldState = TextFieldState()
    val lenderState: TextFieldState = TextFieldState()
    val currentBalanceState: TextFieldState = TextFieldState()
    val originalAmountState: TextFieldState = TextFieldState()
    val creditLimitState: TextFieldState = TextFieldState()
    val aprState: TextFieldState = TextFieldState()
    val minPaymentState: TextFieldState = TextFieldState()
    val noteState: TextFieldState = TextFieldState()

    private var hasManuallySelectedType: Boolean = editingLiabilityId != null
    private var loadedStartedDate: LocalDate? = null
    private var loadedStartedAtMillis: Long? = null

    private val _uiState = MutableStateFlow(
        AddLiabilityUiState(
            isEditMode = editingLiabilityId != null,
            isLoadingLiability = editingLiabilityId != null,
        ),
    )
    val uiState: StateFlow<AddLiabilityUiState> = _uiState.asStateFlow()

    init {
        if (editingLiabilityId != null) {
            loadExistingLiability(editingLiabilityId)
        }
    }

    private fun loadExistingLiability(liabilityId: Long) {
        viewModelScope.launch {
            val liability = liabilitiesRepository.getLiability(liabilityId)
            if (liability == null) {
                _uiState.update { it.copy(isLoadingLiability = false) }
                return@launch
            }
            val spec = LocaleCurrencyFormatSpec.forLocale(Locale.getDefault())
            nameState.setTextAndPlaceCursorAtEnd(liability.name)
            lenderState.setTextAndPlaceCursorAtEnd(liability.lender)
            currentBalanceState.setTextAndPlaceCursorAtEnd(liability.currentBalance.toCurrencyInputString(spec))
            liability.originalAmount?.let { amount ->
                originalAmountState.setTextAndPlaceCursorAtEnd(amount.toCurrencyInputString(spec))
            }
            liability.creditLimit?.let { limit ->
                creditLimitState.setTextAndPlaceCursorAtEnd(limit.toCurrencyInputString(spec))
            }
            liability.interestRateApr?.let { apr ->
                aprState.setTextAndPlaceCursorAtEnd(apr.stripTrailingZeros().toPlainString())
            }
            liability.minimumPayment?.let { minPay ->
                minPaymentState.setTextAndPlaceCursorAtEnd(minPay.toCurrencyInputString(spec))
            }
            noteState.setTextAndPlaceCursorAtEnd(liability.note)

            val existingStartDate = liability.startedDate()
            loadedStartedDate = existingStartDate
            loadedStartedAtMillis = liability.startedAt

            _uiState.update {
                it.copy(
                    isLoadingLiability = false,
                    selectedCategory = liability.category,
                    selectedType = liability.type,
                    dueDayOfMonth = liability.dueDayOfMonth,
                    startedDate = existingStartDate,
                    targetPayoffDate = liability.targetPayoffDate(),
                    includeInNetWorth = liability.includeInNetWorth,
                )
            }
        }
    }

    fun onCategorySelected(category: LiabilityCategory) {
        _uiState.update { current ->
            current.copy(
                selectedCategory = category,
                selectedType = if (hasManuallySelectedType) {
                    current.selectedType
                } else {
                    category.defaultType
                },
            )
        }
    }

    fun onTypeSelected(type: LiabilityType) {
        hasManuallySelectedType = true
        _uiState.update {
            it.copy(
                selectedType = type,
                originalAmountError = null,
                creditLimitError = null,
            )
        }
    }

    fun onDueDaySelected(day: Int?) {
        _uiState.update { it.copy(dueDayOfMonth = day?.coerceIn(1, 31)) }
    }

    fun onStartedDateSelected(date: LocalDate) {
        _uiState.update { it.copy(startedDate = date) }
    }

    fun onTargetPayoffDateSelected(date: LocalDate?) {
        _uiState.update { it.copy(targetPayoffDate = date) }
    }

    fun onIncludeInNetWorthChanged(include: Boolean) {
        _uiState.update { it.copy(includeInNetWorth = include) }
    }

    fun onSaveLiability() {
        if (_uiState.value.isSaving || _uiState.value.isLoadingLiability) return

        val snapshot = _uiState.value
        val trimmedName = nameState.text.toString().trim()
        val nameError = if (trimmedName.isEmpty()) LiabilityNameError.BLANK else null

        val parsedBalance = parseCurrencyInput(currentBalanceState.text.toString())
        val balanceError = if ((parsedBalance == null) || (parsedBalance < BigDecimal.ZERO)) {
            LiabilityAmountError.INVALID
        } else {
            null
        }

        val isRevolving = snapshot.selectedType == LiabilityType.REVOLVING

        var parsedOriginal: BigDecimal? = null
        var originalError: LiabilityAmountError? = null
        if (!isRevolving) {
            val raw = originalAmountState.text.toString().trim()
            if (raw.isNotEmpty()) {
                val parsed = parseCurrencyInput(raw)
                if ((parsed == null) || (parsed < BigDecimal.ZERO)) {
                    originalError = LiabilityAmountError.INVALID
                } else {
                    parsedOriginal = parsed
                }
            }
        }

        var parsedCreditLimit: BigDecimal? = null
        var creditLimitError: LiabilityAmountError? = null
        if (isRevolving) {
            val raw = creditLimitState.text.toString().trim()
            if (raw.isNotEmpty()) {
                val parsed = parseCurrencyInput(raw)
                if ((parsed == null) || (parsed <= BigDecimal.ZERO)) {
                    creditLimitError = LiabilityAmountError.INVALID
                } else {
                    parsedCreditLimit = parsed
                }
            }
        }

        var parsedApr: BigDecimal? = null
        var aprError: LiabilityAmountError? = null
        val aprRaw = aprState.text.toString().trim().replace(',', '.').removeSuffix(".")
        if (aprRaw.isNotEmpty()) {
            val parsed = if (STRICT_DECIMAL_REGEX.matches(aprRaw)) {
                aprRaw.toBigDecimalOrNull()
            } else {
                null
            }
            if ((parsed == null) || (parsed < BigDecimal.ZERO) || (parsed > MAX_APR_PERCENT)) {
                aprError = LiabilityAmountError.INVALID
            } else {
                parsedApr = parsed
            }
        }

        var parsedMinPayment: BigDecimal? = null
        var minPaymentError: LiabilityAmountError? = null
        val minPayRaw = minPaymentState.text.toString().trim()
        if (minPayRaw.isNotEmpty()) {
            val parsed = parseCurrencyInput(minPayRaw)
            if ((parsed == null) || (parsed < BigDecimal.ZERO)) {
                minPaymentError = LiabilityAmountError.INVALID
            } else {
                parsedMinPayment = parsed
            }
        }

        if ((nameError != null) ||
            (balanceError != null) ||
            (originalError != null) ||
            (creditLimitError != null) ||
            (aprError != null) ||
            (minPaymentError != null)
        ) {
            _uiState.update {
                it.copy(
                    nameError = nameError,
                    balanceError = balanceError,
                    originalAmountError = originalError,
                    creditLimitError = creditLimitError,
                    aprError = aprError,
                    minPaymentError = minPaymentError,
                )
            }
            return
        }

        val validBalance = checkNotNull(parsedBalance)
        val zoneId = ZoneId.systemDefault()
        val today = LocalDate.now(zoneId)
        val startedAtMillis = when {
            (loadedStartedAtMillis != null) && (snapshot.startedDate == loadedStartedDate) -> {
                checkNotNull(loadedStartedAtMillis)
            }

            snapshot.startedDate == today -> System.currentTimeMillis()

            else -> snapshot.startedDate
                .atTime(LocalTime.NOON)
                .atZone(zoneId)
                .toInstant()
                .toEpochMilli()
        }
        val targetPayoffMillis = snapshot.targetPayoffDate
            ?.atTime(LocalTime.NOON)
            ?.atZone(zoneId)
            ?.toInstant()
            ?.toEpochMilli()
        val trimmedLender = lenderState.text.toString().trim()
        val trimmedNote = noteState.text.toString().trim()

        _uiState.update {
            it.copy(
                nameError = null,
                balanceError = null,
                originalAmountError = null,
                creditLimitError = null,
                aprError = null,
                minPaymentError = null,
                isSaving = true,
            )
        }

        viewModelScope.launch {
            if (editingLiabilityId == null) {
                liabilitiesRepository.createLiability(
                    name = trimmedName,
                    category = snapshot.selectedCategory,
                    type = snapshot.selectedType,
                    lender = trimmedLender,
                    currentBalance = validBalance,
                    originalAmount = parsedOriginal,
                    creditLimit = parsedCreditLimit,
                    interestRateApr = parsedApr,
                    minimumPayment = parsedMinPayment,
                    dueDayOfMonth = snapshot.dueDayOfMonth,
                    startedAt = startedAtMillis,
                    targetPayoffAt = targetPayoffMillis,
                    includeInNetWorth = snapshot.includeInNetWorth,
                    note = trimmedNote,
                )
            } else {
                liabilitiesRepository.updateLiability(
                    liabilityId = editingLiabilityId,
                    name = trimmedName,
                    category = snapshot.selectedCategory,
                    type = snapshot.selectedType,
                    lender = trimmedLender,
                    currentBalance = validBalance,
                    originalAmount = parsedOriginal,
                    creditLimit = parsedCreditLimit,
                    interestRateApr = parsedApr,
                    minimumPayment = parsedMinPayment,
                    dueDayOfMonth = snapshot.dueDayOfMonth,
                    startedAt = startedAtMillis,
                    targetPayoffAt = targetPayoffMillis,
                    includeInNetWorth = snapshot.includeInNetWorth,
                    note = trimmedNote,
                )
            }
            _uiState.update { it.copy(isSaving = false, isSaved = true) }
        }
    }

    companion object {
        fun factory(editingLiabilityId: Long?): ViewModelProvider.Factory = chremaViewModelFactory { container ->
            AddLiabilityViewModel(
                editingLiabilityId = editingLiabilityId,
                liabilitiesRepository = container.liabilitiesRepository,
            )
        }
    }
}
