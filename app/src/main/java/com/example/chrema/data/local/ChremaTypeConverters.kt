package com.example.chrema.data.local

import androidx.room3.ColumnTypeConverter
import com.example.chrema.data.local.entity.AssetCategory
import com.example.chrema.data.local.entity.AssetLiquidity
import com.example.chrema.data.local.entity.BudgetPeriod
import com.example.chrema.data.local.entity.DebtCategory
import com.example.chrema.data.local.entity.DebtDirection
import com.example.chrema.data.local.entity.DebtEntryType
import com.example.chrema.data.local.entity.DebtStatus
import com.example.chrema.data.local.entity.LiabilityCategory
import com.example.chrema.data.local.entity.LiabilityEntryType
import com.example.chrema.data.local.entity.LiabilityType
import com.example.chrema.data.local.entity.RecurringFrequencyUnit
import com.example.chrema.data.local.entity.RecurringKind
import com.example.chrema.data.local.entity.RecurringOccurrenceAction
import com.example.chrema.data.local.entity.RecurringStatus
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

    @ColumnTypeConverter
    fun fromLiabilityCategory(value: LiabilityCategory): String = value.name

    @ColumnTypeConverter
    fun toLiabilityCategory(value: String): LiabilityCategory =
        runCatching { LiabilityCategory.valueOf(value) }.getOrDefault(LiabilityCategory.OTHER)

    @ColumnTypeConverter
    fun fromLiabilityType(value: LiabilityType): String = value.name

    @ColumnTypeConverter
    fun toLiabilityType(value: String): LiabilityType =
        runCatching { LiabilityType.valueOf(value) }.getOrDefault(LiabilityType.INSTALLMENT)

    @ColumnTypeConverter
    fun fromLiabilityEntryType(value: LiabilityEntryType): String = value.name

    @ColumnTypeConverter
    fun toLiabilityEntryType(value: String): LiabilityEntryType =
        runCatching { LiabilityEntryType.valueOf(value) }.getOrDefault(LiabilityEntryType.ADJUSTMENT)

    @ColumnTypeConverter
    fun fromDebtDirection(value: DebtDirection): String = value.name

    @ColumnTypeConverter
    fun toDebtDirection(value: String): DebtDirection =
        runCatching { DebtDirection.valueOf(value) }.getOrDefault(DebtDirection.RECEIVABLE)

    @ColumnTypeConverter
    fun fromDebtCategory(value: DebtCategory): String = value.name

    @ColumnTypeConverter
    fun toDebtCategory(value: String): DebtCategory =
        runCatching { DebtCategory.valueOf(value) }.getOrDefault(DebtCategory.OTHER)

    @ColumnTypeConverter
    fun fromDebtStatus(value: DebtStatus): String = value.name

    @ColumnTypeConverter
    fun toDebtStatus(value: String): DebtStatus =
        runCatching { DebtStatus.valueOf(value) }.getOrDefault(DebtStatus.OPEN)

    @ColumnTypeConverter
    fun fromDebtEntryType(value: DebtEntryType): String = value.name

    @ColumnTypeConverter
    fun toDebtEntryType(value: String): DebtEntryType =
        runCatching { DebtEntryType.valueOf(value) }.getOrDefault(DebtEntryType.ADJUSTMENT)

    @ColumnTypeConverter
    fun fromRecurringKind(value: RecurringKind): String = value.name

    @ColumnTypeConverter
    fun toRecurringKind(value: String): RecurringKind =
        runCatching { RecurringKind.valueOf(value) }.getOrDefault(RecurringKind.BILL)

    @ColumnTypeConverter
    fun fromRecurringFrequencyUnit(value: RecurringFrequencyUnit): String = value.name

    @ColumnTypeConverter
    fun toRecurringFrequencyUnit(value: String): RecurringFrequencyUnit =
        runCatching { RecurringFrequencyUnit.valueOf(value) }.getOrDefault(RecurringFrequencyUnit.MONTH)

    @ColumnTypeConverter
    fun fromRecurringStatus(value: RecurringStatus): String = value.name

    @ColumnTypeConverter
    fun toRecurringStatus(value: String): RecurringStatus =
        runCatching { RecurringStatus.valueOf(value) }.getOrDefault(RecurringStatus.ACTIVE)

    @ColumnTypeConverter
    fun fromRecurringOccurrenceAction(value: RecurringOccurrenceAction): String = value.name

    @ColumnTypeConverter
    fun toRecurringOccurrenceAction(value: String): RecurringOccurrenceAction =
        runCatching { RecurringOccurrenceAction.valueOf(value) }
            .getOrDefault(RecurringOccurrenceAction.PAID)
}
