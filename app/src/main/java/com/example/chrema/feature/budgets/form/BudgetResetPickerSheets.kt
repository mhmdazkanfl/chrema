package com.example.chrema.feature.budgets.form

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.core.format.formatDateSkeleton
import com.example.chrema.feature.budgets.components.formatYearlyResetDate
import com.example.chrema.ui.theme.ChremaTheme
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

private const val SHORT_MONTH_THRESHOLD_DAY = 29

private data class MonthlyResetPreset(
    val day: Int,
    val labelRes: Int,
)

private data class YearlyResetPreset(
    val month: Int,
    val day: Int,
)

private val MONTHLY_RESET_PRESETS: List<MonthlyResetPreset> = listOf(
    MonthlyResetPreset(day = 1, labelRes = R.string.budget_form_reset_preset_1st),
    MonthlyResetPreset(day = 15, labelRes = R.string.budget_form_reset_preset_15th),
    MonthlyResetPreset(day = 25, labelRes = R.string.budget_form_reset_preset_25th),
    MonthlyResetPreset(day = 31, labelRes = R.string.budget_form_reset_preset_last),
)

private val YEARLY_RESET_PRESETS: List<YearlyResetPreset> = listOf(
    YearlyResetPreset(month = 1, day = 1),
    YearlyResetPreset(month = 4, day = 1),
    YearlyResetPreset(month = 7, day = 1),
    YearlyResetPreset(month = 10, day = 1),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MonthlyResetPickerBottomSheet(
    selectedDay: Int,
    locale: Locale,
    onSelectDay: (Int) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    var draftDay by rememberSaveable(selectedDay) { mutableIntStateOf(selectedDay.coerceIn(1, MAX_MONTH_DAYS)) }
    val today = remember { LocalDate.now() }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
    ) {
        MonthlyResetPickerSheetContent(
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun YearlyResetPickerBottomSheet(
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

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
    ) {
        YearlyResetPickerSheetContent(
            draftMonth = draftMonth,
            draftDay = draftDay,
            today = today,
            locale = locale,
            onDraftDateChanged = { month, day ->
                val safeMonth = month.coerceIn(1, 12)
                draftMonth = safeMonth
                draftDay = day.coerceIn(1, Month.of(safeMonth).maxLength())
            },
            onCancel = onDismissRequest,
            onConfirm = {
                onSelectDate(draftMonth, draftDay)
                onDismissRequest()
            },
        )
    }
}

@Composable
internal fun MonthlyResetPickerSheetContent(
    draftDay: Int,
    today: LocalDate,
    locale: Locale,
    onDraftDayChanged: (Int) -> Unit,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val haptic = LocalHapticFeedback.current
    val motionScheme = MaterialTheme.motionScheme

    val presetLabels = MONTHLY_RESET_PRESETS.map { stringResource(it.labelRes) }
    val selectedPresetIndex = MONTHLY_RESET_PRESETS.indexOfFirst { it.day == draftDay }.takeIf { it >= 0 }
    val nextResetDate = remember(draftDay, today) { nextMonthlyResetDate(draftDay, today) }

    Column(
        modifier = modifier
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
                    text = stringResource(R.string.budget_form_reset_monthly_sheet_title),
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.budget_form_reset_monthly_sheet_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            ResetSchedulePreviewBanner(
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
                        label = "monthlyResetBadgeNumber",
                    ) { day ->
                        Text(
                            text = day.toString(),
                            style = MaterialTheme.typography.titleMediumEmphasized.copy(fontFeatureSettings = "tnum"),
                        )
                    }
                },
                titleKey = draftDay,
                title = stringResource(R.string.budget_form_reset_monthly_value, draftDay),
                nextResetDate = nextResetDate,
                today = today,
                locale = locale,
                hintVisible = draftDay >= SHORT_MONTH_THRESHOLD_DAY,
                hintText = stringResource(R.string.budget_form_reset_monthly_short_month_hint),
            )

            ResetPresetButtonGroup(
                labels = presetLabels,
                selectedIndex = selectedPresetIndex,
                onSelectIndex = { index ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDraftDayChanged(MONTHLY_RESET_PRESETS[index].day)
                },
            )

            ResetDayCalendarGrid(
                selectedDay = draftDay,
                maxDays = MAX_MONTH_DAYS,
                highlightedTodayDay = today.dayOfMonth,
                onDayClick = { day ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDraftDayChanged(day)
                },
            )
        }

        ResetSheetActionButtons(onCancel = onCancel, onConfirm = onConfirm)
    }
}

