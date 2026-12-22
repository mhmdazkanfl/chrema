package com.example.chrema.feature.accounts

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.chrema.ChremaApplication
import com.example.chrema.data.repository.Account
import com.example.chrema.data.repository.AccountGroupSection
import com.example.chrema.data.repository.AccountsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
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
            val groupedTotal = groupedSections.fold(BigDecimal.ZERO) { total, (_, _, sectionTotal) ->
                total.add(sectionTotal)
            }
            AccountsUiState(
                isLoading = false,
                ungroupedAccounts = ungroupedAccounts,
                groups = groupedSections,
                totalBalance = ungroupedTotal.add(groupedTotal),
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = AccountsUiState(),
        )

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = checkNotNull(
                    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY],
                ) as ChremaApplication
                AccountsViewModel(
                    accountsRepository = application.appContainer.accountsRepository,
                )
            }
        }
    }
}
