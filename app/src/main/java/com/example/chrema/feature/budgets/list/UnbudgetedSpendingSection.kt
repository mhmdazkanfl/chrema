package com.example.chrema.feature.budgets.list

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.feature.budgets.analytics.UnbudgetedCategoryInsight
import com.example.chrema.ui.theme.ChremaThemeDefaults
import com.example.chrema.ui.theme.ChremaTileShapes
import java.math.BigDecimal
import java.util.Locale

@Composable
internal fun UnbudgetedSpendingSection(
    insights: List<UnbudgetedCategoryInsight>,
    locale: Locale,
    onCreateBudget: (Long, BigDecimal) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val visibleInsights = remember(insights) { insights.take(5) }
    val totalUnbudgeted = remember(insights) {
        insights.fold(BigDecimal.ZERO) { acc, insight -> acc.add(insight.spent) }
    }
    val formattedTotal = remember(totalUnbudgeted, locale) {
        formatCurrency(amount = totalUnbudgeted, locale = locale)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing.connectedCardGap),
    ) {
        Column(
            modifier = Modifier.padding(start = spacing.sectionHeaderInset, bottom = spacing.xs),
            verticalArrangement = Arrangement.spacedBy(spacing.xxs),
        ) {
            Text(
                text = stringResource(R.string.budgets_unbudgeted_title),
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.budgets_unbudgeted_subtitle, formattedTotal),
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        visibleInsights.forEachIndexed { index, insight ->
            val formattedSpent = remember(insight.spent, locale) {
                formatCurrency(amount = insight.spent, locale = locale)
            }
            val countText = pluralStringResource(
                R.plurals.budgets_card_tx_count,
                insight.transactionCount,
                insight.transactionCount,
            )

            SegmentedListItem(
                onClick = { onCreateBudget(insight.category.id, insight.suggestedLimit) },
                shapes = ListItemDefaults.segmentedShapes(index = index, count = visibleInsights.size),
                colors = ListItemDefaults.segmentedColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
                contentPadding = spacing.listItemContentPadding,
                verticalAlignment = Alignment.CenterVertically,
                leadingContent = {
                    Surface(
                        shape = ChremaTileShapes.BadgeMedium,
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.size(38.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(R.drawable.ic_category),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                },
                supportingContent = {
                    Text(
                        text = "$formattedSpent · $countText",
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                trailingContent = {
                    FilledTonalButton(
                        onClick = { onCreateBudget(insight.category.id, insight.suggestedLimit) },
                        shapes = ButtonDefaults.shapes(),
                        contentPadding = spacing.compactButtonContentPadding,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_add),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(spacing.xs))
                        Text(
                            text = stringResource(R.string.budgets_unbudgeted_create_action),
                            style = MaterialTheme.typography.labelMediumEmphasized,
                        )
                    }
                },
            ) {
                Text(
                    text = insight.category.name,
                    style = MaterialTheme.typography.titleSmallEmphasized,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
