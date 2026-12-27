package com.example.chrema.feature.transactions.detail

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.chrema.SHARING_STOP_TIMEOUT_MILLIS
import com.example.chrema.chremaViewModelFactory
import com.example.chrema.data.repository.TransactionRecord
import com.example.chrema.data.repository.TransactionsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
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
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(SHARING_STOP_TIMEOUT_MILLIS),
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
            var deleted = false
            try {
                transactionsRepository.deleteTransaction(transactionId)
                deleted = true
            } finally {
                actionState.update { current ->
                    current.copy(
                        isDeleteDialogOpen = if (deleted) false else current.isDeleteDialogOpen,
                        isDeleting = false,
                        isDeleted = deleted || current.isDeleted,
                    )
                }
            }
        }
    }

    companion object {
        fun factory(transactionId: Long): ViewModelProvider.Factory =
            chremaViewModelFactory { container ->
                TransactionDetailViewModel(
                    transactionId = transactionId,
                    transactionsRepository = container.transactionsRepository,
                )
            }
    }
}
