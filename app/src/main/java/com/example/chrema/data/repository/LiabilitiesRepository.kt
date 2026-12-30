package com.example.chrema.data.repository

import com.example.chrema.data.local.dao.LiabilityDao
import com.example.chrema.data.local.entity.LiabilityCategory
import com.example.chrema.data.local.entity.LiabilityEntity
import com.example.chrema.data.local.entity.LiabilityEntryEntity
import com.example.chrema.data.local.entity.LiabilityEntryType
import com.example.chrema.data.local.entity.LiabilityType
import com.example.chrema.data.local.model.LiabilityWithEntries
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

interface LiabilitiesRepository {
    fun observeLiabilities(): Flow<List<Liability>>
    fun observeLiability(liabilityId: Long): Flow<Liability?>
    suspend fun getLiability(liabilityId: Long): Liability?

    suspend fun createLiability(
        name: String,
        category: LiabilityCategory,
        type: LiabilityType,
        lender: String,
        currentBalance: BigDecimal,
        originalAmount: BigDecimal?,
        creditLimit: BigDecimal?,
        interestRateApr: BigDecimal?,
        minimumPayment: BigDecimal?,
        dueDayOfMonth: Int?,
        startedAt: Long,
        targetPayoffAt: Long?,
        includeInNetWorth: Boolean,
        note: String,
    ): Long

    suspend fun updateLiability(
        liabilityId: Long,
        name: String,
        category: LiabilityCategory,
        type: LiabilityType,
        lender: String,
        currentBalance: BigDecimal,
        originalAmount: BigDecimal?,
        creditLimit: BigDecimal?,
        interestRateApr: BigDecimal?,
        minimumPayment: BigDecimal?,
        dueDayOfMonth: Int?,
        startedAt: Long,
        targetPayoffAt: Long?,
        includeInNetWorth: Boolean,
        note: String,
    )

    suspend fun recordPayment(
        liabilityId: Long,
        totalAmount: BigDecimal,
        principalAmount: BigDecimal,
        interestAmount: BigDecimal,
        recordedAt: Long,
        accountId: Long?,
        note: String,
    ): Long?

    suspend fun recordBalanceUpdate(
        liabilityId: Long,
        entryType: LiabilityEntryType,
        amount: BigDecimal,
        balanceAfter: BigDecimal,
        recordedAt: Long,
        note: String,
    ): Long?

    suspend fun deleteEntry(liabilityId: Long, entryId: Long)
    suspend fun setIncludeInNetWorth(liabilityId: Long, includeInNetWorth: Boolean)
    suspend fun deleteLiability(liabilityId: Long)
}

