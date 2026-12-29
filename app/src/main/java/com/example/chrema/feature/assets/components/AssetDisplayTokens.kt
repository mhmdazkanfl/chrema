package com.example.chrema.feature.assets.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.chrema.R
import com.example.chrema.data.local.entity.AssetCategory
import com.example.chrema.data.local.entity.AssetLiquidity
import com.example.chrema.feature.assets.analytics.AssetSortDirection
import com.example.chrema.feature.assets.analytics.AssetSortField
import com.example.chrema.ui.components.ChremaSortOption
import com.example.chrema.ui.theme.ChremaThemeDefaults

@Immutable
internal data class AssetCategoryPalette(
    val accent: Color,
    val container: Color,
    val onContainer: Color,
)

@StringRes
internal fun AssetCategory.labelRes(): Int = when (this) {
    AssetCategory.REAL_ESTATE -> R.string.assets_category_real_estate
    AssetCategory.VEHICLE -> R.string.assets_category_vehicle
    AssetCategory.PRECIOUS_METALS -> R.string.assets_category_precious_metals
    AssetCategory.SAVINGS_DEPOSIT -> R.string.assets_category_savings_deposit
    AssetCategory.BUSINESS -> R.string.assets_category_business
    AssetCategory.COLLECTIBLES -> R.string.assets_category_collectibles
    AssetCategory.EQUIPMENT -> R.string.assets_category_equipment
    AssetCategory.OTHER -> R.string.assets_category_other
}

@DrawableRes
internal fun AssetCategory.iconRes(): Int = when (this) {
    AssetCategory.REAL_ESTATE -> R.drawable.ic_home_outlined
    AssetCategory.VEHICLE -> R.drawable.ic_swap_horiz
    AssetCategory.PRECIOUS_METALS -> R.drawable.ic_payments
    AssetCategory.SAVINGS_DEPOSIT -> R.drawable.ic_assets_outlined
    AssetCategory.BUSINESS -> R.drawable.ic_trending_up
    AssetCategory.COLLECTIBLES -> R.drawable.ic_category
    AssetCategory.EQUIPMENT -> R.drawable.ic_tune
    AssetCategory.OTHER -> R.drawable.ic_folder
}

@Composable
internal fun assetCategoryPalette(category: AssetCategory): AssetCategoryPalette {
    val colorScheme = MaterialTheme.colorScheme
    val extended = ChremaThemeDefaults.extendedColors
    return when (category) {
        AssetCategory.REAL_ESTATE -> AssetCategoryPalette(
            accent = colorScheme.primary,
            container = colorScheme.primaryContainer,
            onContainer = colorScheme.onPrimaryContainer,
        )

        AssetCategory.PRECIOUS_METALS -> AssetCategoryPalette(
            accent = colorScheme.tertiary,
            container = colorScheme.tertiaryContainer,
            onContainer = colorScheme.onTertiaryContainer,
        )

        AssetCategory.SAVINGS_DEPOSIT -> AssetCategoryPalette(
            accent = extended.income,
            container = extended.incomeContainer,
            onContainer = extended.onIncomeContainer,
        )

        AssetCategory.BUSINESS -> AssetCategoryPalette(
            accent = extended.transfer,
            container = extended.transferContainer,
            onContainer = extended.onTransferContainer,
        )

        AssetCategory.VEHICLE -> AssetCategoryPalette(
            accent = colorScheme.secondary,
            container = colorScheme.secondaryContainer,
            onContainer = colorScheme.onSecondaryContainer,
        )

        AssetCategory.COLLECTIBLES -> AssetCategoryPalette(
            accent = extended.expense,
            container = extended.expenseContainer,
            onContainer = extended.onExpenseContainer,
        )

        AssetCategory.EQUIPMENT -> AssetCategoryPalette(
            accent = colorScheme.onSurfaceVariant,
            container = colorScheme.surfaceVariant,
            onContainer = colorScheme.onSurfaceVariant,
        )

        AssetCategory.OTHER -> AssetCategoryPalette(
            accent = colorScheme.outline,
            container = colorScheme.surfaceContainerHighest,
            onContainer = colorScheme.onSurfaceVariant,
        )
    }
}

@StringRes
internal fun AssetLiquidity.labelRes(): Int = when (this) {
    AssetLiquidity.LIQUID -> R.string.assets_liquidity_liquid
    AssetLiquidity.SEMI_LIQUID -> R.string.assets_liquidity_semi_liquid
    AssetLiquidity.ILLIQUID -> R.string.assets_liquidity_illiquid
}

internal val AssetSortOptions: List<ChremaSortOption<AssetSortField>> = listOf(
    ChremaSortOption(
        value = AssetSortField.VALUE,
        labelRes = R.string.assets_sort_value,
        descriptionRes = R.string.assets_sort_value_desc,
        iconRes = R.drawable.ic_payments,
    ),
    ChremaSortOption(
        value = AssetSortField.GAIN_LOSS,
        labelRes = R.string.assets_sort_gain,
        descriptionRes = R.string.assets_sort_gain_desc,
        iconRes = R.drawable.ic_trending_up,
    ),
    ChremaSortOption(
        value = AssetSortField.NAME,
        labelRes = R.string.assets_sort_name,
        descriptionRes = R.string.assets_sort_name_desc,
        iconRes = R.drawable.ic_category,
    ),
    ChremaSortOption(
        value = AssetSortField.UPDATED,
        labelRes = R.string.assets_sort_updated,
        descriptionRes = R.string.assets_sort_updated_desc,
        iconRes = R.drawable.ic_schedule,
    ),
)

@StringRes
internal fun AssetSortField.labelRes(): Int = when (this) {
    AssetSortField.VALUE -> R.string.assets_sort_value
    AssetSortField.GAIN_LOSS -> R.string.assets_sort_gain
    AssetSortField.NAME -> R.string.assets_sort_name
    AssetSortField.UPDATED -> R.string.assets_sort_updated
}

@StringRes
internal fun AssetSortField.directionDescriptionRes(direction: AssetSortDirection): Int = when (this) {
    AssetSortField.VALUE -> if (direction == AssetSortDirection.DESCENDING) {
        R.string.assets_sort_order_value_desc
    } else {
        R.string.assets_sort_order_value_asc
    }

    AssetSortField.GAIN_LOSS -> if (direction == AssetSortDirection.DESCENDING) {
        R.string.assets_sort_order_gain_desc
    } else {
        R.string.assets_sort_order_gain_asc
    }

    AssetSortField.NAME -> if (direction == AssetSortDirection.DESCENDING) {
        R.string.assets_sort_order_name_desc
    } else {
        R.string.assets_sort_order_name_asc
    }

    AssetSortField.UPDATED -> if (direction == AssetSortDirection.DESCENDING) {
        R.string.assets_sort_order_updated_desc
    } else {
        R.string.assets_sort_order_updated_asc
    }
}
