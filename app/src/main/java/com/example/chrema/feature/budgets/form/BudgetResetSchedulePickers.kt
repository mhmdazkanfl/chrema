package com.example.chrema.feature.budgets.form

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButtonSize
import androidx.compose.material3.getSelectedDate
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.feature.budgets.components.formatYearlyResetDate
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Year
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

@Composable
internal fun WeeklyResetDayPicker(
    selectedDayOfWeek: Int,
    locale: Locale,
    onSelectDayOfWeek: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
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
            text = stringResource(R.string.budget_form_reset_day_of_week_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        ButtonGroup(
            overflowIndicator = { menuState ->
                ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
            },
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            modifier = Modifier.fillMaxWidth().selectableGroup(),
        ) {
            daysWithLabels.forEachIndexed { index, (dayOfWeek, shortLabel, fullLabel) ->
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
                            onCheckedChange = { checked -> if (checked) onSelectDayOfWeek(dayOfWeek.value) },
                            buttonSize = ToggleButtonSize.ExtraSmall,
                            shapes = shapes,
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
                                text = shortLabel,
                                style = MaterialTheme.typography.labelSmallEmphasized,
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
            text = stringResource(R.string.budgets_reset_weekly_summary, selectedDayName),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = spacing.xs),
        )
    }
}

@Composable
internal fun MonthlyResetDateRow(
    selectedDay: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val safeDay = selectedDay.coerceIn(1, 31)
    SegmentedListItem(
        onClick = onClick,
        shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        contentPadding = spacing.listItemChevronContentPadding,
        verticalAlignment = Alignment.CenterVertically,
        leadingContent = {
            Icon(
                painter = painterResource(R.drawable.ic_calendar_today),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
        },
        overlineContent = { Text(text = stringResource(R.string.budget_form_reset_monthly_label), style = MaterialTheme.typography.labelMedium) },
        supportingContent = if (safeDay >= 29) {
            { Text(text = stringResource(R.string.budget_form_reset_monthly_short_month_hint), style = MaterialTheme.typography.bodySmall) }
        } else {
            null
        },
        trailingContent = { Icon(painter = painterResource(R.drawable.ic_chevron_right), contentDescription = null, modifier = Modifier.size(20.dp)) },
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text = stringResource(R.string.budget_form_reset_monthly_value, safeDay),
            style = MaterialTheme.typography.titleSmallEmphasized.copy(fontFeatureSettings = "tnum"),
        )
    }
}

@Composable
internal fun YearlyResetDateRow(
    selectedMonth: Int,
    selectedDay: Int,
    locale: Locale,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val formattedDate = remember(selectedMonth, selectedDay, locale) {
        formatYearlyResetDate(selectedMonth, selectedDay, locale)
    }
    SegmentedListItem(
        onClick = onClick,
        shapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        contentPadding = spacing.listItemChevronContentPadding,
        verticalAlignment = Alignment.CenterVertically,
        leadingContent = {
            Icon(
                painter = painterResource(R.drawable.ic_date_range),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
        },
        overlineContent = { Text(text = stringResource(R.string.budget_form_reset_yearly_label), style = MaterialTheme.typography.labelMedium) },
        trailingContent = { Icon(painter = painterResource(R.drawable.ic_chevron_right), contentDescription = null, modifier = Modifier.size(20.dp)) },
        modifier = modifier.fillMaxWidth(),
    ) {
        Text(
            text = formattedDate,
            style = MaterialTheme.typography.titleSmallEmphasized.copy(fontFeatureSettings = "tnum"),
        )
    }
}

@Composable
internal fun MonthlyResetDatePickerDialog(
    selectedDay: Int,
    onSelectDay: (Int) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val spacing = ChremaThemeDefaults.spacing
    val initialDate = remember(selectedDay) {
        val today = LocalDate.now()
        val safeDay = selectedDay.coerceIn(1, 31)
        if (safeDay <= today.lengthOfMonth()) today.withDayOfMonth(safeDay) else LocalDate.of(today.year, 12, safeDay)
    }
    val datePickerState = rememberDatePickerState(initialSelectedDate = initialDate)
    val pickedDate = datePickerState.getSelectedDate()

    DatePickerDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            TextButton(enabled = pickedDate != null, onClick = { pickedDate?.let { onSelectDay(it.dayOfMonth) } }, shapes = ButtonDefaults.shapes()) {
                Text(text = stringResource(R.string.action_apply))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest, shapes = ButtonDefaults.shapes()) {
                Text(text = stringResource(R.string.action_cancel))
            }
        },
    ) {
        DatePicker(
            state = datePickerState,
            title = {
                Text(
                    text = stringResource(R.string.budget_form_reset_monthly_sheet_title),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(start = spacing.dialogPadding, end = spacing.md, top = spacing.lg),
                )
            },
            headline = {
                Text(
                    text = pickedDate?.let { stringResource(R.string.budget_form_reset_monthly_value, it.dayOfMonth) }
                        ?: stringResource(R.string.budget_form_reset_monthly_label),
                    style = MaterialTheme.typography.headlineSmallEmphasized.copy(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = spacing.dialogPadding, end = spacing.md, bottom = spacing.md),
                )
            },
        )
    }
}

@Composable
internal fun YearlyResetDatePickerDialog(
    selectedMonth: Int,
    selectedDay: Int,
    locale: Locale,
    onSelectDate: (month: Int, dayOfMonth: Int) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val spacing = ChremaThemeDefaults.spacing
    val initialDate = remember(selectedMonth, selectedDay) {
        val today = LocalDate.now()
        val safeMonth = selectedMonth.coerceIn(1, 12)
        val displayYear = if ((safeMonth == 2) && (selectedDay >= 29)) {
            var candidate = today.year
            while (!Year.isLeap(candidate.toLong())) candidate += 1
            candidate
        } else {
            today.year
        }
        val ym = YearMonth.of(displayYear, safeMonth)
        ym.atDay(selectedDay.coerceIn(1, ym.lengthOfMonth()))
    }
    val datePickerState = rememberDatePickerState(initialSelectedDate = initialDate)
    val pickedDate = datePickerState.getSelectedDate()

    DatePickerDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            TextButton(enabled = pickedDate != null, onClick = { pickedDate?.let { onSelectDate(it.monthValue, it.dayOfMonth) } }, shapes = ButtonDefaults.shapes()) {
                Text(text = stringResource(R.string.action_apply))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest, shapes = ButtonDefaults.shapes()) {
                Text(text = stringResource(R.string.action_cancel))
            }
        },
    ) {
        DatePicker(
            state = datePickerState,
            title = {
                Text(
                    text = stringResource(R.string.budget_form_reset_yearly_sheet_title),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(start = spacing.dialogPadding, end = spacing.md, top = spacing.lg),
                )
            },
            headline = {
                Text(
                    text = pickedDate?.let { formatYearlyResetDate(it.monthValue, it.dayOfMonth, locale) }
                        ?: stringResource(R.string.budget_form_reset_yearly_label),
                    style = MaterialTheme.typography.headlineSmallEmphasized.copy(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = spacing.dialogPadding, end = spacing.md, bottom = spacing.md),
                )
            },
        )
    }
}