class OfflineLiabilitiesRepository(
    private val liabilityDao: LiabilityDao,
    private val transactionsRepository: TransactionsRepository,
) : LiabilitiesRepository {

    override fun observeLiabilities(): Flow<List<Liability>> =
        liabilityDao.observeAllWithEntries().map { rows ->
            rows.map { it.toDomain() }
        }

    override fun observeLiability(liabilityId: Long): Flow<Liability?> =
        liabilityDao.observeWithEntriesById(liabilityId).map { row ->
            row?.toDomain()
        }

    override suspend fun getLiability(liabilityId: Long): Liability? =
        liabilityDao.getWithEntriesById(liabilityId)?.toDomain()

    override suspend fun createLiability(
        name: String,
        category: LiabilityCategory,
        type: LiabilityType,
        lender: String,
        currentBalance: BigDecimal,
        originalAmount: BigDecimal?,
        creditLimit: BigDecimal?,
        interestRateApr: BigDecimal?,
        minimumPayment: BigDecimal?,
        dueDayOfMonth: Int?,
        startedAt: Long,
        targetPayoffAt: Long?,
        includeInNetWorth: Boolean,
        note: String,
    ): Long {
        val now = System.currentTimeMillis()
        val zoneId = ZoneId.systemDefault()
        val startedDate = Instant.ofEpochMilli(startedAt).atZone(zoneId).toLocalDate()
        val today = LocalDate.now(zoneId)
        val effectiveUpdatedAt = if (startedDate.isAfter(today)) startedAt else now
        val sanitizedBalance = currentBalance.coerceAtLeast(BigDecimal.ZERO)
        val sanitizedOriginal = originalAmount?.coerceAtLeast(BigDecimal.ZERO)
        val sanitizedLimit = creditLimit?.coerceAtLeast(BigDecimal.ZERO)

        val entity = LiabilityEntity(
            name = name.trim(),
            category = category,
            type = type,
            lender = lender.trim(),
            currentBalance = sanitizedBalance,
            originalAmount = sanitizedOriginal,
            creditLimit = sanitizedLimit,
            interestRateApr = interestRateApr?.coerceAtLeast(BigDecimal.ZERO),
            minimumPayment = minimumPayment?.coerceAtLeast(BigDecimal.ZERO),
            dueDayOfMonth = dueDayOfMonth?.coerceIn(1, 31),
            startedAt = startedAt,
            targetPayoffAt = targetPayoffAt,
            includeInNetWorth = includeInNetWorth,
            note = note.trim(),
            updatedAt = effectiveUpdatedAt,
            createdAt = now,
        )

        val initialEntries = buildList {
            if ((sanitizedOriginal != null) &&
                (sanitizedOriginal.compareTo(sanitizedBalance) != 0) &&
                startedDate.isBefore(today)
            ) {
                add(
                    LiabilityEntryEntity(
                        liabilityId = 0L,
                        entryType = LiabilityEntryType.INITIAL,
                        amount = sanitizedOriginal,
                        balanceAfter = sanitizedOriginal,
                        recordedAt = startedAt,
                        note = "",
                        createdAt = now - 1L,
                    ),
                )
                add(
                    LiabilityEntryEntity(
                        liabilityId = 0L,
                        entryType = LiabilityEntryType.ADJUSTMENT,
                        amount = sanitizedBalance.subtract(sanitizedOriginal).abs(),
                        balanceAfter = sanitizedBalance,
                        recordedAt = effectiveUpdatedAt,
                        note = "",
                        createdAt = now,
                    ),
                )
            } else {
                val initialRecordedAt = if (startedDate.isBefore(today)) {
                    startedAt
                } else {
                    effectiveUpdatedAt
                }
                add(
                    LiabilityEntryEntity(
                        liabilityId = 0L,
                        entryType = LiabilityEntryType.INITIAL,
                        amount = sanitizedBalance,
                        balanceAfter = sanitizedBalance,
                        recordedAt = initialRecordedAt,
                        note = "",
                        createdAt = now,
                    ),
                )
            }
        }

        return liabilityDao.insertLiabilityWithInitialEntries(
            entity = entity,
            initialEntries = initialEntries,
        )
    }

    override suspend fun updateLiability(
        liabilityId: Long,
        name: String,
        category: LiabilityCategory,
        type: LiabilityType,
        lender: String,
        currentBalance: BigDecimal,
        originalAmount: BigDecimal?,
        creditLimit: BigDecimal?,
        interestRateApr: BigDecimal?,
        minimumPayment: BigDecimal?,
        dueDayOfMonth: Int?,
        startedAt: Long,
        targetPayoffAt: Long?,
        includeInNetWorth: Boolean,
        note: String,
    ) {
        val existing = liabilityDao.getById(liabilityId) ?: return
        val now = System.currentTimeMillis()
        val sanitizedBalance = currentBalance.coerceAtLeast(BigDecimal.ZERO)
        val balanceChanged = existing.currentBalance.compareTo(sanitizedBalance) != 0
        val newEntry = if (balanceChanged) {
            LiabilityEntryEntity(
                liabilityId = liabilityId,
                entryType = LiabilityEntryType.ADJUSTMENT,
                amount = sanitizedBalance.subtract(existing.currentBalance).abs(),
                balanceAfter = sanitizedBalance,
                recordedAt = now,
                note = "",
                createdAt = now,
            )
        } else {
            null
        }

        liabilityDao.updateLiabilityAndOptionallyRecordEntry(
            entity = existing.copy(
                name = name.trim(),
                category = category,
                type = type,
                lender = lender.trim(),
                currentBalance = sanitizedBalance,
                originalAmount = originalAmount?.coerceAtLeast(BigDecimal.ZERO),
                creditLimit = creditLimit?.coerceAtLeast(BigDecimal.ZERO),
                interestRateApr = interestRateApr?.coerceAtLeast(BigDecimal.ZERO),
                minimumPayment = minimumPayment?.coerceAtLeast(BigDecimal.ZERO),
                dueDayOfMonth = dueDayOfMonth?.coerceIn(1, 31),
                startedAt = startedAt,
                targetPayoffAt = targetPayoffAt,
                includeInNetWorth = includeInNetWorth,
                note = note.trim(),
                updatedAt = if (balanceChanged) now else existing.updatedAt,
            ),
            newEntry = newEntry,
        )
    }

    override suspend fun recordPayment(
        liabilityId: Long,
        totalAmount: BigDecimal,
        principalAmount: BigDecimal,
        interestAmount: BigDecimal,
        recordedAt: Long,
        accountId: Long?,
        note: String,
    ): Long? {
        val liability = liabilityDao.getById(liabilityId) ?: return null
        val sanitizedTotal = totalAmount.coerceAtLeast(BigDecimal.ZERO)
        val sanitizedPrincipal = principalAmount.coerceAtLeast(BigDecimal.ZERO)
        val sanitizedInterest = interestAmount.coerceAtLeast(BigDecimal.ZERO)
        val balanceAfter = liability.currentBalance
            .subtract(sanitizedPrincipal)
            .coerceAtLeast(BigDecimal.ZERO)
        val trimmedNote = note.trim()

        val linkedTransactionId = if ((accountId != null) && (sanitizedTotal > BigDecimal.ZERO)) {
            val categoryId = resolvePaymentCategoryId(liability.category)
            transactionsRepository.createTransaction(
                TransactionDraft(
                    type = TransactionType.EXPENSE,
                    amount = sanitizedTotal,
                    title = "${liability.name} payment",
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

        return liabilityDao.recordEntryAndSyncLiability(
            entry = LiabilityEntryEntity(
                liabilityId = liabilityId,
                entryType = LiabilityEntryType.PAYMENT,
                amount = sanitizedTotal,
                principalAmount = sanitizedPrincipal,
                interestAmount = sanitizedInterest,
                balanceAfter = balanceAfter,
                recordedAt = recordedAt,
                accountId = accountId,
                transactionId = linkedTransactionId,
                note = trimmedNote,
                createdAt = System.currentTimeMillis(),
            ),
        )
    }

    override suspend fun recordBalanceUpdate(
        liabilityId: Long,
        entryType: LiabilityEntryType,
        amount: BigDecimal,
        balanceAfter: BigDecimal,
        recordedAt: Long,
        note: String,
    ): Long? {
        liabilityDao.getById(liabilityId) ?: return null
        return liabilityDao.recordEntryAndSyncLiability(
            entry = LiabilityEntryEntity(
                liabilityId = liabilityId,
                entryType = entryType,
                amount = amount.coerceAtLeast(BigDecimal.ZERO),
                balanceAfter = balanceAfter.coerceAtLeast(BigDecimal.ZERO),
                recordedAt = recordedAt,
                note = note.trim(),
                createdAt = System.currentTimeMillis(),
            ),
        )
    }

    override suspend fun deleteEntry(liabilityId: Long, entryId: Long) {
        val deleted = liabilityDao.deleteEntryAndSyncLiability(
            liabilityId = liabilityId,
            entryId = entryId,
        )
        deleted?.transactionId?.let { txId ->
            transactionsRepository.deleteTransaction(txId)
        }
    }

    override suspend fun setIncludeInNetWorth(liabilityId: Long, includeInNetWorth: Boolean) {
        liabilityDao.updateIncludeInNetWorth(
            liabilityId = liabilityId,
            includeInNetWorth = includeInNetWorth,
        )
    }

    override suspend fun deleteLiability(liabilityId: Long) {
        liabilityDao.deleteById(liabilityId)
    }

    private suspend fun resolvePaymentCategoryId(category: LiabilityCategory): Long? {
        val expenseCategories = transactionsRepository.observeCategories()
            .first()
            .filter { it.type == TransactionType.EXPENSE }
        val preferredNames = when (category) {
            LiabilityCategory.MORTGAGE -> listOf("Housing", "Bills & Utilities")
            LiabilityCategory.AUTO_LOAN -> listOf("Transport", "Bills & Utilities")
            LiabilityCategory.STUDENT_LOAN -> listOf("Education", "Bills & Utilities")
            else -> listOf("Bills & Utilities", "Other")
        }
        for (preferred in preferredNames) {
            val match = expenseCategories.firstOrNull { it.name.equals(preferred, ignoreCase = true) }
            if (match != null) return match.id
        }
        return expenseCategories.firstOrNull()?.id
    }
}

private fun LiabilityWithEntries.toDomain(): Liability = Liability(
    id = liability.id,
    name = liability.name,
    category = liability.category,
    type = liability.type,
    lender = liability.lender,
    currentBalance = liability.currentBalance,
    originalAmount = liability.originalAmount,
    creditLimit = liability.creditLimit,
    interestRateApr = liability.interestRateApr,
    minimumPayment = liability.minimumPayment,
    dueDayOfMonth = liability.dueDayOfMonth,
    startedAt = liability.startedAt,
    targetPayoffAt = liability.targetPayoffAt,
    includeInNetWorth = liability.includeInNetWorth,
    note = liability.note,
    updatedAt = liability.updatedAt,
    createdAt = liability.createdAt,
    entries = entries
        .sortedWith(
            compareBy<LiabilityEntryEntity>(
                { it.recordedAt },
                { it.createdAt },
                { it.id },
            ),
        )
        .map { it.toDomain() },
)

private fun LiabilityEntryEntity.toDomain(): LiabilityEntry = LiabilityEntry(
    id = id,
    liabilityId = liabilityId,
    entryType = entryType,
    amount = amount,
    principalAmount = principalAmount,
    interestAmount = interestAmount,
    balanceAfter = balanceAfter,
    recordedAt = recordedAt,
    accountId = accountId,
    transactionId = transactionId,
    note = note,
    createdAt = createdAt,
)
