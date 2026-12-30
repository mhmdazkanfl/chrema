package com.example.chrema.feature.recurring.form

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.FilledTonalToggleButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButtonSize
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.core.format.formatDateSkeleton
import com.example.chrema.data.local.entity.RecurringFrequencyUnit
import com.example.chrema.data.repository.advanceScheduledDate
import com.example.chrema.feature.recurring.components.recurringKindPalette
import com.example.chrema.ui.theme.ChremaThemeDefaults
import com.example.chrema.ui.theme.ChremaTileShapes
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

private const val MAX_MONTH_DAYS = 31
private const val SHORT_MONTH_THRESHOLD_DAY = 29
private const val DAY_GRID_COLUMNS = 7
private const val MONTH_GRID_COLUMNS = 4

private data class MonthlyDuePreset(
    val day: Int,
    val labelRes: Int,
)

private data class YearlyDuePreset(
    val month: Int,
    val day: Int,
)

private val MONTHLY_DUE_PRESETS: List<MonthlyDuePreset> = listOf(
    MonthlyDuePreset(day = 1, labelRes = R.string.budget_form_reset_preset_1st),
    MonthlyDuePreset(day = 15, labelRes = R.string.budget_form_reset_preset_15th),
    MonthlyDuePreset(day = 25, labelRes = R.string.budget_form_reset_preset_25th),
    MonthlyDuePreset(day = 31, labelRes = R.string.budget_form_reset_preset_last),
)

