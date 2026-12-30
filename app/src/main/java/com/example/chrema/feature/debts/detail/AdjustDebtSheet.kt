package com.example.chrema.feature.debts.detail

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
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
internal fun AdjustDebtBottomSheet(
    direction: DebtDirection,
    title: String,
    currentRemaining: BigDecimal,
    mode: AdjustDebtMode,
    amountState: TextFieldState,
    noteState: TextFieldState,
    adjustDate: LocalDate,
    availableAccounts: List<Account>,
    selectedAccountId: Long?,
    hasAmountError: Boolean,
    isSaving: Boolean,
    locale: Locale,
    onModeSelected: (AdjustDebtMode) -> Unit,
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
    val formattedDate = remember(adjustDate, locale) {
        formatDateSkeleton(adjustDate, "yMMMd", locale)
    }
    val formattedCurrentRemaining = remember(currentRemaining, locale) {
        formatCurrency(currentRemaining, locale)
    }
    val parsedAmount = parseCurrencyInput(amountState.text.toString())
    val resultingBalance = when (mode) {
        AdjustDebtMode.ADD_MORE -> currentRemaining.add(parsedAmount ?: BigDecimal.ZERO)
        AdjustDebtMode.SET_BALANCE -> (parsedAmount ?: currentRemaining).coerceAtLeast(BigDecimal.ZERO)
        AdjustDebtMode.FORGIVE -> BigDecimal.ZERO
    }
    val formattedResulting = remember(resultingBalance, locale) {
        formatCurrency(resultingBalance, locale)
    }
    val selectedAccount = remember(availableAccounts, selectedAccountId) {
        availableAccounts.firstOrNull { it.id == selectedAccountId }
    }

    val modes = remember(currentRemaining) {
        if (currentRemaining > BigDecimal.ZERO) {
            listOf(AdjustDebtMode.ADD_MORE, AdjustDebtMode.SET_BALANCE, AdjustDebtMode.FORGIVE)
        } else {
            listOf(AdjustDebtMode.ADD_MORE, AdjustDebtMode.SET_BALANCE)
        }
    }
    val modeLabels = modes.map { item ->
        stringResource(
            when (item) {
                AdjustDebtMode.ADD_MORE -> R.string.debt_adjust_mode_add
                AdjustDebtMode.SET_BALANCE -> R.string.debt_adjust_mode_set
                AdjustDebtMode.FORGIVE -> R.string.debt_adjust_mode_forgive
            },
        )
    }
    val leadingShapes = ButtonGroupDefaults.connectedLeadingButtonShapes()
    val middleShapes = ButtonGroupDefaults.connectedMiddleButtonShapes()
    val trailingShapes = ButtonGroupDefaults.connectedTrailingButtonShapes()
    val fadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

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
                    text = stringResource(R.string.debt_adjust_sheet_title),
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.debt_adjust_sheet_subtitle, title),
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
                    val isSelected = mode == item
                    customItem(
                        buttonGroupContent = {
                            val interactionSource = remember { MutableInteractionSource() }
                            FilledTonalToggleButton(
                                checked = isSelected,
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
                                    .animateWidth(interactionSource),
                            ) {
                                Text(
                                    text = label,
                                    style = if (isSelected) {
                                        MaterialTheme.typography.labelLargeEmphasized
                                    } else {
                                        MaterialTheme.typography.labelLarge
                                    },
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

            AnimatedContent(
                targetState = mode,
                transitionSpec = {
                    fadeIn(animationSpec = fadeSpec) togetherWith fadeOut(animationSpec = fadeSpec)
                },
                label = "adjustDebtModeContent",
            ) { activeMode ->
                if (activeMode == AdjustDebtMode.FORGIVE) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = stringResource(
                                R.string.debt_adjust_forgive_description,
                                formattedCurrentRemaining,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(spacing.cardPadding),
                        )
                    }
                } else {
                    ChremaCurrencyTextField(
                        state = amountState,
                        formatters = currencyFormatters,
                        label = {
                            Text(
                                text = stringResource(
                                    if (activeMode == AdjustDebtMode.ADD_MORE) {
                                        R.string.debt_adjust_amount_add_label
                                    } else {
                                        R.string.debt_adjust_amount_set_label
                                    },
                                ),
                            )
                        },
                        errorText = if (hasAmountError) {
                            stringResource(R.string.debt_adjust_amount_error)
                        } else {
                            null
                        },
                        supportingText = {
                            Text(
                                text = stringResource(
                                    R.string.debt_adjust_resulting_balance,
                                    formattedResulting,
                                ),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFeatureSettings = "tnum",
                                ),
                            )
                        },
                        textStyle = MaterialTheme.typography.headlineSmallEmphasized,
                        imeAction = ImeAction.Next,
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
                    text = stringResource(R.string.debt_adjust_date_label),
                    style = MaterialTheme.typography.titleSmallEmphasized,
                )
            }

            if ((mode == AdjustDebtMode.ADD_MORE) && availableAccounts.isNotEmpty()) {
                DebtAccountPickerField(
                    label = stringResource(R.string.debt_form_account_label),
                    supportingText = stringResource(
                        if (direction == DebtDirection.RECEIVABLE) {
                            R.string.debt_form_account_supporting_receivable
                        } else {
                            R.string.debt_form_account_supporting_payable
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
                label = { Text(text = stringResource(R.string.debt_adjust_note_label)) },
                placeholder = { Text(text = stringResource(R.string.debt_adjust_note_placeholder)) },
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
                            if (mode == AdjustDebtMode.FORGIVE) {
                                R.string.debt_adjust_save_forgive
                            } else {
                                R.string.debt_adjust_save
                            },
                        ),
                    )
                }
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
