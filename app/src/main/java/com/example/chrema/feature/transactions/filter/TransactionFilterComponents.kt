package com.example.chrema.feature.transactions.filter

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.data.repository.Account
import com.example.chrema.data.repository.TransactionCategory
import com.example.chrema.data.repository.TransactionType
import com.example.chrema.ui.theme.ChremaTheme
import com.example.chrema.ui.theme.ChremaThemeDefaults
import com.example.chrema.ui.theme.ChremaTileShapes
import java.math.BigDecimal
import java.util.Locale

@Composable
internal fun FilterSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    selectedCount: Int = 0,
) {
    val spacing = ChremaThemeDefaults.spacing
    Row(
        modifier = modifier.heightIn(min = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmallEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (selectedCount > 0) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Text(
                    text = pluralStringResource(
                        R.plurals.transactions_filter_selected_count,
                        selectedCount,
                        selectedCount,
                    ),
                    style = MaterialTheme.typography.labelSmallEmphasized.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(spacing.badgeContentPadding),
                )
            }
        }
    }
}

@Composable
internal fun AccountMultiSelectRow(
    name: String,
    formattedBalance: String,
    isSelected: Boolean,
    shapes: ListItemShapes,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SegmentedListItem(
        checked = isSelected,
        onCheckedChange = { onToggle() },
        shapes = shapes,
        modifier = modifier.fillMaxWidth(),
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
        contentPadding = ChremaThemeDefaults.spacing.listItemContentPadding,
        leadingContent = {
            Surface(
                shape = ChremaTileShapes.BadgeMedium,
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                },
                modifier = Modifier.size(36.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(
                            if (isSelected) {
                                R.drawable.ic_accounts_filled
                            } else {
                                R.drawable.ic_accounts_outlined
                            },
                        ),
                        contentDescription = null,
                        tint = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        },
        supportingContent = {
            Text(
                text = formattedBalance,
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = {
            Checkbox(
                checked = isSelected,
                onCheckedChange = null,
            )
        },
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.titleSmallEmphasized,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun CategoryChipGroup(
    title: String?,
    categories: List<TransactionCategory>,
    selectedIds: Set<Long>,
    onToggle: (Long) -> Unit,
) {
    val spacing = ChremaThemeDefaults.spacing
    Column(verticalArrangement = Arrangement.spacedBy(spacing.sectionHeaderGap)) {
        title?.let { heading ->
            Text(
                text = heading,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
            verticalArrangement = Arrangement.spacedBy(spacing.compactGap),
        ) {
            categories.forEach { category ->
                val isSelected = category.id in selectedIds
                FilterChip(
                    selected = isSelected,
                    onClick = { onToggle(category.id) },
                    shapes = FilterChipDefaults.shapes(),
                    colors = FilterChipDefaults.tonalFilterChipColors(),
                    leadingIcon = if (isSelected) {
                        {
                            Icon(
                                painter = painterResource(R.drawable.ic_check),
                                contentDescription = null,
                                modifier = Modifier.size(FilterChipDefaults.IconSize),
                            )
                        }
                    } else {
                        null
                    },
                    label = {
                        Text(
                            text = category.name,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                )
            }
        }
    }
}

@Preview(name = "Filter Sheet - Light", showBackground = true, heightDp = 640)
@Preview(
    name = "Filter Sheet - Dark",
    showBackground = true,
    heightDp = 640,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun TransactionFilterSheetPreview() {
    ChremaTheme {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxSize(),
        ) {
            TransactionFilterSheetContent(
                filterState = TransactionFilterState(
                    selectedType = TransactionType.EXPENSE,
                    selectedAccountIds = setOf(1L),
                    selectedCategoryIds = setOf(1L, 3L),
                ),
                accounts = listOf(
                    Account(1, null, "Main Checking", "", BigDecimal("5250.50")),
                    Account(2, null, "Savings", "", BigDecimal("9200.00")),
                    Account(3, null, "Credit Card", "", BigDecimal("-420.00")),
                ),
                categories = listOf(
                    TransactionCategory(1, "Food & Dining", TransactionType.EXPENSE),
                    TransactionCategory(2, "Groceries", TransactionType.EXPENSE),
                    TransactionCategory(3, "Transport", TransactionType.EXPENSE),
                    TransactionCategory(4, "Salary", TransactionType.INCOME),
                ),
                periodTransactions = emptyList(),
                locale = Locale.US,
                onApplyFilters = { _, _, _ -> },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = ChremaThemeDefaults.spacing.screenTop),
            )
        }
    }
}
