package com.example.chrema.data.local.dao

import androidx.room3.ColumnInfo
import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import com.example.chrema.data.local.entity.AccountGroupEntity
import com.example.chrema.data.local.model.AccountGroupWithAccounts
import kotlinx.coroutines.flow.Flow

data class AccountGroupWithCountRow(
    @ColumnInfo(name = "id")
    val id: Long,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "account_count")
    val accountCount: Int,
)

@Dao
interface AccountGroupDao {
    @Query("SELECT * FROM account_groups ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<AccountGroupEntity>>

    @Transaction
    @Query("SELECT * FROM account_groups ORDER BY name COLLATE NOCASE ASC")
    fun observeGroupsWithAccounts(): Flow<List<AccountGroupWithAccounts>>

    @Query(
        """
        SELECT g.id, g.name, COUNT(a.id) AS account_count
        FROM account_groups g
        LEFT JOIN accounts a ON a.group_id = g.id
        GROUP BY g.id
        ORDER BY g.name COLLATE NOCASE ASC
        """,
    )
    fun observeAllWithCounts(): Flow<List<AccountGroupWithCountRow>>

    @Query("SELECT * FROM account_groups WHERE name = :name LIMIT 1")
    suspend fun findByName(name: String): AccountGroupEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(group: AccountGroupEntity): Long

    @Query("UPDATE account_groups SET name = :name WHERE id = :groupId")
    suspend fun updateName(groupId: Long, name: String)

    @Query("DELETE FROM account_groups WHERE id = :groupId")
    suspend fun deleteById(groupId: Long)
}
