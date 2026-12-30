package com.example.chrema.feature.liabilities.form

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButtonSize
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.core.format.formatDateSkeleton
import com.example.chrema.feature.liabilities.analytics.computeNextDueDate
import com.example.chrema.ui.theme.ChremaTheme
import com.example.chrema.ui.theme.ChremaThemeDefaults
import com.example.chrema.ui.theme.ChremaTileShapes
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale

private const val GRID_COLUMNS = 7
private const val MAX_MONTH_DAYS = 31
private const val SHORT_MONTH_THRESHOLD_DAY = 29

private data class DueDayPreset(
    val day: Int,
    val labelRes: Int,
)

private val DUE_DAY_PRESETS: List<DueDayPreset> = listOf(
    DueDayPreset(day = 1, labelRes = R.string.liability_form_due_day_preset_1st),
    DueDayPreset(day = 15, labelRes = R.string.liability_form_due_day_preset_15th),
    DueDayPreset(day = 25, labelRes = R.string.liability_form_due_day_preset_25th),
    DueDayPreset(day = 31, labelRes = R.string.liability_form_due_day_preset_last),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DueDayPickerBottomSheet(
    selectedDay: Int?,
    locale: Locale,
    onSelectDay: (Int?) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    var draftDay by rememberSaveable(selectedDay) { mutableStateOf(selectedDay) }
    val today = remember { LocalDate.now() }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
    ) {
        DueDayPickerSheetContent(
            draftDay = draftDay,
            today = today,
            locale = locale,
            onDraftDayChanged = { draftDay = it },
            onCancel = onDismissRequest,
            onConfirm = {
                onSelectDay(draftDay)
                onDismissRequest()
            },
        )
    }
}

