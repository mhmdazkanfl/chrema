package com.example.chrema.data.local

import android.content.Context
import androidx.room3.ColumnTypeConverters
import androidx.room3.Database
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.sqlite.execSQL
import com.example.chrema.data.local.dao.AccountDao
import com.example.chrema.data.local.dao.AccountGroupDao
import com.example.chrema.data.local.dao.TransactionCategoryDao
import com.example.chrema.data.local.dao.TransactionDao
import com.example.chrema.data.local.entity.AccountEntity
import com.example.chrema.data.local.entity.AccountGroupEntity
import com.example.chrema.data.local.entity.TransactionCategoryEntity
import com.example.chrema.data.local.entity.TransactionEntity

@Database(
    entities = [
        AccountGroupEntity::class,
        AccountEntity::class,
        TransactionCategoryEntity::class,
        TransactionEntity::class,
    ],
    version = 4,
    exportSchema = true,
)
@ColumnTypeConverters(ChremaTypeConverters::class)
abstract class ChremaDatabase : RoomDatabase() {
    abstract fun accountGroupDao(): AccountGroupDao
    abstract fun accountDao(): AccountDao
    abstract fun transactionCategoryDao(): TransactionCategoryDao
    abstract fun transactionDao(): TransactionDao

    companion object {
        private const val DATABASE_NAME = "chrema.db"

        private val DEFAULT_CATEGORIES: List<Pair<String, String>> = listOf(
            "Food & Dining" to "EXPENSE",
            "Groceries" to "EXPENSE",
            "Transport" to "EXPENSE",
            "Shopping" to "EXPENSE",
            "Bills & Utilities" to "EXPENSE",
            "Housing" to "EXPENSE",
            "Health" to "EXPENSE",
            "Entertainment" to "EXPENSE",
            "Subscriptions" to "EXPENSE",
            "Education" to "EXPENSE",
            "Travel" to "EXPENSE",
            "Other" to "EXPENSE",
            "Salary" to "INCOME",
            "Freelance" to "INCOME",
            "Business" to "INCOME",
            "Investments" to "INCOME",
            "Gift" to "INCOME",
            "Refund" to "INCOME",
            "Other" to "INCOME",
        )

        private fun seedDefaultCategories(connection: SQLiteConnection) {
            val now = System.currentTimeMillis()
            for ((name, type) in DEFAULT_CATEGORIES) {
                val escapedName = name.replace("'", "''")
                connection.execSQL(
                    """
                    INSERT OR IGNORE INTO `transaction_categories` (`name`, `type`, `created_at`)
                    VALUES ('$escapedName', '$type', $now)
                    """.trimIndent(),
                )
            }
        }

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

        private val MIGRATION_2_3: Migration = Migration(startVersion = 2, endVersion = 3) { connection ->
            connection.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `transactions` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `type` TEXT NOT NULL,
                    `amount` TEXT NOT NULL,
                    `title` TEXT NOT NULL,
                    `note` TEXT NOT NULL,
                    `category_id` TEXT,
                    `account_id` INTEGER NOT NULL,
                    `destination_account_id` INTEGER,
                    `occurred_at` INTEGER NOT NULL,
                    `created_at` INTEGER NOT NULL,
                    FOREIGN KEY(`account_id`) REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                    FOREIGN KEY(`destination_account_id`) REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                )
                """.trimIndent(),
            )
            connection.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_transactions_account_id` ON `transactions` (`account_id`)",
            )
            connection.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_transactions_destination_account_id` ON `transactions` (`destination_account_id`)",
            )
            connection.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_transactions_occurred_at` ON `transactions` (`occurred_at`)",
            )
        }

        private val MIGRATION_3_4: Migration = Migration(startVersion = 3, endVersion = 4) { connection ->
            connection.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `transaction_categories` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `name` TEXT NOT NULL COLLATE NOCASE,
                    `type` TEXT NOT NULL,
                    `created_at` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            connection.execSQL(
                """
                CREATE UNIQUE INDEX IF NOT EXISTS `index_transaction_categories_name_type`
                ON `transaction_categories` (`name`, `type`)
                """.trimIndent(),
            )

            seedDefaultCategories(connection)

            connection.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `transactions_new` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `type` TEXT NOT NULL,
                    `amount` TEXT NOT NULL,
                    `title` TEXT NOT NULL,
                    `note` TEXT NOT NULL,
                    `category_id` INTEGER,
                    `account_id` INTEGER NOT NULL,
                    `destination_account_id` INTEGER,
                    `occurred_at` INTEGER NOT NULL,
                    `created_at` INTEGER NOT NULL,
                    FOREIGN KEY(`account_id`) REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                    FOREIGN KEY(`destination_account_id`) REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
                    FOREIGN KEY(`category_id`) REFERENCES `transaction_categories`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                )
                """.trimIndent(),
            )
            connection.execSQL(
                """
                INSERT INTO `transactions_new` (
                    `id`, `type`, `amount`, `title`, `note`, `category_id`,
                    `account_id`, `destination_account_id`, `occurred_at`, `created_at`
                )
                SELECT
                    t.`id`,
                    t.`type`,
                    t.`amount`,
                    t.`title`,
                    t.`note`,
                    (
                        SELECT c.`id`
                        FROM `transaction_categories` c
                        WHERE c.`type` = t.`type` AND c.`name` = CASE t.`category_id`
                            WHEN 'food_dining' THEN 'Food & Dining'
                            WHEN 'groceries' THEN 'Groceries'
                            WHEN 'transport' THEN 'Transport'
                            WHEN 'shopping' THEN 'Shopping'
                            WHEN 'bills_utilities' THEN 'Bills & Utilities'
                            WHEN 'housing' THEN 'Housing'
                            WHEN 'health' THEN 'Health'
                            WHEN 'entertainment' THEN 'Entertainment'
                            WHEN 'subscriptions' THEN 'Subscriptions'
                            WHEN 'education' THEN 'Education'
                            WHEN 'travel' THEN 'Travel'
                            WHEN 'other_expense' THEN 'Other'
                            WHEN 'salary' THEN 'Salary'
                            WHEN 'freelance' THEN 'Freelance'
                            WHEN 'business' THEN 'Business'
                            WHEN 'investment_return' THEN 'Investments'
                            WHEN 'gift_income' THEN 'Gift'
                            WHEN 'refund' THEN 'Refund'
                            WHEN 'other_income' THEN 'Other'
                            ELSE NULL
                        END
                        LIMIT 1
                    ),
                    t.`account_id`,
                    t.`destination_account_id`,
                    t.`occurred_at`,
                    t.`created_at`
                FROM `transactions` t
                """.trimIndent(),
            )
            connection.execSQL("DROP TABLE `transactions`")
            connection.execSQL("ALTER TABLE `transactions_new` RENAME TO `transactions`")
            connection.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_transactions_account_id` ON `transactions` (`account_id`)",
            )
            connection.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_transactions_destination_account_id` ON `transactions` (`destination_account_id`)",
            )
            connection.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_transactions_category_id` ON `transactions` (`category_id`)",
            )
            connection.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_transactions_occurred_at` ON `transactions` (`occurred_at`)",
            )
        }

        private val DATABASE_CALLBACK = object : Callback() {
            override suspend fun onCreate(connection: SQLiteConnection) {
                seedDefaultCategories(connection)
            }
        }

        fun create(context: Context): ChremaDatabase =
            Room.databaseBuilder<ChremaDatabase>(
                context = context.applicationContext,
                name = DATABASE_NAME,
            )
                .setDriver(AndroidSQLiteDriver())
                .addCallback(DATABASE_CALLBACK)
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                .build()
    }
}
