package com.example.chrema.feature.debts.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.example.chrema.R
import com.example.chrema.data.local.entity.DebtCategory
import com.example.chrema.data.local.entity.DebtDirection
import com.example.chrema.data.local.entity.DebtEntryType
import com.example.chrema.data.local.entity.DebtStatus
import com.example.chrema.feature.debts.analytics.DebtDueUrgency
import com.example.chrema.feature.debts.analytics.DebtSortDirection
import com.example.chrema.feature.debts.analytics.DebtSortField
import com.example.chrema.feature.debts.analytics.DebtSummary
import com.example.chrema.ui.components.ChremaSortOption
import com.example.chrema.ui.theme.ChremaThemeDefaults
import kotlin.math.abs

@Immutable
internal data class DebtDirectionPalette(
    val accent: Color,
    val onAccent: Color,
    val container: Color,
    val onContainer: Color,
)

@Composable
internal fun debtDirectionPalette(
    direction: DebtDirection,
    isClosed: Boolean = false,
): DebtDirectionPalette {
    val extended = ChremaThemeDefaults.extendedColors
    val colorScheme = MaterialTheme.colorScheme
    if (isClosed) {
        return DebtDirectionPalette(
            accent = colorScheme.onSurfaceVariant,
            onAccent = colorScheme.surface,
            container = colorScheme.surfaceContainerHigh,
            onContainer = colorScheme.onSurfaceVariant,
        )
    }
    return when (direction) {
        DebtDirection.RECEIVABLE -> DebtDirectionPalette(
            accent = extended.income,
            onAccent = extended.onIncome,
            container = extended.incomeContainer,
            onContainer = extended.onIncomeContainer,
        )
        DebtDirection.PAYABLE -> DebtDirectionPalette(
            accent = extended.expense,
            onAccent = extended.onExpense,
            container = extended.expenseContainer,
            onContainer = extended.onExpenseContainer,
        )
    }
}

@StringRes
internal fun DebtDirection.labelRes(): Int = when (this) {
    DebtDirection.RECEIVABLE -> R.string.debts_direction_receivable
    DebtDirection.PAYABLE -> R.string.debts_direction_payable
}

@DrawableRes
internal fun DebtDirection.iconRes(): Int = when (this) {
    DebtDirection.RECEIVABLE -> R.drawable.ic_income
    DebtDirection.PAYABLE -> R.drawable.ic_expense
}

@StringRes
internal fun DebtCategory.labelRes(): Int = when (this) {
    DebtCategory.SHARED_EXPENSE -> R.string.debts_category_shared_expense
    DebtCategory.PERSONAL_LOAN -> R.string.debts_category_personal_loan
    DebtCategory.FAMILY_FRIEND -> R.string.debts_category_family_friend
    DebtCategory.WORK_REIMBURSEMENT -> R.string.debts_category_work_reimbursement
    DebtCategory.RENT_DEPOSIT -> R.string.debts_category_rent_deposit
    DebtCategory.BUSINESS -> R.string.debts_category_business
    DebtCategory.OTHER -> R.string.debts_category_other
}

@StringRes
internal fun DebtEntryType.labelRes(direction: DebtDirection): Int = when (this) {
    DebtEntryType.INITIAL -> if (direction == DebtDirection.RECEIVABLE) {
        R.string.debt_detail_history_initial_receivable
    } else {
        R.string.debt_detail_history_initial_payable
    }
    DebtEntryType.SETTLEMENT -> if (direction == DebtDirection.RECEIVABLE) {
        R.string.debt_detail_history_settlement_receivable
    } else {
        R.string.debt_detail_history_settlement_payable
    }
    DebtEntryType.ADDITION -> if (direction == DebtDirection.RECEIVABLE) {
        R.string.debt_detail_history_addition_receivable
    } else {
        R.string.debt_detail_history_addition_payable
    }
    DebtEntryType.FORGIVEN -> R.string.debt_detail_history_forgiven
    DebtEntryType.ADJUSTMENT -> R.string.debt_detail_history_adjustment
}

