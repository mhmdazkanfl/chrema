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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorPosition
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpOffset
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
import com.example.chrema.ui.theme.ChremaTheme
import java.util.Locale

private val FORM_HORIZONTAL_PADDING = 20.dp
private val MENU_SHADOW_HORIZONTAL_PADDING = 8.dp
private val MENU_SHADOW_TOP_PADDING = 4.dp
private val MENU_SHADOW_BOTTOM_PADDING = 12.dp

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
                state = balanceState,
                labelPosition = TextFieldLabelPosition.Inside(),
                label = { Text(text = stringResource(R.string.add_account_balance_label)) },
                prefix = if (currencySpec.currencySymbol.isNotEmpty()) {
                    {
                        Text(
                            text = currencySpec.currencySymbol,
                            modifier = Modifier.padding(end = 4.dp),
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
            groupNameState = newGroupNameState,
            error = uiState.createGroupError,
            isCreating = uiState.isCreatingGroup,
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
    val density = LocalDensity.current
    var anchorWidthPx by remember { mutableIntStateOf(value = 0) }
    val selectedGroupText = selectedGroup?.name.orEmpty()
    val groupFieldState = rememberTextFieldState(initialText = selectedGroupText)
    LaunchedEffect(selectedGroupText) {
        if (groupFieldState.text.toString() != selectedGroupText) {
            groupFieldState.setTextAndPlaceCursorAtEnd(selectedGroupText)
        }
    }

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
            state = groupFieldState,
            readOnly = true,
            labelPosition = TextFieldLabelPosition.Inside(),
            label = { Text(text = stringResource(R.string.add_account_group_label)) },
            placeholder = { Text(text = stringResource(R.string.add_account_group_placeholder)) },
            trailingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_keyboard_arrow_down),
                    contentDescription = null,
                    modifier = Modifier.rotate(chevronRotation),
                )
            },
            lineLimits = TextFieldLineLimits.SingleLine,
            shape = OutlinedTextFieldDefaults.roundedShape,
            colors = OutlinedTextFieldDefaults.tonalColors(),
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
                .onSizeChanged { size -> anchorWidthPx = size.width },
        )

        DropdownMenuPopup(
            expanded = expanded,
            onDismissRequest = { onExpandedChange(false) },
            popupPositionProvider = MenuDefaults.rememberDropdownMenuPopupPositionProvider(
                dropdownMenuAnchorPosition = MenuAnchorPosition.Below,
                offset = DpOffset(x = -MENU_SHADOW_HORIZONTAL_PADDING, y = 0.dp),
            ),
            modifier = Modifier
                .exposedDropdownSize(matchAnchorWidth = false)
                .verticalScroll(rememberScrollState())
                .padding(
                    start = MENU_SHADOW_HORIZONTAL_PADDING,
                    top = MENU_SHADOW_TOP_PADDING,
                    end = MENU_SHADOW_HORIZONTAL_PADDING,
                    bottom = MENU_SHADOW_BOTTOM_PADDING,
                ),
        ) {
            val selectableCount = groups.size + 1
            val groupModifier = if (anchorWidthPx > 0) {
                Modifier.width(with(density) { anchorWidthPx.toDp() })
            } else {
                Modifier.fillMaxWidth()
            }

            DropdownMenuGroup(
                shapes = MenuDefaults.groupShape(index = 0, count = 2),
                modifier = groupModifier,
            ) {
                val isNoneSelected = selectedGroup == null
                SelectableDropdownMenuItem(
                    selected = isNoneSelected,
                    onClick = { onSelectGroup(null) },
                    text = {
                        Text(
                            text = stringResource(R.string.add_account_group_none),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    shapes = MenuDefaults.itemShape(index = 0, count = selectableCount),
                    selectedLeadingIcon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_check),
                            contentDescription = null,
                            modifier = Modifier.size(MenuDefaults.LeadingIconSize),
                        )
                    },
                )

                groups.forEachIndexed { index, group ->
                    val isSelected = selectedGroup?.id == group.id
                    SelectableDropdownMenuItem(
                        selected = isSelected,
                        onClick = { onSelectGroup(group.id) },
                        text = {
                            Text(
                                text = group.name,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        shapes = MenuDefaults.itemShape(
                            index = index + 1,
                            count = selectableCount,
                        ),
                        selectedLeadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_check),
                                contentDescription = null,
                                modifier = Modifier.size(MenuDefaults.LeadingIconSize),
                            )
                        },
                    )
                }
            }

            Spacer(modifier = Modifier.height(MenuDefaults.GroupSpacing))

            DropdownMenuGroup(
                shapes = MenuDefaults.groupShape(index = 1, count = 2),
                modifier = groupModifier,
            ) {
                DropdownMenuItem(
                    onClick = onCreateNewGroup,
                    text = {
                        Text(
                            text = stringResource(R.string.add_account_group_create_action),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    shape = MenuDefaults.standaloneItemShape,
                    leadingIcon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_add),
                            contentDescription = null,
                            modifier = Modifier.size(MenuDefaults.LeadingIconSize),
                        )
                    },
                    colors = MenuDefaults.itemColors(
                        textColor = MaterialTheme.colorScheme.primary,
                        leadingIconColor = MaterialTheme.colorScheme.primary,
                    ),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateAccountGroupDialog(
    groupNameState: TextFieldState,
    error: CreateGroupError?,
    isCreating: Boolean,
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
                    state = groupNameState,
                    labelPosition = TextFieldLabelPosition.Inside(),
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
                    lineLimits = TextFieldLineLimits.SingleLine,
                    shape = OutlinedTextFieldDefaults.roundedShape,
                    colors = OutlinedTextFieldDefaults.tonalColors(),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done,
                    ),
                    onKeyboardAction = { onConfirm() },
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
                    selectedGroupId = 1,
                    groups = listOf(
                        AccountGroup(id = 1, name = "Bank"),
                        AccountGroup(id = 2, name = "Cash"),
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
