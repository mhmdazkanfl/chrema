package com.example.chrema.data.local.dao

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import com.example.chrema.data.local.entity.AccountGroupEntity
import com.example.chrema.data.local.model.AccountGroupWithAccounts
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountGroupDao {
    @Query("SELECT * FROM account_groups ORDER BY name ASC")
    fun observeAll(): Flow<List<AccountGroupEntity>>

    @Transaction
    @Query("SELECT * FROM account_groups ORDER BY name ASC")
    fun observeGroupsWithAccounts(): Flow<List<AccountGroupWithAccounts>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(group: AccountGroupEntity): Long
}
