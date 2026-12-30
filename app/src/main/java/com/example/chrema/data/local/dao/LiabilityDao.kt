package com.example.chrema.data.local.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import com.example.chrema.data.local.entity.LiabilityEntity
import com.example.chrema.data.local.entity.LiabilityEntryEntity
import com.example.chrema.data.local.entity.LiabilityEntryType
import com.example.chrema.data.local.model.LiabilityWithEntries
import kotlinx.coroutines.flow.Flow
import java.math.BigDecimal

@Dao
abstract class LiabilityDao {

    @Transaction
    @Query("SELECT * FROM liabilities ORDER BY name COLLATE NOCASE ASC, id ASC")
    abstract fun observeAllWithEntries(): Flow<List<LiabilityWithEntries>>

    @Transaction
    @Query("SELECT * FROM liabilities WHERE id = :liabilityId LIMIT 1")
    abstract fun observeWithEntriesById(liabilityId: Long): Flow<LiabilityWithEntries?>

    @Transaction
    @Query("SELECT * FROM liabilities WHERE id = :liabilityId LIMIT 1")
    abstract suspend fun getWithEntriesById(liabilityId: Long): LiabilityWithEntries?

    @Query("SELECT * FROM liabilities WHERE id = :liabilityId LIMIT 1")
    abstract suspend fun getById(liabilityId: Long): LiabilityEntity?

    @Query("SELECT * FROM liability_entries WHERE id = :entryId AND liability_id = :liabilityId LIMIT 1")
    protected abstract suspend fun getEntryById(
        liabilityId: Long,
        entryId: Long,
    ): LiabilityEntryEntity?

    @Query(
        """
        SELECT * FROM liability_entries
        WHERE liability_id = :liabilityId
        ORDER BY recorded_at ASC, created_at ASC, id ASC
        """,
    )
    protected abstract suspend fun getAllEntriesChronological(
        liabilityId: Long,
    ): List<LiabilityEntryEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    protected abstract suspend fun insertLiabilityRaw(liability: LiabilityEntity): Long

    @Update
    protected abstract suspend fun updateLiabilityRaw(liability: LiabilityEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    protected abstract suspend fun insertEntryRaw(entry: LiabilityEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.ABORT)
    protected abstract suspend fun insertEntriesRaw(entries: List<LiabilityEntryEntity>)

    @Query("UPDATE liability_entries SET balance_after = :balanceAfter WHERE id = :entryId")
    protected abstract suspend fun updateEntryBalanceAfter(
        entryId: Long,
        balanceAfter: BigDecimal,
    )

    @Query(
        """
        UPDATE liabilities
        SET current_balance = :balance, updated_at = :updatedAt
        WHERE id = :liabilityId
        """,
    )
    protected abstract suspend fun updateCurrentBalance(
        liabilityId: Long,
        balance: BigDecimal,
        updatedAt: Long,
    )

    @Query("UPDATE liabilities SET include_in_net_worth = :includeInNetWorth WHERE id = :liabilityId")
    abstract suspend fun updateIncludeInNetWorth(
        liabilityId: Long,
        includeInNetWorth: Boolean,
    )

    @Query("DELETE FROM liability_entries WHERE id = :entryId AND liability_id = :liabilityId")
    protected abstract suspend fun deleteEntryById(liabilityId: Long, entryId: Long)

    @Query("DELETE FROM liabilities WHERE id = :liabilityId")
    abstract suspend fun deleteById(liabilityId: Long)

    @Transaction
    open suspend fun insertLiabilityWithInitialEntries(
        entity: LiabilityEntity,
        initialEntries: List<LiabilityEntryEntity>,
    ): Long {
        val insertedId = insertLiabilityRaw(entity)
        if (initialEntries.isNotEmpty()) {
            insertEntriesRaw(
                initialEntries.map { entry -> entry.copy(liabilityId = insertedId) },
            )
            recomputeEntryBalancesAndSync(insertedId)
        }
        return insertedId
    }

    @Transaction
    open suspend fun updateLiabilityAndOptionallyRecordEntry(
        entity: LiabilityEntity,
        newEntry: LiabilityEntryEntity?,
    ) {
        updateLiabilityRaw(entity)
        if (newEntry != null) {
            insertEntryRaw(newEntry.copy(liabilityId = entity.id))
            recomputeEntryBalancesAndSync(entity.id)
        }
    }

    @Transaction
    open suspend fun recordEntryAndSyncLiability(
        entry: LiabilityEntryEntity,
    ): Long {
        val insertedId = insertEntryRaw(entry)
        recomputeEntryBalancesAndSync(entry.liabilityId)
        return insertedId
    }

    @Transaction
    open suspend fun deleteEntryAndSyncLiability(
        liabilityId: Long,
        entryId: Long,
    ): LiabilityEntryEntity? {
        val entries = getAllEntriesChronological(liabilityId)
        if (entries.size <= 1) return null
        val target = getEntryById(liabilityId = liabilityId, entryId = entryId) ?: return null
        if (target.entryType == LiabilityEntryType.INITIAL) return null

        deleteEntryById(liabilityId = liabilityId, entryId = entryId)
        recomputeEntryBalancesAndSync(liabilityId)
        return target
    }

    /**
     * Replays the liability's entries in chronological order so backdated or deleted
     * relative entries (`PAYMENT`, `CHARGE`, `INTEREST`) always keep every subsequent
     * entry's `balance_after` and the parent liability's `current_balance` consistent.
     * `INITIAL` and `ADJUSTMENT` entries serve as absolute balance checkpoints.
     */
    private suspend fun recomputeEntryBalancesAndSync(liabilityId: Long) {
        val chronological = getAllEntriesChronological(liabilityId)
        if (chronological.isEmpty()) return

        var runningBalance = BigDecimal.ZERO
        var lastRecordedAt = chronological.first().recordedAt

        for (i in chronological.indices) {
            val entry = chronological[i]
            runningBalance = when (entry.entryType) {
                LiabilityEntryType.INITIAL,
                LiabilityEntryType.ADJUSTMENT,
                -> entry.balanceAfter.coerceAtLeast(BigDecimal.ZERO)

                LiabilityEntryType.PAYMENT -> {
                    val principalReduction = (entry.principalAmount ?: entry.amount)
                        .coerceAtLeast(BigDecimal.ZERO)
                    runningBalance.subtract(principalReduction).coerceAtLeast(BigDecimal.ZERO)
                }

                LiabilityEntryType.CHARGE,
                LiabilityEntryType.INTEREST,
                -> runningBalance.add(entry.amount.coerceAtLeast(BigDecimal.ZERO))
            }

            if (entry.balanceAfter.compareTo(runningBalance) != 0) {
                updateEntryBalanceAfter(
                    entryId = entry.id,
                    balanceAfter = runningBalance,
                )
            }
            lastRecordedAt = entry.recordedAt
        }

        updateCurrentBalance(
            liabilityId = liabilityId,
            balance = runningBalance,
            updatedAt = lastRecordedAt,
        )
    }
}
