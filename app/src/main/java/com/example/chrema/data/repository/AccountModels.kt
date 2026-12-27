package com.example.chrema.data.repository

import androidx.compose.runtime.Immutable
import java.math.BigDecimal

@Immutable
data class AccountGroup(
    val id: Long,
    val name: String,
)

@Immutable
data class AccountGroupWithCount(
    val group: AccountGroup,
    val accountCount: Int,
)

@Immutable
data class Account(
    val id: Long,
    val groupId: Long?,
    val name: String,
    val description: String,
    val balance: BigDecimal,
)

@Immutable
data class AccountDetail(
    val id: Long,
    val name: String,
    val group: AccountGroup?,
    val description: String,
    val balance: BigDecimal,
    val createdAt: Long,
)

@Immutable
data class AccountGroupSection(
    val group: AccountGroup,
    val accounts: List<Account>,
    val totalBalance: BigDecimal,
)

@Immutable
data class AccountsOverview(
    val ungroupedAccounts: List<Account> = emptyList(),
    val groupedSections: List<AccountGroupSection> = emptyList(),
)

sealed interface CreateAccountGroupResult {
    data class Success(val group: AccountGroup) : CreateAccountGroupResult
    data object BlankName : CreateAccountGroupResult
    data object DuplicateName : CreateAccountGroupResult
}

sealed interface RenameAccountGroupResult {
    data object Success : RenameAccountGroupResult
    data object BlankName : RenameAccountGroupResult
    data object DuplicateName : RenameAccountGroupResult
}
