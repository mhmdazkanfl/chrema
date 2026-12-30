package com.example.chrema.feature.liabilities.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.chrema.R
import com.example.chrema.data.local.entity.LiabilityCategory
import com.example.chrema.data.local.entity.LiabilityEntryType
import com.example.chrema.data.local.entity.LiabilityType
import com.example.chrema.feature.liabilities.analytics.LiabilitySortDirection
import com.example.chrema.feature.liabilities.analytics.LiabilitySortField
import com.example.chrema.ui.components.ChremaSortOption
import com.example.chrema.ui.theme.ChremaThemeDefaults

@Immutable
internal data class LiabilityCategoryPalette(
    val accent: Color,
    val container: Color,
    val onContainer: Color,
)

@StringRes
internal fun LiabilityCategory.labelRes(): Int = when (this) {
    LiabilityCategory.MORTGAGE -> R.string.liabilities_category_mortgage
    LiabilityCategory.AUTO_LOAN -> R.string.liabilities_category_auto_loan
    LiabilityCategory.CREDIT_CARD -> R.string.liabilities_category_credit_card
    LiabilityCategory.STUDENT_LOAN -> R.string.liabilities_category_student_loan
    LiabilityCategory.PERSONAL_LOAN -> R.string.liabilities_category_personal_loan
    LiabilityCategory.BNPL -> R.string.liabilities_category_bnpl
    LiabilityCategory.BUSINESS_LOAN -> R.string.liabilities_category_business_loan
    LiabilityCategory.TAX -> R.string.liabilities_category_tax
    LiabilityCategory.OTHER -> R.string.liabilities_category_other
}

@DrawableRes
internal fun LiabilityCategory.iconRes(): Int = when (this) {
    LiabilityCategory.MORTGAGE -> R.drawable.ic_home_outlined
    LiabilityCategory.AUTO_LOAN -> R.drawable.ic_swap_horiz
    LiabilityCategory.CREDIT_CARD -> R.drawable.ic_liabilities_outlined
    LiabilityCategory.STUDENT_LOAN -> R.drawable.ic_reports_analytics_outlined
    LiabilityCategory.PERSONAL_LOAN -> R.drawable.ic_payments
    LiabilityCategory.BNPL -> R.drawable.ic_schedule
    LiabilityCategory.BUSINESS_LOAN -> R.drawable.ic_trending_up
    LiabilityCategory.TAX -> R.drawable.ic_recurring_bills_outlined
    LiabilityCategory.OTHER -> R.drawable.ic_folder
}

@Composable
internal fun liabilityCategoryPalette(category: LiabilityCategory): LiabilityCategoryPalette {
    val colorScheme = MaterialTheme.colorScheme
    val extended = ChremaThemeDefaults.extendedColors
    return when (category) {
        LiabilityCategory.MORTGAGE -> LiabilityCategoryPalette(
            accent = colorScheme.primary,
            container = colorScheme.primaryContainer,
            onContainer = colorScheme.onPrimaryContainer,
        )

        LiabilityCategory.CREDIT_CARD -> LiabilityCategoryPalette(
            accent = extended.expense,
            container = extended.expenseContainer,
            onContainer = extended.onExpenseContainer,
        )

        LiabilityCategory.AUTO_LOAN -> LiabilityCategoryPalette(
            accent = colorScheme.secondary,
            container = colorScheme.secondaryContainer,
            onContainer = colorScheme.onSecondaryContainer,
        )

        LiabilityCategory.STUDENT_LOAN -> LiabilityCategoryPalette(
            accent = colorScheme.tertiary,
            container = colorScheme.tertiaryContainer,
            onContainer = colorScheme.onTertiaryContainer,
        )

        LiabilityCategory.PERSONAL_LOAN -> LiabilityCategoryPalette(
            accent = extended.warning,
            container = extended.warningContainer,
            onContainer = extended.onWarningContainer,
        )

        LiabilityCategory.BNPL -> LiabilityCategoryPalette(
            accent = extended.transfer,
            container = extended.transferContainer,
            onContainer = extended.onTransferContainer,
        )

        LiabilityCategory.BUSINESS_LOAN -> LiabilityCategoryPalette(
            accent = colorScheme.primary,
            container = colorScheme.secondaryContainer,
            onContainer = colorScheme.onSecondaryContainer,
        )

        LiabilityCategory.TAX -> LiabilityCategoryPalette(
            accent = colorScheme.error,
            container = colorScheme.errorContainer,
            onContainer = colorScheme.onErrorContainer,
        )

        LiabilityCategory.OTHER -> LiabilityCategoryPalette(
            accent = colorScheme.outline,
            container = colorScheme.surfaceContainerHighest,
            onContainer = colorScheme.onSurfaceVariant,
        )
    }
}

