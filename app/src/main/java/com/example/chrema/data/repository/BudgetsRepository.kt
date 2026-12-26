package com.example.chrema.data.repository

import androidx.compose.runtime.Immutable
import com.example.chrema.data.local.dao.BudgetDao
import com.example.chrema.data.local.entity.BudgetAccentTone
import com.example.chrema.data.local.entity.BudgetEntity
import com.example.chrema.data.local.entity.BudgetPeriod
import com.example.chrema.data.local.model.BudgetWithCategories
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.math.BigDecimal
import java.time.LocalDate

@Immutable
data class Budget(
    val id: Long,
    val name: String,
    val amount: BigDecimal,
    val period: BudgetPeriod,
    val resetDay: Int = 1,
    val resetMonth: Int = 1,
    val rolloverEnabled: Boolean,
    val alertThresholdPercent: Int,
    val accentTone: BudgetAccentTone,
    val customAccentColorArgb: Int? = null,
    val note: String,
    val startDate: LocalDate,
    val createdAt: Long,
    val categories: List<TransactionCategory>,
) {
    val isAllExpenses: Boolean
        get() = categories.isEmpty()
}

@Immutable
data class BudgetDraft(
    val name: String,
    val amount: BigDecimal,
    val period: BudgetPeriod,
    val resetDay: Int = 1,
    val resetMonth: Int = 1,
    val rolloverEnabled: Boolean,
    val alertThresholdPercent: Int,
    val accentTone: BudgetAccentTone,
    val customAccentColorArgb: Int? = null,
    val note: String,
    val categoryIds: List<Long>,
    val startDate: LocalDate = LocalDate.now().withDayOfMonth(1),
)

interface BudgetsRepository {
    fun observeBudgets(): Flow<List<Budget>>
    fun observeBudget(budgetId: Long): Flow<Budget?>
    suspend fun getBudget(budgetId: Long): Budget?
    suspend fun createBudget(draft: BudgetDraft): Long
    suspend fun updateBudget(budgetId: Long, draft: BudgetDraft)
    suspend fun updateBudgetAmount(budgetId: Long, amount: BigDecimal)
    suspend fun deleteBudget(budgetId: Long)
}

class OfflineBudgetsRepository(
    private val budgetDao: BudgetDao,
) : BudgetsRepository {

    override fun observeBudgets(): Flow<List<Budget>> =
        budgetDao.observeAllWithCategories().map { rows ->
            rows.map { row -> row.toDomain() }
        }

    override fun observeBudget(budgetId: Long): Flow<Budget?> =
        budgetDao.observeWithCategoriesById(budgetId).map { row ->
            row?.toDomain()
        }

    override suspend fun getBudget(budgetId: Long): Budget? =
        budgetDao.getWithCategoriesById(budgetId)?.toDomain()

    override suspend fun createBudget(draft: BudgetDraft): Long =
        budgetDao.insertWithCategories(
            entity = draft.toEntity(),
            categoryIds = draft.categoryIds,
        )

    override suspend fun updateBudget(
        budgetId: Long,
        draft: BudgetDraft,
    ) {
        val existing = budgetDao.getById(budgetId) ?: return
        budgetDao.updateWithCategories(
            entity = existing.copy(
                name = draft.name.trim(),
                amount = draft.amount.abs(),
                period = draft.period,
                resetDay = sanitizeResetDay(draft.period, draft.resetDay, draft.resetMonth),
                resetMonth = sanitizeResetMonth(draft.period, draft.resetMonth),
                rolloverEnabled = draft.rolloverEnabled,
                alertThresholdPercent = draft.alertThresholdPercent.coerceIn(50, 95),
                accentTone = draft.accentTone,
                customAccentColorArgb = sanitizeCustomAccentColor(
                    tone = draft.accentTone,
                    colorArgb = draft.customAccentColorArgb,
                ),
                note = draft.note.trim(),
            ),
            categoryIds = draft.categoryIds,
        )
    }

    override suspend fun updateBudgetAmount(
        budgetId: Long,
        amount: BigDecimal,
    ) {
        val sanitized = amount.abs()
        if (sanitized <= BigDecimal.ZERO) return
        budgetDao.updateAmount(budgetId = budgetId, amount = sanitized)
    }

    override suspend fun deleteBudget(budgetId: Long) {
        budgetDao.deleteById(budgetId)
    }
}

private fun sanitizeCustomAccentColor(tone: BudgetAccentTone, colorArgb: Int?): Int? =
    if (tone == BudgetAccentTone.CUSTOM) {
        colorArgb?.or(0xFF000000.toInt())
    } else {
        null
    }

private fun sanitizeResetMonth(period: BudgetPeriod, resetMonth: Int): Int =
    if (period == BudgetPeriod.YEARLY) resetMonth.coerceIn(1, 12) else 1

private fun sanitizeResetDay(period: BudgetPeriod, resetDay: Int, resetMonth: Int): Int = when (period) {
    BudgetPeriod.DAILY -> 1
    BudgetPeriod.WEEKLY -> resetDay.coerceIn(1, 7)
    BudgetPeriod.MONTHLY -> resetDay.coerceIn(1, 31)
    BudgetPeriod.YEARLY -> {
        val maxDay = java.time.Month.of(resetMonth.coerceIn(1, 12)).maxLength()
        resetDay.coerceIn(1, maxDay)
    }
}

private fun BudgetDraft.toEntity(): BudgetEntity = BudgetEntity(
    name = name.trim(),
    amount = amount.abs(),
    period = period,
    resetDay = sanitizeResetDay(period, resetDay, resetMonth),
    resetMonth = sanitizeResetMonth(period, resetMonth),
    rolloverEnabled = rolloverEnabled,
    alertThresholdPercent = alertThresholdPercent.coerceIn(50, 95),
    accentTone = accentTone,
    customAccentColorArgb = sanitizeCustomAccentColor(
        tone = accentTone,
        colorArgb = customAccentColorArgb,
    ),
    note = note.trim(),
    startDate = startDate.toEpochDay(),
)

private fun BudgetWithCategories.toDomain(): Budget = Budget(
    id = budget.id,
    name = budget.name,
    amount = budget.amount,
    period = budget.period,
    resetDay = budget.resetDay,
    resetMonth = budget.resetMonth,
    rolloverEnabled = budget.rolloverEnabled,
    alertThresholdPercent = budget.alertThresholdPercent,
    accentTone = budget.accentTone,
    customAccentColorArgb = budget.customAccentColorArgb,
    note = budget.note,
    startDate = LocalDate.ofEpochDay(budget.startDate),
    createdAt = budget.createdAt,
    categories = categories
        .asSequence()
        .sortedBy { (_, name) -> name.lowercase() }
        .map { (id, name, type) ->
            TransactionCategory(
                id = id,
                name = name,
                type = type,
            )
        }
        .toList(),
)
