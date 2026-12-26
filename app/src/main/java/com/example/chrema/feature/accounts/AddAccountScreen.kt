package com.example.chrema.feature.accounts

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.FilledTonalToggleButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.material3.ToggleButtonSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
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
import com.example.chrema.core.format.LocaleCurrencyInputTransformation
import com.example.chrema.core.format.LocaleCurrencyOutputTransformation
import com.example.chrema.data.repository.AccountGroup
import com.example.chrema.navigation.AddAccountNavKey
import com.example.chrema.navigation.EditAccountNavKey
import com.example.chrema.ui.ChremaTopAppBar
import com.example.chrema.ui.theme.ChremaTheme
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.util.Locale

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
        nameState = addAccountViewModel.nameState,
        balanceState = addAccountViewModel.balanceState,
        descriptionState = addAccountViewModel.descriptionState,
        newGroupNameState = addAccountViewModel.newGroupNameState,
        onNavigateBack = onNavigateBack,
        onGroupSelected = addAccountViewModel::onGroupSelected,
        onOpenCreateGroupDialog = addAccountViewModel::onOpenCreateGroupDialog,
        onDismissCreateGroupDialog = addAccountViewModel::onDismissCreateGroupDialog,
        onConfirmCreateGroup = addAccountViewModel::onConfirmCreateGroup,
        onSaveAccount = addAccountViewModel::onSaveAccount,
    )
}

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
    val currencyInputTransformation = remember(currencySpec) {
        LocaleCurrencyInputTransformation(currencySpec)
    }
    val currencyOutputTransformation = remember(currencySpec) {
        LocaleCurrencyOutputTransformation(
            spec = currencySpec,
            includeAffixes = false,
        )
    }
    val zeroBalancePlaceholder = remember(currencySpec) {
        if (currencySpec.maxFractionDigits > 0) {
            "0${currencySpec.decimalSeparator}${"0".repeat(currencySpec.maxFractionDigits)}"
        } else {
            "0"
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
    ) {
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
                selectedGroup = uiState.selectedGroup,
                onSelectGroup = onGroupSelected,
                onCreateNewGroup = onOpenCreateGroupDialog,
                modifier = Modifier.fillMaxWidth(),
            )

            OutlinedTextField(
                state = balanceState,
                labelPosition = TextFieldLabelPosition.Inside(),
                label = { Text(text = stringResource(R.string.add_account_balance_label)) },
                prefix = if (currencySpec.currencySymbol.isNotEmpty()) {
                    {
                        Text(
                            text = currencySpec.currencySymbol,
                            modifier = Modifier.padding(end = spacing.microGap),
                        )
                    }
                } else {
                    null
                },
                placeholder = {
                    Text(
                        text = zeroBalancePlaceholder,
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                    )
                },
                textStyle = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                inputTransformation = currencyInputTransformation,
                outputTransformation = currencyOutputTransformation,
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
                lineLimits = TextFieldLineLimits.SingleLine,
                shape = OutlinedTextFieldDefaults.roundedShape,
                colors = OutlinedTextFieldDefaults.tonalColors(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next,
                ),
                modifier = Modifier.fillMaxWidth(),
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
                        .padding(
                            horizontal = spacing.screenHorizontal,
                            vertical = spacing.formFooterVertical,
                        )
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
        AccountGroupNameDialog(
            title = stringResource(R.string.create_group_dialog_title),
            subtitle = stringResource(R.string.create_group_dialog_subtitle),
            confirmLabel = stringResource(R.string.action_create),
            groupNameState = newGroupNameState,
            error = uiState.createGroupError,
            isSubmitting = uiState.isCreatingGroup,
            onDismissRequest = onDismissCreateGroupDialog,
            onConfirm = onConfirmCreateGroup,
        )
    }
}

@Composable
private fun AccountGroupSelector(
    groups: List<AccountGroup>,
    selectedGroup: AccountGroup?,
    onSelectGroup: (Long?) -> Unit,
    onCreateNewGroup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val groupShapes = FilledTonalToggleButtonDefaults
        .shapesFor(ToggleButtonSize.ExtraSmall)
        .copy(
            shape = CircleShape,
            checkedShape = CircleShape,
        )
    val groupColors = FilledTonalToggleButtonDefaults.colors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    )
    val groupContentPadding = FilledTonalToggleButtonDefaults.contentPaddingFor(
        buttonSize = ToggleButtonSize.ExtraSmall,
    )
    val addButtonBorderColor = lerp(
        start = MaterialTheme.colorScheme.outlineVariant,
        stop = MaterialTheme.colorScheme.primary,
        fraction = 0.45f,
    )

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

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
            verticalArrangement = Arrangement.spacedBy(spacing.none),
        ) {
            groups.forEach { (id, name) ->
                val isSelected = selectedGroup?.id == id
                FilledTonalToggleButton(
                    checked = isSelected,
                    onCheckedChange = { checked ->
                        onSelectGroup(if (checked) id else null)
                    },
                    buttonSize = ToggleButtonSize.ExtraSmall,
                    shapes = groupShapes,
                    colors = groupColors,
                    contentPadding = groupContentPadding,
                ) {
                    Text(
                        text = name,
                        style = if (isSelected) {
                            MaterialTheme.typography.labelLargeEmphasized
                        } else {
                            MaterialTheme.typography.labelLarge
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            OutlinedButton(
                onClick = onCreateNewGroup,
                shapes = ButtonDefaults.shapesFor(ButtonDefaults.ExtraSmallContainerHeight),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.primary,
                ),
                border = BorderStroke(
                    width = 1.dp,
                    color = addButtonBorderColor,
                ),
                contentPadding = ButtonDefaults.contentPaddingFor(
                    buttonHeight = ButtonDefaults.ExtraSmallContainerHeight,
                    hasStartIcon = true,
                ),
                modifier = Modifier.heightIn(min = ButtonDefaults.ExtraSmallContainerHeight),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = null,
                    modifier = Modifier.size(ButtonDefaults.ExtraSmallIconSize),
                )
                Spacer(modifier = Modifier.width(ButtonDefaults.ExtraSmallIconSpacing))
                Text(
                    text = stringResource(R.string.add_account_group_create_action),
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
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
