package com.example.chrema.feature.recurring.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorPosition
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SelectableDropdownMenuItem
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.material3.getSelectedDate
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.core.format.formatDateSkeleton
import com.example.chrema.core.format.rememberCurrencyInputFormatters
import com.example.chrema.data.local.entity.RecurringKind
import com.example.chrema.data.repository.Account
import com.example.chrema.data.repository.RecurringRule
import com.example.chrema.data.repository.nextDueDate
import com.example.chrema.ui.DropdownOptionsScrollColumn
import com.example.chrema.ui.components.ChremaCurrencyTextField
import com.example.chrema.ui.theme.ChremaThemeDefaults
import com.example.chrema.ui.theme.ChremaTileShapes
import java.time.LocalDate
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RecordOccurrenceBottomSheet(
    rule: RecurringRule,
    amountState: TextFieldState,
    noteState: TextFieldState,
    processedDate: LocalDate,
    availableAccounts: List<Account>,
    selectedAccountId: Long?,
    selectedDestinationAccountId: Long?,
    hasAmountError: Boolean,
    hasSameTransferAccountError: Boolean,
    isSaving: Boolean,
    locale: Locale,
    onDateSelected: (LocalDate) -> Unit,
    onAccountSelected: (Long?) -> Unit,
    onDestinationAccountSelected: (Long?) -> Unit,
    onConfirm: () -> Unit,
    onSkipCycle: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    var isDatePickerOpen by rememberSaveable { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
    ) {
        RecordOccurrenceSheetContent(
            rule = rule,
            amountState = amountState,
            noteState = noteState,
            processedDate = processedDate,
            availableAccounts = availableAccounts,
            selectedAccountId = selectedAccountId,
            selectedDestinationAccountId = selectedDestinationAccountId,
            hasAmountError = hasAmountError,
            hasSameTransferAccountError = hasSameTransferAccountError,
            isSaving = isSaving,
            locale = locale,
            onOpenDatePicker = { isDatePickerOpen = true },
            onAccountSelected = onAccountSelected,
            onDestinationAccountSelected = onDestinationAccountSelected,
            onConfirm = onConfirm,
            onSkipCycle = onSkipCycle,
        )
    }

    if (isDatePickerOpen) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDate = processedDate,
        )
        DatePickerDialog(
            onDismissRequest = { isDatePickerOpen = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.getSelectedDate()?.let(onDateSelected)
                        isDatePickerOpen = false
                    },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(text = stringResource(R.string.action_apply))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { isDatePickerOpen = false },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(text = stringResource(R.string.action_cancel))
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun RecordOccurrenceSheetContent(
    rule: RecurringRule,
    amountState: TextFieldState,
    noteState: TextFieldState,
    processedDate: LocalDate,
    availableAccounts: List<Account>,
    selectedAccountId: Long?,
    selectedDestinationAccountId: Long?,
    hasAmountError: Boolean,
    hasSameTransferAccountError: Boolean,
    isSaving: Boolean,
    locale: Locale,
    onOpenDatePicker: () -> Unit,
    onAccountSelected: (Long?) -> Unit,
    onDestinationAccountSelected: (Long?) -> Unit,
    onConfirm: () -> Unit,
    onSkipCycle: () -> Unit,
) {
    val spacing = ChremaThemeDefaults.spacing
    val palette = recurringKindPalette(rule.kind)
    val currencyFormatters = rememberCurrencyInputFormatters(
        locale = locale,
        allowNegative = false,
        includeAffixes = false,
    )
    val scheduledDateText = remember(rule.nextDueAt, locale) {
        formatDateSkeleton(rule.nextDueDate(), "MMM d, yyyy", locale)
    }
    val processedDateText = remember(processedDate, locale) {
        formatDateSkeleton(processedDate, "EEE, MMM d, yyyy", locale)
    }
    val formattedExpected = remember(rule.amount, locale) {
        formatCurrency(rule.amount, locale)
    }

    val sheetTitle = stringResource(
        when (rule.kind) {
            RecurringKind.BILL -> R.string.recurring_record_sheet_title_bill
            RecurringKind.SUBSCRIPTION -> R.string.recurring_record_sheet_title_subscription
            RecurringKind.INCOME -> R.string.recurring_record_sheet_title_income
            RecurringKind.TRANSFER -> R.string.recurring_record_sheet_title_transfer
        },
    )
    val confirmLabel = stringResource(
        when (rule.kind) {
            RecurringKind.BILL -> R.string.recurring_record_sheet_confirm_bill
            RecurringKind.SUBSCRIPTION -> R.string.recurring_record_sheet_confirm_subscription
            RecurringKind.INCOME -> R.string.recurring_record_sheet_confirm_income
            RecurringKind.TRANSFER -> R.string.recurring_record_sheet_confirm_transfer
        },
    )
    val dateLabel = stringResource(
        when (rule.kind) {
            RecurringKind.INCOME -> R.string.recurring_record_sheet_date_label_income
            RecurringKind.TRANSFER -> R.string.recurring_record_sheet_date_label_transfer
            RecurringKind.BILL, RecurringKind.SUBSCRIPTION -> R.string.recurring_record_sheet_date_label
        },
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(
                start = spacing.sheetHorizontal,
                end = spacing.sheetHorizontal,
                bottom = spacing.sheetBottom,
            ),
        verticalArrangement = Arrangement.spacedBy(spacing.sheetSectionGap),
    ) {
        // Header with kind icon + context
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = ChremaTileShapes.BadgeLarge,
                color = palette.container,
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(rule.kind.iconRes()),
                        contentDescription = null,
                        tint = palette.onContainer,
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = sheetTitle,
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${rule.title} · ${
                        stringResource(R.string.recurring_record_sheet_cycle_label, scheduledDateText)
                    }",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Amount field
        ChremaCurrencyTextField(
            state = amountState,
            formatters = currencyFormatters,
            label = { Text(text = stringResource(R.string.recurring_record_sheet_amount_label)) },
            errorText = if (hasAmountError) {
                stringResource(R.string.recurring_record_sheet_amount_error)
            } else {
                null
            },
            supportingText = if (rule.isVariableAmount) {
                {
                    Text(
                        text = stringResource(
                            R.string.recurring_record_sheet_estimated_hint,
                            formattedExpected,
                        ),
                    )
                }
            } else {
                null
            },
            textStyle = MaterialTheme.typography.headlineSmallEmphasized,
            prefixColor = palette.accent,
            imeAction = ImeAction.Next,
        )

        // Date selector row
        SegmentedListItem(
            onClick = onOpenDatePicker,
            shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
            colors = ListItemDefaults.segmentedColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
            contentPadding = spacing.listItemContentPadding,
            leadingContent = {
                Icon(
                    painter = painterResource(R.drawable.ic_calendar_today),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            supportingContent = {
                Text(
                    text = processedDateText,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
            },
            trailingContent = {
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
        ) {
            Text(
                text = dateLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Account selector(s)
        if (availableAccounts.isNotEmpty()) {
            val primaryAccountLabel = stringResource(
                when (rule.kind) {
                    RecurringKind.BILL, RecurringKind.SUBSCRIPTION ->
                        R.string.recurring_record_sheet_account_pay
                    RecurringKind.INCOME -> R.string.recurring_record_sheet_account_deposit
                    RecurringKind.TRANSFER -> R.string.recurring_record_sheet_account_from
                },
            )
            val linkedSupporting = stringResource(
                when (rule.kind) {
                    RecurringKind.BILL, RecurringKind.SUBSCRIPTION ->
                        R.string.recurring_record_sheet_account_linked_expense
                    RecurringKind.INCOME -> R.string.recurring_record_sheet_account_linked_income
                    RecurringKind.TRANSFER -> R.string.recurring_record_sheet_account_linked_transfer
                },
            )

            Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                OccurrenceAccountDropdown(
                    label = primaryAccountLabel,
                    accounts = availableAccounts,
                    selectedAccountId = selectedAccountId,
                    locale = locale,
                    onAccountSelected = onAccountSelected,
                )

                if (rule.kind == RecurringKind.TRANSFER) {
                    OccurrenceAccountDropdown(
                        label = stringResource(R.string.recurring_record_sheet_account_to),
                        accounts = availableAccounts,
                        selectedAccountId = selectedDestinationAccountId,
                        locale = locale,
                        onAccountSelected = onDestinationAccountSelected,
                    )
                }

                if (hasSameTransferAccountError) {
                    Text(
                        text = stringResource(R.string.recurring_record_sheet_transfer_same_error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = spacing.xs),
                    )
                } else if ((selectedAccountId != null) &&
                    ((rule.kind != RecurringKind.TRANSFER) || (selectedDestinationAccountId != null))
                ) {
                    Text(
                        text = linkedSupporting,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = spacing.xs),
                    )
                }
            }
        }

        // Optional note
        OutlinedTextField(
            state = noteState,
            labelPosition = TextFieldLabelPosition.Inside(),
            label = { Text(text = stringResource(R.string.recurring_record_sheet_note_label)) },
            placeholder = {
                Text(text = stringResource(R.string.recurring_record_sheet_note_placeholder))
            },
            lineLimits = TextFieldLineLimits.SingleLine,
            shape = OutlinedTextFieldDefaults.roundedShape,
            colors = OutlinedTextFieldDefaults.tonalColors(),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done,
            ),
            onKeyboardAction = { onConfirm() },
            modifier = Modifier.fillMaxWidth(),
        )

        // Action buttons
        Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
            Button(
                onClick = onConfirm,
                enabled = !isSaving,
                shapes = ButtonDefaults.shapesFor(ButtonDefaults.MediumContainerHeight),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = ButtonDefaults.MediumContainerHeight),
            ) {
                Text(
                    text = confirmLabel,
                    style = MaterialTheme.typography.titleSmallEmphasized,
                )
            }

            TextButton(
                onClick = onSkipCycle,
                enabled = !isSaving,
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Text(
                    text = stringResource(R.string.recurring_record_sheet_skip_cycle),
                    style = MaterialTheme.typography.labelLargeEmphasized,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
internal fun OccurrenceAccountDropdown(
    label: String,
    accounts: List<Account>,
    selectedAccountId: Long?,
    locale: Locale,
    onAccountSelected: (Long?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val density = LocalDensity.current
    var expanded by remember { mutableStateOf(false) }
    var anchorWidthPx by remember { mutableIntStateOf(0) }
    val selectedAccount = remember(accounts, selectedAccountId) {
        accounts.firstOrNull { it.id == selectedAccountId }
    }
    val chevronRotation = animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "accountDropdownChevron",
    )

    Box(modifier = modifier.fillMaxWidth()) {
        SegmentedListItem(
            onClick = { expanded = !expanded },
            shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
            colors = ListItemDefaults.segmentedColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
            contentPadding = spacing.listItemContentPadding,
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { anchorWidthPx = it.width },
            supportingContent = {
                Text(
                    text = selectedAccount?.name
                        ?: stringResource(R.string.recurring_record_sheet_account_none),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            trailingContent = {
                Icon(
                    painter = painterResource(R.drawable.ic_keyboard_arrow_down),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.graphicsLayer { rotationZ = chevronRotation.value },
                )
            },
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        val menuWidth = with(density) { anchorWidthPx.toDp() }
        DropdownMenuPopup(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            popupPositionProvider = MenuDefaults.rememberDropdownMenuPopupPositionProvider(
                dropdownMenuAnchorPosition = MenuAnchorPosition.Below,
                offset = DpOffset(x = spacing.none, y = spacing.xs),
            ),
            modifier = Modifier.padding(
                start = spacing.dropdownMenuShadowHorizontal,
                top = spacing.dropdownMenuShadowTop,
                end = spacing.dropdownMenuShadowHorizontal,
                bottom = spacing.dropdownMenuShadowBottom,
            ),
        ) {
            val totalOptions = accounts.size + 1
            DropdownMenuGroup(
                shapes = MenuDefaults.groupShape(index = 0, count = 1),
                modifier = Modifier.width(menuWidth.coerceAtLeast(240.dp)),
            ) {
                DropdownOptionsScrollColumn {
                    SelectableDropdownMenuItem(
                        selected = selectedAccountId == null,
                        onClick = {
                            expanded = false
                            onAccountSelected(null)
                        },
                        text = {
                            Text(
                                text = stringResource(R.string.recurring_record_sheet_account_none),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        shapes = MenuDefaults.itemShape(index = 0, count = totalOptions),
                        colors = MenuDefaults.selectableItemColors(),
                        selectedLeadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_check),
                                contentDescription = null,
                                modifier = Modifier.size(MenuDefaults.LeadingIconSize),
                            )
                        },
                    )
                    accounts.forEachIndexed { idx, account ->
                        val formattedBalance = remember(account.balance, locale) {
                            formatCurrency(account.balance, locale)
                        }
                        SelectableDropdownMenuItem(
                            selected = account.id == selectedAccountId,
                            onClick = {
                                expanded = false
                                onAccountSelected(account.id)
                            },
                            text = {
                                Text(
                                    text = account.name,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            supportingText = {
                                Text(
                                    text = formattedBalance,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontFeatureSettings = "tnum",
                                    ),
                                    maxLines = 1,
                                )
                            },
                            shapes = MenuDefaults.itemShape(index = idx + 1, count = totalOptions),
                            colors = MenuDefaults.selectableItemColors(),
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
            }
        }
    }
}
