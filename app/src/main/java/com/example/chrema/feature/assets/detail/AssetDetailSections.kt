package com.example.chrema.feature.assets.detail

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.chrema.R
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.core.format.formatDateSkeleton
import com.example.chrema.core.format.formatSignedCurrency
import com.example.chrema.core.format.formatSignedPercent
import com.example.chrema.core.format.formatWholePercent
import com.example.chrema.data.repository.acquiredDate
import com.example.chrema.data.repository.localDate
import com.example.chrema.data.repository.valuedDate
import com.example.chrema.feature.assets.analytics.AssetSummary
import com.example.chrema.feature.assets.components.assetCategoryPalette
import com.example.chrema.feature.assets.components.iconRes
import com.example.chrema.feature.assets.components.labelRes
import com.example.chrema.ui.theme.ChremaThemeDefaults
import com.example.chrema.ui.theme.ChremaTileShapes
import java.math.BigDecimal
import java.util.Locale

@Composable
internal fun AssetDetailHeroCard(
    summary: AssetSummary,
    locale: Locale,
    onUpdateValue: () -> Unit,
    onEditDetails: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val extended = ChremaThemeDefaults.extendedColors
    val asset = summary.asset
    val palette = assetCategoryPalette(asset.category)

    val formattedCurrentValue = remember(asset.currentValue, locale) {
        formatCurrency(asset.currentValue, locale)
    }
    val formattedGainLoss = remember(summary.gainLoss, locale) {
        summary.gainLoss?.let { formatSignedCurrency(it, locale) }
    }
    val formattedGainPercent = remember(summary.gainLossPercent, locale) {
        summary.gainLossPercent?.let { formatSignedPercent(it, locale) }
    }
    val formattedShare = remember(summary.portfolioShare, locale) {
        formatWholePercent(summary.portfolioShare, locale)
    }

    val updateLabel = stringResource(R.string.asset_detail_update_value)
    val editLabel = stringResource(R.string.asset_detail_edit_details)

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
                Row(
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = ChremaTileShapes.BadgeLarge,
                        color = palette.container,
                        contentColor = palette.onContainer,
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(asset.category.iconRes()),
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    Column {
                        Text(
                            text = stringResource(R.string.asset_detail_current_value_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = stringResource(R.string.assets_share_of_total, formattedShare),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = if (asset.includeInNetWorth) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                    contentColor = if (asset.includeInNetWorth) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                ) {
                    Text(
                        text = stringResource(
                            if (asset.includeInNetWorth) {
                                R.string.asset_detail_in_net_worth
                            } else {
                                R.string.asset_detail_excluded_net_worth
                            },
                        ),
                        style = MaterialTheme.typography.labelSmallEmphasized,
                        modifier = Modifier.padding(spacing.badgeContentPadding),
                        maxLines = 1,
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                Text(
                    text = formattedCurrentValue,
                    style = MaterialTheme.typography.displaySmallEmphasized.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    autoSize = TextAutoSize.StepBased(minFontSize = 18.sp, maxFontSize = 36.sp),
                )

                if (formattedGainLoss != null) {
                    val isNegative = (summary.gainLoss ?: BigDecimal.ZERO) < BigDecimal.ZERO
                    val gainColor = if (isNegative) extended.expense else extended.income
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(spacing.compactGap),
                        verticalArrangement = Arrangement.Center,
                        itemVerticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (formattedGainPercent != null) {
                                stringResource(
                                    R.string.assets_hero_gain_with_percent,
                                    formattedGainLoss,
                                    formattedGainPercent,
                                )
                            } else {
                                formattedGainLoss
                            },
                            style = MaterialTheme.typography.labelLargeEmphasized.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = gainColor,
                            maxLines = 1,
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
                        )
                    }
                }
            }

            ButtonGroup(
                overflowIndicator = { menuState ->
                    ButtonGroupDefaults.OverflowIndicator(menuState = menuState)
                },
                horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                modifier = Modifier.fillMaxWidth(),
            ) {
                customItem(
                    buttonGroupContent = {
                        val interactionSource = remember { MutableInteractionSource() }
                        Button(
                            onClick = onUpdateValue,
                            shapes = ButtonDefaults.shapes(),
                            interactionSource = interactionSource,
                            modifier = Modifier
                                .weight(1.25f)
                                .animateWidth(interactionSource = interactionSource),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_trending_up),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(spacing.compactGap))
                            Text(
                                text = updateLabel,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                    menuContent = { state ->
                        DropdownMenuItem(
                            text = { Text(text = updateLabel) },
                            onClick = {
                                onUpdateValue()
                                state.dismiss()
                            },
                        )
                    },
                )
                customItem(
                    buttonGroupContent = {
                        val interactionSource = remember { MutableInteractionSource() }
                        FilledTonalButton(
                            onClick = onEditDetails,
                            shapes = ButtonDefaults.shapes(),
                            interactionSource = interactionSource,
                            modifier = Modifier
                                .weight(1f)
                                .animateWidth(interactionSource = interactionSource),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_edit),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(spacing.compactGap))
                            Text(
                                text = editLabel,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                    menuContent = { state ->
                        DropdownMenuItem(
                            text = { Text(text = editLabel) },
                            onClick = {
                                onEditDetails()
                                state.dismiss()
                            },
                        )
                    },
                )
            }
        }
    }
}

@Composable
internal fun AssetDetailMetadataCard(
    summary: AssetSummary,
    locale: Locale,
    onToggleIncludeInNetWorth: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val asset = summary.asset
    val formattedPurchase = remember(asset.purchaseValue, locale) {
        asset.purchaseValue?.let { formatCurrency(it, locale) }
    }
    val formattedAcquiredDate = remember(asset.acquiredAt, locale) {
        formatDateSkeleton(asset.acquiredDate(), "yMMMd", locale)
    }
    val formattedValuedDate = remember(asset.valuedAt, locale) {
        formatDateSkeleton(asset.valuedDate(), "yMMMd", locale)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.cardContentPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
        ) {
            Text(
                text = stringResource(R.string.asset_detail_details_title),
                style = MaterialTheme.typography.titleMediumEmphasized,
                color = MaterialTheme.colorScheme.onSurface,
            )

            DetailKeyValueRow(
                label = stringResource(R.string.asset_detail_category_label),
                value = stringResource(asset.category.labelRes()),
            )
            DetailKeyValueRow(
                label = stringResource(R.string.asset_detail_liquidity_label),
                value = stringResource(asset.liquidity.labelRes()),
            )
            DetailKeyValueRow(
                label = stringResource(R.string.asset_detail_cost_basis_label),
                value = formattedPurchase ?: stringResource(R.string.asset_detail_cost_basis_none),
                isNumeric = formattedPurchase != null,
            )
            DetailKeyValueRow(
                label = stringResource(R.string.asset_detail_acquired_label),
                value = formattedAcquiredDate,
                isNumeric = true,
            )
            DetailKeyValueRow(
                label = stringResource(R.string.asset_detail_last_updated_label),
                value = formattedValuedDate,
                isNumeric = true,
            )

            if (asset.note.isNotBlank()) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                )
                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    Text(
                        text = stringResource(R.string.asset_detail_note_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = asset.note,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = spacing.md),
                    verticalArrangement = Arrangement.spacedBy(spacing.xxs),
                ) {
                    Text(
                        text = stringResource(R.string.asset_form_net_worth_title),
                        style = MaterialTheme.typography.titleSmallEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.asset_form_net_worth_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = asset.includeInNetWorth,
                    onCheckedChange = onToggleIncludeInNetWorth,
                )
            }
        }
    }
}

