package com.example.chrema.data.local.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import com.example.chrema.data.local.entity.DebtEntryEntity
import com.example.chrema.data.local.entity.DebtEntryType
import com.example.chrema.data.local.entity.DebtRecordEntity
import com.example.chrema.data.local.entity.DebtStatus
import com.example.chrema.data.local.model.DebtWithEntries
import kotlinx.coroutines.flow.Flow
import java.math.BigDecimal

@Dao
abstract class DebtDao {

    @Transaction
    @Query("SELECT * FROM debt_records ORDER BY counterparty_name COLLATE NOCASE ASC, title COLLATE NOCASE ASC, id ASC")
    abstract fun observeAllWithEntries(): Flow<List<DebtWithEntries>>

    @Transaction
    @Query("SELECT * FROM debt_records WHERE id = :debtId LIMIT 1")
    abstract fun observeWithEntriesById(debtId: Long): Flow<DebtWithEntries?>

    @Transaction
    @Query("SELECT * FROM debt_records WHERE id = :debtId LIMIT 1")
    abstract suspend fun getWithEntriesById(debtId: Long): DebtWithEntries?

    @Query("SELECT * FROM debt_records WHERE id = :debtId LIMIT 1")
    abstract suspend fun getById(debtId: Long): DebtRecordEntity?

    @Query("SELECT * FROM debt_entries WHERE id = :entryId AND debt_id = :debtId LIMIT 1")
    protected abstract suspend fun getEntryById(
        debtId: Long,
        entryId: Long,
    ): DebtEntryEntity?

    @Query(
        """
        SELECT * FROM debt_entries
        WHERE debt_id = :debtId
        ORDER BY recorded_at ASC, created_at ASC, id ASC
        """,
    )
    protected abstract suspend fun getAllEntriesChronological(
        debtId: Long,
    ): List<DebtEntryEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    protected abstract suspend fun insertDebtRaw(debt: DebtRecordEntity): Long

