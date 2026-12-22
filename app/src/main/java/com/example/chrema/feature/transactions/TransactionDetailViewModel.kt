package com.example.chrema.feature.transactions

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.chrema.ChremaApplication
import com.example.chrema.data.repository.TransactionRecord
import com.example.chrema.data.repository.TransactionsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class TransactionDetailUiState(
    val isLoading: Boolean = true,
    val transaction: TransactionRecord? = null,
    val isDeleteDialogOpen: Boolean = false,
    val isDeleting: Boolean = false,
    val isDeleted: Boolean = false,
)

private data class DetailActionState(
    val isDeleteDialogOpen: Boolean = false,
    val isDeleting: Boolean = false,
    val isDeleted: Boolean = false,
)

class TransactionDetailViewModel(
    private val transactionId: Long,
    private val transactionsRepository: TransactionsRepository,
) : ViewModel() {

    private val actionState = MutableStateFlow(DetailActionState())

    val uiState: StateFlow<TransactionDetailUiState> = combine(
        transactionsRepository.observeTransaction(transactionId),
        actionState,
    ) { transaction, action ->
        TransactionDetailUiState(
            isLoading = false,
            transaction = transaction,
            isDeleteDialogOpen = action.isDeleteDialogOpen,
            isDeleting = action.isDeleting,
            isDeleted = action.isDeleted,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = TransactionDetailUiState(),
    )

    fun onOpenDeleteDialog() {
        actionState.update { current -> current.copy(isDeleteDialogOpen = true) }
    }

    fun onDismissDeleteDialog() {
        actionState.update { current ->
            if (current.isDeleting) current else current.copy(isDeleteDialogOpen = false)
        }
    }

    fun onConfirmDelete() {
        if (actionState.value.isDeleting || actionState.value.isDeleted) return
        viewModelScope.launch {
            actionState.update { current -> current.copy(isDeleting = true) }
            transactionsRepository.deleteTransaction(transactionId)
            actionState.update { current ->
                current.copy(
                    isDeleteDialogOpen = false,
                    isDeleting = false,
                    isDeleted = true,
                )
            }
        }
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L

        fun factory(transactionId: Long): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = checkNotNull(
                    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY],
                ) as ChremaApplication
                TransactionDetailViewModel(
                    transactionId = transactionId,
                    transactionsRepository = application.appContainer.transactionsRepository,
                )
            }
        }
    }
}
