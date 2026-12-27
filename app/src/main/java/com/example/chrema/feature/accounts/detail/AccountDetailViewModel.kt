package com.example.chrema.feature.accounts.detail

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.chrema.SHARING_STOP_TIMEOUT_MILLIS
import com.example.chrema.chremaViewModelFactory
import com.example.chrema.data.repository.AccountDetail
import com.example.chrema.data.repository.AccountsRepository
import com.example.chrema.data.repository.TransactionRecord
import com.example.chrema.data.repository.TransactionsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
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
        transactionsRepository.observeRecentTransactionsForAccount(
            accountId = accountId,
            limit = RECENT_TRANSACTIONS_LIMIT,
        ),
    ) { detail, recentTransactions ->
        AccountDetailUiState(
            isLoading = false,
            account = detail,
            recentTransactions = recentTransactions,
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(SHARING_STOP_TIMEOUT_MILLIS),
        initialValue = AccountDetailUiState(),
    )

    companion object {
        private const val RECENT_TRANSACTIONS_LIMIT = 15

        fun factory(accountId: Long): ViewModelProvider.Factory =
            chremaViewModelFactory { container ->
                AccountDetailViewModel(
                    accountId = accountId,
                    accountsRepository = container.accountsRepository,
                    transactionsRepository = container.transactionsRepository,
                )
            }
    }
}
