package com.example.chrema.data.repository

import com.example.chrema.data.local.dao.RecurringDao
import com.example.chrema.data.local.entity.AccountEntity
import com.example.chrema.data.local.entity.RecurringKind
import com.example.chrema.data.local.entity.RecurringOccurrenceAction
import com.example.chrema.data.local.entity.RecurringOccurrenceEntity
import com.example.chrema.data.local.entity.RecurringRuleEntity
import com.example.chrema.data.local.entity.RecurringStatus
import com.example.chrema.data.local.entity.TransactionCategoryEntity
import com.example.chrema.data.local.model.RecurringRuleWithDetails
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

private const val MAX_AUTOPAY_CATCHUP_CYCLES = 24

interface RecurringRepository {
    fun observeRecurringRules(): Flow<List<RecurringRule>>
    fun observeRecurringRule(recurringId: Long): Flow<RecurringRule?>
    suspend fun getRecurringRule(recurringId: Long): RecurringRule?

    suspend fun createRecurringRule(draft: RecurringRuleDraft): Long
    suspend fun updateRecurringRule(recurringId: Long, draft: RecurringRuleDraft)

    suspend fun recordOccurrence(
        recurringId: Long,
        amount: BigDecimal,
        processedDate: LocalDate,
        accountId: Long?,
        destinationAccountId: Long?,
        note: String,
    ): Long?

    suspend fun skipNextOccurrence(
        recurringId: Long,
        note: String = "",
    ): Long?

    suspend fun deleteOccurrence(
        recurringId: Long,
        occurrenceId: Long,
    )

    suspend fun pauseRecurringRule(recurringId: Long)
    suspend fun resumeRecurringRule(recurringId: Long)
    suspend fun setAutoPay(recurringId: Long, enabled: Boolean)
    suspend fun deleteRecurringRule(recurringId: Long)
    suspend fun processDueAutoPay(today: LocalDate = LocalDate.now()): Int
}