@Composable
private fun DetailKeyValueRow(
    label: String,
    value: String,
    isNumeric: Boolean = false,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmallEmphasized.copy(
                fontFeatureSettings = if (isNumeric) "tnum" else null,
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun AssetValuationHistoryRow(
    item: AssetValuationHistoryItem,
    canDelete: Boolean,
    shapes: ListItemShapes,
    locale: Locale,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = ChremaThemeDefaults.spacing
    val extended = ChremaThemeDefaults.extendedColors
    val formattedValue = remember(item.valuation.value, locale) {
        formatCurrency(item.valuation.value, locale)
    }
    val formattedDate = remember(item.valuation.recordedAt, locale) {
        formatDateSkeleton(item.valuation.localDate(), "yMMMd", locale)
    }
    val formattedDelta = remember(item.deltaFromPrevious, locale) {
        item.deltaFromPrevious?.let { formatSignedCurrency(it, locale) }
    }
    val formattedPercent = remember(item.deltaPercent, locale) {
        item.deltaPercent?.let { formatSignedPercent(it, locale) }
    }

    val supportingLabel = when {
        item.valuation.note.isNotBlank() -> item.valuation.note
        item.isInitial -> stringResource(R.string.asset_detail_history_initial)
        else -> null
    }

    SegmentedListItem(
        onClick = {},
        enabled = false,
        shapes = shapes,
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        colors = ListItemDefaults.segmentedColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            disabledContentColor = MaterialTheme.colorScheme.onSurface,
            disabledSupportingContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            disabledLeadingContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            disabledTrailingContentColor = MaterialTheme.colorScheme.onSurface,
        ),
        contentPadding = if (canDelete) {
            spacing.listItemActionContentPadding
        } else {
            spacing.listItemContentPadding
        },
        supportingContent = supportingLabel?.let { label ->
            {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        trailingContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(spacing.xxs),
                ) {
                    Text(
                        text = formattedValue,
                        style = MaterialTheme.typography.titleSmallEmphasized.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                    if (formattedDelta != null) {
                        val isNegative = (item.deltaFromPrevious ?: BigDecimal.ZERO) < BigDecimal.ZERO
                        val deltaText = if (formattedPercent != null) {
                            "$formattedDelta ($formattedPercent)"
                        } else {
                            formattedDelta
                        }
                        Text(
                            text = deltaText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = if (isNegative) extended.expense else extended.income,
                            maxLines = 1,
                        )
                    }
                }

                if (canDelete) {
                    IconButton(
                        onClick = onDelete,
                        shapes = IconButtonDefaults.shapes(),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_delete),
                            contentDescription = stringResource(R.string.asset_detail_history_delete),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        },
    ) {
        Text(
            text = formattedDate,
            style = MaterialTheme.typography.titleSmallEmphasized.copy(
                fontFeatureSettings = "tnum",
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
