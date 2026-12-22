package com.example.chrema.feature.accounts

import androidx.compose.runtime.Immutable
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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AddAccountNameError {
    BLANK,
}

enum class AddAccountGroupError {
    REQUIRED,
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
    val name: String = "",
    val selectedGroupId: Long? = null,
    val description: String = "",
    val balanceInput: String = "",
    val groups: List<AccountGroup> = emptyList(),
    val nameError: AddAccountNameError? = null,
    val groupError: AddAccountGroupError? = null,
    val balanceError: AddAccountBalanceError? = null,
    val isSaving: Boolean = false,
    val isCreateGroupDialogOpen: Boolean = false,
    val newGroupName: String = "",
    val createGroupError: CreateGroupError? = null,
    val isCreatingGroup: Boolean = false,
    val isSaved: Boolean = false,
) {
    val selectedGroup: AccountGroup?
        get() = groups.firstOrNull { (id) -> id == selectedGroupId }
}

private data class AddAccountFormState(
    val isLoadingAccount: Boolean = false,
    val name: String = "",
    val selectedGroupId: Long? = null,
    val description: String = "",
    val balanceInput: String = "",
    val nameError: AddAccountNameError? = null,
    val groupError: AddAccountGroupError? = null,
    val balanceError: AddAccountBalanceError? = null,
    val isSaving: Boolean = false,
    val isCreateGroupDialogOpen: Boolean = false,
    val newGroupName: String = "",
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

    init {
        if (editingAccountId != null) {
            viewModelScope.launch {
                val account = accountsRepository.getAccount(editingAccountId)
                formState.update { current ->
                    if (account != null) {
                        current.copy(
                            isLoadingAccount = false,
                            name = account.name,
                            selectedGroupId = account.groupId,
                            description = account.description,
                            balanceInput = account.balance.toPlainString(),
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
            name = form.name,
            selectedGroupId = form.selectedGroupId,
            description = form.description,
            balanceInput = form.balanceInput,
            groups = groups,
            nameError = form.nameError,
            groupError = form.groupError,
            balanceError = form.balanceError,
            isSaving = form.isSaving,
            isCreateGroupDialogOpen = form.isCreateGroupDialogOpen,
            newGroupName = form.newGroupName,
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

    fun onNameChange(value: String) {
        formState.update { current ->
            current.copy(
                name = value,
                nameError = null,
            )
        }
    }

    fun onGroupSelected(groupId: Long) {
        formState.update { current ->
            current.copy(
                selectedGroupId = groupId,
                groupError = null,
            )
        }
    }

    fun onDescriptionChange(value: String) {
        formState.update { current ->
            current.copy(description = value)
        }
    }

    fun onBalanceInputChange(sanitizedValue: String) {
        formState.update { current ->
            current.copy(
                balanceInput = sanitizedValue,
                balanceError = null,
            )
        }
    }

    fun onOpenCreateGroupDialog() {
        formState.update { current ->
            current.copy(
                isCreateGroupDialogOpen = true,
                newGroupName = "",
                createGroupError = null,
            )
        }
    }

    fun onDismissCreateGroupDialog() {
        formState.update { current ->
            if (current.isCreatingGroup) {
                current
            } else {
                current.copy(
                    isCreateGroupDialogOpen = false,
                    newGroupName = "",
                    createGroupError = null,
                )
            }
        }
    }

    fun onNewGroupNameChange(value: String) {
        formState.update { current ->
            current.copy(
                newGroupName = value,
                createGroupError = null,
            )
        }
    }

    fun onConfirmCreateGroup() {
        val current = formState.value
        if (current.isCreatingGroup) return

        val trimmedName = current.newGroupName.trim()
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
                    formState.update { state ->
                        state.copy(
                            selectedGroupId = result.group.id,
                            groupError = null,
                            isCreateGroupDialogOpen = false,
                            newGroupName = "",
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

        val trimmedName = current.name.trim()
        val parsedBalance = parseCurrencyInput(current.balanceInput)
        val groupId = current.selectedGroupId

        val nameError = if (trimmedName.isEmpty()) AddAccountNameError.BLANK else null
        val groupError = if (groupId == null) AddAccountGroupError.REQUIRED else null
        val balanceError = if (parsedBalance == null) AddAccountBalanceError.INVALID else null

        if ((nameError != null) || (groupError != null) || (balanceError != null)) {
            formState.update { state ->
                state.copy(
                    nameError = nameError,
                    groupError = groupError,
                    balanceError = balanceError,
                )
            }
            return
        }

        val validGroupId = checkNotNull(groupId)
        val validBalance = checkNotNull(parsedBalance)

        viewModelScope.launch {
            formState.update { state -> state.copy(isSaving = true) }
            if (editingAccountId != null) {
                accountsRepository.updateAccount(
                    accountId = editingAccountId,
                    name = trimmedName,
                    groupId = validGroupId,
                    description = current.description.trim(),
                    balance = validBalance,
                )
            } else {
                accountsRepository.createAccount(
                    name = trimmedName,
                    groupId = validGroupId,
                    description = current.description.trim(),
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
