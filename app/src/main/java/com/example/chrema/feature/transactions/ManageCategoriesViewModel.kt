package com.example.chrema.feature.transactions

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.chrema.ChremaApplication
import com.example.chrema.data.repository.CreateTransactionCategoryResult
import com.example.chrema.data.repository.RenameTransactionCategoryResult
import com.example.chrema.data.repository.TransactionCategory
import com.example.chrema.data.repository.TransactionCategoryWithCount
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.data.repository.TransactionsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ManageCategoryNameError {
    BLANK,
    DUPLICATE,
}

@Immutable
sealed interface ManageCategoryDialogState {
    val isSubmitting: Boolean

    @Immutable
    data class Create(
        val type: TransactionType,
        val error: ManageCategoryNameError? = null,
        override val isSubmitting: Boolean = false,
    ) : ManageCategoryDialogState

    @Immutable
    data class Rename(
        val category: TransactionCategory,
        val error: ManageCategoryNameError? = null,
        override val isSubmitting: Boolean = false,
    ) : ManageCategoryDialogState

    @Immutable
    data class Delete(
        val categoryWithCount: TransactionCategoryWithCount,
        override val isSubmitting: Boolean = false,
    ) : ManageCategoryDialogState
}

@Immutable
data class ManageCategoriesUiState(
    val isLoading: Boolean = true,
    val selectedType: TransactionType = TransactionType.EXPENSE,
    val expenseCategories: List<TransactionCategoryWithCount> = emptyList(),
    val incomeCategories: List<TransactionCategoryWithCount> = emptyList(),
    val activeDialog: ManageCategoryDialogState? = null,
) {
    val visibleCategories: List<TransactionCategoryWithCount>
        get() = when (selectedType) {
            TransactionType.INCOME -> incomeCategories
            TransactionType.EXPENSE,
            TransactionType.TRANSFER,
            -> expenseCategories
        }
}

class ManageCategoriesViewModel(
    private val transactionsRepository: TransactionsRepository,
) : ViewModel() {

    private val selectedType = MutableStateFlow(TransactionType.EXPENSE)
    private val dialogState = MutableStateFlow<ManageCategoryDialogState?>(null)

    val dialogCategoryNameState: TextFieldState = TextFieldState()

    init {
        viewModelScope.launch {
            snapshotFlow { dialogCategoryNameState.text.toString() }
                .drop(1)
                .collect {
                    dialogState.update { current ->
                        when (current) {
                            is ManageCategoryDialogState.Create -> {
                                if (current.error != null) current.copy(error = null) else current
                            }

                            is ManageCategoryDialogState.Rename -> {
                                if (current.error != null) current.copy(error = null) else current
                            }

                            is ManageCategoryDialogState.Delete, null -> current
                        }
                    }
                }
        }
    }

    val uiState: StateFlow<ManageCategoriesUiState> = combine(
        transactionsRepository.observeCategoriesWithCounts(),
        selectedType,
        dialogState,
    ) { allCategories, type, activeDialog ->
        val expenseCategories = allCategories.filter { it.category.type == TransactionType.EXPENSE }
        val incomeCategories = allCategories.filter { it.category.type == TransactionType.INCOME }
        ManageCategoriesUiState(
            isLoading = false,
            selectedType = type,
            expenseCategories = expenseCategories,
            incomeCategories = incomeCategories,
            activeDialog = activeDialog,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = ManageCategoriesUiState(),
    )

    fun onSelectType(type: TransactionType) {
        if (type == TransactionType.EXPENSE || type == TransactionType.INCOME) {
            selectedType.value = type
        }
    }

    fun onOpenCreateDialog() {
        dialogCategoryNameState.clearText()
        dialogState.value = ManageCategoryDialogState.Create(type = selectedType.value)
    }

    fun onOpenRenameDialog(category: TransactionCategory) {
        dialogCategoryNameState.setTextAndPlaceCursorAtEnd(category.name)
        dialogState.value = ManageCategoryDialogState.Rename(category = category)
    }

    fun onOpenDeleteDialog(categoryWithCount: TransactionCategoryWithCount) {
        dialogState.value = ManageCategoryDialogState.Delete(
            categoryWithCount = categoryWithCount,
        )
    }

    fun onDismissDialog() {
        if (dialogState.value?.isSubmitting == true) return
        dialogCategoryNameState.clearText()
        dialogState.value = null
    }

    fun onConfirmCreate() {
        val current = dialogState.value as? ManageCategoryDialogState.Create ?: return
        if (current.isSubmitting) return

        val trimmedName = dialogCategoryNameState.text.toString().trim()
        if (trimmedName.isEmpty()) {
            dialogState.value = current.copy(error = ManageCategoryNameError.BLANK)
            return
        }

        viewModelScope.launch {
            dialogState.value = current.copy(isSubmitting = true, error = null)
            when (transactionsRepository.createCategory(name = trimmedName, type = current.type)) {
                is CreateTransactionCategoryResult.Success -> {
                    dialogCategoryNameState.clearText()
                    dialogState.value = null
                }

                CreateTransactionCategoryResult.BlankName -> {
                    dialogState.value = current.copy(
                        isSubmitting = false,
                        error = ManageCategoryNameError.BLANK,
                    )
                }

                CreateTransactionCategoryResult.DuplicateName -> {
                    dialogState.value = current.copy(
                        isSubmitting = false,
                        error = ManageCategoryNameError.DUPLICATE,
                    )
                }
            }
        }
    }

    fun onConfirmRename() {
        val current = dialogState.value as? ManageCategoryDialogState.Rename ?: return
        if (current.isSubmitting) return

        val trimmedName = dialogCategoryNameState.text.toString().trim()
        if (trimmedName.isEmpty()) {
            dialogState.value = current.copy(error = ManageCategoryNameError.BLANK)
            return
        }

        viewModelScope.launch {
            dialogState.value = current.copy(isSubmitting = true, error = null)
            when (transactionsRepository.renameCategory(current.category.id, trimmedName)) {
                RenameTransactionCategoryResult.Success -> {
                    dialogCategoryNameState.clearText()
                    dialogState.value = null
                }

                RenameTransactionCategoryResult.BlankName -> {
                    dialogState.value = current.copy(
                        isSubmitting = false,
                        error = ManageCategoryNameError.BLANK,
                    )
                }

                RenameTransactionCategoryResult.DuplicateName -> {
                    dialogState.value = current.copy(
                        isSubmitting = false,
                        error = ManageCategoryNameError.DUPLICATE,
                    )
                }
            }
        }
    }

    fun onConfirmDelete() {
        val current = dialogState.value as? ManageCategoryDialogState.Delete ?: return
        if (current.isSubmitting) return

        viewModelScope.launch {
            dialogState.value = current.copy(isSubmitting = true)
            transactionsRepository.deleteCategory(current.categoryWithCount.category.id)
            dialogState.value = null
        }
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = checkNotNull(
                    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY],
                ) as ChremaApplication
                ManageCategoriesViewModel(
                    transactionsRepository = application.appContainer.transactionsRepository,
                )
            }
        }
    }
}
