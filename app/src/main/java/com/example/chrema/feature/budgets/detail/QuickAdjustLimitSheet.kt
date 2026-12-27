package com.example.chrema.feature.budgets.detail

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ButtonShapes
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import com.example.chrema.R
import com.example.chrema.core.format.rememberCurrencyInputFormatters
import com.example.chrema.ui.components.ChremaCurrencyTextField
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.math.BigDecimal
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun QuickAdjustLimitBottomSheet(
    budgetName: String,
    spent: BigDecimal,
    amountState: TextFieldState,
    hasError: Boolean,
    isSaving: Boolean,
    locale: Locale,
    onApplyQuickDelta: (BigDecimal) -> Unit,
    onApplyMatchSpent: () -> Unit,
    onConfirm: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    val spacing = ChremaThemeDefaults.spacing
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val currencyFormatters = rememberCurrencyInputFormatters(
        locale = locale,
        allowNegative = false,
        includeAffixes = false,
    )
    val minus10Label = stringResource(R.string.budget_detail_adjust_minus_10)
    val plus10Label = stringResource(R.string.budget_detail_adjust_plus_10)
    val matchSpentLabel = stringResource(R.string.budget_detail_adjust_match_spent)
    val cancelLabel = stringResource(R.string.action_cancel)
    val saveLabel = stringResource(R.string.budget_detail_adjust_save)
    val showMatchSpent = spent > BigDecimal.ZERO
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
                    text = stringResource(R.string.budget_detail_adjust_sheet_title),
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.budget_detail_adjust_sheet_subtitle, budgetName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            ChremaCurrencyTextField(
                state = amountState,
                formatters = currencyFormatters,
                label = { Text(text = stringResource(R.string.budget_form_amount_label)) },
                errorText = if (hasError) stringResource(R.string.budget_form_amount_error_invalid) else null,
                textStyle = MaterialTheme.typography.headlineSmallEmphasized,
                imeAction = ImeAction.Done,
                onKeyboardAction = { onConfirm() },
            )

            ButtonGroup(
                overflowIndicator = { menuState ->
                    ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
                },
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                modifier = Modifier.fillMaxWidth(),
            ) {
                customItem(
                    buttonGroupContent = {
                        val interactionSource = remember { MutableInteractionSource() }
                        FilledTonalButton(
                            onClick = { onApplyQuickDelta(BigDecimal("0.90")) },
                            shapes = ButtonGroupDefaults.connectedLeadingButtonShapes().toButtonShapes(),
                            contentPadding = spacing.compactButtonContentPadding,
                            interactionSource = interactionSource,
                            modifier = Modifier
                                .weight(1f)
                                .animateWidth(interactionSource = interactionSource),
                        ) {
                            Text(text = minus10Label, style = tnumLabelStyle)
                        }
                    },
                    menuContent = { state ->
                        DropdownMenuItem(
                            text = { Text(text = minus10Label, style = tnumLabelStyle) },
                            onClick = {
                                onApplyQuickDelta(BigDecimal("0.90"))
                                state.dismiss()
                            },
                        )
                    },
                )

                customItem(
                    buttonGroupContent = {
                        val interactionSource = remember { MutableInteractionSource() }
                        FilledTonalButton(
                            onClick = { onApplyQuickDelta(BigDecimal("1.10")) },
                            shapes = if (showMatchSpent) {
                                ButtonGroupDefaults.connectedMiddleButtonShapes().toButtonShapes()
                            } else {
                                ButtonGroupDefaults.connectedTrailingButtonShapes().toButtonShapes()
                            },
                            contentPadding = spacing.compactButtonContentPadding,
                            interactionSource = interactionSource,
                            modifier = Modifier
                                .weight(1f)
                                .animateWidth(interactionSource = interactionSource),
                        ) {
                            Text(text = plus10Label, style = tnumLabelStyle)
                        }
                    },
                    menuContent = { state ->
                        DropdownMenuItem(
                            text = { Text(text = plus10Label, style = tnumLabelStyle) },
                            onClick = {
                                onApplyQuickDelta(BigDecimal("1.10"))
                                state.dismiss()
                            },
                        )
                    },
                )

                if (showMatchSpent) {
                    customItem(
                        buttonGroupContent = {
                            val interactionSource = remember { MutableInteractionSource() }
                            FilledTonalButton(
                                onClick = onApplyMatchSpent,
                                shapes = ButtonGroupDefaults.connectedTrailingButtonShapes().toButtonShapes(),
                                contentPadding = spacing.compactButtonContentPadding,
                                interactionSource = interactionSource,
                                modifier = Modifier
                                    .weight(1.3f)
                                    .animateWidth(interactionSource = interactionSource),
                            ) {
                                Text(
                                    text = matchSpentLabel,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        },
                        menuContent = { state ->
                            DropdownMenuItem(
                                text = { Text(text = matchSpentLabel) },
                                onClick = {
                                    onApplyMatchSpent()
                                    state.dismiss()
                                },
                            )
                        },
                    )
                }
            }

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
}

private fun ToggleButtonShapes.toButtonShapes(): ButtonShapes = ButtonShapes(
    shape = shape,
    pressedShape = pressedShape,
)
