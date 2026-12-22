package com.example.chrema.data.local.entity

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.example.chrema.data.repository.TransactionType

@Entity(
    tableName = "transaction_categories",
    indices = [
        Index(value = ["name", "type"], unique = true),
    ],
)
data class TransactionCategoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "name", collate = ColumnInfo.NOCASE)
    val name: String,
    @ColumnInfo(name = "type")
    val type: TransactionType,
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),
)
