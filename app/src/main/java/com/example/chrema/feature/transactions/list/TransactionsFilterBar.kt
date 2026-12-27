package com.example.chrema.feature.transactions.list

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.data.repository.Account
import com.example.chrema.data.repository.TransactionCategory
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.feature.transactions.filter.TransactionFilterState
import com.example.chrema.feature.transactions.filter.TransactionSortDirection
import com.example.chrema.feature.transactions.filter.TransactionSortField
import com.example.chrema.feature.transactions.filter.TransactionSortOptions
import com.example.chrema.ui.components.ChremaSortSplitButton
import com.example.chrema.ui.components.iconRes
import com.example.chrema.ui.components.labelRes
import com.example.chrema.ui.components.transactionTypeContainerColor
import com.example.chrema.ui.components.transactionTypeOnContainerColor
import com.example.chrema.ui.theme.ChremaThemeDefaults

@Composable
internal fun TransactionsFilterAndSortControls(
    filterState: TransactionFilterState,
    selectedAccounts: List<Account>,
    selectedCategories: List<TransactionCategory>,
    onSelectType: (TransactionType?) -> Unit,
    onOpenFilterSheet: () -> Unit,
    onSelectSortField: (TransactionSortField) -> Unit,
    onToggleSortDirection: () -> Unit,
    onRemoveAccountFilter: (Long) -> Unit,
    onRemoveCategoryFilter: (Long) -> Unit,
    onClearSheetFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeFilterCount = filterState.activeSheetFilterCount
    val hasActiveSheetFilters = activeFilterCount > 0
    val filterButtonDescription = if (hasActiveSheetFilters) {
        pluralStringResource(
            R.plurals.transactions_filter_button_active_description,
            activeFilterCount,
            activeFilterCount,
        )
    } else {
        stringResource(R.string.transactions_filter_button_description)
    }
    val isAscending = filterState.sortDirection == TransactionSortDirection.ASCENDING
    val isDirectionReversed = filterState.sortDirection != filterState.sortField.defaultDirection
    val fieldDescription = stringResource(
        R.string.transactions_sort_field_description,
        stringResource(filterState.sortField.labelRes),
    )
    val orderDescription = stringResource(
        when (filterState.sortField) {
            TransactionSortField.DATE -> if (isAscending) {
                R.string.transactions_sort_order_oldest_description
            } else {
                R.string.transactions_sort_order_newest_description
            }

            TransactionSortField.AMOUNT -> if (isAscending) {
                R.string.transactions_sort_order_lowest_description
            } else {
                R.string.transactions_sort_order_highest_description
            }
        },
    )

    val spacing = ChremaThemeDefaults.spacing
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(spacing.microGap),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.screenHorizontal),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            FilledTonalButton(
                onClick = onOpenFilterSheet,
                shapes = ButtonDefaults.shapes(),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = if (hasActiveSheetFilters) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    contentColor = if (hasActiveSheetFilters) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                ),
                contentPadding = PaddingValues(
                    start = spacing.md,
                    end = if (hasActiveSheetFilters) spacing.sm else spacing.buttonHorizontal,
                    top = spacing.none,
                    bottom = spacing.none,
                ),
                modifier = Modifier
                    .height(SplitButtonDefaults.SmallContainerHeight)
                    .semantics { contentDescription = filterButtonDescription },
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_tune),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(spacing.compactGap))
                Text(
                    text = stringResource(R.string.transactions_filter_button),
                    style = if (hasActiveSheetFilters) {
                        MaterialTheme.typography.labelLargeEmphasized
                    } else {
                        MaterialTheme.typography.labelLarge
                    },
                    maxLines = 1,
                )
                if (hasActiveSheetFilters) {
                    Spacer(modifier = Modifier.width(spacing.inlineGap))
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ) {
                        Text(
                            text = activeFilterCount.toString(),
                            style = MaterialTheme.typography.labelSmallEmphasized.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            modifier = Modifier.padding(spacing.badgeContentPadding),
                        )
                    }
                }
            }

            ChremaSortSplitButton(
                selectedValue = filterState.sortField,
                defaultValue = TransactionSortField.DATE,
                options = TransactionSortOptions,
                isAscending = isAscending,
                isDirectionReversed = isDirectionReversed,
                fieldContentDescription = fieldDescription,
                orderContentDescription = orderDescription,
                onSelectValue = onSelectSortField,
                onToggleDirection = onToggleSortDirection,
            )
        }

        val selectedType = filterState.selectedType
        val hasPills = (selectedType != null) ||
            selectedAccounts.isNotEmpty() ||
            selectedCategories.isNotEmpty()
        AnimatedVisibility(
            visible = hasPills,
            enter = expandVertically(animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec()) +
                fadeIn(animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec()),
            exit = shrinkVertically(animationSpec = MaterialTheme.motionScheme.fastSpatialSpec()) +
                fadeOut(animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = spacing.screenHorizontal),
                horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                selectedType?.let { type ->
                    ActiveFilterChip(
                        label = stringResource(type.labelRes()),
                        iconRes = type.iconRes(),
                        containerColor = transactionTypeContainerColor(type),
                        contentColor = transactionTypeOnContainerColor(type),
                        onRemove = { onSelectType(null) },
                    )
                }

                selectedAccounts.forEach { account ->
                    ActiveFilterChip(
                        label = account.name,
                        iconRes = R.drawable.ic_accounts_outlined,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        onRemove = { onRemoveAccountFilter(account.id) },
                    )
                }

                selectedCategories.forEach { category ->
                    ActiveFilterChip(
                        label = category.name,
                        iconRes = R.drawable.ic_category,
                        containerColor = transactionTypeContainerColor(category.type),
                        contentColor = transactionTypeOnContainerColor(category.type),
                        onRemove = { onRemoveCategoryFilter(category.id) },
                    )
                }

                if (activeFilterCount >= 2) {
                    TextButton(
                        onClick = onClearSheetFilters,
                        shapes = ButtonDefaults.shapes(),
                        contentPadding = PaddingValues(
                            horizontal = spacing.compactButtonHorizontal,
                            vertical = spacing.xs,
                        ),
                    ) {
                        Text(text = stringResource(R.string.transactions_filter_clear_all))
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveFilterChip(
    label: String,
    @DrawableRes iconRes: Int,
    containerColor: Color,
    contentColor: Color,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val removeDescription = stringResource(R.string.transactions_filter_remove_chip, label)
    InputChip(
        selected = true,
        onClick = onRemove,
        shapes = InputChipDefaults.shapes(),
        border = null,
        colors = InputChipDefaults.inputChipColors(
            selectedContainerColor = containerColor,
            selectedLabelColor = contentColor,
            selectedLeadingIconColor = contentColor,
            selectedTrailingIconColor = contentColor,
        ),
        leadingIcon = {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
        },
        label = {
            Text(
                text = label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingIcon = {
            Icon(
                painter = painterResource(R.drawable.ic_close),
                contentDescription = null,
                modifier = Modifier.size(15.dp),
            )
        },
        modifier = modifier.semantics { contentDescription = removeDescription },
    )
}
