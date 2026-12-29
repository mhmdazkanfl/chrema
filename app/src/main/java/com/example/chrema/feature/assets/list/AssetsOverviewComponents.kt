package com.example.chrema.feature.assets.list

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chrema.R
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.core.format.formatDateSkeleton
import com.example.chrema.core.format.formatSignedCurrency
import com.example.chrema.core.format.formatSignedPercent
import com.example.chrema.core.format.formatWholePercent
import com.example.chrema.data.local.entity.AssetCategory
import com.example.chrema.data.repository.valuedDate
import com.example.chrema.feature.assets.analytics.AssetSummary
import com.example.chrema.feature.assets.analytics.AssetsPortfolioSummary
import com.example.chrema.feature.assets.components.assetCategoryPalette
import com.example.chrema.feature.assets.components.iconRes
import com.example.chrema.feature.assets.components.labelRes
import com.example.chrema.ui.theme.ChremaThemeDefaults
import com.example.chrema.ui.theme.ChremaTileShapes
import java.math.BigDecimal
import java.util.Locale

private val ASSET_ICON_BADGE_SIZE = 42.dp

@Composable
internal fun AssetsPortfolioHeroCard(
    portfolio: AssetsPortfolioSummary,
    isValuesVisible: Boolean,
    locale: Locale,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val extended = ChremaThemeDefaults.extendedColors
    val hiddenText = stringResource(R.string.home_balance_hidden)
    val fadeSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

    val formattedTotal = remember(portfolio.totalValue, locale) {
        formatCurrency(portfolio.totalValue, locale)
    }
    val formattedNetWorthIncluded = remember(portfolio.netWorthIncludedValue, locale) {
        formatCurrency(portfolio.netWorthIncludedValue, locale)
    }
    val formattedAccessible = remember(portfolio.accessibleValue, locale) {
        formatCurrency(portfolio.accessibleValue, locale)
    }
    val formattedAccessibleShare = remember(portfolio.accessibleShare, locale) {
        formatWholePercent(portfolio.accessibleShare, locale)
    }
    val formattedGainLoss = remember(portfolio.totalGainLoss, locale) {
        portfolio.totalGainLoss?.let { formatSignedCurrency(it, locale) }
    }
    val formattedGainPercent = remember(portfolio.totalGainLossPercent, locale) {
        portfolio.totalGainLossPercent?.let { formatSignedPercent(it, locale) }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.heroCardContentPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.cardContentGap),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.assets_hero_total_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                ) {
                    Text(
                        text = pluralStringResource(
                            R.plurals.assets_hero_count_badge,
                            portfolio.totalCount,
                            portfolio.totalCount,
                        ),
                        style = MaterialTheme.typography.labelMediumEmphasized.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        modifier = Modifier.padding(spacing.badgeContentPadding),
                        maxLines = 1,
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                AnimatedContent(
                    targetState = isValuesVisible,
                    transitionSpec = {
                        fadeIn(animationSpec = fadeSpec) togetherWith fadeOut(animationSpec = fadeSpec)
                    },
                    label = "assetsHeroTotalVisibility",
                ) { visible ->
                    Text(
                        text = if (visible) formattedTotal else hiddenText,
                        style = MaterialTheme.typography.displaySmallEmphasized.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = if (visible) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        autoSize = TextAutoSize.StepBased(minFontSize = 18.sp, maxFontSize = 36.sp),
                    )
                }

                if (formattedGainLoss != null) {
                    val isNegative = (portfolio.totalGainLoss ?: BigDecimal.ZERO) < BigDecimal.ZERO
                    val gainColor = if (isNegative) extended.expense else extended.income
                    val gainText = when {
                        !isValuesVisible && (formattedGainPercent != null) -> formattedGainPercent
                        !isValuesVisible -> hiddenText
                        formattedGainPercent != null -> stringResource(
                            R.string.assets_hero_gain_with_percent,
                            formattedGainLoss,
                            formattedGainPercent,
                        )
                        else -> formattedGainLoss
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(spacing.compactGap),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = gainText,
                            style = MaterialTheme.typography.labelLargeEmphasized.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = gainColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = stringResource(R.string.assets_hero_since_purchase),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(spacing.connectedCardGap),
            ) {
                AssetHeroMetricTile(
                    label = stringResource(R.string.assets_hero_metric_net_worth),
                    value = if (isValuesVisible) formattedNetWorthIncluded else hiddenText,
                    supporting = if (portfolio.excludedCount > 0) {
                        pluralStringResource(
                            R.plurals.assets_hero_metric_excluded_count,
                            portfolio.excludedCount,
                            portfolio.excludedCount,
                        )
                    } else {
                        stringResource(R.string.assets_hero_metric_net_worth_all)
                    },
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    shape = ChremaTileShapes.ConnectedLeft,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )

                AssetHeroMetricTile(
                    label = stringResource(R.string.assets_hero_metric_liquid),
                    value = if (isValuesVisible) formattedAccessible else hiddenText,
                    supporting = stringResource(
                        R.string.assets_hero_metric_liquid_share,
                        formattedAccessibleShare,
                    ),
                    valueColor = MaterialTheme.colorScheme.primary,
                    shape = ChremaTileShapes.ConnectedMiddle,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )

                if (formattedGainPercent != null) {
                    val isNegative = (portfolio.totalGainLoss ?: BigDecimal.ZERO) < BigDecimal.ZERO
                    AssetHeroMetricTile(
                        label = stringResource(R.string.assets_hero_metric_gain),
                        value = formattedGainPercent,
                        supporting = if (isValuesVisible) {
                            formattedGainLoss ?: "—"
                        } else {
                            hiddenText
                        },
                        valueColor = if (isNegative) extended.expense else extended.income,
                        shape = ChremaTileShapes.ConnectedRight,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                } else {
                    AssetHeroMetricTile(
                        label = stringResource(R.string.assets_hero_metric_categories),
                        value = portfolio.categoryCount.toString(),
                        supporting = stringResource(R.string.assets_hero_metric_categories_supporting),
                        valueColor = MaterialTheme.colorScheme.tertiary,
                        shape = ChremaTileShapes.ConnectedRight,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
            }
        }
    }
}

@Composable
private fun AssetHeroMetricTile(
    label: String,
    value: String,
    supporting: String,
    valueColor: Color,
    shape: Shape,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    Surface(
        modifier = modifier,
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.md, vertical = spacing.md),
            verticalArrangement = Arrangement.spacedBy(spacing.xxs),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmallEmphasized.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = 14.sp),
            )
            Text(
                text = supporting,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = 11.sp),
            )
        }
    }
}

