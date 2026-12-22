package com.example.chrema.data.local

import android.content.Context
import androidx.room3.ColumnTypeConverters
import androidx.room3.Database
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.example.chrema.data.local.dao.AccountDao
import com.example.chrema.data.local.dao.AccountGroupDao
import com.example.chrema.data.local.entity.AccountEntity
import com.example.chrema.data.local.entity.AccountGroupEntity

@Database(
    entities = [
        AccountGroupEntity::class,
        AccountEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@ColumnTypeConverters(ChremaTypeConverters::class)
abstract class ChremaDatabase : RoomDatabase() {
    abstract fun accountGroupDao(): AccountGroupDao
    abstract fun accountDao(): AccountDao

    companion object {
        private const val DATABASE_NAME = "chrema.db"

        fun create(context: Context): ChremaDatabase =
            Room.databaseBuilder<ChremaDatabase>(
                context = context.applicationContext,
                name = DATABASE_NAME,
            )
                .setDriver(AndroidSQLiteDriver())
                .build()
    }
}
