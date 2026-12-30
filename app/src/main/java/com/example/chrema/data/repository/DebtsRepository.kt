package com.example.chrema.data.repository

import com.example.chrema.data.local.dao.DebtDao
import com.example.chrema.data.local.entity.DebtCategory
import com.example.chrema.data.local.entity.DebtDirection
import com.example.chrema.data.local.entity.DebtEntryEntity
import com.example.chrema.data.local.entity.DebtEntryType
import com.example.chrema.data.local.entity.DebtRecordEntity
import com.example.chrema.data.local.entity.DebtStatus
import com.example.chrema.data.local.model.DebtWithEntries
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.math.BigDecimal

interface DebtsRepository {
    fun observeDebts(): Flow<List<DebtRecord>>
    fun observeDebt(debtId: Long): Flow<DebtRecord?>
    suspend fun getDebt(debtId: Long): DebtRecord?

    suspend fun createDebt(
        direction: DebtDirection,
        counterpartyName: String,
        title: String,
        category: DebtCategory,
        amount: BigDecimal,
        occurredAt: Long,
        dueAt: Long?,
        includeInNetWorth: Boolean,
        accountId: Long?,
        note: String,
    ): Long

    suspend fun updateDebt(
        debtId: Long,
        direction: DebtDirection,
        counterpartyName: String,
        title: String,
        category: DebtCategory,
        remainingAmount: BigDecimal,
        occurredAt: Long,
        dueAt: Long?,
        includeInNetWorth: Boolean,
        note: String,
    )

    suspend fun recordSettlement(
        debtId: Long,
        amount: BigDecimal,
        recordedAt: Long,
        accountId: Long?,
        note: String,
    ): Long?

    suspend fun recordAddition(
        debtId: Long,
        amount: BigDecimal,
        recordedAt: Long,
        accountId: Long?,
        note: String,
    ): Long?

    suspend fun recordBalanceAdjustment(
        debtId: Long,
        newBalance: BigDecimal,
        recordedAt: Long,
        note: String,
    ): Long?

    suspend fun forgiveRemaining(
        debtId: Long,
        recordedAt: Long,
        note: String,
    ): Long?

    suspend fun deleteEntry(debtId: Long, entryId: Long)
    suspend fun setIncludeInNetWorth(debtId: Long, includeInNetWorth: Boolean)
    suspend fun deleteDebt(debtId: Long)
}

