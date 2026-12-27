package com.example.chrema.feature.accounts.groups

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
import com.example.chrema.data.repository.AccountGroup
import com.example.chrema.data.repository.AccountGroupWithCount
import com.example.chrema.data.repository.AccountsRepository
import com.example.chrema.data.repository.CreateAccountGroupResult
import com.example.chrema.data.repository.RenameAccountGroupResult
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

sealed interface ManageGroupDialogState {
    val isSubmitting: Boolean

    data class Create(
        val error: NameValidationError? = null,
        override val isSubmitting: Boolean = false,
    ) : ManageGroupDialogState

    data class Rename(
        val group: AccountGroup,
        val error: NameValidationError? = null,
        override val isSubmitting: Boolean = false,
    ) : ManageGroupDialogState

    data class Delete(
        val groupWithCount: AccountGroupWithCount,
        override val isSubmitting: Boolean = false,
    ) : ManageGroupDialogState
}

@Immutable
data class ManageAccountGroupsUiState(
    val isLoading: Boolean = true,
    val groups: List<AccountGroupWithCount> = emptyList(),
    val activeDialog: ManageGroupDialogState? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class ManageAccountGroupsViewModel(
    private val accountsRepository: AccountsRepository,
) : ViewModel() {

    private val dialogState = MutableStateFlow<ManageGroupDialogState?>(null)

    val dialogGroupNameState: TextFieldState = TextFieldState()

    init {
        viewModelScope.launch {
            dialogState
                .map { dialog ->
                    (dialog is ManageGroupDialogState.Create && dialog.error != null) ||
                        (dialog is ManageGroupDialogState.Rename && dialog.error != null)
                }
                .distinctUntilChanged()
                .flatMapLatest { hasError ->
                    if (hasError) {
                        snapshotFlow { dialogGroupNameState.text.toString() }.drop(1)
                    } else {
                        emptyFlow()
                    }
                }
                .collect {
                    dialogState.update { current ->
                        when (current) {
                            is ManageGroupDialogState.Create ->
                                if (current.error != null) current.copy(error = null) else current

                            is ManageGroupDialogState.Rename ->
                                if (current.error != null) current.copy(error = null) else current

                            is ManageGroupDialogState.Delete, null -> current
                        }
                    }
                }
        }
    }

    val uiState: StateFlow<ManageAccountGroupsUiState> = combine(
        accountsRepository.observeAccountGroupsWithCounts(),
        dialogState,
    ) { groups, activeDialog ->
        ManageAccountGroupsUiState(
            isLoading = false,
            groups = groups,
            activeDialog = activeDialog,
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(SHARING_STOP_TIMEOUT_MILLIS),
        initialValue = ManageAccountGroupsUiState(),
    )

    fun onOpenCreateDialog() {
        dialogGroupNameState.clearText()
        dialogState.value = ManageGroupDialogState.Create()
    }

    fun onOpenRenameDialog(group: AccountGroup) {
        dialogGroupNameState.setTextAndPlaceCursorAtEnd(group.name)
        dialogState.value = ManageGroupDialogState.Rename(group = group)
    }

    fun onOpenDeleteDialog(groupWithCount: AccountGroupWithCount) {
        dialogState.value = ManageGroupDialogState.Delete(groupWithCount = groupWithCount)
    }

    fun onDismissDialog() {
        if (dialogState.value?.isSubmitting == true) return
        dialogGroupNameState.clearText()
        dialogState.value = null
    }

    fun onConfirmCreate() {
        val current = dialogState.value as? ManageGroupDialogState.Create ?: return
        if (current.isSubmitting) return

        val trimmedName = dialogGroupNameState.text.toString().trim()
        if (trimmedName.isEmpty()) {
            dialogState.update { state ->
                if (state is ManageGroupDialogState.Create) {
                    state.copy(error = NameValidationError.BLANK)
                } else {
                    state
                }
            }
            return
        }

        viewModelScope.launch {
            dialogState.update { state ->
                if (state is ManageGroupDialogState.Create) {
                    state.copy(isSubmitting = true, error = null)
                } else {
                    state
                }
            }
            val result = try {
                accountsRepository.createAccountGroup(trimmedName)
            } finally {
                dialogState.update { state ->
                    if (state is ManageGroupDialogState.Create) {
                        state.copy(isSubmitting = false)
                    } else {
                        state
                    }
                }
            }

            when (result) {
                is CreateAccountGroupResult.Success -> {
                    dialogGroupNameState.clearText()
                    dialogState.update { state ->
                        if (state is ManageGroupDialogState.Create) null else state
                    }
                }

                CreateAccountGroupResult.BlankName -> {
                    dialogState.update { state ->
                        if (state is ManageGroupDialogState.Create) {
                            state.copy(error = NameValidationError.BLANK)
                        } else {
                            state
                        }
                    }
                }

                CreateAccountGroupResult.DuplicateName -> {
                    dialogState.update { state ->
                        if (state is ManageGroupDialogState.Create) {
                            state.copy(error = NameValidationError.DUPLICATE)
                        } else {
                            state
                        }
                    }
                }
            }
        }
    }

    fun onConfirmRename() {
        val current = dialogState.value as? ManageGroupDialogState.Rename ?: return
        if (current.isSubmitting) return

        val targetGroupId = current.group.id
        val trimmedName = dialogGroupNameState.text.toString().trim()
        if (trimmedName.isEmpty()) {
            dialogState.update { state ->
                if (state is ManageGroupDialogState.Rename && state.group.id == targetGroupId) {
                    state.copy(error = NameValidationError.BLANK)
                } else {
                    state
                }
            }
            return
        }

        viewModelScope.launch {
            dialogState.update { state ->
                if (state is ManageGroupDialogState.Rename && state.group.id == targetGroupId) {
                    state.copy(isSubmitting = true, error = null)
                } else {
                    state
                }
            }
            val result = try {
                accountsRepository.renameAccountGroup(targetGroupId, trimmedName)
            } finally {
                dialogState.update { state ->
                    if (state is ManageGroupDialogState.Rename && state.group.id == targetGroupId) {
                        state.copy(isSubmitting = false)
                    } else {
                        state
                    }
                }
            }

            when (result) {
                RenameAccountGroupResult.Success -> {
                    dialogGroupNameState.clearText()
                    dialogState.update { state ->
                        if (state is ManageGroupDialogState.Rename && state.group.id == targetGroupId) {
                            null
                        } else {
                            state
                        }
                    }
                }

                RenameAccountGroupResult.BlankName -> {
                    dialogState.update { state ->
                        if (state is ManageGroupDialogState.Rename && state.group.id == targetGroupId) {
                            state.copy(error = NameValidationError.BLANK)
                        } else {
                            state
                        }
                    }
                }

                RenameAccountGroupResult.DuplicateName -> {
                    dialogState.update { state ->
                        if (state is ManageGroupDialogState.Rename && state.group.id == targetGroupId) {
                            state.copy(error = NameValidationError.DUPLICATE)
                        } else {
                            state
                        }
                    }
                }
            }
        }
    }

    fun onConfirmDelete() {
        val current = dialogState.value as? ManageGroupDialogState.Delete ?: return
        if (current.isSubmitting) return

        val targetGroupId = current.groupWithCount.group.id
        viewModelScope.launch {
            dialogState.update { state ->
                if (state is ManageGroupDialogState.Delete && state.groupWithCount.group.id == targetGroupId) {
                    state.copy(isSubmitting = true)
                } else {
                    state
                }
            }
            var deleted = false
            try {
                accountsRepository.deleteAccountGroup(targetGroupId)
                deleted = true
            } finally {
                dialogState.update { state ->
                    if (state is ManageGroupDialogState.Delete && state.groupWithCount.group.id == targetGroupId) {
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
            ManageAccountGroupsViewModel(accountsRepository = container.accountsRepository)
        }
    }
}