class OfflineRecurringRepository(
    private val recurringDao: RecurringDao,
    private val transactionsRepository: TransactionsRepository,
) : RecurringRepository {

    override fun observeRecurringRules(): Flow<List<RecurringRule>> =
        recurringDao.observeAllWithDetails()
            .map { rows -> rows.map { it.toDomain() } }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)

    override fun observeRecurringRule(recurringId: Long): Flow<RecurringRule?> =
        recurringDao.observeWithDetailsById(recurringId)
            .map { row -> row?.toDomain() }
            .distinctUntilChanged()
            .flowOn(Dispatchers.Default)

    override suspend fun getRecurringRule(recurringId: Long): RecurringRule? =
        recurringDao.getWithDetailsById(recurringId)?.toDomain()

    override suspend fun createRecurringRule(draft: RecurringRuleDraft): Long {
        val now = System.currentTimeMillis()
        val zoneId = ZoneId.systemDefault()
        val sanitizedCategoryId = if (draft.kind == RecurringKind.TRANSFER) null else draft.categoryId
        val sanitizedDestinationId = if (draft.kind == RecurringKind.TRANSFER) {
            draft.destinationAccountId
        } else {
            null
        }
        val effectiveAutoPay = draft.autoPay && !draft.isVariableAmount && hasValidAccountsForAutoPay(
            kind = draft.kind,
            accountId = draft.accountId,
            destinationAccountId = sanitizedDestinationId,
        )

        return recurringDao.insertRule(
            RecurringRuleEntity(
                kind = draft.kind,
                title = draft.title.trim(),
                amount = draft.amount.abs(),
                isVariableAmount = draft.isVariableAmount,
                frequencyUnit = draft.frequencyUnit,
                intervalCount = draft.intervalCount.coerceAtLeast(1),
                anchorDayOfMonth = draft.anchorDayOfMonth,
                startAt = draft.startDate.toStartOfDayEpochMillis(zoneId),
                nextDueAt = draft.nextDueDate.toStartOfDayEpochMillis(zoneId),
                endAt = draft.endDate?.toStartOfDayEpochMillis(zoneId),
                totalOccurrences = draft.totalOccurrences?.takeIf { it > 0 },
                completedOccurrences = 0,
                accountId = draft.accountId,
                destinationAccountId = sanitizedDestinationId,
                categoryId = sanitizedCategoryId,
                autoPay = effectiveAutoPay,
                status = RecurringStatus.ACTIVE,
                note = draft.note.trim(),
                updatedAt = now,
                createdAt = now,
            ),
        )
    }

    override suspend fun updateRecurringRule(
        recurringId: Long,
        draft: RecurringRuleDraft,
    ) {
        val existing = recurringDao.getById(recurringId) ?: return
        val now = System.currentTimeMillis()
        val zoneId = ZoneId.systemDefault()
        val sanitizedCategoryId = if (draft.kind == RecurringKind.TRANSFER) null else draft.categoryId
        val sanitizedDestinationId = if (draft.kind == RecurringKind.TRANSFER) {
            draft.destinationAccountId
        } else {
            null
        }
        val effectiveAutoPay = draft.autoPay && !draft.isVariableAmount && hasValidAccountsForAutoPay(
            kind = draft.kind,
            accountId = draft.accountId,
            destinationAccountId = sanitizedDestinationId,
        )
        val totalOccurrences = draft.totalOccurrences?.takeIf { it > 0 }
        val resolvedStatus = when {
            existing.status == RecurringStatus.PAUSED -> RecurringStatus.PAUSED
            shouldCompleteSchedule(
                nextDueDate = draft.nextDueDate,
                completedCount = existing.completedOccurrences,
                endDate = draft.endDate,
                totalOccurrences = totalOccurrences,
            ) -> RecurringStatus.COMPLETED
            else -> RecurringStatus.ACTIVE
        }

        recurringDao.updateRule(
            existing.copy(
                kind = draft.kind,
                title = draft.title.trim(),
                amount = draft.amount.abs(),
                isVariableAmount = draft.isVariableAmount,
                frequencyUnit = draft.frequencyUnit,
                intervalCount = draft.intervalCount.coerceAtLeast(1),
                anchorDayOfMonth = draft.anchorDayOfMonth,
                startAt = draft.startDate.toStartOfDayEpochMillis(zoneId),
                nextDueAt = draft.nextDueDate.toStartOfDayEpochMillis(zoneId),
                endAt = draft.endDate?.toStartOfDayEpochMillis(zoneId),
                totalOccurrences = totalOccurrences,
                accountId = draft.accountId,
                destinationAccountId = sanitizedDestinationId,
                categoryId = sanitizedCategoryId,
                autoPay = effectiveAutoPay,
                status = resolvedStatus,
                note = draft.note.trim(),
                updatedAt = now,
            ),
        )
    }

    override suspend fun recordOccurrence(
        recurringId: Long,
        amount: BigDecimal,
        processedDate: LocalDate,
        accountId: Long?,
        destinationAccountId: Long?,
        note: String,
    ): Long? {
        val rule = recurringDao.getById(recurringId) ?: return null
        if (rule.status == RecurringStatus.COMPLETED) return null

        val sanitizedAmount = amount.abs()
        val zoneId = ZoneId.systemDefault()
        val scheduledDate = Instant.ofEpochMilli(rule.nextDueAt).atZone(zoneId).toLocalDate()
        val scheduledAt = rule.nextDueAt
        val processedAt = processedDate.toStartOfDayEpochMillis(zoneId)
        val trimmedNote = note.trim()

        if (recurringDao.countOccurrenceForCycle(recurringId, scheduledAt) > 0) {
            return null
        }

        val resolvedDestId = if (rule.kind == RecurringKind.TRANSFER) destinationAccountId else null
        val linkedTransactionId = createLinkedTransactionIfEligible(
            rule = rule,
            amount = sanitizedAmount,
            accountId = accountId,
            destinationAccountId = resolvedDestId,
            occurredAt = processedAt,
            note = trimmedNote.ifEmpty { rule.note },
        )

        val nextDue = advanceScheduledDate(
            current = scheduledDate,
            unit = rule.frequencyUnit,
            intervalCount = rule.intervalCount,
            anchorDayOfMonth = rule.anchorDayOfMonth,
        )
        val nextCompletedCount = rule.completedOccurrences + 1
        val endDate = rule.endAt?.let { Instant.ofEpochMilli(it).atZone(zoneId).toLocalDate() }
        val nextStatus = if (
            shouldCompleteSchedule(
                nextDueDate = nextDue,
                completedCount = nextCompletedCount,
                endDate = endDate,
                totalOccurrences = rule.totalOccurrences,
            )
        ) {
            RecurringStatus.COMPLETED
        } else {
            rule.status
        }

        val now = System.currentTimeMillis()
        val insertedId = recurringDao.recordOccurrenceAndAdvance(
            occurrence = RecurringOccurrenceEntity(
                recurringId = recurringId,
                action = RecurringOccurrenceAction.PAID,
                scheduledAt = scheduledAt,
                processedAt = processedAt,
                amount = sanitizedAmount,
                accountId = accountId,
                destinationAccountId = resolvedDestId,
                transactionId = linkedTransactionId,
                note = trimmedNote,
                createdAt = now,
            ),
            nextDueAt = nextDue.toStartOfDayEpochMillis(zoneId),
            completedOccurrences = nextCompletedCount,
            nextStatus = nextStatus,
            updatedAt = now,
        )
        if (insertedId == -1L) {
            linkedTransactionId?.let { txId ->
                transactionsRepository.deleteTransaction(txId)
            }
            return null
        }
        return insertedId
    }

    override suspend fun skipNextOccurrence(
        recurringId: Long,
        note: String,
    ): Long? {
        val rule = recurringDao.getById(recurringId) ?: return null
        if (rule.status != RecurringStatus.ACTIVE) return null

        val zoneId = ZoneId.systemDefault()
        val scheduledDate = Instant.ofEpochMilli(rule.nextDueAt).atZone(zoneId).toLocalDate()
        val nextDue = advanceScheduledDate(
            current = scheduledDate,
            unit = rule.frequencyUnit,
            intervalCount = rule.intervalCount,
            anchorDayOfMonth = rule.anchorDayOfMonth,
        )
        val nextCompletedCount = rule.completedOccurrences + 1
        val endDate = rule.endAt?.let { Instant.ofEpochMilli(it).atZone(zoneId).toLocalDate() }
        val nextStatus = if (
            shouldCompleteSchedule(
                nextDueDate = nextDue,
                completedCount = nextCompletedCount,
                endDate = endDate,
                totalOccurrences = rule.totalOccurrences,
            )
        ) {
            RecurringStatus.COMPLETED
        } else {
            RecurringStatus.ACTIVE
        }
        val now = System.currentTimeMillis()
        val insertedId = recurringDao.recordOccurrenceAndAdvance(
            occurrence = RecurringOccurrenceEntity(
                recurringId = recurringId,
                action = RecurringOccurrenceAction.SKIPPED,
                scheduledAt = rule.nextDueAt,
                processedAt = LocalDate.now(zoneId).toStartOfDayEpochMillis(zoneId),
                amount = BigDecimal.ZERO,
                accountId = null,
                destinationAccountId = null,
                transactionId = null,
                note = note.trim(),
                createdAt = now,
            ),
            nextDueAt = nextDue.toStartOfDayEpochMillis(zoneId),
            completedOccurrences = nextCompletedCount,
            nextStatus = nextStatus,
            updatedAt = now,
        )
        return insertedId.takeIf { it != -1L }
    }

    override suspend fun deleteOccurrence(
        recurringId: Long,
        occurrenceId: Long,
    ) {
        val rule = recurringDao.getById(recurringId) ?: return
        val existingOccurrences = recurringDao.getOccurrencesForRule(recurringId)
        val target = existingOccurrences.firstOrNull { it.id == occurrenceId } ?: return
        val remaining = existingOccurrences.filterNot { it.id == occurrenceId }
        val zoneId = ZoneId.systemDefault()

        val recomputedNextDueAt = if (remaining.isEmpty()) {
            rule.startAt
        } else {
            val latestRemaining = remaining.maxBy { it.scheduledAt }
            if (target.scheduledAt >= latestRemaining.scheduledAt) {
                target.scheduledAt
            } else {
                rule.nextDueAt
            }
        }

        val recomputedNextDueDate = Instant.ofEpochMilli(recomputedNextDueAt)
            .atZone(zoneId)
            .toLocalDate()
        val endDate = rule.endAt?.let { Instant.ofEpochMilli(it).atZone(zoneId).toLocalDate() }
        val recomputedCompleted = remaining.size
        val recomputedStatus = when {
            rule.status == RecurringStatus.PAUSED -> RecurringStatus.PAUSED
            shouldCompleteSchedule(
                nextDueDate = recomputedNextDueDate,
                completedCount = recomputedCompleted,
                endDate = endDate,
                totalOccurrences = rule.totalOccurrences,
            ) -> RecurringStatus.COMPLETED
            else -> RecurringStatus.ACTIVE
        }

        val deleted = recurringDao.deleteOccurrenceAndSyncRule(
            recurringId = recurringId,
            occurrenceId = occurrenceId,
            recomputedNextDueAt = recomputedNextDueAt,
            recomputedCompletedCount = recomputedCompleted,
            recomputedStatus = recomputedStatus,
            updatedAt = System.currentTimeMillis(),
        )
        deleted?.transactionId?.let { txId ->
            transactionsRepository.deleteTransaction(txId)
        }
    }

    override suspend fun pauseRecurringRule(recurringId: Long) {
        val rule = recurringDao.getById(recurringId) ?: return
        if (rule.status != RecurringStatus.ACTIVE) return
        recurringDao.updateStatusAndNextDue(
            recurringId = recurringId,
            status = RecurringStatus.PAUSED,
            nextDueAt = rule.nextDueAt,
            updatedAt = System.currentTimeMillis(),
        )
    }

    override suspend fun resumeRecurringRule(recurringId: Long) {
        val rule = recurringDao.getById(recurringId) ?: return
        if (rule.status != RecurringStatus.PAUSED) return
        val zoneId = ZoneId.systemDefault()
        val today = LocalDate.now(zoneId)
        val currentNextDue = Instant.ofEpochMilli(rule.nextDueAt).atZone(zoneId).toLocalDate()
        val endDate = rule.endAt?.let { Instant.ofEpochMilli(it).atZone(zoneId).toLocalDate() }
        val resumedDue = computeNextDueAfterResume(
            currentNextDue = currentNextDue,
            today = today,
            unit = rule.frequencyUnit,
            intervalCount = rule.intervalCount,
            anchorDayOfMonth = rule.anchorDayOfMonth,
            endDate = endDate,
        )
        val nextStatus = if (
            shouldCompleteSchedule(
                nextDueDate = resumedDue,
                completedCount = rule.completedOccurrences,
                endDate = endDate,
                totalOccurrences = rule.totalOccurrences,
            )
        ) {
            RecurringStatus.COMPLETED
        } else {
            RecurringStatus.ACTIVE
        }
        recurringDao.updateStatusAndNextDue(
            recurringId = recurringId,
            status = nextStatus,
            nextDueAt = resumedDue.toStartOfDayEpochMillis(zoneId),
            updatedAt = System.currentTimeMillis(),
        )
    }

    override suspend fun setAutoPay(recurringId: Long, enabled: Boolean) {
        val rule = recurringDao.getById(recurringId) ?: return
        val resolved = enabled && !rule.isVariableAmount && hasValidAccountsForAutoPay(
            kind = rule.kind,
            accountId = rule.accountId,
            destinationAccountId = rule.destinationAccountId,
        )
        recurringDao.updateAutoPay(
            recurringId = recurringId,
            autoPay = resolved,
            updatedAt = System.currentTimeMillis(),
        )
    }

    override suspend fun deleteRecurringRule(recurringId: Long) {
        recurringDao.deleteById(recurringId)
    }

    override suspend fun processDueAutoPay(today: LocalDate): Int {
        val zoneId = ZoneId.systemDefault()
        val rules = recurringDao.getActiveAutoPayRules()
        var postedCount = 0

        for (initialRule in rules) {
            if (!hasValidAccountsForAutoPay(
                    kind = initialRule.kind,
                    accountId = initialRule.accountId,
                    destinationAccountId = initialRule.destinationAccountId,
                )
            ) {
                continue
            }

            var dueDate = Instant.ofEpochMilli(initialRule.nextDueAt).atZone(zoneId).toLocalDate()
            val endDate = initialRule.endAt?.let { Instant.ofEpochMilli(it).atZone(zoneId).toLocalDate() }
            var completedCount = initialRule.completedOccurrences
            var cyclesProcessed = 0

            while (!dueDate.isAfter(today) && (cyclesProcessed < MAX_AUTOPAY_CATCHUP_CYCLES)) {
                if ((endDate != null) && dueDate.isAfter(endDate)) break
                if ((initialRule.totalOccurrences != null) && (completedCount >= initialRule.totalOccurrences)) {
                    break
                }

                val scheduledAt = dueDate.toStartOfDayEpochMillis(zoneId)
                if (recurringDao.countOccurrenceForCycle(initialRule.id, scheduledAt) > 0) {
                    dueDate = advanceScheduledDate(
                        current = dueDate,
                        unit = initialRule.frequencyUnit,
                        intervalCount = initialRule.intervalCount,
                        anchorDayOfMonth = initialRule.anchorDayOfMonth,
                    )
                    cyclesProcessed++
                    continue
                }

                val linkedTxId = createLinkedTransactionIfEligible(
                    rule = initialRule,
                    amount = initialRule.amount.abs(),
                    accountId = initialRule.accountId,
                    destinationAccountId = initialRule.destinationAccountId,
                    occurredAt = scheduledAt,
                    note = initialRule.note,
                )

                val nextDue = advanceScheduledDate(
                    current = dueDate,
                    unit = initialRule.frequencyUnit,
                    intervalCount = initialRule.intervalCount,
                    anchorDayOfMonth = initialRule.anchorDayOfMonth,
                )
                completedCount++
                val nextStatus = if (
                    shouldCompleteSchedule(
                        nextDueDate = nextDue,
                        completedCount = completedCount,
                        endDate = endDate,
                        totalOccurrences = initialRule.totalOccurrences,
                    )
                ) {
                    RecurringStatus.COMPLETED
                } else {
                    RecurringStatus.ACTIVE
                }

                val now = System.currentTimeMillis()
                val insertedId = recurringDao.recordOccurrenceAndAdvance(
                    occurrence = RecurringOccurrenceEntity(
                        recurringId = initialRule.id,
                        action = RecurringOccurrenceAction.AUTO_POSTED,
                        scheduledAt = scheduledAt,
                        processedAt = scheduledAt,
                        amount = initialRule.amount.abs(),
                        accountId = initialRule.accountId,
                        destinationAccountId = initialRule.destinationAccountId,
                        transactionId = linkedTxId,
                        note = initialRule.note,
                        createdAt = now,
                    ),
                    nextDueAt = nextDue.toStartOfDayEpochMillis(zoneId),
                    completedOccurrences = completedCount,
                    nextStatus = nextStatus,
                    updatedAt = now,
                )
                if (insertedId == -1L) {
                    linkedTxId?.let { txId ->
                        transactionsRepository.deleteTransaction(txId)
                    }
                    break
                }

                postedCount++
                cyclesProcessed++
                dueDate = nextDue
                if (nextStatus == RecurringStatus.COMPLETED) break
            }
        }

        return postedCount
    }

    private suspend fun createLinkedTransactionIfEligible(
        rule: RecurringRuleEntity,
        amount: BigDecimal,
        accountId: Long?,
        destinationAccountId: Long?,
        occurredAt: Long,
        note: String,
    ): Long? {
        if (amount.compareTo(BigDecimal.ZERO) <= 0) return null
        if (accountId == null) return null
        if ((rule.kind == RecurringKind.TRANSFER) &&
            ((destinationAccountId == null) || (destinationAccountId == accountId))
        ) {
            return null
        }

        return transactionsRepository.createTransaction(
            TransactionDraft(
                type = rule.kind.transactionType,
                amount = amount,
                title = rule.title,
                note = note,
                categoryId = if (rule.kind == RecurringKind.TRANSFER) null else rule.categoryId,
                accountId = accountId,
                destinationAccountId = if (rule.kind == RecurringKind.TRANSFER) {
                    destinationAccountId
                } else {
                    null
                },
                occurredAt = occurredAt,
            ),
        )
    }

    private fun hasValidAccountsForAutoPay(
        kind: RecurringKind,
        accountId: Long?,
        destinationAccountId: Long?,
    ): Boolean = when (kind) {
        RecurringKind.TRANSFER ->
            (accountId != null) && (destinationAccountId != null) && (accountId != destinationAccountId)
        RecurringKind.BILL, RecurringKind.SUBSCRIPTION, RecurringKind.INCOME ->
            accountId != null
    }
}

