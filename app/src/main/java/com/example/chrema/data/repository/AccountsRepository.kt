package com.example.chrema.data.repository

import androidx.compose.runtime.Immutable
import com.example.chrema.data.local.dao.AccountDao
import com.example.chrema.data.local.dao.AccountGroupDao
import com.example.chrema.data.local.entity.AccountEntity
import com.example.chrema.data.local.entity.AccountGroupEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.math.BigDecimal

@Immutable
data class AccountGroup(
    val id: Long,
    val name: String,
)

@Immutable
data class Account(
    val id: Long,
    val groupId: Long,
    val name: String,
    val description: String,
    val balance: BigDecimal,
)

@Immutable
data class AccountGroupSection(
    val group: AccountGroup,
    val accounts: List<Account>,
    val totalBalance: BigDecimal,
)

sealed interface CreateAccountGroupResult {
    data class Success(val group: AccountGroup) : CreateAccountGroupResult
    data object BlankName : CreateAccountGroupResult
    data object DuplicateName : CreateAccountGroupResult
}

interface AccountsRepository {
    fun observeAccountGroups(): Flow<List<AccountGroup>>
    fun observeGroupedAccounts(): Flow<List<AccountGroupSection>>
    suspend fun createAccountGroup(name: String): CreateAccountGroupResult
    suspend fun createAccount(
        name: String,
        groupId: Long,
        description: String,
        balance: BigDecimal,
    ): Long
}

class OfflineAccountsRepository(
    private val accountGroupDao: AccountGroupDao,
    private val accountDao: AccountDao,
) : AccountsRepository {

    override fun observeAccountGroups(): Flow<List<AccountGroup>> =
        accountGroupDao.observeAll().map { entities ->
            entities.map { entity -> entity.toDomain() }
        }

    override fun observeGroupedAccounts(): Flow<List<AccountGroupSection>> =
        accountGroupDao.observeGroupsWithAccounts().map { groupsWithAccounts ->
            groupsWithAccounts.mapNotNull { (group, accounts) ->
                if (accounts.isEmpty()) {
                    return@mapNotNull null
                }
                val sortedAccounts = accounts
                    .asSequence()
                    .map { entity -> entity.toDomain() }
                    .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { account -> account.name })
                    .toList()
                val groupTotal = sortedAccounts.fold(BigDecimal.ZERO) { total, account ->
                    total.add(account.balance)
                }
                AccountGroupSection(
                    group = group.toDomain(),
                    accounts = sortedAccounts,
                    totalBalance = groupTotal,
                )
            }
        }

    override suspend fun createAccountGroup(name: String): CreateAccountGroupResult {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) {
            return CreateAccountGroupResult.BlankName
        }

        val insertedId = accountGroupDao.insert(
            AccountGroupEntity(name = trimmedName),
        )
        return if (insertedId == -1L) {
            CreateAccountGroupResult.DuplicateName
        } else {
            CreateAccountGroupResult.Success(
                group = AccountGroup(
                    id = insertedId,
                    name = trimmedName,
                ),
            )
        }
    }

    override suspend fun createAccount(
        name: String,
        groupId: Long,
        description: String,
        balance: BigDecimal,
    ): Long = accountDao.insert(
        AccountEntity(
            groupId = groupId,
            name = name.trim(),
            description = description.trim(),
            balance = balance,
        ),
    )
}

private fun AccountGroupEntity.toDomain(): AccountGroup = AccountGroup(
    id = id,
    name = name,
)

private fun AccountEntity.toDomain(): Account = Account(
    id = id,
    groupId = groupId,
    name = name,
    description = description,
    balance = balance,
)