private val YEARLY_DUE_PRESETS: List<YearlyDuePreset> = listOf(
    YearlyDuePreset(month = 1, day = 1),
    YearlyDuePreset(month = 4, day = 1),
    YearlyDuePreset(month = 7, day = 1),
    YearlyDuePreset(month = 10, day = 1),
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun RecurringScheduleSection(
    uiState: AddRecurringUiState,
    locale: Locale,
    onCadencePresetSelected: (CadencePreset) -> Unit,
    onWeeklyDaySelected: (Int) -> Unit,
    onOpenMonthlyPicker: () -> Unit,
    onOpenYearlyPicker: () -> Unit,
    onOpenStartDatePicker: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val motionScheme = MaterialTheme.motionScheme
    val haptic = LocalHapticFeedback.current
    val palette = recurringKindPalette(uiState.kind)

    val checkedContainer by animateColorAsState(
        targetValue = palette.container,
        animationSpec = motionScheme.defaultEffectsSpec(),
        label = "scheduleCheckedContainer",
    )
    val checkedContent by animateColorAsState(
        targetValue = palette.onContainer,
        animationSpec = motionScheme.defaultEffectsSpec(),
        label = "scheduleCheckedContent",
    )
    val accentColor by animateColorAsState(
        targetValue = palette.accent,
        animationSpec = motionScheme.defaultEffectsSpec(),
        label = "scheduleAccent",
    )

    val presets = CadencePreset.entries
    val presetLabels = presets.map { preset ->
        stringResource(
            when (preset) {
                CadencePreset.DAILY -> R.string.recurring_form_preset_daily
                CadencePreset.WEEKLY -> R.string.recurring_form_preset_weekly
                CadencePreset.MONTHLY -> R.string.recurring_form_preset_monthly
                CadencePreset.YEARLY -> R.string.recurring_form_preset_yearly
            },
        )
    }
    val hasSegmentedDayRow = (uiState.cadencePreset == CadencePreset.MONTHLY) ||
        (uiState.cadencePreset == CadencePreset.YEARLY)
    val startDateTopPadding by animateDpAsState(
        targetValue = if (hasSegmentedDayRow) ListItemDefaults.SegmentedGap else spacing.sm,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "recurringStartDateTopPadding",
    )

    val leadingShapes = ButtonGroupDefaults.connectedLeadingButtonShapes()
    val middleShapes = ButtonGroupDefaults.connectedMiddleButtonShapes()
    val trailingShapes = ButtonGroupDefaults.connectedTrailingButtonShapes()

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.recurring_form_schedule_label),
            style = MaterialTheme.typography.titleSmallEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
        )

        Spacer(modifier = Modifier.height(spacing.formLabelGap))

        ButtonGroup(
            overflowIndicator = { state -> ButtonGroupDefaults.OverflowIndicator(menuState = state) },
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup(),
        ) {
            presets.forEachIndexed { index, preset ->
                val isSelected = uiState.cadencePreset == preset
                val label = presetLabels[index]
                val shapes = when (index) {
                    0 -> leadingShapes
                    presets.lastIndex -> trailingShapes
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
                                    onCadencePresetSelected(preset)
                                }
                            },
                            buttonSize = ToggleButtonSize.Small,
                            shapes = shapes,
                            colors = FilledTonalToggleButtonDefaults.colors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                checkedContainerColor = checkedContainer,
                                checkedContentColor = checkedContent,
                            ),
                            contentPadding = PaddingValues(horizontal = spacing.xs, vertical = spacing.none),
                            interactionSource = interactionSource,
                            modifier = Modifier
                                .weight(1f)
                                .animateWidth(interactionSource = interactionSource, compressionLimit = spacing.xxs)
                                .semantics { role = Role.RadioButton },
                        ) {
                            Text(
                                text = label,
                                style = if (isSelected) {
                                    MaterialTheme.typography.labelMediumEmphasized
                                } else {
                                    MaterialTheme.typography.labelMedium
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
                                onCadencePresetSelected(preset)
                                state.dismiss()
                            },
                        )
                    },
                )
            }
        }

        AnimatedVisibility(
            visible = uiState.cadencePreset != CadencePreset.DAILY,
            enter = expandVertically(animationSpec = motionScheme.defaultSpatialSpec()) +
                fadeIn(animationSpec = motionScheme.defaultEffectsSpec()),
            exit = shrinkVertically(animationSpec = motionScheme.fastSpatialSpec()) +
                fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
        ) {
            val contentFadeSpec = motionScheme.fastEffectsSpec<Float>()
            AnimatedContent(
                targetState = uiState.cadencePreset,
                transitionSpec = {
                    fadeIn(animationSpec = contentFadeSpec) togetherWith
                        fadeOut(animationSpec = contentFadeSpec)
                },
                label = "recurringScheduleDaySelector",
                modifier = Modifier.padding(top = spacing.sm),
            ) { preset ->
                when (preset) {
                    CadencePreset.DAILY -> Unit
                    CadencePreset.WEEKLY -> RecurringWeeklyDayPicker(
                        selectedDayOfWeek = uiState.weeklyDayOfWeek,
                        checkedContainer = checkedContainer,
                        checkedContent = checkedContent,
                        locale = locale,
                        onSelectDayOfWeek = onWeeklyDaySelected,
                    )
                    CadencePreset.MONTHLY -> RecurringMonthlyDayRow(
                        selectedDay = uiState.monthlyDayOfMonth,
                        accentColor = accentColor,
                        onClick = onOpenMonthlyPicker,
                    )
                    CadencePreset.YEARLY -> RecurringYearlyDateRow(
                        selectedMonth = uiState.yearlyMonth,
                        selectedDay = uiState.yearlyDay,
                        accentColor = accentColor,
                        locale = locale,
                        onClick = onOpenYearlyPicker,
                    )
                }
            }
        }

        RecurringStartDueDateRow(
            isEditMode = uiState.isEditMode,
            nextDueDate = uiState.nextDueDate,
            frequencyUnit = uiState.frequencyUnit,
            intervalCount = uiState.intervalCount,
            anchorDayOfMonth = when (uiState.frequencyUnit) {
                RecurringFrequencyUnit.MONTH -> uiState.monthlyDayOfMonth
                RecurringFrequencyUnit.YEAR -> uiState.yearlyDay
                else -> null
            },
            accentColor = accentColor,
            locale = locale,
            shapes = ListItemDefaults.segmentedShapes(
                index = if (hasSegmentedDayRow) 1 else 0,
                count = if (hasSegmentedDayRow) 2 else 1,
            ),
            onClick = onOpenStartDatePicker,
            modifier = Modifier.padding(top = startDateTopPadding),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RecurringWeeklyDayPicker(
    selectedDayOfWeek: Int,
    checkedContainer: Color,
    checkedContent: Color,
    locale: Locale,
    onSelectDayOfWeek: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val haptic = LocalHapticFeedback.current
    val daysWithLabels = remember(locale) {
        DayOfWeek.entries.map { day ->
            Triple(
                day,
                day.getDisplayName(TextStyle.SHORT_STANDALONE, locale),
                day.getDisplayName(TextStyle.FULL_STANDALONE, locale),
            )
        }
    }
    val selectedDayName = remember(selectedDayOfWeek, locale) {
        DayOfWeek.of(selectedDayOfWeek.coerceIn(1, 7)).getDisplayName(TextStyle.FULL_STANDALONE, locale)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.xs),
    ) {
        Text(
            text = stringResource(R.string.recurring_form_day_of_week_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
            daysWithLabels.forEachIndexed { index, entry ->
                val dayOfWeek = entry.first
                val shortLabel = entry.second
                val fullLabel = entry.third
                val isSelected = selectedDayOfWeek == dayOfWeek.value
                customItem(
                    buttonGroupContent = {
                        val interactionSource = remember { MutableInteractionSource() }
                        val shapes = when (index) {
                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                            daysWithLabels.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                        }
                        FilledTonalToggleButton(
                            checked = isSelected,
                            onCheckedChange = { checked ->
                                if (checked) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectDayOfWeek(dayOfWeek.value)
                                }
                            },
                            buttonSize = ToggleButtonSize.ExtraSmall,
                            shapes = shapes,
                            colors = FilledTonalToggleButtonDefaults.colors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                checkedContainerColor = checkedContainer,
                                checkedContentColor = checkedContent,
                            ),
                            contentPadding = PaddingValues(horizontal = spacing.xxs, vertical = spacing.none),
                            interactionSource = interactionSource,
                            modifier = Modifier
                                .weight(1f)
                                .animateWidth(interactionSource = interactionSource, compressionLimit = spacing.xxs)
                                .semantics {
                                    role = Role.RadioButton
                                    contentDescription = fullLabel
                                },
                        ) {
                            Text(
                                text = shortLabel.take(3),
                                style = if (isSelected) {
                                    MaterialTheme.typography.labelSmallEmphasized
                                } else {
                                    MaterialTheme.typography.labelSmall
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Clip,
                            )
                        }
                    },
                    menuContent = { state ->
                        DropdownMenuItem(
                            text = { Text(text = fullLabel) },
                            onClick = {
                                onSelectDayOfWeek(dayOfWeek.value)
                                state.dismiss()
                            },
                        )
                    },
                )
            }
        }

        Text(
            text = stringResource(R.string.recurring_form_weekly_summary, selectedDayName),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = spacing.xs),
        )
    }
}

