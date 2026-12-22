package com.example.chrema.feature.accounts

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.chrema.ChremaApplication
import com.example.chrema.data.repository.AccountDetail
import com.example.chrema.data.repository.AccountsRepository
import com.example.chrema.data.repository.TransactionRecord
import com.example.chrema.data.repository.TransactionsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

@Immutable
data class AccountDetailUiState(
    val isLoading: Boolean = true,
    val account: AccountDetail? = null,
    val recentTransactions: List<TransactionRecord> = emptyList(),
)

class AccountDetailViewModel(
    accountId: Long,
    accountsRepository: AccountsRepository,
    transactionsRepository: TransactionsRepository,
) : ViewModel() {

    val uiState: StateFlow<AccountDetailUiState> = combine(
        accountsRepository.observeAccountDetail(accountId),
        transactionsRepository.observeTransactionsForAccount(accountId),
    ) { detail, transactions ->
        AccountDetailUiState(
            isLoading = false,
            account = detail,
            recentTransactions = transactions.take(RECENT_TRANSACTIONS_LIMIT),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = AccountDetailUiState(),
    )

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L
        private const val RECENT_TRANSACTIONS_LIMIT = 15

        fun factory(accountId: Long): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = checkNotNull(
                    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY],
                ) as ChremaApplication
                AccountDetailViewModel(
                    accountId = accountId,
                    accountsRepository = application.appContainer.accountsRepository,
                    transactionsRepository = application.appContainer.transactionsRepository,
                )
            }
        }
    }
}
