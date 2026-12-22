package com.example.chrema.feature.accounts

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
import com.example.chrema.data.repository.AccountGroup
import com.example.chrema.data.repository.AccountGroupWithCount
import com.example.chrema.data.repository.AccountsRepository
import com.example.chrema.data.repository.CreateAccountGroupResult
import com.example.chrema.data.repository.RenameAccountGroupResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
sealed interface ManageGroupDialogState {
    val isSubmitting: Boolean

    @Immutable
    data class Create(
        val error: AccountGroupNameError? = null,
        override val isSubmitting: Boolean = false,
    ) : ManageGroupDialogState

    @Immutable
    data class Rename(
        val group: AccountGroup,
        val error: AccountGroupNameError? = null,
        override val isSubmitting: Boolean = false,
    ) : ManageGroupDialogState

    @Immutable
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

class ManageAccountGroupsViewModel(
    private val accountsRepository: AccountsRepository,
) : ViewModel() {

    private val dialogState = MutableStateFlow<ManageGroupDialogState?>(null)

    val dialogGroupNameState: TextFieldState = TextFieldState()

    init {
        viewModelScope.launch {
            snapshotFlow { dialogGroupNameState.text.toString() }
                .drop(1)
                .collect {
                    dialogState.update { current ->
                        when (current) {
                            is ManageGroupDialogState.Create -> {
                                if (current.error != null) current.copy(error = null) else current
                            }

                            is ManageGroupDialogState.Rename -> {
                                if (current.error != null) current.copy(error = null) else current
                            }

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
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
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
        dialogState.value = ManageGroupDialogState.Delete(
            groupWithCount = groupWithCount,
        )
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
            dialogState.value = current.copy(error = AccountGroupNameError.BLANK)
            return
        }

        viewModelScope.launch {
            dialogState.value = current.copy(isSubmitting = true, error = null)
            when (accountsRepository.createAccountGroup(trimmedName)) {
                is CreateAccountGroupResult.Success -> {
                    dialogGroupNameState.clearText()
                    dialogState.value = null
                }

                CreateAccountGroupResult.BlankName -> {
                    dialogState.value = current.copy(
                        isSubmitting = false,
                        error = AccountGroupNameError.BLANK,
                    )
                }

                CreateAccountGroupResult.DuplicateName -> {
                    dialogState.value = current.copy(
                        isSubmitting = false,
                        error = AccountGroupNameError.DUPLICATE,
                    )
                }
            }
        }
    }

    fun onConfirmRename() {
        val current = dialogState.value as? ManageGroupDialogState.Rename ?: return
        if (current.isSubmitting) return

        val trimmedName = dialogGroupNameState.text.toString().trim()
        if (trimmedName.isEmpty()) {
            dialogState.value = current.copy(error = AccountGroupNameError.BLANK)
            return
        }

        viewModelScope.launch {
            dialogState.value = current.copy(isSubmitting = true, error = null)
            when (accountsRepository.renameAccountGroup(current.group.id, trimmedName)) {
                RenameAccountGroupResult.Success -> {
                    dialogGroupNameState.clearText()
                    dialogState.value = null
                }

                RenameAccountGroupResult.BlankName -> {
                    dialogState.value = current.copy(
                        isSubmitting = false,
                        error = AccountGroupNameError.BLANK,
                    )
                }

                RenameAccountGroupResult.DuplicateName -> {
                    dialogState.value = current.copy(
                        isSubmitting = false,
                        error = AccountGroupNameError.DUPLICATE,
                    )
                }
            }
        }
    }

    fun onConfirmDelete() {
        val current = dialogState.value as? ManageGroupDialogState.Delete ?: return
        if (current.isSubmitting) return

        viewModelScope.launch {
            dialogState.value = current.copy(isSubmitting = true)
            accountsRepository.deleteAccountGroup(current.groupWithCount.group.id)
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
                ManageAccountGroupsViewModel(
                    accountsRepository = application.appContainer.accountsRepository,
                )
            }
        }
    }
}