@Composable
internal fun AssetCategoryFilterRow(
    portfolio: AssetsPortfolioSummary,
    selectedCategory: AssetCategory?,
    onSelectCategory: (AssetCategory?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    if (portfolio.allocations.size <= 1) return

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = spacing.screenHorizontal)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(spacing.inlineGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val allSelected = selectedCategory == null
        FilterChip(
            selected = allSelected,
            onClick = { onSelectCategory(null) },
            label = {
                Text(
                    text = "${stringResource(R.string.assets_filter_all)} · ${portfolio.totalCount}",
                    style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            shapes = FilterChipDefaults.shapes(),
            colors = FilterChipDefaults.tonalFilterChipColors(),
            leadingIcon = if (allSelected) {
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

        portfolio.allocations.forEach { allocation ->
            val isSelected = selectedCategory == allocation.category
            val categoryLabel = stringResource(allocation.category.labelRes())
            FilterChip(
                selected = isSelected,
                onClick = {
                    onSelectCategory(if (isSelected) null else allocation.category)
                },
                label = {
                    Text(
                        text = "$categoryLabel · ${allocation.assetCount}",
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                shapes = FilterChipDefaults.shapes(),
                colors = FilterChipDefaults.tonalFilterChipColors(),
                leadingIcon = {
                    Icon(
                        painter = painterResource(
                            if (isSelected) R.drawable.ic_check else allocation.category.iconRes(),
                        ),
                        contentDescription = null,
                        modifier = Modifier.size(FilterChipDefaults.IconSize),
                    )
                },
                modifier = Modifier.semantics { role = Role.RadioButton },
            )
        }
    }
}

@Composable
internal fun AssetListRow(
    summary: AssetSummary,
    shapes: ListItemShapes,
    isValuesVisible: Boolean,
    locale: Locale,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val extended = ChremaThemeDefaults.extendedColors
    val asset = summary.asset
    val palette = assetCategoryPalette(asset.category)
    val hiddenText = stringResource(R.string.home_balance_hidden)

    val formattedValue = remember(asset.currentValue, locale) {
        formatCurrency(asset.currentValue, locale)
    }
    val formattedGainPercent = remember(summary.gainLossPercent, locale) {
        summary.gainLossPercent?.let { formatSignedPercent(it, locale) }
    }
    val formattedShare = remember(summary.portfolioShare, locale) {
        formatWholePercent(summary.portfolioShare, locale)
    }
    val valuedDateLabel = remember(asset.valuedAt, summary.daysSinceValuation, locale) {
        if (summary.daysSinceValuation == 0L) {
            null
        } else {
            formatDateSkeleton(asset.valuedDate(), "MMMd", locale)
        }
    }
    val categoryLabel = stringResource(asset.category.labelRes())
    val updatedText = if (valuedDateLabel == null) {
        stringResource(R.string.assets_updated_today)
    } else {
        stringResource(R.string.assets_updated_on, valuedDateLabel)
    }
    val subtitleText = buildString {
        append(categoryLabel)
        append(" · ")
        if (!asset.includeInNetWorth) {
            append(stringResource(R.string.assets_excluded_badge))
        } else if (summary.isStaleValuation) {
            append(stringResource(R.string.assets_stale_badge))
        } else {
            append(updatedText)
        }
    }

    SegmentedListItem(
        onClick = onClick,
        shapes = shapes,
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        contentPadding = spacing.listItemContentPadding,
        leadingContent = {
            Surface(
                shape = ChremaTileShapes.BadgeMedium,
                color = palette.container,
                contentColor = palette.onContainer,
                modifier = Modifier.size(ASSET_ICON_BADGE_SIZE),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(asset.category.iconRes()),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        },
        supportingContent = {
            Text(
                text = subtitleText,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = if (summary.isStaleValuation && asset.includeInNetWorth) {
                    extended.warning
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(spacing.xxs),
            ) {
                Text(
                    text = if (isValuesVisible) formattedValue else hiddenText,
                    style = MaterialTheme.typography.titleSmallEmphasized.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = if (isValuesVisible) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (formattedGainPercent != null) {
                    val isNegative = (summary.gainLoss ?: BigDecimal.ZERO) < BigDecimal.ZERO
                    Text(
                        text = formattedGainPercent,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = if (isNegative) extended.expense else extended.income,
                        maxLines = 1,
                    )
                } else {
                    Text(
                        text = formattedShare,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        },
    ) {
        Text(
            text = asset.name,
            style = MaterialTheme.typography.titleSmallEmphasized,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