@Composable
internal fun YearlyResetPickerSheetContent(
    draftMonth: Int,
    draftDay: Int,
    today: LocalDate,
    locale: Locale,
    onDraftDateChanged: (month: Int, dayOfMonth: Int) -> Unit,
    onCancel: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val haptic = LocalHapticFeedback.current
    val motionScheme = MaterialTheme.motionScheme

    val safeMonth = draftMonth.coerceIn(1, 12)
    val maxDaysInMonth = Month.of(safeMonth).maxLength()
    val safeDay = draftDay.coerceIn(1, maxDaysInMonth)
    val formattedDate = remember(safeMonth, safeDay, locale) {
        formatYearlyResetDate(resetMonth = safeMonth, resetDay = safeDay, locale = locale)
    }
    val shortMonthLabel = remember(safeMonth, locale) {
        Month.of(safeMonth).getDisplayName(TextStyle.SHORT_STANDALONE, locale)
    }
    val presetLabels = remember(locale) {
        YEARLY_RESET_PRESETS.map { preset ->
            formatDateSkeleton(LocalDate.of(2024, preset.month, preset.day), "MMMd", locale)
        }
    }
    val selectedPresetIndex = YEARLY_RESET_PRESETS
        .indexOfFirst { (it.month == safeMonth) && (it.day == safeDay) }
        .takeIf { it >= 0 }
    val nextResetDate = remember(safeMonth, safeDay, today) { nextYearlyResetDate(safeMonth, safeDay, today) }

    Column(
        modifier = modifier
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
                    text = stringResource(R.string.budget_form_reset_yearly_sheet_title),
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.budget_form_reset_yearly_sheet_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            ResetSchedulePreviewBanner(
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
                        label = "yearlyResetBadgeDate",
                    ) { badgeState ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = badgeState.first.uppercase(locale),
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                            )
                            Text(
                                text = badgeState.second.toString(),
                                style = MaterialTheme.typography.titleSmallEmphasized.copy(fontFeatureSettings = "tnum"),
                                maxLines = 1,
                            )
                        }
                    }
                },
                titleKey = safeMonth to safeDay,
                title = stringResource(R.string.budget_form_reset_yearly_value, formattedDate),
                nextResetDate = nextResetDate,
                today = today,
                locale = locale,
                hintVisible = (safeMonth == 2) && (safeDay == 29),
                hintText = stringResource(R.string.budget_form_reset_yearly_leap_hint),
            )

            ResetPresetButtonGroup(
                labels = presetLabels,
                selectedIndex = selectedPresetIndex,
                onSelectIndex = { index ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    val preset = YEARLY_RESET_PRESETS[index]
                    onDraftDateChanged(preset.month, preset.day)
                },
            )

            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                Text(
                    text = stringResource(R.string.budget_form_reset_month_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = spacing.xs),
                )
                ResetMonthGrid(
                    selectedMonth = safeMonth,
                    currentMonth = today.monthValue,
                    locale = locale,
                    onMonthClick = { month ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val clampedDay = safeDay.coerceIn(1, Month.of(month).maxLength())
                        onDraftDateChanged(month, clampedDay)
                    },
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                Text(
                    text = stringResource(R.string.budget_form_reset_day_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = spacing.xs),
                )
                ResetDayCalendarGrid(
                    selectedDay = safeDay,
                    maxDays = maxDaysInMonth,
                    highlightedTodayDay = if (safeMonth == today.monthValue) today.dayOfMonth else null,
                    onDayClick = { day ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDraftDateChanged(safeMonth, day)
                    },
                )
            }
        }

        ResetSheetActionButtons(onCancel = onCancel, onConfirm = onConfirm)
    }
}

private fun nextMonthlyResetDate(
    resetDay: Int,
    today: LocalDate,
): LocalDate {
    val safeDay = resetDay.coerceIn(1, MAX_MONTH_DAYS)
    val thisMonth = YearMonth.from(today)
    val thisMonthReset = thisMonth.atDay(safeDay.coerceIn(1, thisMonth.lengthOfMonth()))
    return if (!thisMonthReset.isBefore(today)) {
        thisMonthReset
    } else {
        val nextMonth = thisMonth.plusMonths(1)
        nextMonth.atDay(safeDay.coerceIn(1, nextMonth.lengthOfMonth()))
    }
}

private fun nextYearlyResetDate(
    resetMonth: Int,
    resetDay: Int,
    today: LocalDate,
): LocalDate {
    val safeMonth = resetMonth.coerceIn(1, 12)
    val safeDay = resetDay.coerceIn(1, MAX_MONTH_DAYS)
    val thisYearYm = YearMonth.of(today.year, safeMonth)
    val thisYearReset = thisYearYm.atDay(safeDay.coerceIn(1, thisYearYm.lengthOfMonth()))
    return if (!thisYearReset.isBefore(today)) {
        thisYearReset
    } else {
        val nextYearYm = YearMonth.of(today.year + 1, safeMonth)
        nextYearYm.atDay(safeDay.coerceIn(1, nextYearYm.lengthOfMonth()))
    }
}

@Preview(name = "Monthly Reset Sheet - Light", showBackground = true)
@Preview(
    name = "Monthly Reset Sheet - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun MonthlyResetPickerSheetPreview() {
    ChremaTheme {
        Surface {
            MonthlyResetPickerSheetContent(
                draftDay = 29,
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

@Preview(name = "Yearly Reset Sheet - Light", showBackground = true)
@Preview(
    name = "Yearly Reset Sheet - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun YearlyResetPickerSheetPreview() {
    ChremaTheme {
        Surface {
            YearlyResetPickerSheetContent(
                draftMonth = 4,
                draftDay = 1,
                today = LocalDate.of(2026, 12, 30),
                locale = Locale.US,
                onDraftDateChanged = { _, _ -> },
                onCancel = {},
                onConfirm = {},
                modifier = Modifier.padding(top = ChremaThemeDefaults.spacing.lg),
            )
        }
    }
}

@Preview(name = "Yearly Reset Sheet - Feb 29 Light", showBackground = true)
@Composable
private fun YearlyResetPickerSheetLeapDayPreview() {
    ChremaTheme {
        Surface {
            YearlyResetPickerSheetContent(
                draftMonth = 2,
                draftDay = 29,
                today = LocalDate.of(2026, 12, 30),
                locale = Locale.US,
                onDraftDateChanged = { _, _ -> },
                onCancel = {},
                onConfirm = {},
                modifier = Modifier.padding(top = ChremaThemeDefaults.spacing.lg),
            )
        }
    }
}
