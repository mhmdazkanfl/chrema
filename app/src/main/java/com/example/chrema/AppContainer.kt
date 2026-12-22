package com.example.chrema

import android.content.Context
import com.example.chrema.data.local.ChremaDatabase
import com.example.chrema.data.repository.AccountsRepository
import com.example.chrema.data.repository.OfflineAccountsRepository
import com.example.chrema.data.repository.OfflineTransactionsRepository
import com.example.chrema.data.repository.TransactionsRepository

interface AppContainer {
    val accountsRepository: AccountsRepository
    val transactionsRepository: TransactionsRepository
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
}
