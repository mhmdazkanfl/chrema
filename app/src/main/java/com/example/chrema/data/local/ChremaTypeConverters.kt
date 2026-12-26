package com.example.chrema.data.local

import androidx.room3.ColumnTypeConverter
import com.example.chrema.data.local.entity.BudgetAccentTone
import com.example.chrema.data.local.entity.BudgetPeriod
import com.example.chrema.data.repository.TransactionType
import java.math.BigDecimal

class ChremaTypeConverters {
    @ColumnTypeConverter
    fun fromBigDecimal(value: BigDecimal): String = value.toPlainString()

    @ColumnTypeConverter
    fun toBigDecimal(value: String): BigDecimal = BigDecimal(value)

    @ColumnTypeConverter
    fun fromTransactionType(value: TransactionType): String = value.name

    @ColumnTypeConverter
    fun toTransactionType(value: String): TransactionType = TransactionType.valueOf(value)

    @ColumnTypeConverter
    fun fromBudgetPeriod(value: BudgetPeriod): String = value.name

    @ColumnTypeConverter
    fun toBudgetPeriod(value: String): BudgetPeriod =
        runCatching { BudgetPeriod.valueOf(value) }.getOrDefault(BudgetPeriod.MONTHLY)

    @ColumnTypeConverter
    fun fromBudgetAccentTone(value: BudgetAccentTone): String = value.name

    @ColumnTypeConverter
    fun toBudgetAccentTone(value: String): BudgetAccentTone = BudgetAccentTone.valueOf(value)
}
