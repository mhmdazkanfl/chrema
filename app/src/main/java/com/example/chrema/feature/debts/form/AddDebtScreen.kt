package com.example.chrema.feature.debts.form

import android.content.res.Configuration
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.FilledTonalToggleButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.material3.ToggleButtonSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.core.format.formatDateSkeleton
import com.example.chrema.core.format.rememberAppLocale
import com.example.chrema.core.format.rememberCurrencyInputFormatters
import com.example.chrema.data.local.entity.DebtCategory
import com.example.chrema.data.local.entity.DebtDirection
import com.example.chrema.data.repository.Account
import com.example.chrema.feature.debts.components.DebtAccountPickerField
import com.example.chrema.feature.debts.components.DebtCounterpartyField
import com.example.chrema.feature.debts.components.iconRes
import com.example.chrema.feature.debts.components.labelRes
import com.example.chrema.ui.ChremaTopAppBar
import com.example.chrema.ui.components.ChremaCurrencyTextField
import com.example.chrema.ui.components.ChremaDockedSaveBar
import com.example.chrema.ui.components.rememberIsScrolledState
import com.example.chrema.ui.theme.ChremaTheme
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AddDebtScreen(
    uiState: AddDebtUiState,
    counterpartyState: TextFieldState,
    titleState: TextFieldState,
    amountState: TextFieldState,
    noteState: TextFieldState,
    onNavigateBack: () -> Unit,
    onDirectionSelected: (DebtDirection) -> Unit,
    onSelectRecentPerson: (String) -> Unit,
    onCategorySelected: (DebtCategory) -> Unit,
    onOccurredDateSelected: (LocalDate) -> Unit,
    onDueDateSelected: (LocalDate?) -> Unit,
    onAccountSelected: (Long?) -> Unit,
    onIncludeInNetWorthChanged: (Boolean) -> Unit,
    onSaveDebt: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val extended = ChremaThemeDefaults.extendedColors
    val scrollState = rememberScrollState()
    val isScrolled by scrollState.rememberIsScrolledState()
    var isOccurredDatePickerOpen by rememberSaveable { mutableStateOf(false) }
    var isDueDatePickerOpen by rememberSaveable { mutableStateOf(false) }

    val locale = rememberAppLocale()
    val currencyFormatters = rememberCurrencyInputFormatters(
        locale = locale,
        allowNegative = false,
        includeAffixes = false,
    )
    val occurredDateText = remember(uiState.occurredDate, locale) {
        formatDateSkeleton(uiState.occurredDate, "yMMMd", locale)
    }
    val dueDateText = remember(uiState.dueDate, locale) {
        uiState.dueDate?.let { formatDateSkeleton(it, "yMMMd", locale) }
    }
    val selectedAccount = remember(uiState.availableAccounts, uiState.selectedAccountId) {
        uiState.availableAccounts.firstOrNull { it.id == uiState.selectedAccountId }
    }

    val saveLabel = when {
        uiState.isEditMode -> stringResource(R.string.debt_form_save_changes)
        uiState.direction == DebtDirection.RECEIVABLE -> stringResource(R.string.debt_form_save_receivable)
        else -> stringResource(R.string.debt_form_save_payable)
    }

    Column(modifier = modifier.fillMaxSize()) {
        ChremaTopAppBar(
            title = stringResource(
                if (uiState.isEditMode) R.string.edit_debt_title else R.string.add_debt_title,
            ),
            isScrolled = isScrolled,
            onNavigateBack = onNavigateBack,
        )

        if (uiState.isLoadingDebt) {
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
                DebtDirectionSegmentedBar(
                    selectedDirection = uiState.direction,
                    onDirectionSelected = onDirectionSelected,
                    modifier = Modifier.fillMaxWidth(),
                )

                DebtCounterpartyField(
                    state = counterpartyState,
                    recentPeople = uiState.recentPeople,
                    errorText = uiState.counterpartyError?.let {
                        stringResource(R.string.debt_form_counterparty_error_blank)
                    },
                    onSelectRecentPerson = onSelectRecentPerson,
                )

                OutlinedTextField(
                    state = titleState,
                    labelPosition = TextFieldLabelPosition.Inside(),
                    label = { Text(text = stringResource(R.string.debt_form_title_label)) },
                    placeholder = {
                        Text(
                            text = stringResource(
                                if (uiState.direction == DebtDirection.RECEIVABLE) {
                                    R.string.debt_form_title_placeholder_receivable
                                } else {
                                    R.string.debt_form_title_placeholder_payable
                                },
                            ),
                        )
                    },
                    isError = uiState.titleError != null,
                    supportingText = uiState.titleError?.let {
                        { Text(text = stringResource(R.string.debt_form_title_error_blank)) }
                    },
                    lineLimits = TextFieldLineLimits.SingleLine,
                    shape = OutlinedTextFieldDefaults.roundedShape,
                    colors = OutlinedTextFieldDefaults.tonalColors(),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                ChremaCurrencyTextField(
                    state = amountState,
                    formatters = currencyFormatters,
                    label = {
                        Text(
                            text = stringResource(
                                if (uiState.isEditMode) {
                                    R.string.debt_form_remaining_amount_label
                                } else {
                                    R.string.debt_form_amount_label
                                },
                            ),
                        )
                    },
                    errorText = uiState.amountError?.let {
                        stringResource(
                            if (uiState.isEditMode) {
                                R.string.debt_form_remaining_error_invalid
                            } else {
                                R.string.debt_form_amount_error_invalid
                            },
                        )
                    },
                    prefixColor = if (uiState.direction == DebtDirection.RECEIVABLE) {
                        extended.income
                    } else {
                        extended.expense
                    },
                    textStyle = MaterialTheme.typography.headlineSmallEmphasized,
                    imeAction = ImeAction.Next,
                )

                DebtCategorySelectorSection(
                    selectedCategory = uiState.selectedCategory,
                    onCategorySelected = onCategorySelected,
                )

                if (!uiState.isEditMode && uiState.availableAccounts.isNotEmpty()) {
                    DebtAccountPickerField(
                        label = stringResource(R.string.debt_form_account_label),
                        supportingText = stringResource(
                            if (uiState.direction == DebtDirection.RECEIVABLE) {
                                R.string.debt_form_account_supporting_receivable
                            } else {
                                R.string.debt_form_account_supporting_payable
                            },
                        ),
                        accounts = uiState.availableAccounts,
                        selectedAccount = selectedAccount,
                        locale = locale,
                        onSelectAccount = onAccountSelected,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
                    SegmentedListItem(
                        onClick = { isOccurredDatePickerOpen = true },
                        shapes = ListItemDefaults.segmentedShapes(index = 0, count = 3),
                        verticalAlignment = Alignment.CenterVertically,
                        colors = ListItemDefaults.segmentedColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ),
                        contentPadding = spacing.listItemContentPadding,
                        leadingContent = {
                            Icon(
                                painter = painterResource(R.drawable.ic_calendar_today),
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        trailingContent = {
                            Text(
                                text = occurredDateText,
                                style = MaterialTheme.typography.titleSmallEmphasized.copy(
                                    fontFeatureSettings = "tnum",
                                ),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        },
                    ) {
                        Text(
                            text = stringResource(R.string.debt_form_occurred_date_label),
                            style = MaterialTheme.typography.titleSmallEmphasized,
                        )
                    }

                    SegmentedListItem(
                        onClick = { isDueDatePickerOpen = true },
                        shapes = ListItemDefaults.segmentedShapes(index = 1, count = 3),
                        verticalAlignment = Alignment.CenterVertically,
                        colors = ListItemDefaults.segmentedColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ),
                        contentPadding = spacing.listItemContentPadding,
                        leadingContent = {
                            Icon(
                                painter = painterResource(R.drawable.ic_date_range),
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        supportingContent = {
                            Text(
                                text = stringResource(R.string.debt_form_optional_supporting),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        trailingContent = {
                            Text(
                                text = dueDateText ?: stringResource(R.string.debt_form_due_date_none),
                                style = MaterialTheme.typography.titleSmallEmphasized.copy(
                                    fontFeatureSettings = "tnum",
                                ),
                                color = if (dueDateText != null) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        },
                    ) {
                        Text(
                            text = stringResource(R.string.debt_form_due_date_label),
                            style = MaterialTheme.typography.titleSmallEmphasized,
                        )
                    }

                    SegmentedListItem(
                        onClick = { onIncludeInNetWorthChanged(!uiState.includeInNetWorth) },
                        shapes = ListItemDefaults.segmentedShapes(index = 2, count = 3),
                        verticalAlignment = Alignment.CenterVertically,
                        colors = ListItemDefaults.segmentedColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ),
                        contentPadding = spacing.listItemContentPadding,
                        supportingContent = {
                            Text(
                                text = stringResource(
                                    if (uiState.direction == DebtDirection.RECEIVABLE) {
                                        R.string.debt_form_include_net_worth_receivable_desc
                                    } else {
                                        R.string.debt_form_include_net_worth_payable_desc
                                    },
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        trailingContent = {
                            Switch(
                                checked = uiState.includeInNetWorth,
                                onCheckedChange = onIncludeInNetWorthChanged,
                            )
                        },
                    ) {
                        Text(
                            text = stringResource(R.string.debt_form_include_net_worth_title),
                            style = MaterialTheme.typography.titleSmallEmphasized,
                        )
                    }
                }

                OutlinedTextField(
                    state = noteState,
                    labelPosition = TextFieldLabelPosition.Inside(),
                    label = { Text(text = stringResource(R.string.debt_form_note_label)) },
                    placeholder = { Text(text = stringResource(R.string.debt_form_note_placeholder)) },
                    supportingText = {
                        Text(text = stringResource(R.string.debt_form_optional_supporting))
                    },
                    lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 2, maxHeightInLines = 4),
                    shape = OutlinedTextFieldDefaults.roundedShape,
                    colors = OutlinedTextFieldDefaults.tonalColors(),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            ChremaDockedSaveBar(
                label = saveLabel,
                enabled = !uiState.isSaving,
                onClick = onSaveDebt,
            )
        }
    }

    if (isOccurredDatePickerOpen) {
        val initialMillis = remember(uiState.occurredDate) {
            uiState.occurredDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { isOccurredDatePickerOpen = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            onOccurredDateSelected(
                                Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate(),
                            )
                        }
                        isOccurredDatePickerOpen = false
                    },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(text = stringResource(R.string.action_apply))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { isOccurredDatePickerOpen = false },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (isDueDatePickerOpen) {
        val initialDate = uiState.dueDate ?: uiState.occurredDate.plusWeeks(1)
        val initialMillis = remember(initialDate) {
            initialDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { isDueDatePickerOpen = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            onDueDateSelected(
                                Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate(),
                            )
                        }
                        isDueDatePickerOpen = false
                    },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(text = stringResource(R.string.action_apply))
                }
            },
            dismissButton = {
                Row {
                    if (uiState.dueDate != null) {
                        TextButton(
                            onClick = {
                                onDueDateSelected(null)
                                isDueDatePickerOpen = false
                            },
                            shapes = ButtonDefaults.shapes(),
                        ) {
                            Text(text = stringResource(R.string.debt_form_due_preset_clear))
                        }
                    }
                    TextButton(
                        onClick = { isDueDatePickerOpen = false },
                        shapes = ButtonDefaults.shapes(),
                    ) {
                        Text(text = stringResource(R.string.action_cancel))
                    }
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DebtDirectionSegmentedBar(
    selectedDirection: DebtDirection,
    onDirectionSelected: (DebtDirection) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val extended = ChremaThemeDefaults.extendedColors
    val options = remember { DebtDirection.entries }
    val labels = options.map { stringResource(it.labelRes()) }
    val leadingShapes = ButtonGroupDefaults.connectedLeadingButtonShapes()
    val trailingShapes = ButtonGroupDefaults.connectedTrailingButtonShapes()

    ButtonGroup(
        overflowIndicator = { menuState ->
            ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
        },
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup(),
    ) {
        options.forEachIndexed { index, direction ->
            val label = labels[index]
            val isSelected = selectedDirection == direction
            val shapes = if (index == 0) leadingShapes else trailingShapes
            val checkedContainer = if (direction == DebtDirection.RECEIVABLE) {
                extended.incomeContainer
            } else {
                extended.expenseContainer
            }
            val checkedContent = if (direction == DebtDirection.RECEIVABLE) {
                extended.onIncomeContainer
            } else {
                extended.onExpenseContainer
            }
            customItem(
                buttonGroupContent = {
                    val interactionSource = remember { MutableInteractionSource() }
                    FilledTonalToggleButton(
                        checked = isSelected,
                        onCheckedChange = { checked -> if (checked) onDirectionSelected(direction) },
                        buttonSize = ToggleButtonSize.Small,
                        shapes = shapes,
                        colors = FilledTonalToggleButtonDefaults.colors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            checkedContainerColor = checkedContainer,
                            checkedContentColor = checkedContent,
                        ),
                        contentPadding = PaddingValues(all = spacing.sm),
                        icon = {
                            Icon(
                                painter = painterResource(direction.iconRes()),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        interactionSource = interactionSource,
                        modifier = Modifier
                            .weight(1f)
                            .animateWidth(
                                interactionSource = interactionSource,
                                compressionLimit = spacing.xxs,
                            )
                            .semantics { role = Role.RadioButton },
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLargeEmphasized,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                menuContent = { state ->
                    DropdownMenuItem(
                        text = { Text(text = label) },
                        onClick = {
                            onDirectionSelected(direction)
                            state.dismiss()
                        },
                    )
                },
            )
        }
    }
}

@Composable
private fun DebtCategorySelectorSection(
    selectedCategory: DebtCategory,
    onCategorySelected: (DebtCategory) -> Unit,
) {
    val spacing = ChremaThemeDefaults.spacing
    Column(verticalArrangement = Arrangement.spacedBy(spacing.formLabelGap)) {
        Text(
            text = stringResource(R.string.debt_form_category_label),
            style = MaterialTheme.typography.titleSmallEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
        )

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
            verticalArrangement = Arrangement.spacedBy(spacing.inlineGap),
        ) {
            DebtCategory.entries.forEach { category ->
                val isSelected = selectedCategory == category
                FilterChip(
                    selected = isSelected,
                    onClick = { onCategorySelected(category) },
                    shapes = FilterChipDefaults.shapes(),
                    colors = FilterChipDefaults.tonalFilterChipColors(),
                    leadingIcon = if (isSelected) {
                        {
                            Icon(
                                painter = painterResource(R.drawable.ic_check),
                                contentDescription = null,
                                modifier = Modifier.size(FilterChipDefaults.IconSize),
                            )
                        }
                    } else {
                        null
                    },
                    label = {
                        Text(
                            text = stringResource(category.labelRes()),
                            style = if (isSelected) {
                                MaterialTheme.typography.labelLargeEmphasized
                            } else {
                                MaterialTheme.typography.labelLarge
                            },
                            maxLines = 1,
                        )
                    },
                )
            }
        }
    }
}

@Preview(name = "Add Debt Light", showBackground = true, heightDp = 1280)
@Preview(
    name = "Add Debt Dark",
    showBackground = true,
    heightDp = 1280,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun AddDebtScreenPreview() {
    ChremaTheme {
        Surface {
            AddDebtScreen(
                uiState = AddDebtUiState(
                    direction = DebtDirection.RECEIVABLE,
                    selectedCategory = DebtCategory.SHARED_EXPENSE,
                    occurredDate = LocalDate.of(2026, 12, 30),
                    dueDate = LocalDate.of(2027, 1, 15),
                    availableAccounts = listOf(
                        Account(1L, 1L, "Main Checking", "", BigDecimal("5250.50")),
                        Account(2L, null, "Cash Wallet", "", BigDecimal("320.00")),
                    ),
                    recentPeople = listOf("Alex Rivera", "Maya Chen", "Studio North"),
                ),
                counterpartyState = rememberTextFieldState("Alex Rivera"),
                titleState = rememberTextFieldState("Tokyo Flight Split"),
                amountState = rememberTextFieldState("320.00"),
                noteState = rememberTextFieldState(),
                onNavigateBack = {},
                onDirectionSelected = {},
                onSelectRecentPerson = {},
                onCategorySelected = {},
                onOccurredDateSelected = {},
                onDueDateSelected = {},
                onAccountSelected = {},
                onIncludeInNetWorthChanged = {},
                onSaveDebt = {},
            )
        }
    }
}
