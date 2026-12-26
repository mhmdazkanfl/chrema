package com.example.chrema

import android.content.Context
import com.example.chrema.data.local.ChremaDatabase
import com.example.chrema.data.repository.AccountsRepository
import com.example.chrema.data.repository.BudgetsRepository
import com.example.chrema.data.repository.OfflineAccountsRepository
import com.example.chrema.data.repository.OfflineBudgetsRepository
import com.example.chrema.data.repository.OfflineTransactionsRepository
import com.example.chrema.data.repository.TransactionsRepository

interface AppContainer {
    val accountsRepository: AccountsRepository
    val transactionsRepository: TransactionsRepository
    val budgetsRepository: BudgetsRepository
}

class DefaultAppContainer(context: Context) : AppContainer {
    private val database: ChremaDatabase by lazy {
        ChremaDatabase.create(context)
    }

    override val accountsRepository: AccountsRepository by lazy {
        OfflineAccountsRepository(
            accountGroupDao = database.accountGroupDao(),
            accountDao = database.accountDao(),
        )
    }

    override val transactionsRepository: TransactionsRepository by lazy {
        OfflineTransactionsRepository(
            transactionCategoryDao = database.transactionCategoryDao(),
            transactionDao = database.transactionDao(),
        )
    }

    override val budgetsRepository: BudgetsRepository by lazy {
        OfflineBudgetsRepository(
            budgetDao = database.budgetDao(),
        )
    }
}
