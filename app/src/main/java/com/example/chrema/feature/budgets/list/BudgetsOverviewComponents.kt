package com.example.chrema.feature.budgets.list

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.feature.budgets.analytics.BudgetHealthFilter
import com.example.chrema.feature.budgets.analytics.BudgetsOverviewSummary
import com.example.chrema.feature.budgets.components.BudgetHeroCardShell
import com.example.chrema.feature.budgets.components.BudgetPaceProgressBar
import com.example.chrema.feature.budgets.components.HeroMetricTile
import com.example.chrema.ui.theme.ChremaThemeDefaults
import com.example.chrema.ui.theme.ChremaTileShapes
import java.math.BigDecimal
import java.util.Locale

@Composable
internal fun BudgetHeroOverviewCard(
    overview: BudgetsOverviewSummary,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val headlineAmount = remember(overview.totalRemaining, overview.overrunAmount, overview.isOverBudget, locale) {
        formatCurrency(
            amount = if (overview.isOverBudget) overview.overrunAmount else overview.totalRemaining.coerceAtLeast(BigDecimal.ZERO),
            locale = locale,
        )
    }
    val formattedSpent = remember(overview.totalSpent, locale) { formatCurrency(overview.totalSpent, locale) }
    val formattedLimit = remember(overview.totalEffectiveLimit, locale) { formatCurrency(overview.totalEffectiveLimit, locale) }
    val formattedDailySafe = remember(overview.dailySafeSpend, locale) { formatCurrency(overview.dailySafeSpend, locale) }
    val formattedProjected = remember(overview.projectedSpend, locale) {
        overview.projectedSpend?.let { formatCurrency(it, locale) }
    }

    BudgetHeroCardShell(
        status = overview.overallStatus,
        isOverBudget = overview.isOverBudget,
        headlineAmount = headlineAmount,
        spentOfLabel = stringResource(R.string.budgets_hero_spent_of, formattedSpent, formattedLimit),
        progressFraction = overview.progressFraction,
        usagePercent = overview.usagePercent,
        isActiveCycle = overview.isCurrentCycle,
        modifier = modifier,
    ) { statusPalette ->
        Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
            BudgetPaceProgressBar(
                progress = overview.progressFraction,
                timeProgress = overview.timeProgressRatio,
                showPaceMarker = overview.isCurrentCycle,
                indicatorColor = statusPalette.indicator,
                trackColor = statusPalette.track,
                thickness = 8.dp,
                animateWave = overview.isCurrentCycle,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (overview.usesOverallCap) {
                        stringResource(R.string.budgets_hero_overall_cap_caption)
                    } else {
                        pluralStringResource(R.plurals.budgets_hero_active_count, overview.activeBudgetCount, overview.activeBudgetCount)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = when {
                        overview.isCurrentCycle -> overview.remainingDays?.let { days ->
                            pluralStringResource(R.plurals.budgets_days_left, days, days)
                        } ?: stringResource(R.string.budgets_hero_mixed_cycles)
                        overview.isPastCycle -> stringResource(R.string.budgets_hero_cycle_ended)
                        else -> stringResource(R.string.budgets_hero_cycle_upcoming)
                    },
                    style = MaterialTheme.typography.labelMediumEmphasized.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(spacing.connectedCardGap),
        ) {
            HeroMetricTile(
                label = stringResource(R.string.budgets_hero_metric_spent),
                value = formattedSpent,
                supporting = stringResource(R.string.budgets_hero_used_percent, overview.usagePercent),
                valueColor = MaterialTheme.colorScheme.onSurface,
                shape = ChremaTileShapes.ConnectedLeft,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            HeroMetricTile(
                label = stringResource(R.string.budgets_hero_metric_daily_safe),
                value = if (overview.isPastCycle) "—" else formattedDailySafe,
                supporting = when {
                    overview.isPastCycle -> stringResource(R.string.budgets_hero_cycle_ended)
                    overview.isFutureCycle -> stringResource(R.string.budgets_hero_cycle_upcoming)
                    overview.remainingDays != null -> pluralStringResource(R.plurals.budgets_days_left, overview.remainingDays, overview.remainingDays)
                    else -> stringResource(R.string.budgets_hero_mixed_cycles)
                },
                valueColor = MaterialTheme.colorScheme.primary,
                shape = ChremaTileShapes.ConnectedMiddle,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
            val projectedVariance = overview.projectedVariance
            val projectedIsOver = (projectedVariance != null) && (projectedVariance < BigDecimal.ZERO)
            val projectedSupporting = when {
                overview.isPastCycle -> stringResource(R.string.budgets_hero_cycle_ended)
                overview.isFutureCycle -> stringResource(R.string.budgets_hero_cycle_upcoming)
                overview.isSingleDayCycle -> stringResource(R.string.budgets_hero_projected_not_applicable)
                projectedVariance == null -> stringResource(R.string.budgets_hero_projected_pending)
                projectedIsOver -> stringResource(R.string.budgets_hero_projected_over, formatCurrency(projectedVariance.abs(), locale))
                else -> stringResource(R.string.budgets_hero_projected_under, formatCurrency(projectedVariance, locale))
            }
            HeroMetricTile(
                label = stringResource(R.string.budgets_hero_metric_projected),
                value = formattedProjected ?: "—",
                supporting = projectedSupporting,
                valueColor = if (projectedIsOver) ChremaThemeDefaults.extendedColors.expense else MaterialTheme.colorScheme.onSurface,
                shape = ChremaTileShapes.ConnectedRight,
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
    }
}

@Composable
internal fun BudgetHealthFilterRow(
    overview: BudgetsOverviewSummary?,
    selectedFilter: BudgetHealthFilter,
    onSelectFilter: (BudgetHealthFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val filterOptions = remember(overview, selectedFilter) {
        buildList {
            add(BudgetHealthFilter.ALL to (overview?.activeBudgetCount ?: 0))
            if (((overview?.overBudgetCount ?: 0) > 0) || (selectedFilter == BudgetHealthFilter.OVER_BUDGET)) {
                add(BudgetHealthFilter.OVER_BUDGET to (overview?.overBudgetCount ?: 0))
            }
            if (((overview?.attentionCount ?: 0) > 0) || (selectedFilter == BudgetHealthFilter.ATTENTION)) {
                add(BudgetHealthFilter.ATTENTION to (overview?.attentionCount ?: 0))
            }
            add(BudgetHealthFilter.ON_TRACK to (overview?.onTrackCount ?: 0))
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = spacing.screenHorizontal)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        filterOptions.forEach { (filter, count) ->
            val isSelected = selectedFilter == filter
            val baseLabel = stringResource(
                when (filter) {
                    BudgetHealthFilter.ALL -> R.string.budgets_filter_all
                    BudgetHealthFilter.OVER_BUDGET -> R.string.budgets_filter_over
                    BudgetHealthFilter.ATTENTION -> R.string.budgets_filter_attention
                    BudgetHealthFilter.ON_TRACK -> R.string.budgets_filter_on_track
                },
            )
            FilterChip(
                selected = isSelected,
                onClick = { onSelectFilter(filter) },
                label = {
                    Text(
                        text = "$baseLabel · $count",
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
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
                modifier = Modifier.semantics { role = Role.RadioButton },
            )
        }
    }
}