@Composable
internal fun debtDueBadgeText(summary: DebtSummary): String? {
    if (!summary.isOpen) {
        return when (summary.debt.status) {
            DebtStatus.FORGIVEN -> stringResource(R.string.debts_badge_forgiven)
            DebtStatus.SETTLED -> stringResource(R.string.debts_badge_settled)
            DebtStatus.OPEN -> null
        }
    }
    val days = summary.daysUntilDue ?: return null
    return when {
        days < 0L -> {
            val overdueDays = abs(days).toInt().coerceAtLeast(1)
            pluralStringResource(R.plurals.debts_overdue_days, overdueDays, overdueDays)
        }
        days == 0L -> stringResource(R.string.debts_due_today)
        days == 1L -> stringResource(R.string.debts_due_tomorrow)
        else -> {
            val remainingDays = days.toInt()
            pluralStringResource(R.plurals.debts_due_in_days, remainingDays, remainingDays)
        }
    }
}

@Composable
internal fun debtDueUrgencyColor(urgency: DebtDueUrgency): Color {
    val extended = ChremaThemeDefaults.extendedColors
    val colorScheme = MaterialTheme.colorScheme
    return when (urgency) {
        DebtDueUrgency.OVERDUE -> colorScheme.error
        DebtDueUrgency.DUE_TODAY,
        DebtDueUrgency.DUE_SOON,
        -> extended.warning
        DebtDueUrgency.UPCOMING,
        DebtDueUrgency.NO_DUE_DATE,
        DebtDueUrgency.CLOSED,
        -> colorScheme.onSurfaceVariant
    }
}

@StringRes
internal fun DebtSortField.labelRes(): Int = when (this) {
    DebtSortField.DUE_DATE -> R.string.debts_sort_due_date
    DebtSortField.AMOUNT -> R.string.debts_sort_amount
    DebtSortField.COUNTERPARTY -> R.string.debts_sort_counterparty
    DebtSortField.PROGRESS -> R.string.debts_sort_progress
    DebtSortField.RECENT -> R.string.debts_sort_recent
}

@StringRes
internal fun DebtSortField.directionDescriptionRes(direction: DebtSortDirection): Int = when (this) {
    DebtSortField.DUE_DATE -> if (direction == DebtSortDirection.ASCENDING) {
        R.string.debts_sort_order_due_asc
    } else {
        R.string.debts_sort_order_due_desc
    }
    DebtSortField.AMOUNT -> if (direction == DebtSortDirection.DESCENDING) {
        R.string.debts_sort_order_amount_desc
    } else {
        R.string.debts_sort_order_amount_asc
    }
    DebtSortField.COUNTERPARTY -> if (direction == DebtSortDirection.ASCENDING) {
        R.string.debts_sort_order_person_asc
    } else {
        R.string.debts_sort_order_person_desc
    }
    DebtSortField.PROGRESS -> if (direction == DebtSortDirection.DESCENDING) {
        R.string.debts_sort_order_progress_desc
    } else {
        R.string.debts_sort_order_progress_asc
    }
    DebtSortField.RECENT -> if (direction == DebtSortDirection.DESCENDING) {
        R.string.debts_sort_order_recent_desc
    } else {
        R.string.debts_sort_order_recent_asc
    }
}

internal val DebtSortOptions: List<ChremaSortOption<DebtSortField>> = listOf(
    ChremaSortOption(
        value = DebtSortField.DUE_DATE,
        labelRes = R.string.debts_sort_due_date,
        descriptionRes = R.string.debts_sort_due_date_desc,
        iconRes = R.drawable.ic_calendar_today,
    ),
    ChremaSortOption(
        value = DebtSortField.AMOUNT,
        labelRes = R.string.debts_sort_amount,
        descriptionRes = R.string.debts_sort_amount_desc,
        iconRes = R.drawable.ic_payments,
    ),
    ChremaSortOption(
        value = DebtSortField.COUNTERPARTY,
        labelRes = R.string.debts_sort_counterparty,
        descriptionRes = R.string.debts_sort_counterparty_desc,
        iconRes = R.drawable.ic_debts_receivables_outlined,
    ),
    ChremaSortOption(
        value = DebtSortField.PROGRESS,
        labelRes = R.string.debts_sort_progress,
        descriptionRes = R.string.debts_sort_progress_desc,
        iconRes = R.drawable.ic_check,
    ),
    ChremaSortOption(
        value = DebtSortField.RECENT,
        labelRes = R.string.debts_sort_recent,
        descriptionRes = R.string.debts_sort_recent_desc,
        iconRes = R.drawable.ic_schedule,
    ),
)
