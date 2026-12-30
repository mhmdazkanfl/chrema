package com.example.chrema.feature.liabilities.detail

import androidx.compose.runtime.Immutable
import com.example.chrema.data.repository.Account
import com.example.chrema.data.repository.LiabilityEntry
import com.example.chrema.feature.liabilities.analytics.LiabilitySummary
import com.example.chrema.feature.liabilities.analytics.PreparedLiabilityBalanceSeries
import java.math.BigDecimal
import java.time.LocalDate

enum class BalanceAdjustMode {
    SET_BALANCE,
    ADD_CHARGE,
    ADD_INTEREST,
}

enum class PaymentPreset {
    MINIMUM,
    DOUBLE_MINIMUM,
    PAY_IN_FULL,
}

@Immutable
data class LiabilityHistoryItem(
    val entry: LiabilityEntry,
    val balanceDelta: BigDecimal?,
    val isInitial: Boolean,
)

@Immutable
data class LiabilityDetailUiState(
    val isLoading: Boolean = true,
    val summary: LiabilitySummary? = null,
    val balanceSeries: PreparedLiabilityBalanceSeries = PreparedLiabilityBalanceSeries(),
    val historyItems: List<LiabilityHistoryItem> = emptyList(),
    val availableAccounts: List<Account> = emptyList(),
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
) {
    val canDeleteHistoryEntry: Boolean
        get() = historyItems.size > 1
}
