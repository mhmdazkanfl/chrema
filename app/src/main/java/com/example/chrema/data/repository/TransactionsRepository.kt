package com.example.chrema.data.repository

import com.example.chrema.data.local.dao.TransactionCategoryDao
import com.example.chrema.data.local.dao.TransactionDao
import com.example.chrema.data.local.entity.AccountEntity
import com.example.chrema.data.local.entity.TransactionCategoryEntity
import com.example.chrema.data.local.entity.TransactionEntity
import com.example.chrema.data.local.model.TransactionWithAccounts
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

interface TransactionsRepository {
    fun observeCategories(): Flow<List<TransactionCategory>>
    fun observeCategoriesWithCounts(): Flow<List<TransactionCategoryWithCount>>
    suspend fun createCategory(name: String, type: TransactionType): CreateTransactionCategoryResult
    suspend fun renameCategory(categoryId: Long, newName: String): RenameTransactionCategoryResult
    suspend fun deleteCategory(categoryId: Long)

    fun observeTransactions(): Flow<List<TransactionRecord>>
    fun observeTransactionsForAccount(accountId: Long): Flow<List<TransactionRecord>>
    fun observeRecentTransactionsForAccount(
        accountId: Long,
        limit: Int = DEFAULT_RECENT_ACCOUNT_LIMIT,
    ): Flow<List<TransactionRecord>>

    fun observeTransaction(transactionId: Long): Flow<TransactionRecord?>
    suspend fun getTransaction(transactionId: Long): TransactionDraft?
    suspend fun createTransaction(draft: TransactionDraft): Long
    suspend fun updateTransaction(transactionId: Long, draft: TransactionDraft)
    suspend fun deleteTransaction(transactionId: Long): DeletedTransactionSnapshot?
    suspend fun restoreTransaction(snapshot: DeletedTransactionSnapshot): Long

    companion object {
        const val DEFAULT_RECENT_ACCOUNT_LIMIT = 15
    }
}

