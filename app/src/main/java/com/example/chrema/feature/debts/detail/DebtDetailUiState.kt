package com.example.chrema.feature.debts.detail

import androidx.compose.runtime.Immutable
import com.example.chrema.data.repository.Account
import com.example.chrema.data.repository.DebtEntry
import com.example.chrema.feature.debts.analytics.DebtSummary
import java.math.BigDecimal
import java.time.LocalDate

enum class SettlementPreset {
    QUARTER,
    HALF,
    FULL,
}

enum class AdjustDebtMode {
    ADD_MORE,
    SET_BALANCE,
    FORGIVE,
}

@Immutable
data class DebtHistoryItem(
    val entry: DebtEntry,
    val accountName: String?,
    val canDelete: Boolean,
)

@Immutable
data class CounterpartyPeerSummary(
    val counterpartyName: String,
    val otherOpenCount: Int,
    val totalNetWithPerson: BigDecimal,
)

@Immutable
data class DebtDetailUiState(
    val isLoading: Boolean = true,
    val summary: DebtSummary? = null,
    val history: List<DebtHistoryItem> = emptyList(),
    val peerSummary: CounterpartyPeerSummary? = null,
    val availableAccounts: List<Account> = emptyList(),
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
