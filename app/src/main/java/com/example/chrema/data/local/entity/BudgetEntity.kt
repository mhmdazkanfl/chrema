package com.example.chrema.data.local.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import java.math.BigDecimal

enum class BudgetPeriod {
    DAILY,
    WEEKLY,
    MONTHLY,
    YEARLY,
}

enum class BudgetAccentTone {
    EMERALD,
    GOLD,
    COBALT,
    PLUM,
    CORAL,
    SLATE,
    CUSTOM,
}

@Entity(
    tableName = "budgets",
    indices = [
        Index(value = ["created_at"]),
    ],
)
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "name", collate = ColumnInfo.NOCASE)
    val name: String,
    @ColumnInfo(name = "amount")
    val amount: BigDecimal,
    @ColumnInfo(name = "period")
    val period: BudgetPeriod = BudgetPeriod.MONTHLY,
    @ColumnInfo(name = "reset_day", defaultValue = "1")
    val resetDay: Int = 1,
    @ColumnInfo(name = "reset_month", defaultValue = "1")
    val resetMonth: Int = 1,
    @ColumnInfo(name = "rollover_enabled")
    val rolloverEnabled: Boolean = false,
    @ColumnInfo(name = "alert_threshold_percent")
    val alertThresholdPercent: Int = 80,
    @ColumnInfo(name = "accent_tone")
    val accentTone: BudgetAccentTone = BudgetAccentTone.EMERALD,
    @ColumnInfo(name = "custom_accent_color")
    val customAccentColorArgb: Int? = null,
    @ColumnInfo(name = "note")
    val note: String = "",
    @ColumnInfo(name = "start_date")
    val startDate: Long,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "budget_categories",
    primaryKeys = ["budget_id", "category_id"],
    foreignKeys = [
        ForeignKey(
            entity = BudgetEntity::class,
            parentColumns = ["id"],
            childColumns = ["budget_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = TransactionCategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["budget_id"]),
        Index(value = ["category_id"]),
    ],
)
data class BudgetCategoryCrossRef(
    @ColumnInfo(name = "budget_id")
    val budgetId: Long,
    @ColumnInfo(name = "category_id")
    val categoryId: Long,
)