class OfflineDebtsRepository(
    private val debtDao: DebtDao,
    private val transactionsRepository: TransactionsRepository,
) : DebtsRepository {

    override fun observeDebts(): Flow<List<DebtRecord>> =
        debtDao.observeAllWithEntries().map { rows ->
            rows.map { it.toDomain() }
        }

    override fun observeDebt(debtId: Long): Flow<DebtRecord?> =
        debtDao.observeWithEntriesById(debtId).map { row ->
            row?.toDomain()
        }

    override suspend fun getDebt(debtId: Long): DebtRecord? =
        debtDao.getWithEntriesById(debtId)?.toDomain()

    override suspend fun createDebt(
        direction: DebtDirection,
        counterpartyName: String,
        title: String,
        category: DebtCategory,
        amount: BigDecimal,
        occurredAt: Long,
        dueAt: Long?,
        includeInNetWorth: Boolean,
        accountId: Long?,
        note: String,
    ): Long {
        val now = System.currentTimeMillis()
        val sanitizedAmount = amount.coerceAtLeast(BigDecimal.ZERO)
        val trimmedCounterparty = counterpartyName.trim()
        val trimmedTitle = title.trim()
        val trimmedNote = note.trim()

        val linkedTransactionId = if ((accountId != null) && (sanitizedAmount > BigDecimal.ZERO)) {
            val txType = when (direction) {
                DebtDirection.RECEIVABLE -> TransactionType.EXPENSE
                DebtDirection.PAYABLE -> TransactionType.INCOME
            }
            val txTitle = when (direction) {
                DebtDirection.RECEIVABLE -> "Lent to $trimmedCounterparty · $trimmedTitle"
                DebtDirection.PAYABLE -> "Borrowed from $trimmedCounterparty · $trimmedTitle"
            }
            val categoryId = resolveTransactionCategoryId(
                transactionType = txType,
                debtCategory = category,
            )
            transactionsRepository.createTransaction(
                TransactionDraft(
                    type = txType,
                    amount = sanitizedAmount,
                    title = txTitle,
                    note = trimmedNote,
                    categoryId = categoryId,
                    accountId = accountId,
                    destinationAccountId = null,
                    occurredAt = occurredAt,
                ),
            )
        } else {
            null
        }

        val initialStatus = if (sanitizedAmount.compareTo(BigDecimal.ZERO) == 0) {
            DebtStatus.SETTLED
        } else {
            DebtStatus.OPEN
        }

        val entity = DebtRecordEntity(
            direction = direction,
            counterpartyName = trimmedCounterparty,
            title = trimmedTitle,
            category = category,
            originalAmount = sanitizedAmount,
            remainingAmount = sanitizedAmount,
            status = initialStatus,
            occurredAt = occurredAt,
            dueAt = dueAt,
            includeInNetWorth = includeInNetWorth,
            note = trimmedNote,
            settledAt = if (initialStatus == DebtStatus.SETTLED) occurredAt else null,
            updatedAt = occurredAt,
            createdAt = now,
        )

        val initialEntry = DebtEntryEntity(
            debtId = 0,
            entryType = DebtEntryType.INITIAL,
            amount = sanitizedAmount,
            balanceAfter = sanitizedAmount,
            recordedAt = occurredAt,
            accountId = accountId,
            transactionId = linkedTransactionId,
            note = trimmedNote,
            createdAt = now,
        )

        return debtDao.insertDebtWithInitialEntry(
            entity = entity,
            initialEntry = initialEntry,
        )
    }

    override suspend fun updateDebt(
        debtId: Long,
        direction: DebtDirection,
        counterpartyName: String,
        title: String,
        category: DebtCategory,
        remainingAmount: BigDecimal,
        occurredAt: Long,
        dueAt: Long?,
        includeInNetWorth: Boolean,
        note: String,
    ) {
        val existing = debtDao.getById(debtId) ?: return
        val now = System.currentTimeMillis()
        val sanitizedRemaining = remainingAmount.coerceAtLeast(BigDecimal.ZERO)
        val balanceChanged = existing.remainingAmount.compareTo(sanitizedRemaining) != 0

        val updatedEntity = existing.copy(
            direction = direction,
            counterpartyName = counterpartyName.trim(),
            title = title.trim(),
            category = category,
            remainingAmount = sanitizedRemaining,
            occurredAt = occurredAt,
            dueAt = dueAt,
            includeInNetWorth = includeInNetWorth,
            note = note.trim(),
            updatedAt = if (balanceChanged) now else existing.updatedAt,
        )

        val adjustmentEntry = if (balanceChanged) {
            DebtEntryEntity(
                debtId = debtId,
                entryType = DebtEntryType.ADJUSTMENT,
                amount = sanitizedRemaining.subtract(existing.remainingAmount).abs(),
                balanceAfter = sanitizedRemaining,
                recordedAt = now,
                note = "",
                createdAt = now,
            )
        } else {
            null
        }

        debtDao.updateDebtAndOptionallyRecordEntry(
            entity = updatedEntity,
            newEntry = adjustmentEntry,
        )
    }

    override suspend fun recordSettlement(
        debtId: Long,
        amount: BigDecimal,
        recordedAt: Long,
        accountId: Long?,
        note: String,
    ): Long? {
        val debt = debtDao.getById(debtId) ?: return null
        val sanitizedAmount = amount.coerceAtLeast(BigDecimal.ZERO)
        if (sanitizedAmount.compareTo(BigDecimal.ZERO) == 0) return null

        val trimmedNote = note.trim()
        val balanceAfter = debt.remainingAmount
            .subtract(sanitizedAmount)
            .coerceAtLeast(BigDecimal.ZERO)

        val linkedTransactionId = if (accountId != null) {
            val txType = when (debt.direction) {
                DebtDirection.RECEIVABLE -> TransactionType.INCOME
                DebtDirection.PAYABLE -> TransactionType.EXPENSE
            }
            val txTitle = when (debt.direction) {
                DebtDirection.RECEIVABLE -> "${debt.counterpartyName} repaid · ${debt.title}"
                DebtDirection.PAYABLE -> "Repaid ${debt.counterpartyName} · ${debt.title}"
            }
            val categoryId = resolveTransactionCategoryId(
                transactionType = txType,
                debtCategory = debt.category,
            )
            transactionsRepository.createTransaction(
                TransactionDraft(
                    type = txType,
                    amount = sanitizedAmount,
                    title = txTitle,
                    note = trimmedNote,
                    categoryId = categoryId,
                    accountId = accountId,
                    destinationAccountId = null,
                    occurredAt = recordedAt,
                ),
            )
        } else {
            null
        }

        return debtDao.recordEntryAndSyncDebt(
            entry = DebtEntryEntity(
                debtId = debtId,
                entryType = DebtEntryType.SETTLEMENT,
                amount = sanitizedAmount,
                balanceAfter = balanceAfter,
                recordedAt = recordedAt,
                accountId = accountId,
                transactionId = linkedTransactionId,
                note = trimmedNote,
                createdAt = System.currentTimeMillis(),
            ),
        )
    }

    override suspend fun recordAddition(
        debtId: Long,
        amount: BigDecimal,
        recordedAt: Long,
        accountId: Long?,
        note: String,
    ): Long? {
        val debt = debtDao.getById(debtId) ?: return null
        val sanitizedAmount = amount.coerceAtLeast(BigDecimal.ZERO)
        if (sanitizedAmount.compareTo(BigDecimal.ZERO) == 0) return null

        val trimmedNote = note.trim()
        val balanceAfter = debt.remainingAmount.add(sanitizedAmount)

        val linkedTransactionId = if (accountId != null) {
            val txType = when (debt.direction) {
                DebtDirection.RECEIVABLE -> TransactionType.EXPENSE
                DebtDirection.PAYABLE -> TransactionType.INCOME
            }
            val txTitle = when (debt.direction) {
                DebtDirection.RECEIVABLE -> "Added to ${debt.counterpartyName} · ${debt.title}"
                DebtDirection.PAYABLE -> "Borrowed more from ${debt.counterpartyName} · ${debt.title}"
            }
            val categoryId = resolveTransactionCategoryId(
                transactionType = txType,
                debtCategory = debt.category,
            )
            transactionsRepository.createTransaction(
                TransactionDraft(
                    type = txType,
                    amount = sanitizedAmount,
                    title = txTitle,
                    note = trimmedNote,
                    categoryId = categoryId,
                    accountId = accountId,
                    destinationAccountId = null,
                    occurredAt = recordedAt,
                ),
            )
        } else {
            null
        }

        return debtDao.recordEntryAndSyncDebt(
            entry = DebtEntryEntity(
                debtId = debtId,
                entryType = DebtEntryType.ADDITION,
                amount = sanitizedAmount,
                balanceAfter = balanceAfter,
                recordedAt = recordedAt,
                accountId = accountId,
                transactionId = linkedTransactionId,
                note = trimmedNote,
                createdAt = System.currentTimeMillis(),
            ),
        )
    }

    override suspend fun recordBalanceAdjustment(
        debtId: Long,
        newBalance: BigDecimal,
        recordedAt: Long,
        note: String,
    ): Long? {
        val debt = debtDao.getById(debtId) ?: return null
        val sanitizedBalance = newBalance.coerceAtLeast(BigDecimal.ZERO)
        val delta = sanitizedBalance.subtract(debt.remainingAmount).abs()

        return debtDao.recordEntryAndSyncDebt(
            entry = DebtEntryEntity(
                debtId = debtId,
                entryType = DebtEntryType.ADJUSTMENT,
                amount = delta,
                balanceAfter = sanitizedBalance,
                recordedAt = recordedAt,
                note = note.trim(),
                createdAt = System.currentTimeMillis(),
            ),
        )
    }

    override suspend fun forgiveRemaining(
        debtId: Long,
        recordedAt: Long,
        note: String,
    ): Long? {
        val debt = debtDao.getById(debtId) ?: return null
        if (debt.remainingAmount.compareTo(BigDecimal.ZERO) <= 0) return null

        return debtDao.recordEntryAndSyncDebt(
            entry = DebtEntryEntity(
                debtId = debtId,
                entryType = DebtEntryType.FORGIVEN,
                amount = debt.remainingAmount,
                balanceAfter = BigDecimal.ZERO,
                recordedAt = recordedAt,
                note = note.trim(),
                createdAt = System.currentTimeMillis(),
            ),
        )
    }

    override suspend fun deleteEntry(debtId: Long, entryId: Long) {
        val deleted = debtDao.deleteEntryAndSyncDebt(
            debtId = debtId,
            entryId = entryId,
        )
        deleted?.transactionId?.let { txId ->
            transactionsRepository.deleteTransaction(txId)
        }
    }

    override suspend fun setIncludeInNetWorth(debtId: Long, includeInNetWorth: Boolean) {
        debtDao.updateIncludeInNetWorth(
            debtId = debtId,
            includeInNetWorth = includeInNetWorth,
        )
    }

    override suspend fun deleteDebt(debtId: Long) {
        debtDao.deleteById(debtId)
    }

    private suspend fun resolveTransactionCategoryId(
        transactionType: TransactionType,
        debtCategory: DebtCategory,
    ): Long? {
        val categories = transactionsRepository.observeCategories()
            .first()
            .filter { it.type == transactionType }
        val preferredNames = when (transactionType) {
            TransactionType.INCOME -> when (debtCategory) {
                DebtCategory.WORK_REIMBURSEMENT -> listOf("Refund", "Business", "Other")
                DebtCategory.BUSINESS -> listOf("Business", "Refund", "Other")
                else -> listOf("Refund", "Other")
            }
            TransactionType.EXPENSE -> when (debtCategory) {
                DebtCategory.RENT_DEPOSIT -> listOf("Housing", "Bills & Utilities", "Other")
                DebtCategory.SHARED_EXPENSE -> listOf("Food & Dining", "Other")
                else -> listOf("Other", "Bills & Utilities")
            }
            TransactionType.TRANSFER -> emptyList()
        }
        for (preferred in preferredNames) {
            val match = categories.firstOrNull { it.name.equals(preferred, ignoreCase = true) }
            if (match != null) return match.id
        }
        return categories.firstOrNull()?.id
    }
}

private fun DebtWithEntries.toDomain(): DebtRecord = DebtRecord(
    id = debt.id,
    direction = debt.direction,
    counterpartyName = debt.counterpartyName,
    title = debt.title,
    category = debt.category,
    originalAmount = debt.originalAmount,
    remainingAmount = debt.remainingAmount,
    status = debt.status,
    occurredAt = debt.occurredAt,
    dueAt = debt.dueAt,
    includeInNetWorth = debt.includeInNetWorth,
    note = debt.note,
    settledAt = debt.settledAt,
    updatedAt = debt.updatedAt,
    createdAt = debt.createdAt,
    entries = entries
        .sortedWith(
            compareBy<DebtEntryEntity>(
                { it.recordedAt },
                { it.createdAt },
                { it.id },
            ),
        )
        .map { it.toDomain() },
)

private fun DebtEntryEntity.toDomain(): DebtEntry = DebtEntry(
    id = id,
    debtId = debtId,
    entryType = entryType,
    amount = amount,
    balanceAfter = balanceAfter,
    recordedAt = recordedAt,
    accountId = accountId,
    transactionId = transactionId,
    note = note,
    createdAt = createdAt,
)