    @Update
    protected abstract suspend fun updateDebtRaw(debt: DebtRecordEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    protected abstract suspend fun insertEntryRaw(entry: DebtEntryEntity): Long

    @Query("UPDATE debt_entries SET balance_after = :balanceAfter WHERE id = :entryId")
    protected abstract suspend fun updateEntryBalanceAfter(
        entryId: Long,
        balanceAfter: BigDecimal,
    )

    @Query(
        """
        UPDATE debt_records
        SET original_amount = :originalAmount,
            remaining_amount = :remainingAmount,
            status = :status,
            settled_at = :settledAt,
            updated_at = :updatedAt
        WHERE id = :debtId
        """,
    )
    protected abstract suspend fun updateComputedBalances(
        debtId: Long,
        originalAmount: BigDecimal,
        remainingAmount: BigDecimal,
        status: DebtStatus,
        settledAt: Long?,
        updatedAt: Long,
    )

    @Query("UPDATE debt_records SET include_in_net_worth = :includeInNetWorth WHERE id = :debtId")
    abstract suspend fun updateIncludeInNetWorth(
        debtId: Long,
        includeInNetWorth: Boolean,
    )

    @Query("DELETE FROM debt_entries WHERE id = :entryId AND debt_id = :debtId")
    protected abstract suspend fun deleteEntryById(debtId: Long, entryId: Long)

    @Query("DELETE FROM debt_records WHERE id = :debtId")
    abstract suspend fun deleteById(debtId: Long)

    @Transaction
    open suspend fun insertDebtWithInitialEntry(
        entity: DebtRecordEntity,
        initialEntry: DebtEntryEntity,
    ): Long {
        val insertedId = insertDebtRaw(entity)
        insertEntryRaw(initialEntry.copy(debtId = insertedId))
        recomputeEntryBalancesAndSync(insertedId)
        return insertedId
    }

    @Transaction
    open suspend fun updateDebtAndOptionallyRecordEntry(
        entity: DebtRecordEntity,
        newEntry: DebtEntryEntity?,
    ) {
        updateDebtRaw(entity)
        if (newEntry != null) {
            insertEntryRaw(newEntry.copy(debtId = entity.id))
            recomputeEntryBalancesAndSync(entity.id)
        }
    }

    @Transaction
    open suspend fun recordEntryAndSyncDebt(
        entry: DebtEntryEntity,
    ): Long {
        val insertedId = insertEntryRaw(entry)
        recomputeEntryBalancesAndSync(entry.debtId)
        return insertedId
    }

    @Transaction
    open suspend fun deleteEntryAndSyncDebt(
        debtId: Long,
        entryId: Long,
    ): DebtEntryEntity? {
        val entries = getAllEntriesChronological(debtId)
        if (entries.size <= 1) return null
        val target = getEntryById(debtId = debtId, entryId = entryId) ?: return null
        if (target.entryType == DebtEntryType.INITIAL) return null

        deleteEntryById(debtId = debtId, entryId = entryId)
        recomputeEntryBalancesAndSync(debtId)
        return target
    }

    /**
     * Replays entries chronologically so backdated or deleted relative entries
     * (`SETTLEMENT`, `ADDITION`, `FORGIVEN`) keep every subsequent `balance_after`,
     * `original_amount`, `remaining_amount`, and `status` consistent.
     */
    private suspend fun recomputeEntryBalancesAndSync(debtId: Long) {
        val chronological = getAllEntriesChronological(debtId)
        if (chronological.isEmpty()) return

        var runningBalance = BigDecimal.ZERO
        var totalPrincipal = BigDecimal.ZERO
        var lastRecordedAt = chronological.first().recordedAt
        var lastTerminalType: DebtEntryType? = null
        var settledAt: Long? = null

        for (i in chronological.indices) {
            val entry = chronological[i]
            val previousBalance = runningBalance
            runningBalance = when (entry.entryType) {
                DebtEntryType.INITIAL -> {
                    val opening = entry.balanceAfter.coerceAtLeast(BigDecimal.ZERO)
                    totalPrincipal = opening
                    opening
                }

                DebtEntryType.ADDITION -> {
                    val added = entry.amount.coerceAtLeast(BigDecimal.ZERO)
                    totalPrincipal = totalPrincipal.add(added)
                    runningBalance.add(added)
                }

                DebtEntryType.SETTLEMENT -> {
                    val settled = entry.amount.coerceAtLeast(BigDecimal.ZERO)
                    runningBalance.subtract(settled).coerceAtLeast(BigDecimal.ZERO)
                }

                DebtEntryType.FORGIVEN -> BigDecimal.ZERO

                DebtEntryType.ADJUSTMENT -> {
                    val adjusted = entry.balanceAfter.coerceAtLeast(BigDecimal.ZERO)
                    if (adjusted > totalPrincipal) {
                        totalPrincipal = adjusted
                    }
                    adjusted
                }
            }

            if (entry.balanceAfter.compareTo(runningBalance) != 0) {
                updateEntryBalanceAfter(
                    entryId = entry.id,
                    balanceAfter = runningBalance,
                )
            }

            if ((runningBalance.compareTo(BigDecimal.ZERO) == 0) &&
                ((previousBalance.compareTo(BigDecimal.ZERO) > 0) || (entry.entryType == DebtEntryType.FORGIVEN))
            ) {
                lastTerminalType = entry.entryType
                settledAt = entry.recordedAt
            } else if (runningBalance.compareTo(BigDecimal.ZERO) > 0) {
                lastTerminalType = null
                settledAt = null
            }

            lastRecordedAt = entry.recordedAt
        }

        val resolvedStatus = when {
            runningBalance.compareTo(BigDecimal.ZERO) > 0 -> DebtStatus.OPEN
            lastTerminalType == DebtEntryType.FORGIVEN -> DebtStatus.FORGIVEN
            else -> DebtStatus.SETTLED
        }

        updateComputedBalances(
            debtId = debtId,
            originalAmount = totalPrincipal.coerceAtLeast(runningBalance),
            remainingAmount = runningBalance,
            status = resolvedStatus,
            settledAt = if (resolvedStatus == DebtStatus.OPEN) null else settledAt,
            updatedAt = lastRecordedAt,
        )
    }
}
