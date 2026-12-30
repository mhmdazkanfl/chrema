package com.example.chrema.feature.liabilities.detail

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.material3.ToggleButtonSize
import androidx.compose.material3.rememberBottomSheetState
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
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.core.format.formatDateSkeleton
import com.example.chrema.core.format.parseCurrencyInput
import com.example.chrema.core.format.rememberCurrencyInputFormatters
import com.example.chrema.ui.components.ChremaCurrencyTextField
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AdjustBalanceBottomSheet(
    liabilityName: String,
    currentBalance: BigDecimal,
    mode: BalanceAdjustMode,
    amountState: TextFieldState,
    noteState: TextFieldState,
    adjustDate: LocalDate,
    hasError: Boolean,
    isSaving: Boolean,
    locale: Locale,
    onModeSelected: (BalanceAdjustMode) -> Unit,
    onDateSelected: (LocalDate) -> Unit,
    onConfirm: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    val spacing = ChremaThemeDefaults.spacing
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    var isDatePickerOpen by rememberSaveable { mutableStateOf(false) }

    val currencyFormatters = rememberCurrencyInputFormatters(
        locale = locale,
        allowNegative = false,
        includeAffixes = false,
    )
    val formattedDate = remember(adjustDate, locale) {
        formatDateSkeleton(adjustDate, "yMMMd", locale)
    }

    val modes = BalanceAdjustMode.entries
    val modeLabels = modes.map { item ->
        stringResource(
            when (item) {
                BalanceAdjustMode.SET_BALANCE -> R.string.liability_adjust_mode_set
                BalanceAdjustMode.ADD_CHARGE -> R.string.liability_adjust_mode_charge
                BalanceAdjustMode.ADD_INTEREST -> R.string.liability_adjust_mode_interest
            },
        )
    }
    val leadingShapes = ButtonGroupDefaults.connectedLeadingButtonShapes()
    val middleShapes = ButtonGroupDefaults.connectedMiddleButtonShapes()
    val trailingShapes = ButtonGroupDefaults.connectedTrailingButtonShapes()

    val parsedInput = parseCurrencyInput(amountState.text.toString())
    val resultingBalance = remember(mode, currentBalance, parsedInput) {
        when {
            parsedInput == null -> null
            mode == BalanceAdjustMode.SET_BALANCE -> parsedInput.coerceAtLeast(BigDecimal.ZERO)
            else -> currentBalance.add(parsedInput.coerceAtLeast(BigDecimal.ZERO))
        }
    }
    val formattedResulting = remember(resultingBalance, locale) {
        resultingBalance?.let { formatCurrency(it, locale) }
    }

    val amountLabel = stringResource(
        when (mode) {
            BalanceAdjustMode.SET_BALANCE -> R.string.liability_adjust_amount_set_label
            BalanceAdjustMode.ADD_CHARGE -> R.string.liability_adjust_amount_charge_label
            BalanceAdjustMode.ADD_INTEREST -> R.string.liability_adjust_amount_interest_label
        },
    )
    val cancelLabel = stringResource(R.string.action_cancel)
    val saveLabel = stringResource(R.string.liability_adjust_save)

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.sheetHorizontal)
                .padding(bottom = spacing.sheetBottom),
            verticalArrangement = Arrangement.spacedBy(spacing.sheetSectionGap),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                Text(
                    text = stringResource(R.string.liability_adjust_sheet_title),
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.liability_adjust_sheet_subtitle, liabilityName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            ButtonGroup(
                overflowIndicator = { menuState ->
                    ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
                },
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup(),
            ) {
                modes.forEachIndexed { index, item ->
                    val label = modeLabels[index]
                    val shapes = when (index) {
                        0 -> leadingShapes
                        modes.lastIndex -> trailingShapes
                        else -> middleShapes
                    }
                    customItem(
                        buttonGroupContent = {
                            val interactionSource = remember { MutableInteractionSource() }
                            FilledTonalToggleButton(
                                checked = mode == item,
                                onCheckedChange = { onModeSelected(item) },
                                buttonSize = ToggleButtonSize.Small,
                                shapes = shapes,
                                contentPadding = PaddingValues(
                                    horizontal = spacing.xs,
                                    vertical = spacing.none,
                                ),
                                interactionSource = interactionSource,
                                modifier = Modifier
                                    .weight(1f)
                                    .animateWidth(
                                        interactionSource = interactionSource,
                                        compressionLimit = spacing.xs,
                                    )
                                    .semantics { role = Role.RadioButton },
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMediumEmphasized,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        },
                        menuContent = { state ->
                            DropdownMenuItem(
                                text = { Text(text = label) },
                                onClick = {
                                    onModeSelected(item)
                                    state.dismiss()
                                },
                            )
                        },
                    )
                }
            }

            ChremaCurrencyTextField(
                state = amountState,
                formatters = currencyFormatters,
                label = { Text(text = amountLabel) },
                errorText = if (hasError) {
                    stringResource(R.string.liability_adjust_amount_error)
                } else {
                    null
                },
                supportingText = if ((mode != BalanceAdjustMode.SET_BALANCE) && (formattedResulting != null)) {
                    {
                        Text(
                            text = stringResource(
                                R.string.liability_adjust_resulting_balance,
                                formattedResulting,
                            ),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFeatureSettings = "tnum",
                            ),
                        )
                    }
                } else {
                    null
                },
                textStyle = MaterialTheme.typography.headlineSmallEmphasized,
                imeAction = ImeAction.Next,
            )

            SegmentedListItem(
                onClick = { isDatePickerOpen = true },
                shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
                verticalAlignment = Alignment.CenterVertically,
                colors = ListItemDefaults.segmentedColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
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
                        text = formattedDate,
                        style = MaterialTheme.typography.titleSmallEmphasized.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.primary,
                    )
                },
            ) {
                Text(
                    text = stringResource(R.string.liability_adjust_date_label),
                    style = MaterialTheme.typography.titleSmallEmphasized,
                )
            }

            OutlinedTextField(
                state = noteState,
                labelPosition = TextFieldLabelPosition.Inside(),
                label = { Text(text = stringResource(R.string.liability_adjust_note_label)) },
                placeholder = { Text(text = stringResource(R.string.liability_adjust_note_placeholder)) },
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

            ButtonGroup(
                overflowIndicator = { menuState ->
                    ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
                },
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                modifier = Modifier.fillMaxWidth(),
            ) {
                customItem(
                    buttonGroupContent = {
                        val interactionSource = remember { MutableInteractionSource() }
                        TextButton(
                            enabled = !isSaving,
                            onClick = onDismissRequest,
                            shapes = ButtonDefaults.shapes(),
                            interactionSource = interactionSource,
                            modifier = Modifier
                                .weight(1f)
                                .animateWidth(interactionSource = interactionSource),
                        ) {
                            Text(text = cancelLabel)
                        }
                    },
                    menuContent = { state ->
                        DropdownMenuItem(
                            text = { Text(text = cancelLabel) },
                            onClick = {
                                onDismissRequest()
                                state.dismiss()
                            },
                        )
                    },
                )
                customItem(
                    buttonGroupContent = {
                        val interactionSource = remember { MutableInteractionSource() }
                        Button(
                            enabled = !isSaving,
                            onClick = onConfirm,
                            shapes = ButtonDefaults.shapes(),
                            interactionSource = interactionSource,
                            modifier = Modifier
                                .weight(2f)
                                .animateWidth(interactionSource = interactionSource),
                        ) {
                            Text(text = saveLabel)
                        }
                    },
                    menuContent = { state ->
                        DropdownMenuItem(
                            text = { Text(text = saveLabel) },
                            onClick = {
                                onConfirm()
                                state.dismiss()
                            },
                        )
                    },
                )
            }
        }
    }

    if (isDatePickerOpen) {
        val initialMillis = remember(adjustDate) {
            adjustDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { isDatePickerOpen = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                            onDateSelected(picked)
                        }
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
