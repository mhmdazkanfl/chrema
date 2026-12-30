package com.example.chrema.feature.recurring.detail

import androidx.compose.runtime.Immutable
import com.example.chrema.data.repository.Account
import com.example.chrema.feature.recurring.analytics.RecurringRuleSummary
import java.math.BigDecimal
import java.time.LocalDate

@Immutable
data class RecurringDetailStats(
    val totalLoggedAmount: BigDecimal = BigDecimal.ZERO,
    val averageLoggedAmount: BigDecimal? = null,
    val paidCount: Int = 0,
    val skippedCount: Int = 0,
)

@Immutable
data class RecurringDetailUiState(
    val isLoading: Boolean = true,
    val summary: RecurringRuleSummary? = null,
    val upcomingDates: List<LocalDate> = emptyList(),
    val stats: RecurringDetailStats = RecurringDetailStats(),
    val availableAccounts: List<Account> = emptyList(),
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
