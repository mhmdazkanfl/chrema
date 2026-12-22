package com.example.chrema.data.repository

import androidx.compose.runtime.Immutable
import com.example.chrema.data.local.dao.TransactionCategoryDao
import com.example.chrema.data.local.dao.TransactionDao
import com.example.chrema.data.local.entity.AccountEntity
import com.example.chrema.data.local.entity.TransactionCategoryEntity
import com.example.chrema.data.local.entity.TransactionEntity
import com.example.chrema.data.local.model.TransactionWithAccounts
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.math.BigDecimal

enum class TransactionType {
    EXPENSE,
    INCOME,
    TRANSFER,
}

@Immutable
data class TransactionCategory(
    val id: Long,
    val name: String,
    val type: TransactionType,
)

@Immutable
data class TransactionCategoryWithCount(
    val category: TransactionCategory,
    val transactionCount: Int,
)

sealed interface CreateTransactionCategoryResult {
    data class Success(val category: TransactionCategory) : CreateTransactionCategoryResult
    data object BlankName : CreateTransactionCategoryResult
    data object DuplicateName : CreateTransactionCategoryResult
}

sealed interface RenameTransactionCategoryResult {
    data object Success : RenameTransactionCategoryResult
    data object BlankName : RenameTransactionCategoryResult
    data object DuplicateName : RenameTransactionCategoryResult
}

@Immutable
data class TransactionAccountRef(
    val id: Long,
    val name: String,
)

@Immutable
data class TransactionRecord(
    val id: Long,
    val type: TransactionType,
    val amount: BigDecimal,
    val title: String,
    val note: String,
    val category: TransactionCategory?,
    val account: TransactionAccountRef,
    val destinationAccount: TransactionAccountRef?,
    val occurredAt: Long,
    val createdAt: Long,
)

@Immutable
data class TransactionDraft(
    val type: TransactionType,
    val amount: BigDecimal,
    val title: String,
    val note: String,
    val categoryId: Long?,
    val accountId: Long,
    val destinationAccountId: Long?,
    val occurredAt: Long,
)

@Immutable
data class DeletedTransactionSnapshot(
    val id: Long,
    val type: TransactionType,
    val amount: BigDecimal,
    val title: String,
    val note: String,
    val categoryId: Long?,
    val accountId: Long,
    val destinationAccountId: Long?,
    val occurredAt: Long,
    val createdAt: Long,
)

interface TransactionsRepository {
    fun observeCategories(): Flow<List<TransactionCategory>>
    fun observeCategoriesWithCounts(): Flow<List<TransactionCategoryWithCount>>
    suspend fun createCategory(name: String, type: TransactionType): CreateTransactionCategoryResult
    suspend fun renameCategory(categoryId: Long, newName: String): RenameTransactionCategoryResult
    suspend fun deleteCategory(categoryId: Long)

    fun observeTransactions(): Flow<List<TransactionRecord>>
    fun observeTransactionsForAccount(accountId: Long): Flow<List<TransactionRecord>>
    fun observeTransaction(transactionId: Long): Flow<TransactionRecord?>
    suspend fun getTransaction(transactionId: Long): TransactionDraft?
    suspend fun createTransaction(draft: TransactionDraft): Long
    suspend fun updateTransaction(transactionId: Long, draft: TransactionDraft)
    suspend fun deleteTransaction(transactionId: Long): DeletedTransactionSnapshot?
    suspend fun restoreTransaction(snapshot: DeletedTransactionSnapshot): Long
}

class OfflineTransactionsRepository(
    private val transactionCategoryDao: TransactionCategoryDao,
    private val transactionDao: TransactionDao,
) : TransactionsRepository {

    override fun observeCategories(): Flow<List<TransactionCategory>> =
        transactionCategoryDao.observeAll().map { entities ->
            entities.map { entity -> entity.toDomain() }
        }

    override fun observeCategoriesWithCounts(): Flow<List<TransactionCategoryWithCount>> =
        transactionCategoryDao.observeAllWithCounts().map { rows ->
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

        val target = transactionCategoryDao.getById(categoryId)
            ?: return RenameTransactionCategoryResult.Success
        val existing = transactionCategoryDao.findByNameAndType(
            name = trimmedName,
            type = target.type,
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
        transactionDao.observeAllWithAccounts().map { rows ->
            rows.map { row -> row.toDomain() }
        }

    override fun observeTransactionsForAccount(accountId: Long): Flow<List<TransactionRecord>> =
        transactionDao.observeForAccountWithAccounts(accountId).map { rows ->
            rows.map { row -> row.toDomain() }
        }

    override fun observeTransaction(transactionId: Long): Flow<TransactionRecord?> =
        transactionDao.observeWithAccountsById(transactionId).map { row ->
            row?.toDomain()
        }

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