@StringRes
internal fun LiabilityType.labelRes(): Int = when (this) {
    LiabilityType.INSTALLMENT -> R.string.liabilities_type_installment
    LiabilityType.REVOLVING -> R.string.liabilities_type_revolving
    LiabilityType.LUMP_SUM -> R.string.liabilities_type_lump_sum
}

@StringRes
internal fun LiabilityEntryType.labelRes(): Int = when (this) {
    LiabilityEntryType.INITIAL -> R.string.liability_detail_history_initial
    LiabilityEntryType.PAYMENT -> R.string.liability_detail_history_payment
    LiabilityEntryType.CHARGE -> R.string.liability_detail_history_charge
    LiabilityEntryType.INTEREST -> R.string.liability_detail_history_interest
    LiabilityEntryType.ADJUSTMENT -> R.string.liability_detail_history_adjustment
}

internal val LiabilitySortOptions: List<ChremaSortOption<LiabilitySortField>> = listOf(
    ChremaSortOption(
        value = LiabilitySortField.BALANCE,
        labelRes = R.string.liabilities_sort_balance,
        descriptionRes = R.string.liabilities_sort_balance_desc,
        iconRes = R.drawable.ic_payments,
    ),
    ChremaSortOption(
        value = LiabilitySortField.APR,
        labelRes = R.string.liabilities_sort_apr,
        descriptionRes = R.string.liabilities_sort_apr_desc,
        iconRes = R.drawable.ic_trending_up,
    ),
    ChremaSortOption(
        value = LiabilitySortField.DUE_DATE,
        labelRes = R.string.liabilities_sort_due_date,
        descriptionRes = R.string.liabilities_sort_due_date_desc,
        iconRes = R.drawable.ic_calendar_today,
    ),
    ChremaSortOption(
        value = LiabilitySortField.PROGRESS,
        labelRes = R.string.liabilities_sort_progress,
        descriptionRes = R.string.liabilities_sort_progress_desc,
        iconRes = R.drawable.ic_schedule,
    ),
    ChremaSortOption(
        value = LiabilitySortField.NAME,
        labelRes = R.string.liabilities_sort_name,
        descriptionRes = R.string.liabilities_sort_name_desc,
        iconRes = R.drawable.ic_category,
    ),
)

@StringRes
internal fun LiabilitySortField.labelRes(): Int = when (this) {
    LiabilitySortField.BALANCE -> R.string.liabilities_sort_balance
    LiabilitySortField.APR -> R.string.liabilities_sort_apr
    LiabilitySortField.DUE_DATE -> R.string.liabilities_sort_due_date
    LiabilitySortField.PROGRESS -> R.string.liabilities_sort_progress
    LiabilitySortField.NAME -> R.string.liabilities_sort_name
}

@StringRes
internal fun LiabilitySortField.directionDescriptionRes(direction: LiabilitySortDirection): Int = when (this) {
    LiabilitySortField.BALANCE -> if (direction == LiabilitySortDirection.DESCENDING) {
        R.string.liabilities_sort_order_balance_desc
    } else {
        R.string.liabilities_sort_order_balance_asc
    }

    LiabilitySortField.APR -> if (direction == LiabilitySortDirection.DESCENDING) {
        R.string.liabilities_sort_order_apr_desc
    } else {
        R.string.liabilities_sort_order_apr_asc
    }

    LiabilitySortField.DUE_DATE -> if (direction == LiabilitySortDirection.ASCENDING) {
        R.string.liabilities_sort_order_due_asc
    } else {
        R.string.liabilities_sort_order_due_desc
    }

    LiabilitySortField.PROGRESS -> if (direction == LiabilitySortDirection.DESCENDING) {
        R.string.liabilities_sort_order_progress_desc
    } else {
        R.string.liabilities_sort_order_progress_asc
    }

    LiabilitySortField.NAME -> if (direction == LiabilitySortDirection.DESCENDING) {
        R.string.liabilities_sort_order_name_desc
    } else {
        R.string.liabilities_sort_order_name_asc
    }
}
