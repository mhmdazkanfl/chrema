package com.example.chrema.data.local.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import java.math.BigDecimal

enum class DebtDirection {
    RECEIVABLE,
    PAYABLE,
}

enum class DebtCategory {
    SHARED_EXPENSE,
    PERSONAL_LOAN,
    FAMILY_FRIEND,
    WORK_REIMBURSEMENT,
    RENT_DEPOSIT,
    BUSINESS,
    OTHER,
}

enum class DebtStatus {
    OPEN,
    SETTLED,
    FORGIVEN,
}

enum class DebtEntryType {
    INITIAL,
    SETTLEMENT,
    ADDITION,
    FORGIVEN,
    ADJUSTMENT,
}

@Entity(
    tableName = "debt_records",
    indices = [
        Index(value = ["direction"]),
        Index(value = ["counterparty_name"]),
        Index(value = ["status"]),
        Index(value = ["due_at"]),
        Index(value = ["created_at"]),
    ],
)
data class DebtRecordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "direction")
    val direction: DebtDirection,
    @ColumnInfo(name = "counterparty_name", collate = ColumnInfo.NOCASE)
    val counterpartyName: String,
    @ColumnInfo(name = "title", collate = ColumnInfo.NOCASE)
    val title: String,
    @ColumnInfo(name = "category")
    val category: DebtCategory = DebtCategory.OTHER,
    @ColumnInfo(name = "original_amount")
    val originalAmount: BigDecimal,
    @ColumnInfo(name = "remaining_amount")
    val remainingAmount: BigDecimal,
    @ColumnInfo(name = "status")
    val status: DebtStatus = DebtStatus.OPEN,
    @ColumnInfo(name = "occurred_at")
    val occurredAt: Long,
    @ColumnInfo(name = "due_at")
    val dueAt: Long? = null,
    @ColumnInfo(name = "include_in_net_worth")
    val includeInNetWorth: Boolean = true,
    @ColumnInfo(name = "note")
    val note: String = "",
    @ColumnInfo(name = "settled_at")
    val settledAt: Long? = null,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "debt_entries",
    foreignKeys = [
        ForeignKey(
            entity = DebtRecordEntity::class,
            parentColumns = ["id"],
            childColumns = ["debt_id"],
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
        Index(value = ["debt_id"]),
        Index(value = ["recorded_at"]),
        Index(value = ["account_id"]),
        Index(value = ["transaction_id"]),
    ],
)
data class DebtEntryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "debt_id")
    val debtId: Long,
    @ColumnInfo(name = "entry_type")
    val entryType: DebtEntryType,
    @ColumnInfo(name = "amount")
    val amount: BigDecimal,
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