@Composable
private fun RecurringMonthlyDayRow(
    selectedDay: Int,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shapes: ListItemShapes = ListItemDefaults.segmentedShapes(index = 0, count = 2),
) {
    val spacing = ChremaThemeDefaults.spacing
    val safeDay = selectedDay.coerceIn(1, 31)
    SegmentedListItem(
        onClick = onClick,
        shapes = shapes,
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        contentPadding = spacing.listItemChevronContentPadding,
        verticalAlignment = Alignment.CenterVertically,
        leadingContent = {
            Icon(
                painter = painterResource(R.drawable.ic_schedule),
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(20.dp),
            )
        },
        overlineContent = {
            Text(
                text = stringResource(R.string.recurring_form_due_day_monthly_label),
                style = MaterialTheme.typography.labelMedium,
            )
        },
        supportingContent = if (safeDay >= SHORT_MONTH_THRESHOLD_DAY) {
            {
                Text(
                    text = stringResource(R.string.budget_form_reset_monthly_short_month_hint),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        } else {
            null
        },
        trailingContent = {
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
        },
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text = stringResource(R.string.budget_form_reset_monthly_value, safeDay),
            style = MaterialTheme.typography.titleSmallEmphasized.copy(fontFeatureSettings = "tnum"),
        )
    }
}

@Composable
private fun RecurringYearlyDateRow(
    selectedMonth: Int,
    selectedDay: Int,
    accentColor: Color,
    locale: Locale,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shapes: ListItemShapes = ListItemDefaults.segmentedShapes(index = 0, count = 2),
) {
    val spacing = ChremaThemeDefaults.spacing
    val formattedDate = remember(selectedMonth, selectedDay, locale) {
        formatYearlyDueDate(selectedMonth, selectedDay, locale)
    }
    SegmentedListItem(
        onClick = onClick,
        shapes = shapes,
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        contentPadding = spacing.listItemChevronContentPadding,
        verticalAlignment = Alignment.CenterVertically,
        leadingContent = {
            Icon(
                painter = painterResource(R.drawable.ic_schedule),
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(20.dp),
            )
        },
        overlineContent = {
            Text(
                text = stringResource(R.string.recurring_form_due_date_yearly_label),
                style = MaterialTheme.typography.labelMedium,
            )
        },
        supportingContent = if ((selectedMonth == 2) && (selectedDay == 29)) {
            {
                Text(
                    text = stringResource(R.string.budget_form_reset_yearly_leap_hint),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        } else {
            null
        },
        trailingContent = {
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
        },
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text = formattedDate,
            style = MaterialTheme.typography.titleSmallEmphasized.copy(fontFeatureSettings = "tnum"),
        )
    }
}

@Composable
private fun RecurringStartDueDateRow(
    isEditMode: Boolean,
    nextDueDate: LocalDate,
    frequencyUnit: RecurringFrequencyUnit,
    intervalCount: Int,
    anchorDayOfMonth: Int?,
    accentColor: Color,
    locale: Locale,
    shapes: ListItemShapes,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val formattedDate = remember(nextDueDate, locale) {
        formatDateSkeleton(nextDueDate, "yMMMd", locale)
    }
    val cyclePreview = remember(nextDueDate, frequencyUnit, intervalCount, anchorDayOfMonth, locale) {
        val anchor = anchorDayOfMonth ?: nextDueDate.dayOfMonth
        val second = advanceScheduledDate(nextDueDate, frequencyUnit, intervalCount, anchor)
        val third = advanceScheduledDate(second, frequencyUnit, intervalCount, anchor)
        listOf(nextDueDate, second, third).joinToString(" → ") { date ->
            formatDateSkeleton(date, "MMMd", locale)
        }
    }

    SegmentedListItem(
        onClick = onClick,
        shapes = shapes,
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        contentPadding = spacing.listItemChevronContentPadding,
        verticalAlignment = Alignment.CenterVertically,
        leadingContent = {
            Icon(
                painter = painterResource(R.drawable.ic_calendar_today),
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(20.dp),
            )
        },
        overlineContent = {
            Text(
                text = stringResource(
                    if (isEditMode) R.string.recurring_form_next_due_label else R.string.recurring_form_first_due_label,
                ),
                style = MaterialTheme.typography.labelMedium,
            )
        },
        supportingContent = {
            Text(
                text = cyclePreview,
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = {
            Icon(
                painter = painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
        },
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text = formattedDate,
            style = MaterialTheme.typography.titleSmallEmphasized.copy(fontFeatureSettings = "tnum"),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MonthlyDueDayPickerBottomSheet(
    selectedDay: Int,
    locale: Locale,
    onSelectDay: (Int) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    var draftDay by rememberSaveable(selectedDay) {
        mutableIntStateOf(selectedDay.coerceIn(1, MAX_MONTH_DAYS))
    }
    val today = remember { LocalDate.now() }
    val spacing = ChremaThemeDefaults.spacing
    val haptic = LocalHapticFeedback.current
    val motionScheme = MaterialTheme.motionScheme
    val presetLabels = MONTHLY_DUE_PRESETS.map { stringResource(it.labelRes) }
    val selectedPresetIndex = MONTHLY_DUE_PRESETS.indexOfFirst { it.day == draftDay }.takeIf { it >= 0 }
    val nextDue = remember(draftDay, today) { nextMonthlyDueDate(draftDay, today) }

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
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(spacing.sheetSectionGap),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    Text(
                        text = stringResource(R.string.recurring_sheet_monthly_day_title),
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.recurring_sheet_monthly_day_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                DueSchedulePreviewBanner(
                    badgeSize = 44.dp,
                    badgeContent = {
                        AnimatedContent(
                            targetState = draftDay,
                            transitionSpec = {
                                val spatial = motionScheme.fastSpatialSpec<IntOffset>()
                                val effects = motionScheme.fastEffectsSpec<Float>()
                                (slideInVertically(animationSpec = spatial) { it / 3 } + fadeIn(effects))
                                    .togetherWith(slideOutVertically(animationSpec = spatial) { -it / 3 } + fadeOut(effects))
                                    .using(SizeTransform(clip = false))
                            },
                            label = "monthlyDueBadgeNumber",
                        ) { day ->
                            Text(
                                text = day.toString(),
                                style = MaterialTheme.typography.titleMediumEmphasized.copy(fontFeatureSettings = "tnum"),
                            )
                        }
                    },
                    titleKey = draftDay,
                    title = stringResource(R.string.budget_form_reset_monthly_value, draftDay),
                    nextDueDate = nextDue,
                    today = today,
                    locale = locale,
                    hintVisible = draftDay >= SHORT_MONTH_THRESHOLD_DAY,
                    hintText = stringResource(R.string.budget_form_reset_monthly_short_month_hint),
                )

                DuePresetButtonGroup(
                    labels = presetLabels,
                    selectedIndex = selectedPresetIndex,
                    onSelectIndex = { index ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        draftDay = MONTHLY_DUE_PRESETS[index].day
                    },
                )

                DueDayCalendarGrid(
                    selectedDay = draftDay,
                    maxDays = MAX_MONTH_DAYS,
                    highlightedTodayDay = today.dayOfMonth,
                    onDayClick = { day ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        draftDay = day
                    },
                )
            }

            DueSheetActionButtons(
                onCancel = onDismissRequest,
                onConfirm = {
                    onSelectDay(draftDay)
                    onDismissRequest()
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun YearlyDueDatePickerBottomSheet(
    selectedMonth: Int,
    selectedDay: Int,
    locale: Locale,
    onSelectDate: (month: Int, dayOfMonth: Int) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val initialMonth = selectedMonth.coerceIn(1, 12)
    val initialDay = selectedDay.coerceIn(1, Month.of(initialMonth).maxLength())
    var draftMonth by rememberSaveable(selectedMonth) { mutableIntStateOf(initialMonth) }
    var draftDay by rememberSaveable(selectedMonth, selectedDay) { mutableIntStateOf(initialDay) }
    val today = remember { LocalDate.now() }

    val spacing = ChremaThemeDefaults.spacing
    val haptic = LocalHapticFeedback.current
    val motionScheme = MaterialTheme.motionScheme
    val safeMonth = draftMonth.coerceIn(1, 12)
    val maxDaysInMonth = Month.of(safeMonth).maxLength()
    val safeDay = draftDay.coerceIn(1, maxDaysInMonth)
    val formattedDate = remember(safeMonth, safeDay, locale) {
        formatYearlyDueDate(safeMonth, safeDay, locale)
    }
    val shortMonthLabel = remember(safeMonth, locale) {
        Month.of(safeMonth).getDisplayName(TextStyle.SHORT_STANDALONE, locale)
    }
    val presetLabels = remember(locale) {
        YEARLY_DUE_PRESETS.map { preset ->
            formatDateSkeleton(LocalDate.of(2024, preset.month, preset.day), "MMMd", locale)
        }
    }
    val selectedPresetIndex = YEARLY_DUE_PRESETS
        .indexOfFirst { (it.month == safeMonth) && (it.day == safeDay) }
        .takeIf { it >= 0 }
    val nextDue = remember(safeMonth, safeDay, today) { nextYearlyDueDate(safeMonth, safeDay, today) }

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
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(spacing.sheetSectionGap),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    Text(
                        text = stringResource(R.string.recurring_sheet_yearly_date_title),
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.recurring_sheet_yearly_date_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                DueSchedulePreviewBanner(
                    badgeSize = 48.dp,
                    badgeContent = {
                        AnimatedContent(
                            targetState = shortMonthLabel to safeDay,
                            transitionSpec = {
                                val spatial = motionScheme.fastSpatialSpec<IntOffset>()
                                val effects = motionScheme.fastEffectsSpec<Float>()
                                (slideInVertically(animationSpec = spatial) { it / 3 } + fadeIn(effects))
                                    .togetherWith(slideOutVertically(animationSpec = spatial) { -it / 3 } + fadeOut(effects))
                                    .using(SizeTransform(clip = false))
                            },
                            label = "yearlyDueBadgeDate",
                        ) { badge ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = badge.first,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                )
                                Text(
                                    text = badge.second.toString(),
                                    style = MaterialTheme.typography.titleSmallEmphasized.copy(fontFeatureSettings = "tnum"),
                                    maxLines = 1,
                                )
                            }
                        }
                    },
                    titleKey = safeMonth to safeDay,
                    title = formattedDate,
                    nextDueDate = nextDue,
                    today = today,
                    locale = locale,
                    hintVisible = (safeMonth == 2) && (safeDay == 29),
                    hintText = stringResource(R.string.budget_form_reset_yearly_leap_hint),
                )

                DuePresetButtonGroup(
                    labels = presetLabels,
                    selectedIndex = selectedPresetIndex,
                    onSelectIndex = { index ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val preset = YEARLY_DUE_PRESETS[index]
                        draftMonth = preset.month
                        draftDay = preset.day
                    },
                )

                DueMonthGrid(
                    selectedMonth = safeMonth,
                    currentMonth = today.monthValue,
                    locale = locale,
                    onMonthClick = { month ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        draftMonth = month
                        draftDay = safeDay.coerceAtMost(Month.of(month).maxLength())
                    },
                )

                DueDayCalendarGrid(
                    selectedDay = safeDay,
                    maxDays = maxDaysInMonth,
                    highlightedTodayDay = if (safeMonth == today.monthValue) today.dayOfMonth else null,
                    onDayClick = { day ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        draftDay = day
                    },
                )
            }

            DueSheetActionButtons(
                onCancel = onDismissRequest,
                onConfirm = {
                    onSelectDate(safeMonth, safeDay)
                    onDismissRequest()
                },
            )
        }
    }
}

@Composable
private fun DueSchedulePreviewBanner(
    badgeSize: Dp,
    badgeContent: @Composable () -> Unit,
    titleKey: Any,
    title: String,
    nextDueDate: LocalDate,
    today: LocalDate,
    locale: Locale,
    hintVisible: Boolean,
    hintText: String,
) {
    val spacing = ChremaThemeDefaults.spacing
    val motionScheme = MaterialTheme.motionScheme
    val daysUntilDue = remember(nextDueDate, today) {
        ChronoUnit.DAYS.between(today, nextDueDate).coerceAtLeast(0L)
    }
    val formattedNextDue = remember(nextDueDate, locale) {
        formatDateSkeleton(nextDueDate, "yMMMd", locale)
    }
    val countdownLabel = when (daysUntilDue) {
        0L -> stringResource(R.string.budget_form_reset_today)
        1L -> stringResource(R.string.budget_form_reset_tomorrow)
        else -> pluralStringResource(
            R.plurals.budget_form_reset_in_days,
            daysUntilDue.toInt(),
            daysUntilDue.toInt(),
        )
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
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
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(badgeSize),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        badgeContent()
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(spacing.xxs),
                ) {
                    AnimatedContent(
                        targetState = titleKey to title,
                        transitionSpec = {
                            fadeIn(motionScheme.fastEffectsSpec())
                                .togetherWith(fadeOut(motionScheme.fastEffectsSpec()))
                        },
                        label = "dueBannerTitle",
                    ) { target ->
                        Text(
                            text = target.second,
                            style = MaterialTheme.typography.titleSmallEmphasized.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Text(
                        text = stringResource(R.string.recurring_sheet_next_due_prefix, formattedNextDue),
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ) {
                    Text(
                        text = countdownLabel,
                        style = MaterialTheme.typography.labelSmallEmphasized.copy(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                        modifier = Modifier.padding(spacing.badgeContentPadding),
                    )
                }
            }

            AnimatedVisibility(
                visible = hintVisible,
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
                        text = hintText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun DuePresetButtonGroup(
    labels: List<String>,
    selectedIndex: Int?,
    onSelectIndex: (Int) -> Unit,
) {
    val spacing = ChremaThemeDefaults.spacing
    val leadingShapes = ButtonGroupDefaults.connectedLeadingButtonShapes()
    val middleShapes = ButtonGroupDefaults.connectedMiddleButtonShapes()
    val trailingShapes = ButtonGroupDefaults.connectedTrailingButtonShapes()

    ButtonGroup(
        overflowIndicator = { menuState -> ButtonGroupDefaults.OverflowIndicator(menuState = menuState) },
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup(),
    ) {
        labels.forEachIndexed { index, label ->
            val isSelected = selectedIndex == index
            val shapes = when (index) {
                0 -> leadingShapes
                labels.lastIndex -> trailingShapes
                else -> middleShapes
            }
            customItem(
                buttonGroupContent = {
                    val interactionSource = remember { MutableInteractionSource() }
                    FilledTonalToggleButton(
                        checked = isSelected,
                        onCheckedChange = { onSelectIndex(index) },
                        buttonSize = ToggleButtonSize.Small,
                        shapes = shapes,
                        contentPadding = PaddingValues(horizontal = spacing.xs, vertical = spacing.none),
                        interactionSource = interactionSource,
                        modifier = Modifier
                            .weight(1f)
                            .animateWidth(interactionSource = interactionSource, compressionLimit = spacing.xs)
                            .semantics { role = Role.RadioButton },
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMediumEmphasized.copy(fontFeatureSettings = "tnum"),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                menuContent = { state ->
                    DropdownMenuItem(
                        text = { Text(text = label) },
                        onClick = {
                            onSelectIndex(index)
                            state.dismiss()
                        },
                    )
                },
            )
        }
    }
}

@Composable
private fun DueMonthGrid(
    selectedMonth: Int,
    currentMonth: Int,
    locale: Locale,
    onMonthClick: (Int) -> Unit,
) {
    val spacing = ChremaThemeDefaults.spacing
    val months = remember(locale) {
        Month.entries.map { month ->
            Triple(
                month.value,
                month.getDisplayName(TextStyle.SHORT_STANDALONE, locale),
                month.getDisplayName(TextStyle.FULL_STANDALONE, locale),
            )
        }
    }
    val rowCount = (months.size + MONTH_GRID_COLUMNS - 1) / MONTH_GRID_COLUMNS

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
                    for (col in 0 until MONTH_GRID_COLUMNS) {
                        val idx = (row * MONTH_GRID_COLUMNS) + col
                        if (idx < months.size) {
                            val entry = months[idx]
                            val monthValue = entry.first
                            val shortName = entry.second
                            val fullName = entry.third
                            val isCurrent = currentMonth == monthValue
                            val description = if (isCurrent) {
                                stringResource(R.string.budget_form_reset_month_cell_today_description, fullName)
                            } else {
                                fullName
                            }
                            key(monthValue) {
                                DueGridCell(
                                    label = shortName,
                                    contentDescription = description,
                                    isSelected = selectedMonth == monthValue,
                                    isHighlighted = isCurrent,
                                    useTabularNumerals = false,
                                    onClick = { onMonthClick(monthValue) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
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
private fun DueDayCalendarGrid(
    selectedDay: Int,
    maxDays: Int,
    highlightedTodayDay: Int?,
    onDayClick: (Int) -> Unit,
) {
    val spacing = ChremaThemeDefaults.spacing
    val rowCount = (MAX_MONTH_DAYS + DAY_GRID_COLUMNS - 1) / DAY_GRID_COLUMNS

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
                    for (col in 0 until DAY_GRID_COLUMNS) {
                        val day = (row * DAY_GRID_COLUMNS) + col + 1
                        if (day <= maxDays) {
                            val isToday = highlightedTodayDay == day
                            val description = if (isToday) {
                                stringResource(R.string.budget_form_reset_day_cell_today_description, day)
                            } else {
                                stringResource(R.string.budget_form_reset_day_cell_description, day)
                            }
                            key(day) {
                                DueGridCell(
                                    label = day.toString(),
                                    contentDescription = description,
                                    isSelected = selectedDay == day,
                                    isHighlighted = isToday,
                                    useTabularNumerals = true,
                                    onClick = { onDayClick(day) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f),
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
private fun DueGridCell(
    label: String,
    contentDescription: String,
    isSelected: Boolean,
    isHighlighted: Boolean,
    useTabularNumerals: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val motionScheme = MaterialTheme.motionScheme
    val cellShape = if (isSelected) ChremaTileShapes.BadgeLarge else CircleShape
    val containerColor by animateColorAsState(
        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "dueGridCellBg",
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            isSelected -> MaterialTheme.colorScheme.onPrimary
            isHighlighted -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.onSurface
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "dueGridCellText",
    )
    val borderColor by animateColorAsState(
        targetValue = if (!isSelected && isHighlighted) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
        } else {
            Color.Transparent
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "dueGridCellBorder",
    )
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.04f else 1f,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "dueGridCellScale",
    )
    val baseStyle = if (isSelected || isHighlighted) {
        MaterialTheme.typography.titleSmallEmphasized
    } else {
        MaterialTheme.typography.bodyMedium
    }

    Surface(
        shape = cellShape,
        color = containerColor,
        contentColor = contentColor,
        border = if (!isSelected && isHighlighted) BorderStroke(1.25.dp, borderColor) else null,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(cellShape)
            .clickable(onClick = onClick)
            .semantics {
                this.role = Role.RadioButton
                this.selected = isSelected
                this.contentDescription = contentDescription
            },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize(),
        ) {
            Text(
                text = label,
                style = if (useTabularNumerals) {
                    baseStyle.copy(fontFeatureSettings = "tnum")
                } else {
                    baseStyle
                },
                maxLines = 1,
                overflow = TextOverflow.Clip,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DueSheetActionButtons(
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
) {
    val spacing = ChremaThemeDefaults.spacing
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(
            onClick = onCancel,
            shapes = ButtonDefaults.shapes(),
            modifier = Modifier.weight(1f),
        ) {
            Text(text = stringResource(R.string.action_cancel))
        }
        Button(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                onConfirm()
            },
            shapes = ButtonDefaults.shapes(),
            modifier = Modifier.weight(1.4f),
        ) {
            Text(text = stringResource(R.string.action_apply))
        }
    }
}

private fun formatYearlyDueDate(month: Int, dayOfMonth: Int, locale: Locale): String {
    val safeMonth = month.coerceIn(1, 12)
    val safeDay = dayOfMonth.coerceIn(1, Month.of(safeMonth).maxLength())
    return formatDateSkeleton(
        date = LocalDate.of(2024, safeMonth, safeDay),
        skeleton = "MMMMd",
        locale = locale,
    )
}
