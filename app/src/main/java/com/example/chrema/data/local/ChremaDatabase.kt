package com.example.chrema.data.local

import android.content.Context
import androidx.room3.ColumnTypeConverters
import androidx.room3.Database
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.room3.migration.Migration
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.sqlite.execSQL
import com.example.chrema.data.local.dao.AccountDao
import com.example.chrema.data.local.dao.AccountGroupDao
import com.example.chrema.data.local.entity.AccountEntity
import com.example.chrema.data.local.entity.AccountGroupEntity

@Database(
    entities = [
        AccountGroupEntity::class,
        AccountEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
@ColumnTypeConverters(ChremaTypeConverters::class)
abstract class ChremaDatabase : RoomDatabase() {
    abstract fun accountGroupDao(): AccountGroupDao
    abstract fun accountDao(): AccountDao

    companion object {
        private const val DATABASE_NAME = "chrema.db"

        private val MIGRATION_1_2: Migration = Migration(startVersion = 1, endVersion = 2) { connection ->
            connection.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `accounts_new` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `group_id` INTEGER,
                    `name` TEXT NOT NULL,
                    `description` TEXT NOT NULL,
                    `balance` TEXT NOT NULL,
                    `created_at` INTEGER NOT NULL,
                    FOREIGN KEY(`group_id`) REFERENCES `account_groups`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                )
                """.trimIndent(),
            )
            connection.execSQL(
                """
                INSERT INTO `accounts_new` (`id`, `group_id`, `name`, `description`, `balance`, `created_at`)
                SELECT `id`, `group_id`, `name`, `description`, `balance`, `created_at` FROM `accounts`
                """.trimIndent(),
            )
            connection.execSQL("DROP TABLE `accounts`")
            connection.execSQL("ALTER TABLE `accounts_new` RENAME TO `accounts`")
            connection.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_accounts_group_id` ON `accounts` (`group_id`)",
            )
        }

        fun create(context: Context): ChremaDatabase =
            Room.databaseBuilder<ChremaDatabase>(
                context = context.applicationContext,
                name = DATABASE_NAME,
            )
                .setDriver(AndroidSQLiteDriver())
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}
