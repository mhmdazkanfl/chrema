package com.example.chrema.feature.accounts

import android.content.res.Configuration
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.example.chrema.R
import com.example.chrema.core.format.LocaleCurrencyFormatSpec
import com.example.chrema.core.format.LocaleCurrencyVisualTransformation
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.core.format.sanitizeCurrencyInput
import com.example.chrema.data.repository.AccountGroup
import com.example.chrema.navigation.AddAccountNavKey
import com.example.chrema.navigation.EditAccountNavKey
import com.example.chrema.ui.theme.ChremaTheme
import java.math.BigDecimal
import java.util.Locale

private val FORM_HORIZONTAL_PADDING = 20.dp

fun EntryProviderScope<NavKey>.addAccountEntry(
    onNavigateBack: () -> Unit,
) {
    entry<AddAccountNavKey> {
        AccountFormRoute(
            accountId = null,
            onNavigateBack = onNavigateBack,
        )
    }
}

fun EntryProviderScope<NavKey>.editAccountEntry(
    onNavigateBack: () -> Unit,
) {
    entry<EditAccountNavKey> { (accountId) ->
        AccountFormRoute(
            accountId = accountId,
            onNavigateBack = onNavigateBack,
        )
    }
}

@Composable
private fun AccountFormRoute(
    accountId: Long?,
    onNavigateBack: () -> Unit,
) {
    val addAccountViewModel: AddAccountViewModel = viewModel(
        factory = AddAccountViewModel.factory(accountId = accountId),
    )
    val uiState by addAccountViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) {
            onNavigateBack()
        }
    }

    AddAccountScreen(
        uiState = uiState,
        onNavigateBack = onNavigateBack,
        onNameChange = addAccountViewModel::onNameChange,
        onGroupSelected = addAccountViewModel::onGroupSelected,
        onDescriptionChange = addAccountViewModel::onDescriptionChange,
        onBalanceInputChange = addAccountViewModel::onBalanceInputChange,
        onOpenCreateGroupDialog = addAccountViewModel::onOpenCreateGroupDialog,
        onDismissCreateGroupDialog = addAccountViewModel::onDismissCreateGroupDialog,
        onNewGroupNameChange = addAccountViewModel::onNewGroupNameChange,
        onConfirmCreateGroup = addAccountViewModel::onConfirmCreateGroup,
        onSaveAccount = addAccountViewModel::onSaveAccount,
    )
}

