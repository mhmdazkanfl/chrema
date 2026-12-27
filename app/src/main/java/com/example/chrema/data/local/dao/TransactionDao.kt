package com.example.chrema.data.local.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import com.example.chrema.data.local.entity.TransactionEntity
import com.example.chrema.data.local.model.TransactionWithAccounts
import com.example.chrema.data.repository.TransactionType
import kotlinx.coroutines.flow.Flow
import java.math.BigDecimal

@Dao
abstract class TransactionDao {

    @Transaction
    @Query("SELECT * FROM transactions ORDER BY occurred_at DESC, id DESC")
    abstract fun observeAllWithAccounts(): Flow<List<TransactionWithAccounts>>

    @Transaction
    @Query(
        """
        SELECT * FROM transactions
        WHERE account_id = :accountId OR destination_account_id = :accountId
        ORDER BY occurred_at DESC, id DESC
        """,
    )
    abstract fun observeForAccountWithAccounts(accountId: Long): Flow<List<TransactionWithAccounts>>

    @Transaction
    @Query(
        """
        SELECT * FROM transactions
        WHERE account_id = :accountId OR destination_account_id = :accountId
        ORDER BY occurred_at DESC, id DESC
        LIMIT :limit
        """,
    )
    abstract fun observeRecentForAccountWithAccounts(
        accountId: Long,
        limit: Int,
    ): Flow<List<TransactionWithAccounts>>

    @Transaction
    @Query("SELECT * FROM transactions WHERE id = :transactionId LIMIT 1")
    abstract fun observeWithAccountsById(transactionId: Long): Flow<TransactionWithAccounts?>

    @Query("SELECT * FROM transactions WHERE id = :transactionId LIMIT 1")
    abstract suspend fun getById(transactionId: Long): TransactionEntity?

    @Query("UPDATE transactions SET category_id = NULL WHERE category_id = :categoryId")
    abstract suspend fun clearCategory(categoryId: Long)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    protected abstract suspend fun insertRaw(transaction: TransactionEntity): Long

    @Update
    protected abstract suspend fun updateRaw(transaction: TransactionEntity)

    @Query("DELETE FROM transactions WHERE id = :transactionId")
    protected abstract suspend fun deleteByIdRaw(transactionId: Long)

    @Query("SELECT balance FROM accounts WHERE id = :accountId LIMIT 1")
    protected abstract suspend fun getAccountBalance(accountId: Long): BigDecimal?

    @Query("UPDATE accounts SET balance = :balance WHERE id = :accountId")
    protected abstract suspend fun updateAccountBalance(accountId: Long, balance: BigDecimal)

    @Transaction
    open suspend fun insertAndSyncBalances(entity: TransactionEntity): Long {
        val insertedId = insertRaw(entity)
        applyBalanceEffect(entity = entity, sign = 1)
        return insertedId
    }

    @Transaction
    open suspend fun updateAndSyncBalances(updated: TransactionEntity) {
        val existing = getById(updated.id) ?: return
        applyBalanceEffect(entity = existing, sign = -1)
        updateRaw(updated)
        applyBalanceEffect(entity = updated, sign = 1)
    }

    @Transaction
    open suspend fun deleteAndRevertBalances(transactionId: Long): TransactionEntity? {
        val existing = getById(transactionId) ?: return null
        deleteByIdRaw(transactionId)
        applyBalanceEffect(entity = existing, sign = -1)
        return existing
    }

    @Transaction
    open suspend fun restoreAndSyncBalances(entity: TransactionEntity): Long {
        val insertedId = insertRaw(entity)
        applyBalanceEffect(entity = entity, sign = 1)
        return insertedId
    }

    private suspend fun applyBalanceEffect(
        entity: TransactionEntity,
        sign: Int,
    ) {
        val delta = if (sign >= 0) entity.amount else entity.amount.negate()
        when (entity.type) {
            TransactionType.EXPENSE -> {
                adjustAccountBalance(accountId = entity.accountId, delta = delta.negate())
            }

            TransactionType.INCOME -> {
                adjustAccountBalance(accountId = entity.accountId, delta = delta)
            }

            TransactionType.TRANSFER -> {
                adjustAccountBalance(accountId = entity.accountId, delta = delta.negate())
                entity.destinationAccountId?.let { destinationId ->
                    adjustAccountBalance(accountId = destinationId, delta = delta)
                }
            }
        }
    }

    private suspend fun adjustAccountBalance(
        accountId: Long,
        delta: BigDecimal,
    ) {
        val currentBalance = getAccountBalance(accountId) ?: return
        updateAccountBalance(
            accountId = accountId,
            balance = currentBalance.add(delta),
        )
    }
}
