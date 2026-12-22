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
import com.example.chrema.core.format.parseCurrencyInput
import com.example.chrema.data.repository.AccountGroup
import com.example.chrema.data.repository.AccountsRepository
import com.example.chrema.data.repository.CreateAccountGroupResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AddAccountNameError {
    BLANK,
}

enum class AddAccountBalanceError {
    INVALID,
}

enum class CreateGroupError {
    BLANK,
    DUPLICATE,
}

@Immutable
data class AddAccountUiState(
    val isEditMode: Boolean = false,
    val isLoadingAccount: Boolean = false,
    val selectedGroupId: Long? = null,
    val groups: List<AccountGroup> = emptyList(),
    val nameError: AddAccountNameError? = null,
    val balanceError: AddAccountBalanceError? = null,
    val isSaving: Boolean = false,
    val isCreateGroupDialogOpen: Boolean = false,
    val createGroupError: CreateGroupError? = null,
    val isCreatingGroup: Boolean = false,
    val isSaved: Boolean = false,
) {
    val selectedGroup: AccountGroup?
        get() = groups.firstOrNull { (id) -> id == selectedGroupId }
}

private data class AddAccountFormState(
    val isLoadingAccount: Boolean = false,
    val selectedGroupId: Long? = null,
    val nameError: AddAccountNameError? = null,
    val balanceError: AddAccountBalanceError? = null,
    val isSaving: Boolean = false,
    val isCreateGroupDialogOpen: Boolean = false,
    val createGroupError: CreateGroupError? = null,
    val isCreatingGroup: Boolean = false,
    val isSaved: Boolean = false,
)

