package com.example.chrema.feature.liabilities.detail

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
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
import com.example.chrema.data.repository.Account
import com.example.chrema.ui.components.ChremaCurrencyTextField
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RecordPaymentBottomSheet(
    liabilityName: String,
    hasRemainingBalance: Boolean,
    hasMinimumPayment: Boolean,
    amountState: TextFieldState,
    interestState: TextFieldState,
    noteState: TextFieldState,
    paymentDate: LocalDate,
    availableAccounts: List<Account>,
    selectedAccountId: Long?,
    hasAmountError: Boolean,
    hasInterestError: Boolean,
    isSaving: Boolean,
    locale: Locale,
    onApplyPreset: (PaymentPreset) -> Unit,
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
    var isAccountMenuOpen by remember { mutableStateOf(false) }

    val currencyFormatters = rememberCurrencyInputFormatters(
        locale = locale,
        allowNegative = false,
        includeAffixes = false,
    )
    val formattedDate = remember(paymentDate, locale) {
        formatDateSkeleton(paymentDate, "yMMMd", locale)
    }
    val parsedTotal = parseCurrencyInput(amountState.text.toString()) ?: BigDecimal.ZERO
    val parsedInterest = parseCurrencyInput(interestState.text.toString()) ?: BigDecimal.ZERO
    val principalPreview = parsedTotal.subtract(parsedInterest).coerceAtLeast(BigDecimal.ZERO)
    val formattedPrincipalPreview = remember(principalPreview, locale) {
        formatCurrency(principalPreview, locale)
    }

    val selectedAccount = remember(availableAccounts, selectedAccountId) {
        availableAccounts.firstOrNull { it.id == selectedAccountId }
    }

    val presets = remember(hasRemainingBalance, hasMinimumPayment) {
        when {
            !hasRemainingBalance -> emptyList()
            hasMinimumPayment -> listOf(
                PaymentPreset.MINIMUM,
                PaymentPreset.DOUBLE_MINIMUM,
                PaymentPreset.PAY_IN_FULL,
            )
            else -> listOf(PaymentPreset.PAY_IN_FULL)
        }
    }
    val presetLabels = presets.map { preset ->
        stringResource(
            when (preset) {
                PaymentPreset.MINIMUM -> R.string.liability_payment_preset_min
                PaymentPreset.DOUBLE_MINIMUM -> R.string.liability_payment_preset_2x
                PaymentPreset.PAY_IN_FULL -> R.string.liability_payment_preset_full
            },
        )
    }
    val leadingShapes = ButtonGroupDefaults.connectedLeadingButtonShapes().toButtonShapes()
    val middleShapes = ButtonGroupDefaults.connectedMiddleButtonShapes().toButtonShapes()
    val trailingShapes = ButtonGroupDefaults.connectedTrailingButtonShapes().toButtonShapes()
    val cancelLabel = stringResource(R.string.action_cancel)
    val saveLabel = stringResource(R.string.liability_payment_save)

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
                    text = stringResource(R.string.liability_payment_sheet_title),
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.liability_payment_sheet_subtitle, liabilityName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            ChremaCurrencyTextField(
                state = amountState,
                formatters = currencyFormatters,
                label = { Text(text = stringResource(R.string.liability_payment_amount_label)) },
                errorText = if (hasAmountError) {
                    stringResource(R.string.liability_payment_amount_error)
                } else {
                    null
                },
                textStyle = MaterialTheme.typography.headlineSmallEmphasized,
                imeAction = ImeAction.Next,
            )

            if (presets.size > 1) {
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
                                        horizontal = spacing.xs,
                                        vertical = spacing.none,
                                    ),
                                    interactionSource = interactionSource,
                                    modifier = Modifier
                                        .weight(1f)
                                        .animateWidth(
                                            interactionSource = interactionSource,
                                            compressionLimit = spacing.xs,
                                        ),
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
                                        onApplyPreset(preset)
                                        state.dismiss()
                                    },
                                )
                            },
                        )
                    }
                }
            } else if (presets.size == 1) {
                FilledTonalButton(
                    onClick = { onApplyPreset(PaymentPreset.PAY_IN_FULL) },
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = presetLabels.first())
                }
            }

            ChremaCurrencyTextField(
                state = interestState,
                formatters = currencyFormatters,
                label = { Text(text = stringResource(R.string.liability_payment_interest_label)) },
                errorText = if (hasInterestError) {
                    stringResource(R.string.liability_payment_interest_error)
                } else {
                    null
                },
                supportingText = if (parsedTotal > BigDecimal.ZERO) {
                    {
                        Text(
                            text = stringResource(
                                R.string.liability_payment_interest_supporting,
                                formattedPrincipalPreview,
                            ),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFeatureSettings = "tnum",
                            ),
                        )
                    }
                } else {
                    null
                },
                textStyle = MaterialTheme.typography.titleMediumEmphasized,
                imeAction = ImeAction.Next,
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
            ) {
                val itemCount = if (availableAccounts.isNotEmpty()) 2 else 1
                SegmentedListItem(
                    onClick = { isDatePickerOpen = true },
                    shapes = ListItemDefaults.segmentedShapes(index = 0, count = itemCount),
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
                        text = stringResource(R.string.liability_payment_date_label),
                        style = MaterialTheme.typography.titleSmallEmphasized,
                    )
                }

                if (availableAccounts.isNotEmpty()) {
                    SegmentedListItem(
                        onClick = { isAccountMenuOpen = true },
                        shapes = ListItemDefaults.segmentedShapes(index = 1, count = itemCount),
                        verticalAlignment = Alignment.CenterVertically,
                        colors = ListItemDefaults.segmentedColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ),
                        contentPadding = spacing.listItemContentPadding,
                        leadingContent = {
                            Icon(
                                painter = painterResource(R.drawable.ic_accounts_outlined),
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        supportingContent = {
                            Text(
                                text = stringResource(R.string.liability_payment_account_supporting),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        },
                        trailingContent = {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = selectedAccount?.name
                                        ?: stringResource(R.string.liability_payment_account_none),
                                    style = MaterialTheme.typography.titleSmallEmphasized,
                                    color = if (selectedAccount != null) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                DropdownMenu(
                                    expanded = isAccountMenuOpen,
                                    onDismissRequest = { isAccountMenuOpen = false },
                                ) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(text = stringResource(R.string.liability_payment_account_none))
                                        },
                                        onClick = {
                                            onAccountSelected(null)
                                            isAccountMenuOpen = false
                                        },
                                    )
                                    availableAccounts.forEach { account ->
                                        val balanceLabel = formatCurrency(account.balance, locale)
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = "${account.name} ($balanceLabel)",
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontFeatureSettings = "tnum",
                                                    ),
                                                )
                                            },
                                            onClick = {
                                                onAccountSelected(account.id)
                                                isAccountMenuOpen = false
                                            },
                                        )
                                    }
                                }
                            }
                        },
                    ) {
                        Text(
                            text = stringResource(R.string.liability_payment_account_label),
                            style = MaterialTheme.typography.titleSmallEmphasized,
                        )
                    }
                }
            }

            OutlinedTextField(
                state = noteState,
                labelPosition = TextFieldLabelPosition.Inside(),
                label = { Text(text = stringResource(R.string.liability_payment_note_label)) },
                placeholder = { Text(text = stringResource(R.string.liability_payment_note_placeholder)) },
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
        val initialMillis = remember(paymentDate) {
            paymentDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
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

private fun ToggleButtonShapes.toButtonShapes(): ButtonShapes = ButtonShapes(
    shape = shape,
    pressedShape = pressedShape,
)
