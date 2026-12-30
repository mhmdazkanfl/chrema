package com.example.chrema.data.local.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.example.chrema.data.repository.TransactionType
import java.math.BigDecimal

enum class RecurringKind {
    BILL,
    SUBSCRIPTION,
    INCOME,
    TRANSFER,
    ;

    val transactionType: TransactionType
        get() = when (this) {
            BILL, SUBSCRIPTION -> TransactionType.EXPENSE
            INCOME -> TransactionType.INCOME
            TRANSFER -> TransactionType.TRANSFER
        }

    val isOutflow: Boolean
        get() = (this == BILL) || (this == SUBSCRIPTION)
}

enum class RecurringFrequencyUnit {
    DAY,
    WEEK,
    MONTH,
    YEAR,
}

enum class RecurringStatus {
    ACTIVE,
    PAUSED,
    COMPLETED,
}

enum class RecurringOccurrenceAction {
    PAID,
    AUTO_POSTED,
    SKIPPED,
}

@Entity(
    tableName = "recurring_rules",
    foreignKeys = [
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["account_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["destination_account_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = TransactionCategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["kind"]),
        Index(value = ["status"]),
        Index(value = ["next_due_at"]),
        Index(value = ["account_id"]),
        Index(value = ["destination_account_id"]),
        Index(value = ["category_id"]),
        Index(value = ["created_at"]),
    ],
)
data class RecurringRuleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "kind")
    val kind: RecurringKind,
    @ColumnInfo(name = "title", collate = ColumnInfo.NOCASE)
    val title: String,
    @ColumnInfo(name = "amount")
    val amount: BigDecimal,
    @ColumnInfo(name = "is_variable_amount")
    val isVariableAmount: Boolean = false,
    @ColumnInfo(name = "frequency_unit")
    val frequencyUnit: RecurringFrequencyUnit = RecurringFrequencyUnit.MONTH,
    @ColumnInfo(name = "interval_count")
    val intervalCount: Int = 1,
    @ColumnInfo(name = "anchor_day_of_month")
    val anchorDayOfMonth: Int? = null,
    @ColumnInfo(name = "start_at")
    val startAt: Long,
    @ColumnInfo(name = "next_due_at")
    val nextDueAt: Long,
    @ColumnInfo(name = "end_at")
    val endAt: Long? = null,
    @ColumnInfo(name = "total_occurrences")
    val totalOccurrences: Int? = null,
    @ColumnInfo(name = "completed_occurrences")
    val completedOccurrences: Int = 0,
    @ColumnInfo(name = "account_id")
    val accountId: Long? = null,
    @ColumnInfo(name = "destination_account_id")
    val destinationAccountId: Long? = null,
    @ColumnInfo(name = "category_id")
    val categoryId: Long? = null,
    @ColumnInfo(name = "auto_pay")
    val autoPay: Boolean = false,
    @ColumnInfo(name = "status")
    val status: RecurringStatus = RecurringStatus.ACTIVE,
    @ColumnInfo(name = "note")
    val note: String = "",
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "recurring_occurrences",
    foreignKeys = [
        ForeignKey(
            entity = RecurringRuleEntity::class,
            parentColumns = ["id"],
            childColumns = ["recurring_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["account_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["destination_account_id"],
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
        Index(value = ["recurring_id"]),
        Index(value = ["scheduled_at"]),
        Index(value = ["processed_at"]),
        Index(value = ["account_id"]),
        Index(value = ["destination_account_id"]),
        Index(value = ["transaction_id"]),
        Index(value = ["recurring_id", "scheduled_at"], unique = true),
    ],
)
data class RecurringOccurrenceEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "recurring_id")
    val recurringId: Long,
    @ColumnInfo(name = "action")
    val action: RecurringOccurrenceAction,
    @ColumnInfo(name = "scheduled_at")
    val scheduledAt: Long,
    @ColumnInfo(name = "processed_at")
    val processedAt: Long,
    @ColumnInfo(name = "amount")
    val amount: BigDecimal,
    @ColumnInfo(name = "account_id")
    val accountId: Long? = null,
    @ColumnInfo(name = "destination_account_id")
    val destinationAccountId: Long? = null,
    @ColumnInfo(name = "transaction_id")
    val transactionId: Long? = null,
    @ColumnInfo(name = "note")
    val note: String = "",
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),
)
