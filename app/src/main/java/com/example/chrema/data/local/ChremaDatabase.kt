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
import com.example.chrema.data.local.dao.AssetDao
import com.example.chrema.data.local.dao.BudgetDao
import com.example.chrema.data.local.dao.DebtDao
import com.example.chrema.data.local.dao.LiabilityDao
import com.example.chrema.data.local.dao.RecurringDao
import com.example.chrema.data.local.dao.TransactionCategoryDao
import com.example.chrema.data.local.dao.TransactionDao
import com.example.chrema.data.local.entity.AccountEntity
import com.example.chrema.data.local.entity.AccountGroupEntity
import com.example.chrema.data.local.entity.AssetEntity
import com.example.chrema.data.local.entity.AssetValuationEntity
import com.example.chrema.data.local.entity.BudgetCategoryCrossRef
import com.example.chrema.data.local.entity.BudgetEntity
import com.example.chrema.data.local.entity.DebtEntryEntity
import com.example.chrema.data.local.entity.DebtRecordEntity
import com.example.chrema.data.local.entity.LiabilityEntity
import com.example.chrema.data.local.entity.LiabilityEntryEntity
import com.example.chrema.data.local.entity.RecurringOccurrenceEntity
import com.example.chrema.data.local.entity.RecurringRuleEntity
import com.example.chrema.data.local.entity.TransactionCategoryEntity
import com.example.chrema.data.local.entity.TransactionEntity

@Database(
    entities = [
        AccountGroupEntity::class,
        AccountEntity::class,
        TransactionCategoryEntity::class,
        TransactionEntity::class,
        BudgetEntity::class,
        BudgetCategoryCrossRef::class,
        AssetEntity::class,
        AssetValuationEntity::class,
        LiabilityEntity::class,
        LiabilityEntryEntity::class,
        DebtRecordEntity::class,
        DebtEntryEntity::class,
        RecurringRuleEntity::class,
        RecurringOccurrenceEntity::class,
    ],
    version = 12,
    exportSchema = true,
)
@ColumnTypeConverters(ChremaTypeConverters::class)
abstract class ChremaDatabase : RoomDatabase() {
    abstract fun accountGroupDao(): AccountGroupDao
    abstract fun accountDao(): AccountDao
    abstract fun transactionCategoryDao(): TransactionCategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun budgetDao(): BudgetDao
    abstract fun assetDao(): AssetDao
    abstract fun liabilityDao(): LiabilityDao
    abstract fun debtDao(): DebtDao
    abstract fun recurringDao(): RecurringDao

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

