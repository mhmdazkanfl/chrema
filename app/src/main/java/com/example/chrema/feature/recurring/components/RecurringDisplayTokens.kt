package com.example.chrema.feature.recurring.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.example.chrema.R
import com.example.chrema.core.format.formatDateSkeleton
import com.example.chrema.data.local.entity.RecurringFrequencyUnit
import com.example.chrema.data.local.entity.RecurringKind
import com.example.chrema.data.local.entity.RecurringOccurrenceAction
import com.example.chrema.data.local.entity.RecurringStatus
import com.example.chrema.feature.recurring.analytics.RecurringDueUrgency
import com.example.chrema.feature.recurring.analytics.RecurringRuleSummary
import com.example.chrema.feature.recurring.analytics.RecurringSortField
import com.example.chrema.feature.recurring.analytics.RecurringTimelineSectionKind
import com.example.chrema.ui.components.ChremaSortOption
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.util.Locale
import kotlin.math.abs

@Immutable
internal data class RecurringKindPalette(
    val accent: Color,
    val container: Color,
    val onContainer: Color,
)

@Composable
internal fun recurringKindPalette(
    kind: RecurringKind,
    isInactive: Boolean = false,
): RecurringKindPalette {
    if (isInactive) {
        return RecurringKindPalette(
            accent = MaterialTheme.colorScheme.onSurfaceVariant,
            container = MaterialTheme.colorScheme.surfaceContainerHighest,
            onContainer = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    val extended = ChremaThemeDefaults.extendedColors
    val colors = MaterialTheme.colorScheme
    return when (kind) {
        RecurringKind.BILL -> RecurringKindPalette(
            accent = extended.expense,
            container = extended.expenseContainer,
            onContainer = extended.onExpenseContainer,
        )
        RecurringKind.SUBSCRIPTION -> RecurringKindPalette(
            accent = colors.tertiary,
            container = colors.tertiaryContainer,
            onContainer = colors.onTertiaryContainer,
        )
        RecurringKind.INCOME -> RecurringKindPalette(
            accent = extended.income,
            container = extended.incomeContainer,
            onContainer = extended.onIncomeContainer,
        )
        RecurringKind.TRANSFER -> RecurringKindPalette(
            accent = extended.transfer,
            container = extended.transferContainer,
            onContainer = extended.onTransferContainer,
        )
    }
}

@DrawableRes
internal fun RecurringKind.iconRes(): Int = when (this) {
    RecurringKind.BILL -> R.drawable.ic_payments
    RecurringKind.SUBSCRIPTION -> R.drawable.ic_autorenew
    RecurringKind.INCOME -> R.drawable.ic_income
    RecurringKind.TRANSFER -> R.drawable.ic_swap_horiz
}

@StringRes
internal fun RecurringKind.singleLabelRes(): Int = when (this) {
    RecurringKind.BILL -> R.string.recurring_kind_single_bill
    RecurringKind.SUBSCRIPTION -> R.string.recurring_kind_single_subscription
    RecurringKind.INCOME -> R.string.recurring_kind_single_income
    RecurringKind.TRANSFER -> R.string.recurring_kind_single_transfer
}

@StringRes
internal fun RecurringKind.quickActionLabelRes(): Int = when (this) {
    RecurringKind.BILL -> R.string.recurring_action_pay
    RecurringKind.SUBSCRIPTION -> R.string.recurring_action_log
    RecurringKind.INCOME -> R.string.recurring_action_receive
    RecurringKind.TRANSFER -> R.string.recurring_action_transfer
}

@StringRes
internal fun RecurringTimelineSectionKind.titleRes(): Int = when (this) {
    RecurringTimelineSectionKind.OVERDUE -> R.string.recurring_section_overdue
    RecurringTimelineSectionKind.DUE_THIS_WEEK -> R.string.recurring_section_due_week
    RecurringTimelineSectionKind.LATER_THIS_MONTH -> R.string.recurring_section_this_month
    RecurringTimelineSectionKind.UPCOMING -> R.string.recurring_section_upcoming
    RecurringTimelineSectionKind.PAUSED -> R.string.recurring_section_paused
    RecurringTimelineSectionKind.COMPLETED -> R.string.recurring_section_completed
}

@Composable
internal fun recurringCadenceLabel(
    unit: RecurringFrequencyUnit,
    intervalCount: Int,
): String = when {
    (unit == RecurringFrequencyUnit.DAY) && (intervalCount == 1) ->
        stringResource(R.string.recurring_cadence_daily)
    (unit == RecurringFrequencyUnit.WEEK) && (intervalCount == 1) ->
        stringResource(R.string.recurring_cadence_weekly)
    (unit == RecurringFrequencyUnit.WEEK) && (intervalCount == 2) ->
        stringResource(R.string.recurring_cadence_biweekly)
    (unit == RecurringFrequencyUnit.MONTH) && (intervalCount == 1) ->
        stringResource(R.string.recurring_cadence_monthly)
    (unit == RecurringFrequencyUnit.MONTH) && (intervalCount == 3) ->
        stringResource(R.string.recurring_cadence_quarterly)
    (unit == RecurringFrequencyUnit.MONTH) && (intervalCount == 6) ->
        stringResource(R.string.recurring_cadence_semiannual)
    (unit == RecurringFrequencyUnit.YEAR) && (intervalCount == 1) ->
        stringResource(R.string.recurring_cadence_yearly)
    unit == RecurringFrequencyUnit.DAY ->
        pluralStringResource(R.plurals.recurring_cadence_every_days, intervalCount, intervalCount)
    unit == RecurringFrequencyUnit.WEEK ->
        pluralStringResource(R.plurals.recurring_cadence_every_weeks, intervalCount, intervalCount)
    unit == RecurringFrequencyUnit.MONTH ->
        pluralStringResource(R.plurals.recurring_cadence_every_months, intervalCount, intervalCount)
    else ->
        pluralStringResource(R.plurals.recurring_cadence_every_years, intervalCount, intervalCount)
}

@Composable
internal fun recurringDueText(
    summary: RecurringRuleSummary,
    locale: Locale,
): String = when (summary.rule.status) {
    RecurringStatus.PAUSED -> stringResource(R.string.recurring_badge_paused)
    RecurringStatus.COMPLETED -> stringResource(R.string.recurring_badge_completed)
    RecurringStatus.ACTIVE -> when {
        summary.daysUntilDue < 0L -> {
            val overdue = abs(summary.daysUntilDue).toInt().coerceAtLeast(1)
            pluralStringResource(R.plurals.recurring_overdue_days, overdue, overdue)
        }
        summary.daysUntilDue == 0L -> stringResource(R.string.recurring_due_today)
        summary.daysUntilDue == 1L -> stringResource(R.string.recurring_due_tomorrow)
        summary.daysUntilDue <= 7L -> {
            val days = summary.daysUntilDue.toInt()
            pluralStringResource(R.plurals.recurring_due_in_days, days, days)
        }
        else -> {
            val formatted = formatDateSkeleton(
                date = summary.nextDueDate,
                skeleton = "MMMd",
                locale = locale,
            )
            stringResource(R.string.recurring_due_on_date, formatted)
        }
    }
}

@Composable
internal fun recurringDueUrgencyColor(urgency: RecurringDueUrgency): Color {
    val extended = ChremaThemeDefaults.extendedColors
    return when (urgency) {
        RecurringDueUrgency.OVERDUE -> MaterialTheme.colorScheme.error
        RecurringDueUrgency.DUE_TODAY, RecurringDueUrgency.DUE_SOON -> extended.warning
        RecurringDueUrgency.UPCOMING, RecurringDueUrgency.INACTIVE ->
            MaterialTheme.colorScheme.onSurfaceVariant
    }
}

@StringRes
internal fun occurrenceActionLabelRes(
    action: RecurringOccurrenceAction,
    kind: RecurringKind,
): Int = when (action) {
    RecurringOccurrenceAction.AUTO_POSTED -> R.string.recurring_detail_occurrence_autoposted
    RecurringOccurrenceAction.SKIPPED -> R.string.recurring_detail_occurrence_skipped
    RecurringOccurrenceAction.PAID -> when (kind) {
        RecurringKind.INCOME -> R.string.recurring_detail_occurrence_received
        RecurringKind.TRANSFER -> R.string.recurring_detail_occurrence_transferred
        RecurringKind.BILL, RecurringKind.SUBSCRIPTION -> R.string.recurring_detail_occurrence_paid
    }
}

internal val RecurringSortOptions: List<ChremaSortOption<RecurringSortField>> = listOf(
    ChremaSortOption(
        value = RecurringSortField.NEXT_DUE,
        labelRes = R.string.recurring_sort_due,
        descriptionRes = R.string.recurring_sort_due_desc,
        iconRes = R.drawable.ic_schedule,
    ),
    ChremaSortOption(
        value = RecurringSortField.MONTHLY_AMOUNT,
        labelRes = R.string.recurring_sort_amount,
        descriptionRes = R.string.recurring_sort_amount_desc,
        iconRes = R.drawable.ic_payments,
    ),
    ChremaSortOption(
        value = RecurringSortField.NAME,
        labelRes = R.string.recurring_sort_name,
        descriptionRes = R.string.recurring_sort_name_desc,
        iconRes = R.drawable.ic_notes,
    ),
)
