package com.example.chrema.feature.accounts

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.chrema.ChremaApplication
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
    val groups: List<AccountGroupSection> = emptyList(),
    val totalBalance: BigDecimal = BigDecimal.ZERO,
    val totalAccountCount: Int = 0,
)

class AccountsViewModel(
    accountsRepository: AccountsRepository,
) : ViewModel() {

    val uiState: StateFlow<AccountsUiState> = accountsRepository
        .observeGroupedAccounts()
        .map { sections ->
            val totalBalance = sections.fold(BigDecimal.ZERO) { total, (_, _, sectionTotal) ->
                total.add(sectionTotal)
            }
            val totalAccounts = sections.sumOf { section -> section.accounts.size }
            AccountsUiState(
                isLoading = false,
                groups = sections,
                totalBalance = totalBalance,
                totalAccountCount = totalAccounts,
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
