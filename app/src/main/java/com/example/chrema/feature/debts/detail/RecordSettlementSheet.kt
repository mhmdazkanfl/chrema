package com.example.chrema.feature.debts.detail

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ButtonShapes
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.material3.ToggleButtonShapes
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.core.format.formatDateSkeleton
import com.example.chrema.core.format.parseCurrencyInput
import com.example.chrema.core.format.rememberCurrencyInputFormatters
import com.example.chrema.data.local.entity.DebtDirection
import com.example.chrema.data.repository.Account
import com.example.chrema.feature.debts.components.DebtAccountPickerField
import com.example.chrema.ui.components.ChremaCurrencyTextField
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun RecordSettlementBottomSheet(
    direction: DebtDirection,
    counterpartyName: String,
    title: String,
    remainingAmount: BigDecimal,
    amountState: TextFieldState,
    noteState: TextFieldState,
    settlementDate: LocalDate,
    availableAccounts: List<Account>,
    selectedAccountId: Long?,
    hasAmountError: Boolean,
    isSaving: Boolean,
    locale: Locale,
    onApplyPreset: (SettlementPreset) -> Unit,
    onDateSelected: (LocalDate) -> Unit,
    onAccountSelected: (Long?) -> Unit,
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
    val formattedDate = remember(settlementDate, locale) {
        formatDateSkeleton(settlementDate, "yMMMd", locale)
    }
    val parsedAmount = parseCurrencyInput(amountState.text.toString()) ?: BigDecimal.ZERO
    val remainingAfter = remainingAmount.subtract(parsedAmount).coerceAtLeast(BigDecimal.ZERO)
    val formattedRemainingAfter = remember(remainingAfter, locale) {
        formatCurrency(remainingAfter, locale)
    }
    val selectedAccount = remember(availableAccounts, selectedAccountId) {
        availableAccounts.firstOrNull { it.id == selectedAccountId }
    }

    val presets = remember { SettlementPreset.entries }
    val presetLabels = presets.map { preset ->
        stringResource(
            when (preset) {
                SettlementPreset.QUARTER -> R.string.debt_settlement_preset_25
                SettlementPreset.HALF -> R.string.debt_settlement_preset_50
                SettlementPreset.FULL -> R.string.debt_settlement_preset_full
            },
        )
    }
    val leadingShapes = ButtonGroupDefaults.connectedLeadingButtonShapes().toDebtButtonShapes()
    val middleShapes = ButtonGroupDefaults.connectedMiddleButtonShapes().toDebtButtonShapes()
    val trailingShapes = ButtonGroupDefaults.connectedTrailingButtonShapes().toDebtButtonShapes()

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
                    text = stringResource(
                        if (direction == DebtDirection.RECEIVABLE) {
                            R.string.debt_settlement_sheet_title_receivable
                        } else {
                            R.string.debt_settlement_sheet_title_payable
                        },
                    ),
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(
                        if (direction == DebtDirection.RECEIVABLE) {
                            R.string.debt_settlement_sheet_subtitle_receivable
                        } else {
                            R.string.debt_settlement_sheet_subtitle_payable
                        },
                        counterpartyName,
                        title,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            ChremaCurrencyTextField(
                state = amountState,
                formatters = currencyFormatters,
                label = { Text(text = stringResource(R.string.debt_settlement_amount_label)) },
                errorText = if (hasAmountError) {
                    stringResource(R.string.debt_settlement_amount_error)
                } else {
                    null
                },
                supportingText = {
                    Text(
                        text = if (remainingAfter.compareTo(BigDecimal.ZERO) == 0 && (parsedAmount > BigDecimal.ZERO)) {
                            stringResource(R.string.debt_settlement_fully_settled_preview)
                        } else {
                            stringResource(
                                R.string.debt_settlement_remaining_preview,
                                formattedRemainingAfter,
                            )
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFeatureSettings = "tnum",
                        ),
                    )
                },
                textStyle = MaterialTheme.typography.headlineSmallEmphasized,
                imeAction = ImeAction.Next,
            )

            ButtonGroup(
                overflowIndicator = { menuState ->
                    ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
                },
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                modifier = Modifier.fillMaxWidth(),
            ) {
                presets.forEachIndexed { index, preset ->
                    val label = presetLabels[index]
                    val shapes = when (index) {
                        0 -> leadingShapes
                        presets.lastIndex -> trailingShapes
                        else -> middleShapes
                    }
                    customItem(
                        buttonGroupContent = {
                            val interactionSource = remember { MutableInteractionSource() }
                            FilledTonalButton(
                                onClick = { onApplyPreset(preset) },
                                shapes = shapes,
                                contentPadding = PaddingValues(
                                    horizontal = spacing.sm,
                                    vertical = spacing.none,
                                ),
                                interactionSource = interactionSource,
                                modifier = Modifier
                                    .weight(if (preset == SettlementPreset.FULL) 1.5f else 1f)
                                    .animateWidth(interactionSource),
                            ) {
                                Text(
                                    text = label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        },
                        menuContent = { state ->
                            DropdownMenuItem(
                                text = { Text(text = label) },
                                onClick = {
                                    onApplyPreset(preset)
                                    state.dismiss()
                                },
                            )
                        },
                    )
                }
            }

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
                    text = stringResource(R.string.debt_settlement_date_label),
                    style = MaterialTheme.typography.titleSmallEmphasized,
                )
            }

            if (availableAccounts.isNotEmpty()) {
                DebtAccountPickerField(
                    label = stringResource(
                        if (direction == DebtDirection.RECEIVABLE) {
                            R.string.debt_settlement_account_label_receivable
                        } else {
                            R.string.debt_settlement_account_label_payable
                        },
                    ),
                    supportingText = stringResource(
                        if (direction == DebtDirection.RECEIVABLE) {
                            R.string.debt_settlement_account_supporting_receivable
                        } else {
                            R.string.debt_settlement_account_supporting_payable
                        },
                    ),
                    accounts = availableAccounts,
                    selectedAccount = selectedAccount,
                    locale = locale,
                    onSelectAccount = onAccountSelected,
                )
            }

            OutlinedTextField(
                state = noteState,
                labelPosition = TextFieldLabelPosition.Inside(),
                label = { Text(text = stringResource(R.string.debt_settlement_note_label)) },
                placeholder = { Text(text = stringResource(R.string.debt_settlement_note_placeholder)) },
                supportingText = {
                    Text(text = stringResource(R.string.debt_form_optional_supporting))
                },
                lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 1, maxHeightInLines = 3),
                shape = OutlinedTextFieldDefaults.roundedShape,
                colors = OutlinedTextFieldDefaults.tonalColors(),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onDismissRequest,
                    shapes = ButtonDefaults.shapes(),
                    enabled = !isSaving,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(text = stringResource(R.string.action_cancel))
                }

                Button(
                    onClick = onConfirm,
                    shapes = ButtonDefaults.shapes(),
                    enabled = !isSaving,
                    modifier = Modifier.weight(1.6f),
                ) {
                    Text(
                        text = stringResource(
                            if (direction == DebtDirection.RECEIVABLE) {
                                R.string.debt_settlement_save_receivable
                            } else {
                                R.string.debt_settlement_save_payable
                            },
                        ),
                    )
                }
            }
        }
    }

    if (isDatePickerOpen) {
        val initialMillis = remember(settlementDate) {
            settlementDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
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

private fun ToggleButtonShapes.toDebtButtonShapes(): ButtonShapes = ButtonShapes(
    shape = shape,
    pressedShape = pressedShape,
)
