package com.example.chrema.feature.assets.detail

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ButtonShapes
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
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
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.core.format.formatDateSkeleton
import com.example.chrema.core.format.rememberCurrencyInputFormatters
import com.example.chrema.ui.components.ChremaCurrencyTextField
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale

private data class QuickValuationMultiplier(
    val labelRes: Int,
    val factor: BigDecimal,
)

private val QUICK_MULTIPLIERS: List<QuickValuationMultiplier> = listOf(
    QuickValuationMultiplier(R.string.asset_valuation_minus_10, BigDecimal("0.90")),
    QuickValuationMultiplier(R.string.asset_valuation_minus_5, BigDecimal("0.95")),
    QuickValuationMultiplier(R.string.asset_valuation_plus_5, BigDecimal("1.05")),
    QuickValuationMultiplier(R.string.asset_valuation_plus_10, BigDecimal("1.10")),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun QuickUpdateValuationBottomSheet(
    assetName: String,
    amountState: TextFieldState,
    noteState: TextFieldState,
    valuationDate: LocalDate,
    hasError: Boolean,
    isSaving: Boolean,
    locale: Locale,
    onDateSelected: (LocalDate) -> Unit,
    onApplyQuickMultiplier: (BigDecimal) -> Unit,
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
    val formattedDate = remember(valuationDate, locale) {
        formatDateSkeleton(valuationDate, "yMMMd", locale)
    }
    val multiplierLabels = QUICK_MULTIPLIERS.map { option -> stringResource(option.labelRes) }
    val leadingShapes = ButtonGroupDefaults.connectedLeadingButtonShapes().toButtonShapes()
    val middleShapes = ButtonGroupDefaults.connectedMiddleButtonShapes().toButtonShapes()
    val trailingShapes = ButtonGroupDefaults.connectedTrailingButtonShapes().toButtonShapes()
    val cancelLabel = stringResource(R.string.action_cancel)
    val saveLabel = stringResource(R.string.asset_valuation_save)
    val tnumLabelStyle = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum")

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = spacing.sheetHorizontal,
                    end = spacing.sheetHorizontal,
                    bottom = spacing.sheetBottom,
                ),
            verticalArrangement = Arrangement.spacedBy(spacing.sheetSectionGap),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                Text(
                    text = stringResource(R.string.asset_valuation_sheet_title),
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.asset_valuation_sheet_subtitle, assetName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            ChremaCurrencyTextField(
                state = amountState,
                formatters = currencyFormatters,
                label = { Text(text = stringResource(R.string.asset_valuation_amount_label)) },
                errorText = if (hasError) stringResource(R.string.asset_valuation_amount_error) else null,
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
                QUICK_MULTIPLIERS.forEachIndexed { index, option ->
                    val label = multiplierLabels[index]
                    val shapes = when (index) {
                        0 -> leadingShapes
                        QUICK_MULTIPLIERS.lastIndex -> trailingShapes
                        else -> middleShapes
                    }
                    customItem(
                        buttonGroupContent = {
                            val interactionSource = remember { MutableInteractionSource() }
                            FilledTonalButton(
                                onClick = { onApplyQuickMultiplier(option.factor) },
                                shapes = shapes,
                                contentPadding = spacing.compactButtonContentPadding,
                                interactionSource = interactionSource,
                                modifier = Modifier
                                    .weight(1f)
                                    .animateWidth(interactionSource = interactionSource),
                            ) {
                                Text(text = label, style = tnumLabelStyle, maxLines = 1)
                            }
                        },
                        menuContent = { state ->
                            DropdownMenuItem(
                                text = { Text(text = label, style = tnumLabelStyle) },
                                onClick = {
                                    onApplyQuickMultiplier(option.factor)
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
                    text = stringResource(R.string.asset_valuation_date_label),
                    style = MaterialTheme.typography.titleSmall,
                )
            }

            OutlinedTextField(
                state = noteState,
                labelPosition = TextFieldLabelPosition.Inside(),
                label = { Text(text = stringResource(R.string.asset_valuation_note_label)) },
                placeholder = { Text(text = stringResource(R.string.asset_valuation_note_placeholder)) },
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
        val initialMillis = remember(valuationDate) {
            valuationDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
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
