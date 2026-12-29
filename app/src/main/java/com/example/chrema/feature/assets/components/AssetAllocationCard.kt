package com.example.chrema.feature.assets.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.chrema.R
import com.example.chrema.core.format.formatCurrency
import com.example.chrema.core.format.formatWholePercent
import com.example.chrema.data.local.entity.AssetCategory
import com.example.chrema.feature.assets.analytics.AssetCategoryAllocation
import com.example.chrema.ui.theme.ChremaThemeDefaults
import java.util.Locale

private val ALLOCATION_BAR_HEIGHT = 12.dp
private val ALLOCATION_SEGMENT_GAP = 4.dp
private val ALLOCATION_DOT_SIZE = 10.dp

@Composable
internal fun AssetAllocationCard(
    allocations: List<AssetCategoryAllocation>,
    selectedCategory: AssetCategory?,
    isValuesVisible: Boolean,
    locale: Locale,
    onSelectCategory: (AssetCategory?) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (allocations.isEmpty()) return
    val spacing = ChremaThemeDefaults.spacing
    val segmentColors = allocations.map { allocation ->
        assetCategoryPalette(allocation.category).accent
    }
    val hiddenText = stringResource(R.string.home_balance_hidden)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.cardContentPadding),
            verticalArrangement = Arrangement.spacedBy(spacing.cardContentGap),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.assets_allocation_title),
                        style = MaterialTheme.typography.titleMediumEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.assets_allocation_tap_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (selectedCategory != null) {
                    TextButton(
                        onClick = { onSelectCategory(null) },
                        shapes = ButtonDefaults.shapes(),
                        contentPadding = PaddingValues(
                            horizontal = spacing.compactButtonHorizontal,
                            vertical = spacing.xs,
                        ),
                    ) {
                        Text(
                            text = stringResource(R.string.assets_allocation_clear_filter),
                            style = MaterialTheme.typography.labelLargeEmphasized,
                        )
                    }
                }
            }

            AllocationSegmentedBar(
                allocations = allocations,
                colors = segmentColors,
                selectedCategory = selectedCategory,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(ALLOCATION_BAR_HEIGHT),
            )

            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                allocations.forEachIndexed { index, allocation ->
                    val isSelected = selectedCategory == allocation.category
                    val isDimmed = (selectedCategory != null) && !isSelected
                    val rowContainerColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
                        } else {
                            Color.Transparent
                        },
                        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                        label = "allocationRowContainer",
                    )
                    val formattedValue = remember(allocation.totalValue, locale) {
                        formatCurrency(allocation.totalValue, locale)
                    }
                    val formattedPercent = remember(allocation.shareFraction, locale) {
                        formatWholePercent(allocation.shareFraction, locale)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .background(rowContainerColor)
                            .clickable(
                                role = Role.Button,
                                onClick = {
                                    onSelectCategory(
                                        if (isSelected) null else allocation.category,
                                    )
                                },
                            )
                            .padding(
                                horizontal = spacing.sm,
                                vertical = spacing.compactGap,
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(ALLOCATION_DOT_SIZE)
                                .clip(CircleShape)
                                .background(
                                    segmentColors[index].copy(alpha = if (isDimmed) 0.35f else 1f),
                                ),
                        )

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(allocation.category.labelRes()),
                                style = if (isSelected) {
                                    MaterialTheme.typography.titleSmallEmphasized
                                } else {
                                    MaterialTheme.typography.titleSmall
                                },
                                color = MaterialTheme.colorScheme.onSurface.copy(
                                    alpha = if (isDimmed) 0.55f else 1f,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = pluralStringResource(
                                    R.plurals.assets_allocation_item_count,
                                    allocation.assetCount,
                                    allocation.assetCount,
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFeatureSettings = "tnum",
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                    alpha = if (isDimmed) 0.55f else 1f,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (isValuesVisible) formattedValue else hiddenText,
                                style = MaterialTheme.typography.titleSmallEmphasized.copy(
                                    fontFeatureSettings = "tnum",
                                ),
                                color = MaterialTheme.colorScheme.onSurface.copy(
                                    alpha = if (isDimmed) 0.55f else 1f,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = formattedPercent,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFeatureSettings = "tnum",
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                    alpha = if (isDimmed) 0.55f else 1f,
                                ),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AllocationSegmentedBar(
    allocations: List<AssetCategoryAllocation>,
    colors: List<Color>,
    selectedCategory: AssetCategory?,
    trackColor: Color,
    modifier: Modifier = Modifier,
) {
    Spacer(
        modifier = modifier.drawWithCache {
            val corner = CornerRadius(size.height / 2f, size.height / 2f)
            val gapPx = ALLOCATION_SEGMENT_GAP.toPx()
            val minSegmentPx = size.height
            val positiveIndices = allocations.indices.filter { allocations[it].shareFraction > 0f }
            val totalGapPx = if (positiveIndices.size > 1) {
                gapPx * (positiveIndices.size - 1)
            } else {
                0f
            }
            val availableWidth = (size.width - totalGapPx).coerceAtLeast(0f)

            val rawWidths = FloatArray(positiveIndices.size) { i ->
                (allocations[positiveIndices[i]].shareFraction * availableWidth)
                    .coerceAtLeast(minSegmentPx)
            }
            val sumRaw = rawWidths.sum().coerceAtLeast(1f)
            val scale = if (sumRaw > availableWidth && availableWidth > 0f) {
                availableWidth / sumRaw
            } else {
                1f
            }

            onDrawBehind {
                drawRoundRect(
                    color = trackColor,
                    cornerRadius = corner,
                )

                var cursorX = 0f
                for (i in positiveIndices.indices) {
                    val idx = positiveIndices[i]
                    val segWidth = (rawWidths[i] * scale).coerceAtLeast(2f)
                    val category = allocations[idx].category
                    val alpha = if ((selectedCategory != null) && (selectedCategory != category)) {
                        0.28f
                    } else {
                        1f
                    }
                    drawRoundRect(
                        color = colors[idx].copy(alpha = alpha),
                        topLeft = Offset(x = cursorX, y = 0f),
                        size = Size(width = segWidth, height = size.height),
                        cornerRadius = corner,
                    )
                    cursorX += segWidth + gapPx
                }
            }
        },
    )
}
