package com.example.chrema.feature.accounts.list

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.chrema.SHARING_STOP_TIMEOUT_MILLIS
import com.example.chrema.chremaViewModelFactory
import com.example.chrema.data.repository.Account
import com.example.chrema.data.repository.AccountGroupSection
import com.example.chrema.data.repository.AccountsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.math.BigDecimal

@Immutable
data class AccountsUiState(
    val isLoading: Boolean = true,
    val ungroupedAccounts: List<Account> = emptyList(),
    val groups: List<AccountGroupSection> = emptyList(),
    val totalBalance: BigDecimal = BigDecimal.ZERO,
) {
    val hasAccounts: Boolean
        get() = ungroupedAccounts.isNotEmpty() || groups.isNotEmpty()
}

class AccountsViewModel(
    accountsRepository: AccountsRepository,
) : ViewModel() {

    val uiState: StateFlow<AccountsUiState> = accountsRepository
        .observeAccountsOverview()
        .map { (ungroupedAccounts, groupedSections) ->
            val ungroupedTotal = ungroupedAccounts.fold(BigDecimal.ZERO) { total, account ->
                total.add(account.balance)
            }
            val groupedTotal = groupedSections.fold(BigDecimal.ZERO) { total, section ->
                total.add(section.totalBalance)
            }
            AccountsUiState(
                isLoading = false,
                ungroupedAccounts = ungroupedAccounts,
                groups = groupedSections,
                totalBalance = ungroupedTotal.add(groupedTotal),
            )
        }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(SHARING_STOP_TIMEOUT_MILLIS),
            initialValue = AccountsUiState(),
        )

    companion object {
        val Factory: ViewModelProvider.Factory = chremaViewModelFactory { container ->
            AccountsViewModel(accountsRepository = container.accountsRepository)
        }
    }
}