class OfflineTransactionsRepository(
    private val transactionCategoryDao: TransactionCategoryDao,
    private val transactionDao: TransactionDao,
) : TransactionsRepository {

    override fun observeCategories(): Flow<List<TransactionCategory>> =
        transactionCategoryDao.observeAll()
            .map { entities -> entities.map { entity -> entity.toDomain() } }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)

    override fun observeCategoriesWithCounts(): Flow<List<TransactionCategoryWithCount>> =
        transactionCategoryDao.observeAllWithCounts()
            .map { rows ->
                rows.map { row ->
                    TransactionCategoryWithCount(
                        category = TransactionCategory(
                            id = row.id,
                            name = row.name,
                            type = row.type,
                        ),
                        transactionCount = row.transactionCount,
                    )
                }
            }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)

    override suspend fun createCategory(
        name: String,
        type: TransactionType,
    ): CreateTransactionCategoryResult {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) {
            return CreateTransactionCategoryResult.BlankName
        }

        val insertedId = transactionCategoryDao.insert(
            TransactionCategoryEntity(
                name = trimmedName,
                type = type,
            ),
        )
        return if (insertedId == -1L) {
            CreateTransactionCategoryResult.DuplicateName
        } else {
            CreateTransactionCategoryResult.Success(
                category = TransactionCategory(
                    id = insertedId,
                    name = trimmedName,
                    type = type,
                ),
            )
        }
    }

    override suspend fun renameCategory(
        categoryId: Long,
        newName: String,
    ): RenameTransactionCategoryResult {
        val trimmedName = newName.trim()
        if (trimmedName.isEmpty()) {
            return RenameTransactionCategoryResult.BlankName
        }

        val category = transactionCategoryDao.getById(categoryId)
            ?: return RenameTransactionCategoryResult.BlankName
        val existing = transactionCategoryDao.findByNameAndType(
            name = trimmedName,
            type = category.type,
        )
        if ((existing != null) && (existing.id != categoryId)) {
            return RenameTransactionCategoryResult.DuplicateName
        }

        transactionCategoryDao.updateName(
            categoryId = categoryId,
            name = trimmedName,
        )
        return RenameTransactionCategoryResult.Success
    }

    override suspend fun deleteCategory(categoryId: Long) {
        transactionDao.clearCategory(categoryId)
        transactionCategoryDao.deleteById(categoryId)
    }

    override fun observeTransactions(): Flow<List<TransactionRecord>> =
        transactionDao.observeAllWithAccounts()
            .map { rows -> rows.map { row -> row.toDomain() } }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)

    override fun observeTransactionsForAccount(accountId: Long): Flow<List<TransactionRecord>> =
        transactionDao.observeForAccountWithAccounts(accountId)
            .map { rows -> rows.map { row -> row.toDomain() } }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)

    override fun observeRecentTransactionsForAccount(
        accountId: Long,
        limit: Int,
    ): Flow<List<TransactionRecord>> =
        transactionDao.observeRecentForAccountWithAccounts(
            accountId = accountId,
            limit = limit,
        )
            .map { rows -> rows.map { row -> row.toDomain() } }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)

    override fun observeTransaction(transactionId: Long): Flow<TransactionRecord?> =
        transactionDao.observeWithAccountsById(transactionId)
            .map { row -> row?.toDomain() }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)

    override suspend fun getTransaction(transactionId: Long): TransactionDraft? =
        transactionDao.getById(transactionId)?.let { entity ->
            TransactionDraft(
                type = entity.type,
                amount = entity.amount,
                title = entity.title,
                note = entity.note,
                categoryId = entity.categoryId,
                accountId = entity.accountId,
                destinationAccountId = entity.destinationAccountId,
                occurredAt = entity.occurredAt,
            )
        }

    override suspend fun createTransaction(draft: TransactionDraft): Long {
        val sanitizedCategoryId = if (draft.type == TransactionType.TRANSFER) {
            null
        } else {
            draft.categoryId
        }
        val sanitizedDestinationId = if (draft.type == TransactionType.TRANSFER) {
            draft.destinationAccountId
        } else {
            null
        }
        return transactionDao.insertAndSyncBalances(
            TransactionEntity(
                type = draft.type,
                amount = draft.amount.abs(),
                title = draft.title.trim(),
                note = draft.note.trim(),
                categoryId = sanitizedCategoryId,
                accountId = draft.accountId,
                destinationAccountId = sanitizedDestinationId,
                occurredAt = draft.occurredAt,
            ),
        )
    }

    override suspend fun updateTransaction(
        transactionId: Long,
        draft: TransactionDraft,
    ) {
        val existing = transactionDao.getById(transactionId) ?: return
        val sanitizedCategoryId = if (draft.type == TransactionType.TRANSFER) {
            null
        } else {
            draft.categoryId
        }
        val sanitizedDestinationId = if (draft.type == TransactionType.TRANSFER) {
            draft.destinationAccountId
        } else {
            null
        }
        transactionDao.updateAndSyncBalances(
            existing.copy(
                type = draft.type,
                amount = draft.amount.abs(),
                title = draft.title.trim(),
                note = draft.note.trim(),
                categoryId = sanitizedCategoryId,
                accountId = draft.accountId,
                destinationAccountId = sanitizedDestinationId,
                occurredAt = draft.occurredAt,
            ),
        )
    }

    override suspend fun deleteTransaction(transactionId: Long): DeletedTransactionSnapshot? =
        transactionDao.deleteAndRevertBalances(transactionId)?.let { entity ->
            DeletedTransactionSnapshot(
                id = entity.id,
                type = entity.type,
                amount = entity.amount,
                title = entity.title,
                note = entity.note,
                categoryId = entity.categoryId,
                accountId = entity.accountId,
                destinationAccountId = entity.destinationAccountId,
                occurredAt = entity.occurredAt,
                createdAt = entity.createdAt,
            )
        }

    override suspend fun restoreTransaction(snapshot: DeletedTransactionSnapshot): Long =
        transactionDao.restoreAndSyncBalances(
            TransactionEntity(
                id = snapshot.id,
                type = snapshot.type,
                amount = snapshot.amount,
                title = snapshot.title,
                note = snapshot.note,
                categoryId = snapshot.categoryId,
                accountId = snapshot.accountId,
                destinationAccountId = snapshot.destinationAccountId,
                occurredAt = snapshot.occurredAt,
                createdAt = snapshot.createdAt,
            ),
        )
}

private fun TransactionCategoryEntity.toDomain(): TransactionCategory = TransactionCategory(
    id = id,
    name = name,
    type = type,
)

private fun TransactionWithAccounts.toDomain(): TransactionRecord = TransactionRecord(
    id = transaction.id,
    type = transaction.type,
    amount = transaction.amount,
    title = transaction.title,
    note = transaction.note,
    category = category?.toDomain(),
    account = account.toRef(),
    destinationAccount = destinationAccount?.toRef(),
    occurredAt = transaction.occurredAt,
    createdAt = transaction.createdAt,
)

private fun AccountEntity.toRef(): TransactionAccountRef = TransactionAccountRef(
    id = id,
    name = name,
)
