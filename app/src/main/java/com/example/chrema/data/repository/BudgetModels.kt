package com.example.chrema.data.repository

import androidx.compose.runtime.Immutable
import com.example.chrema.data.local.entity.BudgetPeriod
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
    val note: String,
    val categoryIds: List<Long>,
    val startDate: LocalDate = LocalDate.now().withDayOfMonth(1),
)
