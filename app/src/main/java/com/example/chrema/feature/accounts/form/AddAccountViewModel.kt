package com.example.chrema.feature.accounts.form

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
import com.example.chrema.core.format.parseCurrencyInput
import com.example.chrema.data.repository.AccountGroup
import com.example.chrema.data.repository.AccountsRepository
import com.example.chrema.data.repository.CreateAccountGroupResult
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

enum class AddAccountNameError {
    BLANK,
}

enum class AddAccountBalanceError {
    INVALID,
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
    val createGroupError: NameValidationError? = null,
    val isCreatingGroup: Boolean = false,
    val isSaved: Boolean = false,
) {
    val selectedGroup: AccountGroup?
        get() = groups.firstOrNull { group -> group.id == selectedGroupId }
}

private data class AddAccountFormState(
    val isLoadingAccount: Boolean = false,
    val selectedGroupId: Long? = null,
    val nameError: AddAccountNameError? = null,
    val balanceError: AddAccountBalanceError? = null,
    val isSaving: Boolean = false,
    val isCreateGroupDialogOpen: Boolean = false,
    val createGroupError: NameValidationError? = null,
    val isCreatingGroup: Boolean = false,
    val isSaved: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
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
        observeAndClearError(
            field = nameState,
            hasError = { it.nameError != null },
            clear = { it.copy(nameError = null) },
        )
        observeAndClearError(
            field = balanceState,
            hasError = { it.balanceError != null },
            clear = { it.copy(balanceError = null) },
        )
        observeAndClearError(
            field = newGroupNameState,
            hasError = { it.createGroupError != null },
            clear = { it.copy(createGroupError = null) },
        )

        if (editingAccountId != null) {
            viewModelScope.launch {
                val account = try {
                    accountsRepository.getAccount(editingAccountId)
                } finally {
                    formState.update { current -> current.copy(isLoadingAccount = false) }
                }
                if (account != null) {
                    nameState.setTextAndPlaceCursorAtEnd(account.name)
                    descriptionState.setTextAndPlaceCursorAtEnd(account.description)
                    balanceState.setTextAndPlaceCursorAtEnd(account.balance.toPlainString())
                    formState.update { current ->
                        current.copy(selectedGroupId = account.groupId)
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
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(SHARING_STOP_TIMEOUT_MILLIS),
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
        if (formState.value.isCreatingGroup) return

        val trimmedName = newGroupNameState.text.toString().trim()
        if (trimmedName.isEmpty()) {
            formState.update { state ->
                state.copy(createGroupError = NameValidationError.BLANK)
            }
            return
        }

        viewModelScope.launch {
            formState.update { state ->
                state.copy(isCreatingGroup = true, createGroupError = null)
            }
            val result = try {
                accountsRepository.createAccountGroup(trimmedName)
            } finally {
                formState.update { state -> state.copy(isCreatingGroup = false) }
            }

            when (result) {
                is CreateAccountGroupResult.Success -> {
                    newGroupNameState.clearText()
                    formState.update { state ->
                        state.copy(
                            selectedGroupId = result.group.id,
                            isCreateGroupDialogOpen = false,
                            createGroupError = null,
                        )
                    }
                }

                CreateAccountGroupResult.BlankName -> {
                    formState.update { state ->
                        state.copy(createGroupError = NameValidationError.BLANK)
                    }
                }

                CreateAccountGroupResult.DuplicateName -> {
                    formState.update { state ->
                        state.copy(createGroupError = NameValidationError.DUPLICATE)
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
            var saved = false
            try {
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
                saved = true
            } finally {
                formState.update { state ->
                    state.copy(
                        isSaving = false,
                        isSaved = saved || state.isSaved,
                    )
                }
            }
        }
    }

    private fun observeAndClearError(
        field: TextFieldState,
        hasError: (AddAccountFormState) -> Boolean,
        clear: (AddAccountFormState) -> AddAccountFormState,
    ) {
        viewModelScope.launch {
            formState
                .map(hasError)
                .distinctUntilChanged()
                .flatMapLatest { active ->
                    if (active) {
                        snapshotFlow { field.text.toString() }.drop(1)
                    } else {
                        emptyFlow()
                    }
                }
                .collect {
                    formState.update { current ->
                        if (hasError(current)) clear(current) else current
                    }
                }
        }
    }

    companion object {
        fun factory(accountId: Long? = null): ViewModelProvider.Factory =
            chremaViewModelFactory { container ->
                AddAccountViewModel(
                    accountsRepository = container.accountsRepository,
                    editingAccountId = accountId,
                )
            }
    }
}
