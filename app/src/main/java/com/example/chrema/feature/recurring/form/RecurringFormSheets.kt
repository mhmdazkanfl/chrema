package com.example.chrema.feature.recurring.form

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.material3.ToggleButtonSize
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.core.format.formatDateSkeleton
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.time.LocalDate
import java.util.Locale

private val CYCLE_COUNT_PRESETS = listOf(3, 6, 12, 24)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun EndConditionBottomSheet(
    endMode: RecurringEndMode,
    endDate: LocalDate?,
    endCountState: TextFieldState,
    hasEndCountError: Boolean,
    locale: Locale,
    onEndModeSelected: (RecurringEndMode) -> Unit,
    onOpenEndDatePicker: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val spacing = ChremaThemeDefaults.spacing
    val colorScheme = MaterialTheme.colorScheme
    val motionScheme = MaterialTheme.motionScheme
    val haptic = LocalHapticFeedback.current
    val modes = RecurringEndMode.entries
    val modeLabels = modes.map { mode ->
        stringResource(
            when (mode) {
                RecurringEndMode.NEVER -> R.string.recurring_form_end_never
                RecurringEndMode.ON_DATE -> R.string.recurring_form_end_date
                RecurringEndMode.AFTER_COUNT -> R.string.recurring_form_end_count
            },
        )
    }
    val leadingShapes = ButtonGroupDefaults.connectedLeadingButtonShapes()
    val middleShapes = ButtonGroupDefaults.connectedMiddleButtonShapes()
    val trailingShapes = ButtonGroupDefaults.connectedTrailingButtonShapes()

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.sheetHorizontal)
                .padding(bottom = spacing.sheetBottom),
            verticalArrangement = Arrangement.spacedBy(spacing.sheetSectionGap),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                Text(
                    text = stringResource(R.string.recurring_sheet_end_title),
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    color = colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.recurring_sheet_end_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                )
            }

            ButtonGroup(
                overflowIndicator = { state -> ButtonGroupDefaults.OverflowIndicator(menuState = state) },
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup(),
            ) {
                modes.forEachIndexed { index, mode ->
                    val isSelected = endMode == mode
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
                                checked = isSelected,
                                onCheckedChange = { checked ->
                                    if (checked) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onEndModeSelected(mode)
                                    }
                                },
                                buttonSize = ToggleButtonSize.Small,
                                shapes = shapes,
                                contentPadding = PaddingValues(horizontal = spacing.xs, vertical = spacing.none),
                                interactionSource = interactionSource,
                                modifier = Modifier
                                    .weight(1f)
                                    .animateWidth(interactionSource = interactionSource, compressionLimit = spacing.xxs)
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
                                    onEndModeSelected(mode)
                                    state.dismiss()
                                },
                            )
                        },
                    )
                }
            }

            val fadeSpec = motionScheme.fastEffectsSpec<Float>()
            AnimatedContent(
                targetState = endMode,
                transitionSpec = { fadeIn(fadeSpec) togetherWith fadeOut(fadeSpec) },
                label = "endConditionSheetDetail",
            ) { mode ->
                when (mode) {
                    RecurringEndMode.NEVER -> Unit
                    RecurringEndMode.ON_DATE -> {
                        val formattedEnd = endDate?.let { date ->
                            formatDateSkeleton(date, "yMMMd", locale)
                        } ?: stringResource(R.string.recurring_form_end_date_select)
                        SegmentedListItem(
                            onClick = onOpenEndDatePicker,
                            shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
                            colors = ListItemDefaults.segmentedColors(
                                containerColor = colorScheme.surfaceContainerHigh,
                            ),
                            contentPadding = spacing.listItemChevronContentPadding,
                            verticalAlignment = Alignment.CenterVertically,
                            leadingContent = {
                                Icon(
                                    painter = painterResource(R.drawable.ic_calendar_today),
                                    contentDescription = null,
                                    tint = colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                            trailingContent = {
                                Icon(
                                    painter = painterResource(R.drawable.ic_chevron_right),
                                    contentDescription = null,
                                    tint = colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                        ) {
                            Text(
                                text = formattedEnd,
                                style = MaterialTheme.typography.titleSmallEmphasized.copy(
                                    fontFeatureSettings = "tnum",
                                ),
                            )
                        }
                    }
                    RecurringEndMode.AFTER_COUNT -> {
                        Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                            ) {
                                CYCLE_COUNT_PRESETS.forEach { preset ->
                                    val isCurrent = endCountState.text.toString().trim() == preset.toString()
                                    FilledTonalButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            endCountState.setTextAndPlaceCursorAtEnd(preset.toString())
                                        },
                                        shapes = ButtonDefaults.shapesFor(ButtonDefaults.ExtraSmallContainerHeight),
                                        colors = if (isCurrent) {
                                            ButtonDefaults.filledTonalButtonColors(
                                                containerColor = colorScheme.primaryContainer,
                                                contentColor = colorScheme.onPrimaryContainer,
                                            )
                                        } else {
                                            ButtonDefaults.filledTonalButtonColors(
                                                containerColor = colorScheme.surfaceContainerHigh,
                                                contentColor = colorScheme.onSurfaceVariant,
                                            )
                                        },
                                        contentPadding = PaddingValues(horizontal = spacing.sm, vertical = spacing.none),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(ButtonDefaults.ExtraSmallContainerHeight),
                                    ) {
                                        Text(
                                            text = preset.toString(),
                                            style = MaterialTheme.typography.labelMediumEmphasized.copy(
                                                fontFeatureSettings = "tnum",
                                            ),
                                        )
                                    }
                                }
                            }
                            OutlinedTextField(
                                state = endCountState,
                                labelPosition = TextFieldLabelPosition.Inside(),
                                label = { Text(text = stringResource(R.string.recurring_form_end_count_label)) },
                                isError = hasEndCountError,
                                supportingText = if (hasEndCountError) {
                                    { Text(text = stringResource(R.string.recurring_form_end_count_error)) }
                                } else {
                                    null
                                },
                                lineLimits = TextFieldLineLimits.SingleLine,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Done,
                                ),
                                shape = OutlinedTextFieldDefaults.roundedShape,
                                colors = OutlinedTextFieldDefaults.tonalColors(),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    onDismissRequest()
                },
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(R.string.action_apply))
            }
        }
    }
}
