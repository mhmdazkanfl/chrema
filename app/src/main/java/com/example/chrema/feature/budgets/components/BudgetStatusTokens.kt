package com.example.chrema.feature.budgets.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.data.local.entity.BudgetPeriod
import com.example.chrema.feature.budgets.analytics.BudgetHealthStatus
import com.example.chrema.feature.budgets.analytics.BudgetSortDirection
import com.example.chrema.feature.budgets.analytics.BudgetSortField
import com.example.chrema.ui.components.ChremaSortOption
import com.example.chrema.ui.theme.ChremaThemeDefaults

@Immutable
data class BudgetStatusPalette(
    val indicator: Color,
    val track: Color,
    val badgeContainer: Color,
    val badgeContent: Color,
)

@Composable
fun budgetStatusPalette(status: BudgetHealthStatus): BudgetStatusPalette {
    val extended = ChremaThemeDefaults.extendedColors
    return when (status) {
        BudgetHealthStatus.ON_TRACK -> BudgetStatusPalette(
            indicator = extended.income,
            track = extended.incomeContainer.copy(alpha = 0.55f),
            badgeContainer = extended.incomeContainer,
            badgeContent = extended.onIncomeContainer,
        )

        BudgetHealthStatus.PACING_FAST,
        BudgetHealthStatus.NEAR_LIMIT,
        -> BudgetStatusPalette(
            indicator = extended.warning,
            track = extended.warningContainer.copy(alpha = 0.65f),
            badgeContainer = extended.warningContainer,
            badgeContent = extended.onWarningContainer,
        )

        BudgetHealthStatus.OVER_BUDGET -> BudgetStatusPalette(
            indicator = extended.expense,
            track = extended.expenseContainer.copy(alpha = 0.70f),
            badgeContainer = extended.expenseContainer,
            badgeContent = extended.onExpenseContainer,
        )
    }
}

@StringRes
fun BudgetPeriod.labelRes(): Int = when (this) {
    BudgetPeriod.DAILY -> R.string.budgets_period_daily
    BudgetPeriod.WEEKLY -> R.string.budgets_period_weekly
    BudgetPeriod.MONTHLY -> R.string.budgets_period_monthly
    BudgetPeriod.YEARLY -> R.string.budgets_period_yearly
}

@StringRes
fun BudgetHealthStatus.labelRes(): Int = when (this) {
    BudgetHealthStatus.ON_TRACK -> R.string.budgets_status_on_track
    BudgetHealthStatus.PACING_FAST -> R.string.budgets_status_pacing_fast
    BudgetHealthStatus.NEAR_LIMIT -> R.string.budgets_status_near_limit
    BudgetHealthStatus.OVER_BUDGET -> R.string.budgets_status_over_budget
}

@StringRes
fun BudgetSortField.labelRes(): Int = when (this) {
    BudgetSortField.PRIORITY -> R.string.budgets_sort_priority
    BudgetSortField.USAGE -> R.string.budgets_sort_usage
    BudgetSortField.SPENT -> R.string.budgets_sort_spent
    BudgetSortField.REMAINING -> R.string.budgets_sort_remaining
    BudgetSortField.NAME -> R.string.budgets_sort_name
}

@StringRes
fun BudgetSortField.descriptionRes(): Int = when (this) {
    BudgetSortField.PRIORITY -> R.string.budgets_sort_priority_desc
    BudgetSortField.USAGE -> R.string.budgets_sort_usage_desc
    BudgetSortField.SPENT -> R.string.budgets_sort_spent_desc
    BudgetSortField.REMAINING -> R.string.budgets_sort_remaining_desc
    BudgetSortField.NAME -> R.string.budgets_sort_name_desc
}

@DrawableRes
fun BudgetSortField.iconRes(): Int = when (this) {
    BudgetSortField.PRIORITY -> R.drawable.ic_notifications
    BudgetSortField.USAGE -> R.drawable.ic_trending_up
    BudgetSortField.SPENT -> R.drawable.ic_payments
    BudgetSortField.REMAINING -> R.drawable.ic_budgets_outlined
    BudgetSortField.NAME -> R.drawable.ic_notes
}

@StringRes
fun BudgetSortField.directionDescriptionRes(direction: BudgetSortDirection): Int = when (this) {
    BudgetSortField.PRIORITY -> if (direction == BudgetSortDirection.DESCENDING) {
        R.string.budgets_sort_order_priority_desc
    } else {
        R.string.budgets_sort_order_priority_asc
    }
    BudgetSortField.USAGE -> if (direction == BudgetSortDirection.DESCENDING) {
        R.string.budgets_sort_order_usage_desc
    } else {
        R.string.budgets_sort_order_usage_asc
    }
    BudgetSortField.SPENT -> if (direction == BudgetSortDirection.DESCENDING) {
        R.string.budgets_sort_order_spent_desc
    } else {
        R.string.budgets_sort_order_spent_asc
    }
    BudgetSortField.REMAINING -> if (direction == BudgetSortDirection.DESCENDING) {
        R.string.budgets_sort_order_remaining_desc
    } else {
        R.string.budgets_sort_order_remaining_asc
    }
    BudgetSortField.NAME -> if (direction == BudgetSortDirection.DESCENDING) {
        R.string.budgets_sort_order_name_desc
    } else {
        R.string.budgets_sort_order_name_asc
    }
}

val BudgetSortOptions: List<ChremaSortOption<BudgetSortField>> =
    BudgetSortField.entries.map { field ->
        ChremaSortOption(
            value = field,
            labelRes = field.labelRes(),
            descriptionRes = field.descriptionRes(),
            iconRes = field.iconRes(),
        )
    }

@Composable
internal fun BudgetStatusBadge(
    status: BudgetHealthStatus,
    palette: BudgetStatusPalette,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = palette.badgeContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = spacing.badgeHorizontal, vertical = spacing.xs),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (status != BudgetHealthStatus.ON_TRACK) {
                Icon(
                    painter = painterResource(
                        if (status == BudgetHealthStatus.OVER_BUDGET) {
                            R.drawable.ic_warning
                        } else {
                            R.drawable.ic_trending_up
                        },
                    ),
                    contentDescription = null,
                    tint = palette.badgeContent,
                    modifier = Modifier.size(13.dp),
                )
            }
            Text(
                text = stringResource(status.labelRes()),
                style = MaterialTheme.typography.labelSmallEmphasized,
                color = palette.badgeContent,
                maxLines = 1,
            )
        }
    }
}