        private val MIGRATION_4_5: Migration = Migration(startVersion = 4, endVersion = 5) { connection ->
            connection.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `budgets` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `name` TEXT NOT NULL COLLATE NOCASE,
                    `amount` TEXT NOT NULL,
                    `period` TEXT NOT NULL,
                    `rollover_enabled` INTEGER NOT NULL,
                    `alert_threshold_percent` INTEGER NOT NULL,
                    `accent_tone` TEXT NOT NULL,
                    `note` TEXT NOT NULL,
                    `start_date` INTEGER NOT NULL,
                    `created_at` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            connection.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_budgets_created_at` ON `budgets` (`created_at`)",
            )
            connection.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `budget_categories` (
                    `budget_id` INTEGER NOT NULL,
                    `category_id` INTEGER NOT NULL,
                    PRIMARY KEY(`budget_id`, `category_id`),
                    FOREIGN KEY(`budget_id`) REFERENCES `budgets`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                    FOREIGN KEY(`category_id`) REFERENCES `transaction_categories`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent(),
            )
            connection.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_budget_categories_budget_id` ON `budget_categories` (`budget_id`)",
            )
            connection.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_budget_categories_category_id` ON `budget_categories` (`category_id`)",
            )
        }

        private val MIGRATION_5_6: Migration = Migration(startVersion = 5, endVersion = 6) { connection ->
            connection.execSQL(
                "ALTER TABLE `budgets` ADD COLUMN `reset_day` INTEGER NOT NULL DEFAULT 1",
            )
            connection.execSQL(
                "ALTER TABLE `budgets` ADD COLUMN `reset_month` INTEGER NOT NULL DEFAULT 1",
            )
            connection.execSQL(
                "UPDATE `budgets` SET `period` = 'WEEKLY' WHERE `period` = 'BIWEEKLY'",
            )
        }

        private val MIGRATION_6_7: Migration = Migration(startVersion = 6, endVersion = 7) { connection ->
            connection.execSQL(
                "ALTER TABLE `budgets` ADD COLUMN `custom_accent_color` INTEGER",
            )
        }

        private val MIGRATION_7_8: Migration = Migration(startVersion = 7, endVersion = 8) { connection ->
            connection.execSQL(
                "ALTER TABLE `budgets` DROP COLUMN `accent_tone`",
            )
            connection.execSQL(
                "ALTER TABLE `budgets` DROP COLUMN `custom_accent_color`",
            )
        }

        private val MIGRATION_8_9: Migration = Migration(startVersion = 8, endVersion = 9) { connection ->
            connection.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `assets` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `name` TEXT NOT NULL COLLATE NOCASE,
                    `category` TEXT NOT NULL,
                    `liquidity` TEXT NOT NULL,
                    `current_value` TEXT NOT NULL,
                    `purchase_value` TEXT,
                    `acquired_at` INTEGER NOT NULL,
                    `include_in_net_worth` INTEGER NOT NULL,
                    `note` TEXT NOT NULL,
                    `valued_at` INTEGER NOT NULL,
                    `created_at` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            connection.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_assets_category` ON `assets` (`category`)",
            )
            connection.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_assets_created_at` ON `assets` (`created_at`)",
            )
            connection.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `asset_valuations` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `asset_id` INTEGER NOT NULL,
                    `value` TEXT NOT NULL,
                    `recorded_at` INTEGER NOT NULL,
                    `note` TEXT NOT NULL,
                    `created_at` INTEGER NOT NULL,
                    FOREIGN KEY(`asset_id`) REFERENCES `assets`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent(),
            )
            connection.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_asset_valuations_asset_id` ON `asset_valuations` (`asset_id`)",
            )
            connection.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_asset_valuations_recorded_at` ON `asset_valuations` (`recorded_at`)",
            )
        }

        private val MIGRATION_9_10: Migration = Migration(startVersion = 9, endVersion = 10) { connection ->
            connection.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `liabilities` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `name` TEXT NOT NULL COLLATE NOCASE,
                    `category` TEXT NOT NULL,
                    `type` TEXT NOT NULL,
                    `lender` TEXT NOT NULL,
                    `current_balance` TEXT NOT NULL,
                    `original_amount` TEXT,
                    `credit_limit` TEXT,
                    `interest_rate_apr` TEXT,
                    `minimum_payment` TEXT,
                    `due_day_of_month` INTEGER,
                    `started_at` INTEGER NOT NULL,
                    `target_payoff_at` INTEGER,
                    `include_in_net_worth` INTEGER NOT NULL,
                    `note` TEXT NOT NULL,
                    `updated_at` INTEGER NOT NULL,
                    `created_at` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            connection.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_liabilities_category` ON `liabilities` (`category`)",
            )
            connection.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_liabilities_created_at` ON `liabilities` (`created_at`)",
            )
            connection.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `liability_entries` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `liability_id` INTEGER NOT NULL,
                    `entry_type` TEXT NOT NULL,
                    `amount` TEXT NOT NULL,
                    `principal_amount` TEXT,
                    `interest_amount` TEXT,
                    `balance_after` TEXT NOT NULL,
                    `recorded_at` INTEGER NOT NULL,
                    `account_id` INTEGER,
                    `transaction_id` INTEGER,
                    `note` TEXT NOT NULL,
                    `created_at` INTEGER NOT NULL,
                    FOREIGN KEY(`liability_id`) REFERENCES `liabilities`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                    FOREIGN KEY(`account_id`) REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
                    FOREIGN KEY(`transaction_id`) REFERENCES `transactions`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                )
                """.trimIndent(),
            )
            connection.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_liability_entries_liability_id` ON `liability_entries` (`liability_id`)",
            )
            connection.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_liability_entries_recorded_at` ON `liability_entries` (`recorded_at`)",
            )
            connection.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_liability_entries_account_id` ON `liability_entries` (`account_id`)",
            )
            connection.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_liability_entries_transaction_id` ON `liability_entries` (`transaction_id`)",
            )
        }

        private val MIGRATION_10_11: Migration = Migration(startVersion = 10, endVersion = 11) { connection ->
            connection.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `debt_records` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `direction` TEXT NOT NULL,
                    `counterparty_name` TEXT NOT NULL COLLATE NOCASE,
                    `title` TEXT NOT NULL COLLATE NOCASE,
                    `category` TEXT NOT NULL,
                    `original_amount` TEXT NOT NULL,
                    `remaining_amount` TEXT NOT NULL,
                    `status` TEXT NOT NULL,
                    `occurred_at` INTEGER NOT NULL,
                    `due_at` INTEGER,
                    `include_in_net_worth` INTEGER NOT NULL,
                    `note` TEXT NOT NULL,
                    `settled_at` INTEGER,
                    `updated_at` INTEGER NOT NULL,
                    `created_at` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            connection.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_debt_records_direction` ON `debt_records` (`direction`)",
            )
            connection.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_debt_records_counterparty_name` ON `debt_records` (`counterparty_name`)",
            )
            connection.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_debt_records_status` ON `debt_records` (`status`)",
            )
            connection.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_debt_records_due_at` ON `debt_records` (`due_at`)",
            )
            connection.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_debt_records_created_at` ON `debt_records` (`created_at`)",
            )
            connection.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `debt_entries` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `debt_id` INTEGER NOT NULL,
                    `entry_type` TEXT NOT NULL,
                    `amount` TEXT NOT NULL,
                    `balance_after` TEXT NOT NULL,
                    `recorded_at` INTEGER NOT NULL,
                    `account_id` INTEGER,
                    `transaction_id` INTEGER,
                    `note` TEXT NOT NULL,
                    `created_at` INTEGER NOT NULL,
                    FOREIGN KEY(`debt_id`) REFERENCES `debt_records`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                    FOREIGN KEY(`account_id`) REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
                    FOREIGN KEY(`transaction_id`) REFERENCES `transactions`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                )
                """.trimIndent(),
            )
            connection.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_debt_entries_debt_id` ON `debt_entries` (`debt_id`)",
            )
            connection.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_debt_entries_recorded_at` ON `debt_entries` (`recorded_at`)",
            )
            connection.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_debt_entries_account_id` ON `debt_entries` (`account_id`)",
            )
            connection.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_debt_entries_transaction_id` ON `debt_entries` (`transaction_id`)",
            )
        }

        private val MIGRATION_11_12: Migration = Migration(startVersion = 11, endVersion = 12) { connection ->
            connection.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `recurring_rules` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `kind` TEXT NOT NULL,
                    `title` TEXT NOT NULL COLLATE NOCASE,
                    `amount` TEXT NOT NULL,
                    `is_variable_amount` INTEGER NOT NULL,
                    `frequency_unit` TEXT NOT NULL,
                    `interval_count` INTEGER NOT NULL,
                    `anchor_day_of_month` INTEGER,
                    `start_at` INTEGER NOT NULL,
                    `next_due_at` INTEGER NOT NULL,
                    `end_at` INTEGER,
                    `total_occurrences` INTEGER,
                    `completed_occurrences` INTEGER NOT NULL,
                    `account_id` INTEGER,
                    `destination_account_id` INTEGER,
                    `category_id` INTEGER,
                    `auto_pay` INTEGER NOT NULL,
                    `status` TEXT NOT NULL,
                    `note` TEXT NOT NULL,
                    `updated_at` INTEGER NOT NULL,
                    `created_at` INTEGER NOT NULL,
                    FOREIGN KEY(`account_id`) REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
                    FOREIGN KEY(`destination_account_id`) REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
                    FOREIGN KEY(`category_id`) REFERENCES `transaction_categories`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                )
                """.trimIndent(),
            )
            connection.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_recurring_rules_kind` ON `recurring_rules` (`kind`)",
            )
            connection.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_recurring_rules_status` ON `recurring_rules` (`status`)",
            )
            connection.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_recurring_rules_next_due_at` ON `recurring_rules` (`next_due_at`)",
            )
            connection.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_recurring_rules_account_id` ON `recurring_rules` (`account_id`)",
            )
            connection.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_recurring_rules_destination_account_id` ON `recurring_rules` (`destination_account_id`)",
            )
            connection.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_recurring_rules_category_id` ON `recurring_rules` (`category_id`)",
            )
            connection.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_recurring_rules_created_at` ON `recurring_rules` (`created_at`)",
            )
            connection.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `recurring_occurrences` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `recurring_id` INTEGER NOT NULL,
                    `action` TEXT NOT NULL,
                    `scheduled_at` INTEGER NOT NULL,
                    `processed_at` INTEGER NOT NULL,
                    `amount` TEXT NOT NULL,
                    `account_id` INTEGER,
                    `destination_account_id` INTEGER,
                    `transaction_id` INTEGER,
                    `note` TEXT NOT NULL,
                    `created_at` INTEGER NOT NULL,
                    FOREIGN KEY(`recurring_id`) REFERENCES `recurring_rules`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                    FOREIGN KEY(`account_id`) REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
                    FOREIGN KEY(`destination_account_id`) REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
                    FOREIGN KEY(`transaction_id`) REFERENCES `transactions`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                )
                """.trimIndent(),
            )
            connection.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_recurring_occurrences_recurring_id` ON `recurring_occurrences` (`recurring_id`)",
            )
            connection.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_recurring_occurrences_scheduled_at` ON `recurring_occurrences` (`scheduled_at`)",
            )
            connection.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_recurring_occurrences_processed_at` ON `recurring_occurrences` (`processed_at`)",
            )
            connection.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_recurring_occurrences_account_id` ON `recurring_occurrences` (`account_id`)",
            )
            connection.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_recurring_occurrences_destination_account_id` ON `recurring_occurrences` (`destination_account_id`)",
            )
            connection.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_recurring_occurrences_transaction_id` ON `recurring_occurrences` (`transaction_id`)",
            )
            connection.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS `index_recurring_occurrences_recurring_id_scheduled_at` ON `recurring_occurrences` (`recurring_id`, `scheduled_at`)",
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
                .addMigrations(
                    MIGRATION_1_2,
                    MIGRATION_2_3,
                    MIGRATION_3_4,
                    MIGRATION_4_5,
                    MIGRATION_5_6,
                    MIGRATION_6_7,
                    MIGRATION_7_8,
                    MIGRATION_8_9,
                    MIGRATION_9_10,
                    MIGRATION_10_11,
                    MIGRATION_11_12,
                )
                .build()
    }
}
