package com.example.chrema.data.repository

import androidx.compose.runtime.Immutable
import com.example.chrema.data.local.dao.AccountDao
import com.example.chrema.data.local.dao.AccountGroupDao
import com.example.chrema.data.local.entity.AccountEntity
import com.example.chrema.data.local.entity.AccountGroupEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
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

interface AccountsRepository {
    fun observeAllAccounts(): Flow<List<Account>>
    fun observeAccountGroups(): Flow<List<AccountGroup>>
    fun observeAccountGroupsWithCounts(): Flow<List<AccountGroupWithCount>>
    fun observeAccountsOverview(): Flow<AccountsOverview>
    fun observeAccountDetail(accountId: Long): Flow<AccountDetail?>
    suspend fun getAccount(accountId: Long): Account?
    suspend fun createAccountGroup(name: String): CreateAccountGroupResult
    suspend fun renameAccountGroup(groupId: Long, newName: String): RenameAccountGroupResult
    suspend fun deleteAccountGroup(groupId: Long)
    suspend fun createAccount(
        name: String,
        groupId: Long?,
        description: String,
        balance: BigDecimal,
    ): Long

    suspend fun updateAccount(
        accountId: Long,
        name: String,
        groupId: Long?,
        description: String,
        balance: BigDecimal,
    )
}

class OfflineAccountsRepository(
    private val accountGroupDao: AccountGroupDao,
    private val accountDao: AccountDao,
) : AccountsRepository {

    override fun observeAllAccounts(): Flow<List<Account>> =
        accountDao.observeAll().map { entities ->
            entities.map { entity -> entity.toDomain() }
        }

    override fun observeAccountGroups(): Flow<List<AccountGroup>> =
        accountGroupDao.observeAll().map { entities ->
            entities.map { entity -> entity.toDomain() }
        }

    override fun observeAccountGroupsWithCounts(): Flow<List<AccountGroupWithCount>> =
        accountGroupDao.observeGroupsWithAccounts().map { groupsWithAccounts ->
            groupsWithAccounts.map { (group, accounts) ->
                AccountGroupWithCount(
                    group = group.toDomain(),
                    accountCount = accounts.size,
                )
            }
        }

    override fun observeAccountsOverview(): Flow<AccountsOverview> =
        combine(
            accountDao.observeUngrouped(),
            accountGroupDao.observeGroupsWithAccounts(),
        ) { ungroupedEntities, groupsWithAccounts ->
            val ungroupedAccounts = ungroupedEntities
                .asSequence()
                .map { entity -> entity.toDomain() }
                .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { account -> account.name })
                .toList()

            val groupedSections = groupsWithAccounts.mapNotNull { (group, accounts) ->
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

            AccountsOverview(
                ungroupedAccounts = ungroupedAccounts,
                groupedSections = groupedSections,
            )
        }

    override fun observeAccountDetail(accountId: Long): Flow<AccountDetail?> =
        accountDao.observeWithGroup(accountId).map { accountWithGroup ->
            accountWithGroup?.let { (account, group) ->
                AccountDetail(
                    id = account.id,
                    name = account.name,
                    group = group?.toDomain(),
                    description = account.description,
                    balance = account.balance,
                    createdAt = account.createdAt,
                )
            }
        }

    override suspend fun getAccount(accountId: Long): Account? =
        accountDao.getById(accountId)?.toDomain()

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

    override suspend fun renameAccountGroup(
        groupId: Long,
        newName: String,
    ): RenameAccountGroupResult {
        val trimmedName = newName.trim()
        if (trimmedName.isEmpty()) {
            return RenameAccountGroupResult.BlankName
        }

        val existing = accountGroupDao.findByName(trimmedName)
        if ((existing != null) && (existing.id != groupId)) {
            return RenameAccountGroupResult.DuplicateName
        }

        accountGroupDao.updateName(
            groupId = groupId,
            name = trimmedName,
        )
        return RenameAccountGroupResult.Success
    }

    override suspend fun deleteAccountGroup(groupId: Long) {
        accountDao.clearGroup(groupId)
        accountGroupDao.deleteById(groupId)
    }

    override suspend fun createAccount(
        name: String,
        groupId: Long?,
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

    override suspend fun updateAccount(
        accountId: Long,
        name: String,
        groupId: Long?,
        description: String,
        balance: BigDecimal,
    ) {
        accountDao.update(
            accountId = accountId,
            name = name.trim(),
            groupId = groupId,
            description = description.trim(),
            balance = balance,
        )
    }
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