class AddAccountViewModel(
    private val accountsRepository: AccountsRepository,
    private val editingAccountId: Long? = null,
) : ViewModel() {

    private val isEditMode: Boolean = editingAccountId != null
    private val formState = MutableStateFlow(
        AddAccountFormState(isLoadingAccount = isEditMode),
    )

    val nameState: TextFieldState = TextFieldState()
    val balanceState: TextFieldState = TextFieldState()
    val descriptionState: TextFieldState = TextFieldState()
    val newGroupNameState: TextFieldState = TextFieldState()

    init {
        viewModelScope.launch {
            snapshotFlow { nameState.text.toString() }
                .drop(1)
                .collect {
                    if (formState.value.nameError != null) {
                        formState.update { current -> current.copy(nameError = null) }
                    }
                }
        }

        viewModelScope.launch {
            snapshotFlow { balanceState.text.toString() }
                .drop(1)
                .collect {
                    if (formState.value.balanceError != null) {
                        formState.update { current -> current.copy(balanceError = null) }
                    }
                }
        }

        viewModelScope.launch {
            snapshotFlow { newGroupNameState.text.toString() }
                .drop(1)
                .collect {
                    if (formState.value.createGroupError != null) {
                        formState.update { current -> current.copy(createGroupError = null) }
                    }
                }
        }

        if (editingAccountId != null) {
            viewModelScope.launch {
                val account = accountsRepository.getAccount(editingAccountId)
                if (account != null) {
                    nameState.setTextAndPlaceCursorAtEnd(account.name)
                    descriptionState.setTextAndPlaceCursorAtEnd(account.description)
                    balanceState.setTextAndPlaceCursorAtEnd(account.balance.toPlainString())
                }
                formState.update { current ->
                    if (account != null) {
                        current.copy(
                            isLoadingAccount = false,
                            selectedGroupId = account.groupId,
                        )
                    } else {
                        current.copy(isLoadingAccount = false)
                    }
                }
            }
        }
    }

    val uiState: StateFlow<AddAccountUiState> = combine(
        formState,
        accountsRepository.observeAccountGroups(),
    ) { form, groups ->
        AddAccountUiState(
            isEditMode = isEditMode,
            isLoadingAccount = form.isLoadingAccount,
            selectedGroupId = form.selectedGroupId,
            groups = groups,
            nameError = form.nameError,
            balanceError = form.balanceError,
            isSaving = form.isSaving,
            isCreateGroupDialogOpen = form.isCreateGroupDialogOpen,
            createGroupError = form.createGroupError,
            isCreatingGroup = form.isCreatingGroup,
            isSaved = form.isSaved,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = AddAccountUiState(
            isEditMode = isEditMode,
            isLoadingAccount = isEditMode,
        ),
    )

    fun onGroupSelected(groupId: Long?) {
        formState.update { current ->
            current.copy(selectedGroupId = groupId)
        }
    }

    fun onOpenCreateGroupDialog() {
        newGroupNameState.clearText()
        formState.update { current ->
            current.copy(
                isCreateGroupDialogOpen = true,
                createGroupError = null,
            )
        }
    }

    fun onDismissCreateGroupDialog() {
        if (formState.value.isCreatingGroup) return
        newGroupNameState.clearText()
        formState.update { current ->
            current.copy(
                isCreateGroupDialogOpen = false,
                createGroupError = null,
            )
        }
    }

    fun onConfirmCreateGroup() {
        val current = formState.value
        if (current.isCreatingGroup) return

        val trimmedName = newGroupNameState.text.toString().trim()
        if (trimmedName.isEmpty()) {
            formState.update { state ->
                state.copy(createGroupError = CreateGroupError.BLANK)
            }
            return
        }

        viewModelScope.launch {
            formState.update { state ->
                state.copy(
                    isCreatingGroup = true,
                    createGroupError = null,
                )
            }

            when (val result = accountsRepository.createAccountGroup(trimmedName)) {
                is CreateAccountGroupResult.Success -> {
                    newGroupNameState.clearText()
                    formState.update { state ->
                        state.copy(
                            selectedGroupId = result.group.id,
                            isCreateGroupDialogOpen = false,
                            createGroupError = null,
                            isCreatingGroup = false,
                        )
                    }
                }

                CreateAccountGroupResult.BlankName -> {
                    formState.update { state ->
                        state.copy(
                            createGroupError = CreateGroupError.BLANK,
                            isCreatingGroup = false,
                        )
                    }
                }

                CreateAccountGroupResult.DuplicateName -> {
                    formState.update { state ->
                        state.copy(
                            createGroupError = CreateGroupError.DUPLICATE,
                            isCreatingGroup = false,
                        )
                    }
                }
            }
        }
    }

    fun onSaveAccount() {
        val current = formState.value
        if (current.isLoadingAccount || current.isSaving || current.isSaved) return

        val trimmedName = nameState.text.toString().trim()
        val parsedBalance = parseCurrencyInput(balanceState.text.toString())
        val trimmedDescription = descriptionState.text.toString().trim()
        val groupId = current.selectedGroupId

        val nameError = if (trimmedName.isEmpty()) AddAccountNameError.BLANK else null
        val balanceError = if (parsedBalance == null) AddAccountBalanceError.INVALID else null

        if ((nameError != null) || (balanceError != null)) {
            formState.update { state ->
                state.copy(
                    nameError = nameError,
                    balanceError = balanceError,
                )
            }
            return
        }

        val validBalance = checkNotNull(parsedBalance)

        viewModelScope.launch {
            formState.update { state -> state.copy(isSaving = true) }
            if (editingAccountId != null) {
                accountsRepository.updateAccount(
                    accountId = editingAccountId,
                    name = trimmedName,
                    groupId = groupId,
                    description = trimmedDescription,
                    balance = validBalance,
                )
            } else {
                accountsRepository.createAccount(
                    name = trimmedName,
                    groupId = groupId,
                    description = trimmedDescription,
                    balance = validBalance,
                )
            }
            formState.update { state ->
                state.copy(
                    isSaving = false,
                    isSaved = true,
                )
            }
        }
    }

    companion object {
        private const val STOP_TIMEOUT_MILLIS = 5_000L

        fun factory(accountId: Long? = null): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = checkNotNull(
                    this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY],
                ) as ChremaApplication
                AddAccountViewModel(
                    accountsRepository = application.appContainer.accountsRepository,
                    editingAccountId = accountId,
                )
            }
        }
    }
}
