package com.example.chrema.ui

import android.content.res.Configuration
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.FilledTonalToggleButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButtonSize
import androidx.compose.material3.getSelectedEndDate
import androidx.compose.material3.getSelectedStartDate
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.core.format.formatDateSkeleton
import com.example.chrema.ui.theme.ChremaTheme
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale
import kotlinx.coroutines.launch

private data class PeriodPresetOption(
    val filter: PeriodDateFilter,
    val label: String,
    val subtitle: String,
    val weight: Float = 1f,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChremaPeriodPickerSheet(
    selectedFilter: PeriodDateFilter,
    today: LocalDate,
    locale: Locale,
    onSelectFilter: (PeriodDateFilter) -> Unit,
    onSelectCustomRange: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    val scope = rememberCoroutineScope()
    val hapticFeedback = LocalHapticFeedback.current
    var displayedFilter by remember(selectedFilter) { mutableStateOf(selectedFilter) }
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var isDismissing by remember { mutableStateOf(false) }

    fun completeDismissal() {
        val action = pendingAction
        pendingAction = null
        if (action != null) {
            action()
        } else {
            onDismissRequest()
        }
    }

    fun dismissWithAction(onHidden: () -> Unit) {
        if (isDismissing) return
        isDismissing = true
        pendingAction = onHidden
        scope.launch {
            try {
                sheetState.hide()
            } finally {
                if (!sheetState.isVisible) {
                    completeDismissal()
                } else if (sheetState.targetValue != SheetValue.Hidden) {
                    displayedFilter = selectedFilter
                    pendingAction = null
                    isDismissing = false
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = ::completeDismissal,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        ChremaPeriodPickerSheetContent(
            selectedFilter = displayedFilter,
            today = today,
            locale = locale,
            onSelectFilter = { filter ->
                if (!isDismissing) {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    displayedFilter = filter
                    if (filter != selectedFilter) {
                        onSelectFilter(filter)
                    }
                    dismissWithAction(onHidden = onDismissRequest)
                }
            },
            onSelectCustomRange = {
                if (!isDismissing) {
                    hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    dismissWithAction(onHidden = onSelectCustomRange)
                }
            },
        )
    }
}

@Composable
private fun formatPeriodRangeSubtitle(
    start: LocalDate,
    end: LocalDate,
    includeYearOnEnd: Boolean,
    locale: Locale,
): String {
    val startText = formatDateSkeleton(date = start, skeleton = "MMMd", locale = locale)
    val endText = formatDateSkeleton(
        date = end,
        skeleton = if (includeYearOnEnd) "yMMMd" else "MMMd",
        locale = locale,
    )
    return stringResource(R.string.period_date_range_format, startText, endText)
}

@Composable
internal fun ChremaPeriodPickerSheetContent(
    selectedFilter: PeriodDateFilter,
    today: LocalDate,
    locale: Locale,
    onSelectFilter: (PeriodDateFilter) -> Unit,
    onSelectCustomRange: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val currentMonth = YearMonth.from(today)
    val lastMonth = currentMonth.minusMonths(1)

    val presetRows = listOf(
        listOf(
            PeriodPresetOption(
                filter = PeriodDateFilter.Month(currentMonth),
                label = stringResource(R.string.period_this_month),
                subtitle = formatPeriodRangeSubtitle(
                    start = currentMonth.atDay(1),
                    end = currentMonth.atEndOfMonth(),
                    includeYearOnEnd = currentMonth.year != today.year,
                    locale = locale,
                ),
            ),
            PeriodPresetOption(
                filter = PeriodDateFilter.Month(lastMonth),
                label = stringResource(R.string.period_last_month),
                subtitle = formatPeriodRangeSubtitle(
                    start = lastMonth.atDay(1),
                    end = lastMonth.atEndOfMonth(),
                    includeYearOnEnd = lastMonth.year != today.year,
                    locale = locale,
                ),
            ),
        ),
        listOf(
            PeriodPresetOption(
                filter = PeriodDateFilter.Today,
                label = stringResource(R.string.period_today),
                subtitle = formatDateSkeleton(date = today, skeleton = "MMMd", locale = locale),
                weight = 0.72f,
            ),
            PeriodPresetOption(
                filter = PeriodDateFilter.Past7Days,
                label = stringResource(R.string.period_past_7_days),
                subtitle = formatPeriodRangeSubtitle(
                    start = today.minusDays(6),
                    end = today,
                    includeYearOnEnd = false,
                    locale = locale,
                ),
                weight = 1.08f,
            ),
            PeriodPresetOption(
                filter = PeriodDateFilter.Past30Days,
                label = stringResource(R.string.period_past_30_days),
                subtitle = formatPeriodRangeSubtitle(
                    start = today.minusDays(29),
                    end = today,
                    includeYearOnEnd = false,
                    locale = locale,
                ),
                weight = 1.20f,
            ),
        ),
        listOf(
            PeriodPresetOption(
                filter = PeriodDateFilter.ThisYear,
                label = stringResource(R.string.period_this_year),
                subtitle = formatPeriodRangeSubtitle(
                    start = LocalDate.of(today.year, 1, 1),
                    end = LocalDate.of(today.year, 12, 31),
                    includeYearOnEnd = true,
                    locale = locale,
                ),
            ),
            PeriodPresetOption(
                filter = PeriodDateFilter.AllTime,
                label = stringResource(R.string.period_max),
                subtitle = stringResource(R.string.period_all_time),
            ),
        ),
    )

    val spacing = ChremaThemeDefaults.spacing
    val customDateSubtitle = (selectedFilter as? PeriodDateFilter.CustomRange)?.let {
        formatPeriodLabel(filter = it, today = today, locale = locale)
    } ?: stringResource(R.string.period_custom_date_subtitle)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.sheetHorizontal)
            .padding(bottom = spacing.sheetBottom),
        verticalArrangement = Arrangement.spacedBy(spacing.sheetSectionGap),
    ) {
        Text(
            text = stringResource(R.string.period_picker_title),
            style = MaterialTheme.typography.titleLargeEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(spacing.inlineGap),
        ) {
            presetRows.forEach { rowPresets ->
                val isCompactRow = rowPresets.size > 2
                val horizontalPadding = if (isCompactRow) spacing.compactGap else spacing.pillHorizontal
                ButtonGroup(
                    overflowIndicator = { menuState ->
                        ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
                    },
                    horizontalArrangement = Arrangement.spacedBy(
                        ButtonGroupDefaults.ConnectedSpaceBetween,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    rowPresets.forEachIndexed { index, (filter, label, subtitle, weight) ->
                        val isSelected = selectedFilter == filter
                        customItem(
                            buttonGroupContent = {
                                val interactionSource = remember { MutableInteractionSource() }
                                val shapes = when (index) {
                                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                    rowPresets.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                }
                                FilledTonalToggleButton(
                                    checked = isSelected,
                                    onCheckedChange = { onSelectFilter(filter) },
                                    buttonSize = ToggleButtonSize.Medium,
                                    shapes = shapes,
                                    colors = FilledTonalToggleButtonDefaults.colors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                        contentColor = MaterialTheme.colorScheme.onSurface,
                                        checkedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        checkedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    ),
                                    contentPadding = PaddingValues(
                                        horizontal = horizontalPadding,
                                        vertical = spacing.pillVertical,
                                    ),
                                    interactionSource = interactionSource,
                                    modifier = Modifier
                                        .weight(weight)
                                        .animateWidth(
                                            interactionSource = interactionSource,
                                            compressionLimit = horizontalPadding,
                                        )
                                        .semantics { role = Role.RadioButton },
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(spacing.listItemTextGap),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center,
                                        ) {
                                            if (isSelected) {
                                                Icon(
                                                    painter = painterResource(R.drawable.ic_check),
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                                Spacer(
                                                    modifier = Modifier.width(
                                                        if (isCompactRow) spacing.microGap else spacing.compactGap,
                                                    ),
                                                )
                                            }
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
                                        Text(
                                            text = subtitle,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFeatureSettings = "tnum",
                                            ),
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            },
                            menuContent = { menuState ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(text = label)
                                            Text(
                                                text = subtitle,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontFeatureSettings = "tnum",
                                                ),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    },
                                    onClick = {
                                        onSelectFilter(filter)
                                        menuState.dismiss()
                                    },
                                )
                            },
                        )
                    }
                }
            }
        }

        val isCustomRangeSelected = selectedFilter is PeriodDateFilter.CustomRange
        SegmentedListItem(
            selected = isCustomRangeSelected,
            onClick = onSelectCustomRange,
            shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            colors = ListItemDefaults.segmentedColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                selectedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                selectedLeadingContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                selectedTrailingContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                selectedSupportingContentColor = MaterialTheme.colorScheme.onSecondaryContainer.copy(
                    alpha = 0.8f,
                ),
            ),
            contentPadding = spacing.listItemContentPadding,
            leadingContent = {
                Icon(
                    painter = painterResource(R.drawable.ic_date_range),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            },
            supportingContent = {
                Text(
                    text = customDateSubtitle,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            trailingContent = {
                Icon(
                    painter = painterResource(
                        if (isCustomRangeSelected) R.drawable.ic_check else R.drawable.ic_chevron_right,
                    ),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            },
        ) {
            Text(
                text = stringResource(R.string.period_custom_date),
                style = MaterialTheme.typography.titleSmallEmphasized,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun ChremaCustomDateRangeDialog(
    initialRange: PeriodDateFilter.CustomRange?,
    onConfirm: (LocalDate, LocalDate) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val spacing = ChremaThemeDefaults.spacing
    val state = rememberDateRangePickerState(
        initialSelectedStartDate = initialRange?.startDate,
        initialSelectedEndDate = initialRange?.endDate,
    )
    val startDate = state.getSelectedStartDate()
    val endDate = state.getSelectedEndDate()

    DatePickerDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            TextButton(
                enabled = startDate != null,
                onClick = {
                    val start = startDate ?: return@TextButton
                    onConfirm(start, endDate ?: start)
                },
                shapes = ButtonDefaults.shapes(),
            ) {
                Text(text = stringResource(R.string.action_apply))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismissRequest,
                shapes = ButtonDefaults.shapes(),
            ) {
                Text(text = stringResource(R.string.action_cancel))
            }
        },
    ) {
        DateRangePicker(
            state = state,
            title = {
                Text(
                    text = stringResource(R.string.period_custom_date_title),
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    modifier = Modifier.padding(
                        start = spacing.dialogPadding,
                        end = spacing.dialogPadding,
                        top = spacing.lg,
                    ),
                )
            },
        )
    }
}

@Preview(name = "Period Sheet - Light", showBackground = true)
@Preview(
    name = "Period Sheet - Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ChremaPeriodPickerSheetPreview() {
    ChremaTheme {
        Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
            ChremaPeriodPickerSheetContent(
                selectedFilter = PeriodDateFilter.Month(YearMonth.of(2026, 12)),
                today = LocalDate.of(2026, 12, 25),
                locale = Locale.US,
                onSelectFilter = {},
                onSelectCustomRange = {},
                modifier = Modifier.padding(top = ChremaThemeDefaults.spacing.screenTop),
            )
        }
    }
}
