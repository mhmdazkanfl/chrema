package com.example.chrema.data.local.dao

import androidx.room3.ColumnInfo
import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import com.example.chrema.data.local.entity.TransactionCategoryEntity
import com.example.chrema.data.repository.TransactionType
import kotlinx.coroutines.flow.Flow

data class TransactionCategoryWithCountRow(
    @ColumnInfo(name = "id")
    val id: Long,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "type")
    val type: TransactionType,
    @ColumnInfo(name = "transaction_count")
    val transactionCount: Int,
)

@Dao
interface TransactionCategoryDao {

    @Query("SELECT * FROM transaction_categories ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<TransactionCategoryEntity>>

    @Query(
        """
        SELECT c.id, c.name, c.type, COUNT(t.id) AS transaction_count
        FROM transaction_categories c
        LEFT JOIN transactions t ON t.category_id = c.id
        GROUP BY c.id
        ORDER BY c.name COLLATE NOCASE ASC
        """,
    )
    fun observeAllWithCounts(): Flow<List<TransactionCategoryWithCountRow>>

    @Query("SELECT * FROM transaction_categories WHERE id = :categoryId LIMIT 1")
    suspend fun getById(categoryId: Long): TransactionCategoryEntity?

    @Query(
        """
        SELECT * FROM transaction_categories
        WHERE name = :name AND type = :type
        LIMIT 1
        """,
    )
    suspend fun findByNameAndType(name: String, type: TransactionType): TransactionCategoryEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(category: TransactionCategoryEntity): Long

    @Query("UPDATE transaction_categories SET name = :name WHERE id = :categoryId")
    suspend fun updateName(categoryId: Long, name: String)

    @Query("DELETE FROM transaction_categories WHERE id = :categoryId")
    suspend fun deleteById(categoryId: Long)
}