private fun RecurringRuleWithDetails.toDomain(): RecurringRule = RecurringRule(
    id = rule.id,
    kind = rule.kind,
    title = rule.title,
    amount = rule.amount,
    isVariableAmount = rule.isVariableAmount,
    frequencyUnit = rule.frequencyUnit,
    intervalCount = rule.intervalCount,
    anchorDayOfMonth = rule.anchorDayOfMonth,
    startAt = rule.startAt,
    nextDueAt = rule.nextDueAt,
    endAt = rule.endAt,
    totalOccurrences = rule.totalOccurrences,
    completedOccurrences = rule.completedOccurrences,
    account = account?.toAccountRef(),
    destinationAccount = destinationAccount?.toAccountRef(),
    category = category?.toCategoryDomain(),
    autoPay = rule.autoPay,
    status = rule.status,
    note = rule.note,
    updatedAt = rule.updatedAt,
    createdAt = rule.createdAt,
    occurrences = occurrences
        .sortedWith(
            compareByDescending<RecurringOccurrenceEntity> { it.processedAt }
                .thenByDescending { it.scheduledAt }
                .thenByDescending { it.id },
        )
        .map { it.toDomain() },
)

private fun RecurringOccurrenceEntity.toDomain(): RecurringOccurrence = RecurringOccurrence(
    id = id,
    recurringId = recurringId,
    action = action,
    scheduledAt = scheduledAt,
    processedAt = processedAt,
    amount = amount,
    accountId = accountId,
    destinationAccountId = destinationAccountId,
    transactionId = transactionId,
    note = note,
    createdAt = createdAt,
)

private fun AccountEntity.toAccountRef(): TransactionAccountRef = TransactionAccountRef(
    id = id,
    name = name,
)

private fun TransactionCategoryEntity.toCategoryDomain(): TransactionCategory = TransactionCategory(
    id = id,
    name = name,
    type = type,
)
