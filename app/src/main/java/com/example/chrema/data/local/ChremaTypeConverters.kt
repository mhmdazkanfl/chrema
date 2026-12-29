package com.example.chrema.data.local

import androidx.room3.ColumnTypeConverter
import com.example.chrema.data.local.entity.AssetCategory
import com.example.chrema.data.local.entity.AssetLiquidity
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
    fun fromAssetCategory(value: AssetCategory): String = value.name

    @ColumnTypeConverter
    fun toAssetCategory(value: String): AssetCategory =
        runCatching { AssetCategory.valueOf(value) }.getOrDefault(AssetCategory.OTHER)

    @ColumnTypeConverter
    fun fromAssetLiquidity(value: AssetLiquidity): String = value.name

    @ColumnTypeConverter
    fun toAssetLiquidity(value: String): AssetLiquidity =
        runCatching { AssetLiquidity.valueOf(value) }.getOrDefault(AssetLiquidity.ILLIQUID)
}
