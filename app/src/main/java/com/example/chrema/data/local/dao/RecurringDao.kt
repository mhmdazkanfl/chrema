package com.example.chrema.data.local.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import com.example.chrema.data.local.entity.RecurringOccurrenceEntity
import com.example.chrema.data.local.entity.RecurringRuleEntity
import com.example.chrema.data.local.entity.RecurringStatus
import com.example.chrema.data.local.model.RecurringRuleWithDetails
import kotlinx.coroutines.flow.Flow

@Dao
abstract class RecurringDao {

    @Transaction
    @Query("SELECT * FROM recurring_rules ORDER BY next_due_at ASC, title COLLATE NOCASE ASC, id ASC")
    abstract fun observeAllWithDetails(): Flow<List<RecurringRuleWithDetails>>

    @Transaction
    @Query("SELECT * FROM recurring_rules WHERE id = :recurringId LIMIT 1")
    abstract fun observeWithDetailsById(recurringId: Long): Flow<RecurringRuleWithDetails?>

    @Transaction
    @Query("SELECT * FROM recurring_rules WHERE id = :recurringId LIMIT 1")
    abstract suspend fun getWithDetailsById(recurringId: Long): RecurringRuleWithDetails?

    @Query("SELECT * FROM recurring_rules WHERE id = :recurringId LIMIT 1")
    abstract suspend fun getById(recurringId: Long): RecurringRuleEntity?

    @Query(
        """
        SELECT * FROM recurring_rules
        WHERE status = 'ACTIVE' AND auto_pay = 1 AND is_variable_amount = 0
        ORDER BY next_due_at ASC, id ASC
        """,
    )
    abstract suspend fun getActiveAutoPayRules(): List<RecurringRuleEntity>

    @Query(
        """
        SELECT * FROM recurring_occurrences
        WHERE recurring_id = :recurringId
        ORDER BY scheduled_at ASC, processed_at ASC, id ASC
        """,
    )
    abstract suspend fun getOccurrencesForRule(recurringId: Long): List<RecurringOccurrenceEntity>

    @Query(
        """
        SELECT * FROM recurring_occurrences
        WHERE id = :occurrenceId AND recurring_id = :recurringId
        LIMIT 1
        """,
    )
    abstract suspend fun getOccurrenceById(
        recurringId: Long,
        occurrenceId: Long,
    ): RecurringOccurrenceEntity?

    @Query(
        """
        SELECT COUNT(*) FROM recurring_occurrences
        WHERE recurring_id = :recurringId AND scheduled_at = :scheduledAt
        """,
    )
    abstract suspend fun countOccurrenceForCycle(
        recurringId: Long,
        scheduledAt: Long,
    ): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    abstract suspend fun insertRule(rule: RecurringRuleEntity): Long

    @Update
    abstract suspend fun updateRule(rule: RecurringRuleEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    protected abstract suspend fun insertOccurrenceIgnore(occurrence: RecurringOccurrenceEntity): Long

    @Query(
        """
        UPDATE recurring_rules
        SET next_due_at = :nextDueAt,
            completed_occurrences = :completedOccurrences,
            status = :status,
            updated_at = :updatedAt
        WHERE id = :recurringId
        """,
    )
    protected abstract suspend fun updateScheduleState(
        recurringId: Long,
        nextDueAt: Long,
        completedOccurrences: Int,
        status: RecurringStatus,
        updatedAt: Long,
    )

    @Query(
        """
        UPDATE recurring_rules
        SET auto_pay = :autoPay,
            updated_at = :updatedAt
        WHERE id = :recurringId
        """,
    )
    abstract suspend fun updateAutoPay(
        recurringId: Long,
        autoPay: Boolean,
        updatedAt: Long,
    )

    @Query(
        """
        UPDATE recurring_rules
        SET status = :status,
            next_due_at = :nextDueAt,
            updated_at = :updatedAt
        WHERE id = :recurringId
        """,
    )
    abstract suspend fun updateStatusAndNextDue(
        recurringId: Long,
        status: RecurringStatus,
        nextDueAt: Long,
        updatedAt: Long,
    )

    @Query("DELETE FROM recurring_occurrences WHERE id = :occurrenceId AND recurring_id = :recurringId")
    protected abstract suspend fun deleteOccurrenceById(
        recurringId: Long,
        occurrenceId: Long,
    )

    @Query("DELETE FROM recurring_rules WHERE id = :recurringId")
    abstract suspend fun deleteById(recurringId: Long)

    @Transaction
    open suspend fun recordOccurrenceAndAdvance(
        occurrence: RecurringOccurrenceEntity,
        nextDueAt: Long,
        completedOccurrences: Int,
        nextStatus: RecurringStatus,
        updatedAt: Long,
    ): Long {
        val insertedId = insertOccurrenceIgnore(occurrence)
        if (insertedId == -1L) return -1L
        updateScheduleState(
            recurringId = occurrence.recurringId,
            nextDueAt = nextDueAt,
            completedOccurrences = completedOccurrences,
            status = nextStatus,
            updatedAt = updatedAt,
        )
        return insertedId
    }

    @Transaction
    open suspend fun deleteOccurrenceAndSyncRule(
        recurringId: Long,
        occurrenceId: Long,
        recomputedNextDueAt: Long,
        recomputedCompletedCount: Int,
        recomputedStatus: RecurringStatus,
        updatedAt: Long,
    ): RecurringOccurrenceEntity? {
        val existing = getOccurrenceById(recurringId = recurringId, occurrenceId = occurrenceId)
            ?: return null
        deleteOccurrenceById(recurringId = recurringId, occurrenceId = occurrenceId)
        updateScheduleState(
            recurringId = recurringId,
            nextDueAt = recomputedNextDueAt,
            completedOccurrences = recomputedCompletedCount,
            status = recomputedStatus,
            updatedAt = updatedAt,
        )
        return existing
    }
}
