package com.example.chrema.data.local.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import com.example.chrema.data.local.entity.AccountEntity
import com.example.chrema.data.local.model.AccountWithGroup
import kotlinx.coroutines.flow.Flow
import java.math.BigDecimal

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts WHERE group_id IS NULL ORDER BY name COLLATE NOCASE ASC")
    fun observeUngrouped(): Flow<List<AccountEntity>>

    @Transaction
    @Query("SELECT * FROM accounts WHERE id = :accountId LIMIT 1")
    fun observeWithGroup(accountId: Long): Flow<AccountWithGroup?>

    @Query("SELECT * FROM accounts WHERE id = :accountId LIMIT 1")
    suspend fun getById(accountId: Long): AccountEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(account: AccountEntity): Long

    @Query(
        """
        UPDATE accounts
        SET name = :name, group_id = :groupId, description = :description, balance = :balance
        WHERE id = :accountId
        """,
    )
    suspend fun update(
        accountId: Long,
        name: String,
        groupId: Long?,
        description: String,
        balance: BigDecimal,
    )

    @Query("UPDATE accounts SET group_id = NULL WHERE group_id = :groupId")
    suspend fun clearGroup(groupId: Long)
}