@Composable
internal fun DueDayPickerSheetContent(
    draftDay: Int?,
    today: LocalDate,
    locale: Locale,
    onDraftDayChanged: (Int?) -> Unit,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val haptic = LocalHapticFeedback.current
    val motionScheme = MaterialTheme.motionScheme

    val presetLabels = DUE_DAY_PRESETS.map { stringResource(it.labelRes) }
    val leadingShapes = ButtonGroupDefaults.connectedLeadingButtonShapes()
    val middleShapes = ButtonGroupDefaults.connectedMiddleButtonShapes()
    val trailingShapes = ButtonGroupDefaults.connectedTrailingButtonShapes()
    val cancelLabel = stringResource(R.string.action_cancel)
    val applyLabel = stringResource(R.string.action_apply)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = spacing.sheetHorizontal)
            .padding(bottom = spacing.sheetBottom),
        verticalArrangement = Arrangement.spacedBy(spacing.sheetSectionGap),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                Text(
                    text = stringResource(R.string.liability_form_due_day_sheet_title),
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.liability_form_due_day_sheet_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            AnimatedVisibility(
                visible = draftDay != null,
                enter = fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
                exit = fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
            ) {
                TextButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDraftDayChanged(null)
                    },
                    shapes = ButtonDefaults.shapes(),
                    contentPadding = PaddingValues(
                        horizontal = spacing.compactButtonHorizontal,
                        vertical = spacing.xs,
                    ),
                ) {
                    Text(
                        text = stringResource(R.string.liability_form_due_day_clear),
                        style = MaterialTheme.typography.labelLargeEmphasized,
                    )
                }
            }
        }

        DueDayPreviewBanner(
            draftDay = draftDay,
            today = today,
            locale = locale,
        )

        ButtonGroup(
            overflowIndicator = { menuState ->
                ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
            },
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup(),
        ) {
            DUE_DAY_PRESETS.forEachIndexed { index, preset ->
                val isSelected = draftDay == preset.day
                val label = presetLabels[index]
                val shapes = when (index) {
                    0 -> leadingShapes
                    DUE_DAY_PRESETS.lastIndex -> trailingShapes
                    else -> middleShapes
                }
                customItem(
                    buttonGroupContent = {
                        val interactionSource = remember { MutableInteractionSource() }
                        FilledTonalToggleButton(
                            checked = isSelected,
                            onCheckedChange = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onDraftDayChanged(preset.day)
                            },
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
                                style = MaterialTheme.typography.labelMediumEmphasized.copy(
                                    fontFeatureSettings = "tnum",
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                    menuContent = { state ->
                        DropdownMenuItem(
                            text = { Text(text = label) },
                            onClick = {
                                onDraftDayChanged(preset.day)
                                state.dismiss()
                            },
                        )
                    },
                )
            }
        }

        DueDayCalendarGrid(
            selectedDay = draftDay,
            todayDayOfMonth = today.dayOfMonth,
            onDayClick = { day ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onDraftDayChanged(day)
            },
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
                        onClick = onCancel,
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
                            onCancel()
                            state.dismiss()
                        },
                    )
                },
            )
            customItem(
                buttonGroupContent = {
                    val interactionSource = remember { MutableInteractionSource() }
                    Button(
                        onClick = onConfirm,
                        shapes = ButtonDefaults.shapes(),
                        interactionSource = interactionSource,
                        modifier = Modifier
                            .weight(2f)
                            .animateWidth(interactionSource = interactionSource),
                    ) {
                        Text(text = applyLabel)
                    }
                },
                menuContent = { state ->
                    DropdownMenuItem(
                        text = { Text(text = applyLabel) },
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

@Composable
private fun DueDayPreviewBanner(
    draftDay: Int?,
    today: LocalDate,
    locale: Locale,
) {
    val spacing = ChremaThemeDefaults.spacing
    val motionScheme = MaterialTheme.motionScheme
    val isSelected = draftDay != null

    val containerColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "dueDayBannerContainer",
    )
    val badgeBgColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "dueDayBannerBadgeBg",
    )
    val badgeContentColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "dueDayBannerBadgeContent",
    )

    val nextDueDate = remember(draftDay, today) {
        draftDay?.let { computeNextDueDate(dueDayOfMonth = it, today = today) }
    }
    val daysUntilDue = remember(nextDueDate, today) {
        nextDueDate?.let { ChronoUnit.DAYS.between(today, it).coerceAtLeast(0L) }
    }
    val formattedNextDue = remember(nextDueDate, locale) {
        nextDueDate?.let { formatDateSkeleton(it, "yMMMd", locale) }
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = containerColor,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.cardContentPadding),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                Surface(
                    shape = ChremaTileShapes.BadgeLarge,
                    color = badgeBgColor,
                    contentColor = badgeContentColor,
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        AnimatedContent(
                            targetState = draftDay,
                            transitionSpec = {
                                val spatial = motionScheme.fastSpatialSpec<IntOffset>()
                                val effects = motionScheme.fastEffectsSpec<Float>()
                                (slideInVertically(animationSpec = spatial) { it / 3 } + fadeIn(effects))
                                    .togetherWith(
                                        slideOutVertically(animationSpec = spatial) { -it / 3 } + fadeOut(effects),
                                    )
                                    .using(SizeTransform(clip = false))
                            },
                            label = "dueDayBadgeNumber",
                        ) { day ->
                            if (day != null) {
                                Text(
                                    text = day.toString(),
                                    style = MaterialTheme.typography.titleMediumEmphasized.copy(
                                        fontFeatureSettings = "tnum",
                                    ),
                                )
                            } else {
                                Icon(
                                    painter = painterResource(R.drawable.ic_calendar_today),
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(spacing.xxs),
                ) {
                    AnimatedContent(
                        targetState = draftDay,
                        transitionSpec = {
                            fadeIn(motionScheme.fastEffectsSpec())
                                .togetherWith(fadeOut(motionScheme.fastEffectsSpec()))
                        },
                        label = "dueDayBannerTitle",
                    ) { day ->
                        Text(
                            text = if (day != null) {
                                stringResource(R.string.liability_form_due_day_preview_selected, day)
                            } else {
                                stringResource(R.string.liability_form_due_day_preview_none)
                            },
                            style = MaterialTheme.typography.titleSmallEmphasized.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Text(
                        text = if (formattedNextDue != null) {
                            stringResource(R.string.liability_form_due_day_next_due, formattedNextDue)
                        } else {
                            stringResource(R.string.liability_form_due_day_preview_none_subtitle)
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                AnimatedVisibility(
                    visible = daysUntilDue != null,
                    enter = fadeIn(motionScheme.fastEffectsSpec()),
                    exit = fadeOut(motionScheme.fastEffectsSpec()),
                ) {
                    val countdownLabel = when (daysUntilDue) {
                        0L -> stringResource(R.string.liabilities_due_today)
                        1L -> stringResource(R.string.liabilities_due_tomorrow)
                        else -> daysUntilDue?.let { days ->
                            pluralStringResource(
                                R.plurals.liabilities_due_in_days,
                                days.toInt(),
                                days.toInt(),
                            )
                        }.orEmpty()
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ) {
                        Text(
                            text = countdownLabel,
                            style = MaterialTheme.typography.labelSmallEmphasized.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            maxLines = 1,
                            modifier = Modifier.padding(spacing.badgeContentPadding),
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = (draftDay != null) && (draftDay >= SHORT_MONTH_THRESHOLD_DAY),
                enter = expandVertically(
                    animationSpec = motionScheme.defaultSpatialSpec(),
                    expandFrom = Alignment.Top,
                ) + fadeIn(motionScheme.fastEffectsSpec()),
                exit = shrinkVertically(
                    animationSpec = motionScheme.defaultEffectsSpec(),
                    shrinkTowards = Alignment.Top,
                ) + fadeOut(motionScheme.fastEffectsSpec()),
            ) {
                Row(
                    modifier = Modifier.padding(top = spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_schedule),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = stringResource(R.string.liability_form_due_day_short_month_note),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun DueDayCalendarGrid(
    selectedDay: Int?,
    todayDayOfMonth: Int,
    onDayClick: (Int) -> Unit,
) {
    val spacing = ChremaThemeDefaults.spacing
    val rowCount = (MAX_MONTH_DAYS + GRID_COLUMNS - 1) / GRID_COLUMNS

    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.md)
                .selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            for (row in 0 until rowCount) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.xs),
                ) {
                    for (col in 0 until GRID_COLUMNS) {
                        val day = (row * GRID_COLUMNS) + col + 1
                        if (day <= MAX_MONTH_DAYS) {
                            key(day) {
                                DueDayCell(
                                    day = day,
                                    isSelected = selectedDay == day,
                                    isToday = todayDayOfMonth == day,
                                    onClick = { onDayClick(day) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DueDayCell(
    day: Int,
    isSelected: Boolean,
    isToday: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val motionScheme = MaterialTheme.motionScheme
    val cellShape = if (isSelected) ChremaTileShapes.BadgeLarge else CircleShape
    val containerColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primary
        } else {
            Color.Transparent
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "dueDayCellBg",
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            isSelected -> MaterialTheme.colorScheme.onPrimary
            isToday -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.onSurface
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "dueDayCellText",
    )
    val borderColor by animateColorAsState(
        targetValue = if (!isSelected && isToday) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
        } else {
            Color.Transparent
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "dueDayCellBorder",
    )
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.04f else 1f,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "dueDayCellScale",
    )
    val description = if (isToday) {
        stringResource(R.string.liability_form_due_day_cell_today_description, day)
    } else {
        stringResource(R.string.liability_form_due_day_cell_description, day)
    }

    Surface(
        shape = cellShape,
        color = containerColor,
        contentColor = contentColor,
        border = if (!isSelected && isToday) BorderStroke(1.25.dp, borderColor) else null,
        modifier = modifier
            .aspectRatio(1f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(cellShape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics {
                selected = isSelected
                contentDescription = description
            },
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = day.toString(),
                style = (if (isSelected || isToday) {
                    MaterialTheme.typography.titleSmallEmphasized
                } else {
                    MaterialTheme.typography.bodyMedium
                }).copy(fontFeatureSettings = "tnum"),
                maxLines = 1,
            )
        }
    }
}

@Preview(name = "Due Day Sheet - Selected Light", showBackground = true)
@Preview(
    name = "Due Day Sheet - Selected Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun DueDayPickerSheetSelectedPreview() {
    ChremaTheme {
        Surface {
            DueDayPickerSheetContent(
                draftDay = 15,
                today = LocalDate.of(2026, 12, 30),
                locale = Locale.US,
                onDraftDayChanged = {},
                onCancel = {},
                onConfirm = {},
                modifier = Modifier.padding(top = ChremaThemeDefaults.spacing.lg),
            )
        }
    }
}

@Preview(name = "Due Day Sheet - 31st Light", showBackground = true)
@Composable
private fun DueDayPickerSheetLastDayPreview() {
    ChremaTheme {
        Surface {
            DueDayPickerSheetContent(
                draftDay = 31,
                today = LocalDate.of(2026, 12, 30),
                locale = Locale.US,
                onDraftDayChanged = {},
                onCancel = {},
                onConfirm = {},
                modifier = Modifier.padding(top = ChremaThemeDefaults.spacing.lg),
            )
        }
    }
}

@Preview(name = "Due Day Sheet - Unset Light", showBackground = true)
@Composable
private fun DueDayPickerSheetUnsetPreview() {
    ChremaTheme {
        Surface {
            DueDayPickerSheetContent(
                draftDay = null,
                today = LocalDate.of(2026, 12, 30),
                locale = Locale.US,
                onDraftDayChanged = {},
                onCancel = {},
                onConfirm = {},
                modifier = Modifier.padding(top = ChremaThemeDefaults.spacing.lg),
            )
        }
    }
}
