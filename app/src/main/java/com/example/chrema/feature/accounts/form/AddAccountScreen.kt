package com.example.chrema.feature.accounts.form

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import com.example.chrema.R
import com.example.chrema.core.format.rememberAppLocale
import com.example.chrema.core.format.rememberCurrencyInputFormatters
import com.example.chrema.data.repository.AccountGroup
import com.example.chrema.ui.ChremaTopAppBar
import com.example.chrema.ui.components.ChremaChipSelectorSection
import com.example.chrema.ui.components.ChremaCurrencyTextField
import com.example.chrema.ui.components.ChremaDockedSaveBar
import com.example.chrema.ui.components.ChremaNameEditorDialog
import com.example.chrema.ui.components.NameValidationError
import com.example.chrema.ui.components.rememberIsScrolledState
import com.example.chrema.ui.theme.ChremaTheme
import com.example.chrema.ui.theme.ChremaThemeDefaults

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AddAccountScreen(
    uiState: AddAccountUiState,
    nameState: TextFieldState,
    balanceState: TextFieldState,
    descriptionState: TextFieldState,
    newGroupNameState: TextFieldState,
    onNavigateBack: () -> Unit,
    onGroupSelected: (Long?) -> Unit,
    onOpenCreateGroupDialog: () -> Unit,
    onDismissCreateGroupDialog: () -> Unit,
    onConfirmCreateGroup: () -> Unit,
    onSaveAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val scrollState = rememberScrollState()
    val isScrolled by scrollState.rememberIsScrolledState()
    val locale = rememberAppLocale()
    val currencyFormatters = rememberCurrencyInputFormatters(
        locale = locale,
        allowNegative = true,
        includeAffixes = false,
    )

    Column(modifier = modifier.fillMaxSize()) {
        ChremaTopAppBar(
            title = stringResource(
                if (uiState.isEditMode) {
                    R.string.edit_account_title
                } else {
                    R.string.add_account_title
                },
            ),
            isScrolled = isScrolled,
            onNavigateBack = onNavigateBack,
        )

        if (uiState.isLoadingAccount) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                LoadingIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(horizontal = spacing.screenHorizontal, vertical = spacing.screenTop),
                verticalArrangement = Arrangement.spacedBy(spacing.formFieldGap),
            ) {
                OutlinedTextField(
                    state = nameState,
                    labelPosition = TextFieldLabelPosition.Inside(),
                    label = { Text(text = stringResource(R.string.add_account_name_label)) },
                    placeholder = { Text(text = stringResource(R.string.add_account_name_placeholder)) },
                    isError = uiState.nameError != null,
                    supportingText = uiState.nameError?.let { error ->
                        {
                            Text(
                                text = when (error) {
                                    AddAccountNameError.BLANK ->
                                        stringResource(R.string.add_account_name_error_blank)
                                },
                            )
                        }
                    },
                    lineLimits = TextFieldLineLimits.SingleLine,
                    shape = OutlinedTextFieldDefaults.roundedShape,
                    colors = OutlinedTextFieldDefaults.tonalColors(),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                AccountGroupSelector(
                    groups = uiState.groups,
                    selectedGroupId = uiState.selectedGroupId,
                    onSelectGroup = onGroupSelected,
                    onCreateNewGroup = onOpenCreateGroupDialog,
                    modifier = Modifier.fillMaxWidth(),
                )

                ChremaCurrencyTextField(
                    state = balanceState,
                    formatters = currencyFormatters,
                    label = { Text(text = stringResource(R.string.add_account_balance_label)) },
                    errorText = uiState.balanceError?.let { error ->
                        when (error) {
                            AddAccountBalanceError.INVALID ->
                                stringResource(R.string.add_account_balance_error_invalid)
                        }
                    },
                    imeAction = ImeAction.Next,
                )

                OutlinedTextField(
                    state = descriptionState,
                    labelPosition = TextFieldLabelPosition.Inside(),
                    label = { Text(text = stringResource(R.string.add_account_description_label)) },
                    placeholder = {
                        Text(text = stringResource(R.string.add_account_description_placeholder))
                    },
                    lineLimits = TextFieldLineLimits.MultiLine(
                        minHeightInLines = 3,
                        maxHeightInLines = 5,
                    ),
                    shape = OutlinedTextFieldDefaults.roundedShape,
                    colors = OutlinedTextFieldDefaults.tonalColors(),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Default,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        ChremaDockedSaveBar(
            label = stringResource(
                if (uiState.isEditMode) {
                    R.string.edit_account_save_button
                } else {
                    R.string.add_account_save_button
                },
            ),
            enabled = !uiState.isSaving && !uiState.isLoadingAccount,
            onClick = onSaveAccount,
        )
    }

    if (uiState.isCreateGroupDialogOpen) {
        ChremaNameEditorDialog(
            title = stringResource(R.string.create_group_dialog_title),
            subtitle = stringResource(R.string.create_group_dialog_subtitle),
            fieldLabel = stringResource(R.string.create_group_name_label),
            placeholder = stringResource(R.string.create_group_name_placeholder),
            confirmLabel = stringResource(R.string.action_create),
            nameState = newGroupNameState,
            errorText = uiState.createGroupError?.let { error ->
                when (error) {
                    NameValidationError.BLANK ->
                        stringResource(R.string.create_group_error_blank)

                    NameValidationError.DUPLICATE ->
                        stringResource(R.string.create_group_error_duplicate)
                }
            },
            isSubmitting = uiState.isCreatingGroup,
            onDismissRequest = onDismissCreateGroupDialog,
            onConfirm = onConfirmCreateGroup,
        )
    }
}

@Composable
private fun AccountGroupSelector(
    groups: List<AccountGroup>,
    selectedGroupId: Long?,
    onSelectGroup: (Long?) -> Unit,
    onCreateNewGroup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.xxs),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.add_account_group_label),
                style = MaterialTheme.typography.titleSmallEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.add_account_group_placeholder),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        ChremaChipSelectorSection(
            items = groups,
            itemKey = AccountGroup::id,
            itemLabel = AccountGroup::name,
            isSelected = { group -> group.id == selectedGroupId },
            onToggleItem = { group ->
                onSelectGroup(if (group.id == selectedGroupId) null else group.id)
            },
            createLabel = stringResource(R.string.add_account_group_create_action),
            onCreateClick = onCreateNewGroup,
        )
    }
}

@Preview(name = "Add Account - Light", showBackground = true)
@Preview(
    name = "Add Account - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun AddAccountScreenPreview() {
    ChremaTheme {
        Surface {
            AddAccountScreen(
                uiState = AddAccountUiState(
                    selectedGroupId = 1,
                    groups = listOf(
                        AccountGroup(id = 1, name = "Bank"),
                        AccountGroup(id = 2, name = "Cash"),
                        AccountGroup(id = 3, name = "Savings"),
                        AccountGroup(id = 4, name = "E-Wallet"),
                    ),
                ),
                nameState = rememberTextFieldState(initialText = "Main Checking"),
                balanceState = rememberTextFieldState(initialText = "5250.50"),
                descriptionState = rememberTextFieldState(
                    initialText = "Primary everyday account",
                ),
                newGroupNameState = rememberTextFieldState(),
                onNavigateBack = {},
                onGroupSelected = {},
                onOpenCreateGroupDialog = {},
                onDismissCreateGroupDialog = {},
                onConfirmCreateGroup = {},
                onSaveAccount = {},
            )
        }
    }
}
