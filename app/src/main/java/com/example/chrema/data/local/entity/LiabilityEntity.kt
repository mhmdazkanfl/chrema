package com.example.chrema.data.local.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import java.math.BigDecimal

enum class LiabilityType {
    INSTALLMENT,
    REVOLVING,
    LUMP_SUM,
}

enum class LiabilityCategory(
    val defaultType: LiabilityType,
) {
    MORTGAGE(LiabilityType.INSTALLMENT),
    AUTO_LOAN(LiabilityType.INSTALLMENT),
    CREDIT_CARD(LiabilityType.REVOLVING),
    STUDENT_LOAN(LiabilityType.INSTALLMENT),
    PERSONAL_LOAN(LiabilityType.INSTALLMENT),
    BNPL(LiabilityType.INSTALLMENT),
    BUSINESS_LOAN(LiabilityType.INSTALLMENT),
    TAX(LiabilityType.LUMP_SUM),
    OTHER(LiabilityType.INSTALLMENT),
}

enum class LiabilityEntryType {
    INITIAL,
    PAYMENT,
    CHARGE,
    INTEREST,
    ADJUSTMENT,
}

@Entity(
    tableName = "liabilities",
    indices = [
        Index(value = ["category"]),
        Index(value = ["created_at"]),
    ],
)
data class LiabilityEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "name", collate = ColumnInfo.NOCASE)
    val name: String,
    @ColumnInfo(name = "category")
    val category: LiabilityCategory = LiabilityCategory.OTHER,
    @ColumnInfo(name = "type")
    val type: LiabilityType = category.defaultType,
    @ColumnInfo(name = "lender")
    val lender: String = "",
    @ColumnInfo(name = "current_balance")
    val currentBalance: BigDecimal,
    @ColumnInfo(name = "original_amount")
    val originalAmount: BigDecimal? = null,
    @ColumnInfo(name = "credit_limit")
    val creditLimit: BigDecimal? = null,
    @ColumnInfo(name = "interest_rate_apr")
    val interestRateApr: BigDecimal? = null,
    @ColumnInfo(name = "minimum_payment")
    val minimumPayment: BigDecimal? = null,
    @ColumnInfo(name = "due_day_of_month")
    val dueDayOfMonth: Int? = null,
    @ColumnInfo(name = "started_at")
    val startedAt: Long,
    @ColumnInfo(name = "target_payoff_at")
    val targetPayoffAt: Long? = null,
    @ColumnInfo(name = "include_in_net_worth")
    val includeInNetWorth: Boolean = true,
    @ColumnInfo(name = "note")
    val note: String = "",
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "liability_entries",
    foreignKeys = [
        ForeignKey(
            entity = LiabilityEntity::class,
            parentColumns = ["id"],
            childColumns = ["liability_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["account_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = TransactionEntity::class,
            parentColumns = ["id"],
            childColumns = ["transaction_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["liability_id"]),
        Index(value = ["recorded_at"]),
        Index(value = ["account_id"]),
        Index(value = ["transaction_id"]),
    ],
)
data class LiabilityEntryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "liability_id")
    val liabilityId: Long,
    @ColumnInfo(name = "entry_type")
    val entryType: LiabilityEntryType,
    @ColumnInfo(name = "amount")
    val amount: BigDecimal,
    @ColumnInfo(name = "principal_amount")
    val principalAmount: BigDecimal? = null,
    @ColumnInfo(name = "interest_amount")
    val interestAmount: BigDecimal? = null,
    @ColumnInfo(name = "balance_after")
    val balanceAfter: BigDecimal,
    @ColumnInfo(name = "recorded_at")
    val recordedAt: Long,
    @ColumnInfo(name = "account_id")
    val accountId: Long? = null,
    @ColumnInfo(name = "transaction_id")
    val transactionId: Long? = null,
    @ColumnInfo(name = "note")
    val note: String = "",
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),
)
