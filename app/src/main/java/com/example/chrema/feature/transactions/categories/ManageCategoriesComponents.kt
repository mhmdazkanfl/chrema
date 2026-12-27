package com.example.chrema.feature.transactions.categories

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.FilledTonalToggleButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButtonSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.example.chrema.R
import com.example.chrema.data.repository.TransactionCategoryWithCount
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.ui.components.labelRes
import com.example.chrema.ui.components.transactionTypeContainerColor
import com.example.chrema.ui.components.transactionTypeOnContainerColor
import com.example.chrema.ui.theme.ChremaThemeDefaults

@Composable
internal fun CategoryTypeSwitcher(
    selectedType: TransactionType,
    expenseCount: Int,
    incomeCount: Int,
    onSelectType: (TransactionType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val expenseLabel = stringResource(TransactionType.EXPENSE.labelRes())
    val incomeLabel = stringResource(TransactionType.INCOME.labelRes())
    val expenseContainer = transactionTypeContainerColor(TransactionType.EXPENSE)
    val expenseContent = transactionTypeOnContainerColor(TransactionType.EXPENSE)
    val incomeContainer = transactionTypeContainerColor(TransactionType.INCOME)
    val incomeContent = transactionTypeOnContainerColor(TransactionType.INCOME)

    ButtonGroup(
        overflowIndicator = { menuState ->
            ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
        },
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup(),
    ) {
        customItem(
            buttonGroupContent = {
                CategoryTypeSegmentButton(
                    label = expenseLabel,
                    count = expenseCount,
                    isSelected = selectedType == TransactionType.EXPENSE,
                    isLeading = true,
                    checkedContainerColor = expenseContainer,
                    checkedContentColor = expenseContent,
                    onClick = { onSelectType(TransactionType.EXPENSE) },
                    modifier = Modifier.weight(1f),
                )
            },
            menuContent = { state ->
                DropdownMenuItem(
                    text = { Text(text = expenseLabel) },
                    onClick = {
                        onSelectType(TransactionType.EXPENSE)
                        state.dismiss()
                    },
                )
            },
        )
        customItem(
            buttonGroupContent = {
                CategoryTypeSegmentButton(
                    label = incomeLabel,
                    count = incomeCount,
                    isSelected = selectedType == TransactionType.INCOME,
                    isLeading = false,
                    checkedContainerColor = incomeContainer,
                    checkedContentColor = incomeContent,
                    onClick = { onSelectType(TransactionType.INCOME) },
                    modifier = Modifier.weight(1f),
                )
            },
            menuContent = { state ->
                DropdownMenuItem(
                    text = { Text(text = incomeLabel) },
                    onClick = {
                        onSelectType(TransactionType.INCOME)
                        state.dismiss()
                    },
                )
            },
        )
    }
}

@Composable
private fun androidx.compose.material3.ButtonGroupScope.CategoryTypeSegmentButton(
    label: String,
    count: Int,
    isSelected: Boolean,
    isLeading: Boolean,
    checkedContainerColor: androidx.compose.ui.graphics.Color,
    checkedContentColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val interactionSource = remember { MutableInteractionSource() }
    val shapes = if (isLeading) {
        ButtonGroupDefaults.connectedLeadingButtonShapes()
    } else {
        ButtonGroupDefaults.connectedTrailingButtonShapes()
    }

    FilledTonalToggleButton(
        checked = isSelected,
        onCheckedChange = { checked -> if (checked) onClick() },
        buttonSize = ToggleButtonSize.Small,
        shapes = shapes,
        colors = FilledTonalToggleButtonDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            checkedContainerColor = checkedContainerColor,
            checkedContentColor = checkedContentColor,
        ),
        contentPadding = spacing.compactButtonContentPadding,
        interactionSource = interactionSource,
        modifier = modifier
            .animateWidth(
                interactionSource = interactionSource,
                compressionLimit = spacing.xxs,
            )
            .semantics { role = Role.RadioButton },
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLargeEmphasized,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.width(spacing.compactGap))
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
            maxLines = 1,
        )
    }
}

@Composable
internal fun ManageCategoryRow(
    item: TransactionCategoryWithCount,
    shapes: ListItemShapes,
    onRenameClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val countLabel = if (item.transactionCount == 0) {
        stringResource(R.string.manage_categories_no_transactions)
    } else {
        pluralStringResource(R.plurals.transactions_count, item.transactionCount, item.transactionCount)
    }
    val spacing = ChremaThemeDefaults.spacing

    SegmentedListItem(
        shapes = shapes,
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        contentPadding = spacing.listItemActionContentPadding,
        supportingContent = {
            Text(
                text = countLabel,
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.xxs),
            ) {
                IconButton(
                    onClick = onRenameClick,
                    shapes = IconButtonDefaults.shapes(),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_edit),
                        contentDescription = stringResource(
                            R.string.manage_categories_rename_action,
                            item.category.name,
                        ),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                IconButton(
                    onClick = onDeleteClick,
                    shapes = IconButtonDefaults.shapes(),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_delete),
                        contentDescription = stringResource(
                            R.string.manage_categories_delete_action,
                            item.category.name,
                        ),
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
    ) {
        Text(
            text = item.category.name,
            style = MaterialTheme.typography.titleMediumEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
