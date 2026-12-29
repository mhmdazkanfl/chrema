package com.example.chrema.data.local.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import java.math.BigDecimal

enum class AssetLiquidity {
    LIQUID,
    SEMI_LIQUID,
    ILLIQUID,
}

enum class AssetCategory(
    val defaultLiquidity: AssetLiquidity,
) {
    REAL_ESTATE(AssetLiquidity.ILLIQUID),
    VEHICLE(AssetLiquidity.ILLIQUID),
    PRECIOUS_METALS(AssetLiquidity.SEMI_LIQUID),
    SAVINGS_DEPOSIT(AssetLiquidity.LIQUID),
    BUSINESS(AssetLiquidity.ILLIQUID),
    COLLECTIBLES(AssetLiquidity.SEMI_LIQUID),
    EQUIPMENT(AssetLiquidity.SEMI_LIQUID),
    OTHER(AssetLiquidity.ILLIQUID),
}

@Entity(
    tableName = "assets",
    indices = [
        Index(value = ["category"]),
        Index(value = ["created_at"]),
    ],
)
data class AssetEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "name", collate = ColumnInfo.NOCASE)
    val name: String,
    @ColumnInfo(name = "category")
    val category: AssetCategory = AssetCategory.OTHER,
    @ColumnInfo(name = "liquidity")
    val liquidity: AssetLiquidity = category.defaultLiquidity,
    @ColumnInfo(name = "current_value")
    val currentValue: BigDecimal,
    @ColumnInfo(name = "purchase_value")
    val purchaseValue: BigDecimal? = null,
    @ColumnInfo(name = "acquired_at")
    val acquiredAt: Long,
    @ColumnInfo(name = "include_in_net_worth")
    val includeInNetWorth: Boolean = true,
    @ColumnInfo(name = "note")
    val note: String = "",
    @ColumnInfo(name = "valued_at")
    val valuedAt: Long,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "asset_valuations",
    foreignKeys = [
        ForeignKey(
            entity = AssetEntity::class,
            parentColumns = ["id"],
            childColumns = ["asset_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["asset_id"]),
        Index(value = ["recorded_at"]),
    ],
)
data class AssetValuationEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "asset_id")
    val assetId: Long,
    @ColumnInfo(name = "value")
    val value: BigDecimal,
    @ColumnInfo(name = "recorded_at")
    val recordedAt: Long,
    @ColumnInfo(name = "note")
    val note: String = "",
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),
)
