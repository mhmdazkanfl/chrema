package com.example.chrema.feature.transactions.categories

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.chrema.SHARING_STOP_TIMEOUT_MILLIS
import com.example.chrema.chremaViewModelFactory
import com.example.chrema.data.repository.CreateTransactionCategoryResult
import com.example.chrema.data.repository.RenameTransactionCategoryResult
import com.example.chrema.data.repository.TransactionCategory
import com.example.chrema.data.repository.TransactionCategoryWithCount
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.data.repository.TransactionsRepository
import com.example.chrema.ui.components.NameValidationError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface ManageCategoryDialogState {
    val isSubmitting: Boolean

    data class Create(
        val type: TransactionType,
        val error: NameValidationError? = null,
        override val isSubmitting: Boolean = false,
    ) : ManageCategoryDialogState

    data class Rename(
        val category: TransactionCategory,
        val error: NameValidationError? = null,
        override val isSubmitting: Boolean = false,
    ) : ManageCategoryDialogState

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
            TransactionType.EXPENSE, TransactionType.TRANSFER -> expenseCategories
        }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ManageCategoriesViewModel(
    private val transactionsRepository: TransactionsRepository,
) : ViewModel() {

    private val selectedType = MutableStateFlow(TransactionType.EXPENSE)
    private val dialogState = MutableStateFlow<ManageCategoryDialogState?>(null)

    val dialogCategoryNameState: TextFieldState = TextFieldState()

    init {
        viewModelScope.launch {
            dialogState
                .map { dialog ->
                    (dialog is ManageCategoryDialogState.Create && dialog.error != null) ||
                        (dialog is ManageCategoryDialogState.Rename && dialog.error != null)
                }
                .distinctUntilChanged()
                .flatMapLatest { hasError ->
                    if (hasError) snapshotFlow { dialogCategoryNameState.text.toString() }.drop(1) else emptyFlow()
                }
                .collect {
                    dialogState.update { current ->
                        when (current) {
                            is ManageCategoryDialogState.Create ->
                                if (current.error != null) current.copy(error = null) else current
                            is ManageCategoryDialogState.Rename ->
                                if (current.error != null) current.copy(error = null) else current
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
        ManageCategoriesUiState(
            isLoading = false,
            selectedType = type,
            expenseCategories = allCategories.filter { it.category.type == TransactionType.EXPENSE },
            incomeCategories = allCategories.filter { it.category.type == TransactionType.INCOME },
            activeDialog = activeDialog,
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(SHARING_STOP_TIMEOUT_MILLIS),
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
        dialogState.value = ManageCategoryDialogState.Delete(categoryWithCount = categoryWithCount)
    }

    fun onDismissDialog() {
        if (dialogState.value?.isSubmitting == true) return
        dialogCategoryNameState.clearText()
        dialogState.value = null
    }

    fun onConfirmCreate() {
        val current = dialogState.value as? ManageCategoryDialogState.Create ?: return
        if (current.isSubmitting) return

        val targetType = current.type
        val trimmedName = dialogCategoryNameState.text.toString().trim()
        if (trimmedName.isEmpty()) {
            dialogState.update { state ->
                if (state is ManageCategoryDialogState.Create && state.type == targetType) {
                    state.copy(error = NameValidationError.BLANK)
                } else {
                    state
                }
            }
            return
        }

        viewModelScope.launch {
            dialogState.update { state ->
                if (state is ManageCategoryDialogState.Create && state.type == targetType) {
                    state.copy(isSubmitting = true, error = null)
                } else {
                    state
                }
            }
            val result = try {
                transactionsRepository.createCategory(name = trimmedName, type = targetType)
            } finally {
                dialogState.update { state ->
                    if (state is ManageCategoryDialogState.Create && state.type == targetType) {
                        state.copy(isSubmitting = false)
                    } else {
                        state
                    }
                }
            }

            when (result) {
                is CreateTransactionCategoryResult.Success -> {
                    dialogCategoryNameState.clearText()
                    dialogState.update { state ->
                        if (state is ManageCategoryDialogState.Create && state.type == targetType) null else state
                    }
                }

                CreateTransactionCategoryResult.BlankName -> dialogState.update { state ->
                    if (state is ManageCategoryDialogState.Create && state.type == targetType) {
                        state.copy(error = NameValidationError.BLANK)
                    } else {
                        state
                    }
                }

                CreateTransactionCategoryResult.DuplicateName -> dialogState.update { state ->
                    if (state is ManageCategoryDialogState.Create && state.type == targetType) {
                        state.copy(error = NameValidationError.DUPLICATE)
                    } else {
                        state
                    }
                }
            }
        }
    }

    fun onConfirmRename() {
        val current = dialogState.value as? ManageCategoryDialogState.Rename ?: return
        if (current.isSubmitting) return

        val targetId = current.category.id
        val trimmedName = dialogCategoryNameState.text.toString().trim()
        if (trimmedName.isEmpty()) {
            dialogState.update { state ->
                if (state is ManageCategoryDialogState.Rename && state.category.id == targetId) {
                    state.copy(error = NameValidationError.BLANK)
                } else {
                    state
                }
            }
            return
        }

        viewModelScope.launch {
            dialogState.update { state ->
                if (state is ManageCategoryDialogState.Rename && state.category.id == targetId) {
                    state.copy(isSubmitting = true, error = null)
                } else {
                    state
                }
            }
            val result = try {
                transactionsRepository.renameCategory(targetId, trimmedName)
            } finally {
                dialogState.update { state ->
                    if (state is ManageCategoryDialogState.Rename && state.category.id == targetId) {
                        state.copy(isSubmitting = false)
                    } else {
                        state
                    }
                }
            }

            when (result) {
                RenameTransactionCategoryResult.Success -> {
                    dialogCategoryNameState.clearText()
                    dialogState.update { state ->
                        if (state is ManageCategoryDialogState.Rename && state.category.id == targetId) null else state
                    }
                }

                RenameTransactionCategoryResult.BlankName -> dialogState.update { state ->
                    if (state is ManageCategoryDialogState.Rename && state.category.id == targetId) {
                        state.copy(error = NameValidationError.BLANK)
                    } else {
                        state
                    }
                }

                RenameTransactionCategoryResult.DuplicateName -> dialogState.update { state ->
                    if (state is ManageCategoryDialogState.Rename && state.category.id == targetId) {
                        state.copy(error = NameValidationError.DUPLICATE)
                    } else {
                        state
                    }
                }
            }
        }
    }

    fun onConfirmDelete() {
        val current = dialogState.value as? ManageCategoryDialogState.Delete ?: return
        if (current.isSubmitting) return

        val targetId = current.categoryWithCount.category.id
        viewModelScope.launch {
            dialogState.update { state ->
                if (state is ManageCategoryDialogState.Delete && state.categoryWithCount.category.id == targetId) {
                    state.copy(isSubmitting = true)
                } else {
                    state
                }
            }
            var deleted = false
            try {
                transactionsRepository.deleteCategory(targetId)
                deleted = true
            } finally {
                dialogState.update { state ->
                    if (state is ManageCategoryDialogState.Delete && state.categoryWithCount.category.id == targetId) {
                        if (deleted) null else state.copy(isSubmitting = false)
                    } else {
                        state
                    }
                }
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = chremaViewModelFactory { container ->
            ManageCategoriesViewModel(transactionsRepository = container.transactionsRepository)
        }
    }
}
