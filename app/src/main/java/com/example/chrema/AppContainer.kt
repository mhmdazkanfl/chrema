package com.example.chrema

import android.content.Context
import com.example.chrema.data.local.ChremaDatabase
import com.example.chrema.data.repository.AccountsRepository
import com.example.chrema.data.repository.OfflineAccountsRepository

interface AppContainer {
    val accountsRepository: AccountsRepository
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
}
