package com.example.chrema

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.chrema.data.local.ChremaDatabase
import com.example.chrema.data.repository.AccountsRepository
import com.example.chrema.data.repository.AssetsRepository
import com.example.chrema.data.repository.BudgetsRepository
import com.example.chrema.data.repository.DebtsRepository
import com.example.chrema.data.repository.LiabilitiesRepository
import com.example.chrema.data.repository.OfflineAccountsRepository
import com.example.chrema.data.repository.OfflineAssetsRepository
import com.example.chrema.data.repository.OfflineBudgetsRepository
import com.example.chrema.data.repository.OfflineDebtsRepository
import com.example.chrema.data.repository.OfflineLiabilitiesRepository
import com.example.chrema.data.repository.OfflineRecurringRepository
import com.example.chrema.data.repository.OfflineTransactionsRepository
import com.example.chrema.data.repository.RecurringRepository
import com.example.chrema.data.repository.TransactionsRepository

const val SHARING_STOP_TIMEOUT_MILLIS = 5_000L

interface AppContainer {
    val accountsRepository: AccountsRepository
    val transactionsRepository: TransactionsRepository
    val budgetsRepository: BudgetsRepository
    val assetsRepository: AssetsRepository
    val liabilitiesRepository: LiabilitiesRepository
    val debtsRepository: DebtsRepository
    val recurringRepository: RecurringRepository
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

    override val assetsRepository: AssetsRepository by lazy {
        OfflineAssetsRepository(
            assetDao = database.assetDao(),
        )
    }

    override val liabilitiesRepository: LiabilitiesRepository by lazy {
        OfflineLiabilitiesRepository(
            liabilityDao = database.liabilityDao(),
            transactionsRepository = transactionsRepository,
        )
    }

    override val debtsRepository: DebtsRepository by lazy {
        OfflineDebtsRepository(
            debtDao = database.debtDao(),
            transactionsRepository = transactionsRepository,
        )
    }

    override val recurringRepository: RecurringRepository by lazy {
        OfflineRecurringRepository(
            recurringDao = database.recurringDao(),
            transactionsRepository = transactionsRepository,
        )
    }
}

inline fun <reified VM : ViewModel> chremaViewModelFactory(
    crossinline create: (AppContainer) -> VM,
): ViewModelProvider.Factory = viewModelFactory {
    initializer {
        val application = checkNotNull(
            this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as? ChremaApplication,
        )
        create(application.appContainer)
    }
}