@Composable
fun AddAccountScreen(
    uiState: AddAccountUiState,
    onNavigateBack: () -> Unit,
    onNameChange: (String) -> Unit,
    onGroupSelected: (Long?) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onBalanceInputChange: (String) -> Unit,
    onOpenCreateGroupDialog: () -> Unit,
    onDismissCreateGroupDialog: () -> Unit,
    onNewGroupNameChange: (String) -> Unit,
    onConfirmCreateGroup: () -> Unit,
    onSaveAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    val isScrolled by remember {
        derivedStateOf { scrollState.value > 0 }
    }

    val configuration = LocalConfiguration.current
    val locale = remember(configuration) {
        val configLocale = configuration.locales[0]
        if ((configLocale != null) && configLocale.country.isNotEmpty()) {
            configLocale
        } else {
            Locale.getDefault()
        }
    }
    val currencySpec = remember(locale) {
        LocaleCurrencyFormatSpec.forLocale(locale)
    }
    val currencyVisualTransformation = remember(currencySpec) {
        LocaleCurrencyVisualTransformation(currencySpec)
    }
    val zeroBalancePlaceholder = remember(locale) {
        formatCurrency(amount = BigDecimal.ZERO, locale = locale)
    }

    var isGroupDropdownExpanded by remember { mutableStateOf(value = false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        AddAccountTopBar(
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

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = FORM_HORIZONTAL_PADDING, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OutlinedTextField(
                value = uiState.name,
                onValueChange = onNameChange,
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
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            AccountGroupDropdownField(
                groups = uiState.groups,
                selectedGroup = uiState.selectedGroup,
                expanded = isGroupDropdownExpanded,
                onExpandedChange = { isGroupDropdownExpanded = it },
                onSelectGroup = { groupId ->
                    isGroupDropdownExpanded = false
                    onGroupSelected(groupId)
                },
                onCreateNewGroup = {
                    isGroupDropdownExpanded = false
                    onOpenCreateGroupDialog()
                },
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = uiState.balanceInput,
                onValueChange = { raw ->
                    onBalanceInputChange(sanitizeCurrencyInput(raw = raw, spec = currencySpec))
                },
                label = { Text(text = stringResource(R.string.add_account_balance_label)) },
                placeholder = {
                    Text(
                        text = zeroBalancePlaceholder,
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                    )
                },
                textStyle = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                visualTransformation = currencyVisualTransformation,
                isError = uiState.balanceError != null,
                supportingText = uiState.balanceError?.let { error ->
                    {
                        Text(
                            text = when (error) {
                                AddAccountBalanceError.INVALID ->
                                    stringResource(R.string.add_account_balance_error_invalid)
                            },
                        )
                    }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                value = uiState.description,
                onValueChange = onDescriptionChange,
                label = { Text(text = stringResource(R.string.add_account_description_label)) },
                placeholder = {
                    Text(text = stringResource(R.string.add_account_description_placeholder))
                },
                minLines = 3,
                maxLines = 5,
                shape = MaterialTheme.shapes.medium,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Default,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Button(
                    onClick = onSaveAccount,
                    enabled = !uiState.isSaving && !uiState.isLoadingAccount,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = FORM_HORIZONTAL_PADDING, vertical = 14.dp)
                        .heightIn(min = 52.dp),
                ) {
                    Text(
                        text = stringResource(
                            if (uiState.isEditMode) {
                                R.string.edit_account_save_button
                            } else {
                                R.string.add_account_save_button
                            },
                        ),
                        style = MaterialTheme.typography.titleSmallEmphasized,
                    )
                }
            }
        }
    }

    if (uiState.isCreateGroupDialogOpen) {
        CreateAccountGroupDialog(
            groupName = uiState.newGroupName,
            error = uiState.createGroupError,
            isCreating = uiState.isCreatingGroup,
            onGroupNameChange = onNewGroupNameChange,
            onDismissRequest = onDismissCreateGroupDialog,
            onConfirm = onConfirmCreateGroup,
        )
    }
}

@Composable
private fun AddAccountTopBar(
    title: String,
    isScrolled: Boolean,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val containerColor by animateColorAsState(
        targetValue = if (isScrolled) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "addAccountTopBarColor",
    )
    val dividerAlpha by animateFloatAsState(
        targetValue = if (isScrolled) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "addAccountTopBarDividerAlpha",
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = containerColor,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                IconButton(onClick = onNavigateBack) {
                    Icon(
                        painter = painterResource(R.drawable.ic_arrow_back),
                        contentDescription = stringResource(R.string.action_back),
                    )
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = dividerAlpha),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountGroupDropdownField(
    groups: List<AccountGroup>,
    selectedGroup: AccountGroup?,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelectGroup: (Long?) -> Unit,
    onCreateNewGroup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "groupDropdownChevronRotation",
    )

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = onExpandedChange,
        modifier = modifier,
    ) {
        OutlinedTextField(
            value = selectedGroup?.name.orEmpty(),
            onValueChange = {},
            readOnly = true,
            label = { Text(text = stringResource(R.string.add_account_group_label)) },
            placeholder = { Text(text = stringResource(R.string.add_account_group_placeholder)) },
            trailingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_keyboard_arrow_down),
                    contentDescription = null,
                    modifier = Modifier.rotate(chevronRotation),
                )
            },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) },
            shape = MaterialTheme.shapes.large,
        ) {
            val isNoneSelected = selectedGroup == null
            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(R.string.add_account_group_none),
                        style = if (isNoneSelected) {
                            MaterialTheme.typography.titleSmallEmphasized
                        } else {
                            MaterialTheme.typography.bodyLarge
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                trailingIcon = if (isNoneSelected) {
                    {
                        Icon(
                            painter = painterResource(R.drawable.ic_check),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                } else {
                    null
                },
                onClick = { onSelectGroup(null) },
            )

            groups.forEach { group ->
                val isSelected = selectedGroup?.id == group.id
                DropdownMenuItem(
                    text = {
                        Text(
                            text = group.name,
                            style = if (isSelected) {
                                MaterialTheme.typography.titleSmallEmphasized
                            } else {
                                MaterialTheme.typography.bodyLarge
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    trailingIcon = if (isSelected) {
                        {
                            Icon(
                                painter = painterResource(R.drawable.ic_check),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    } else {
                        null
                    },
                    onClick = { onSelectGroup(group.id) },
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 4.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )

            DropdownMenuItem(
                text = {
                    Text(
                        text = stringResource(R.string.add_account_group_create_action),
                        style = MaterialTheme.typography.titleSmallEmphasized,
                        color = MaterialTheme.colorScheme.primary,
                    )
                },
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_add),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                },
                onClick = onCreateNewGroup,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateAccountGroupDialog(
    groupName: String,
    error: CreateGroupError?,
    isCreating: Boolean,
    onGroupNameChange: (String) -> Unit,
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BasicAlertDialog(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
            ) {
                Text(
                    text = stringResource(R.string.create_group_dialog_title),
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(R.string.create_group_dialog_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = groupName,
                    onValueChange = onGroupNameChange,
                    label = { Text(text = stringResource(R.string.create_group_name_label)) },
                    placeholder = {
                        Text(text = stringResource(R.string.create_group_name_placeholder))
                    },
                    isError = error != null,
                    supportingText = error?.let { groupError ->
                        {
                            Text(
                                text = when (groupError) {
                                    CreateGroupError.BLANK ->
                                        stringResource(R.string.create_group_error_blank)

                                    CreateGroupError.DUPLICATE ->
                                        stringResource(R.string.create_group_error_duplicate)
                                },
                            )
                        }
                    },
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { onConfirm() },
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onDismissRequest,
                        enabled = !isCreating,
                    ) {
                        Text(text = stringResource(R.string.action_cancel))
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Button(
                        onClick = onConfirm,
                        enabled = !isCreating,
                    ) {
                        Text(text = stringResource(R.string.action_create))
                    }
                }
            }
        }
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
                    name = "Main Checking",
                    selectedGroupId = 1,
                    description = "Primary everyday account",
                    balanceInput = "5250.50",
                    groups = listOf(
                        AccountGroup(id = 1, name = "Bank"),
                        AccountGroup(id = 2, name = "Cash"),
                    ),
                ),
                onNavigateBack = {},
                onNameChange = {},
                onGroupSelected = {},
                onDescriptionChange = {},
                onBalanceInputChange = {},
                onOpenCreateGroupDialog = {},
                onDismissCreateGroupDialog = {},
                onNewGroupNameChange = {},
                onConfirmCreateGroup = {},
                onSaveAccount = {},
            )
        }
    }
}
