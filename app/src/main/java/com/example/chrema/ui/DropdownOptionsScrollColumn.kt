package com.example.chrema.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.scrollableArea
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.chrema.ui.theme.ChremaThemeDefaults
import kotlin.math.roundToInt

private const val DEFAULT_MAX_VISIBLE_DROPDOWN_OPTIONS = 4
private val DROPDOWN_SCROLLBAR_WIDTH = 4.dp
private val DROPDOWN_SCROLLBAR_MIN_THUMB_HEIGHT = 24.dp
private val DROPDOWN_EDGE_FADE_HEIGHT = 20.dp

private class DropdownScrollBounds(
    var maxScrollPx: Float = 0f,
    var totalHeightPx: Float = 0f,
    var viewportHeightPx: Float = 0f,
)

@Composable
fun DropdownOptionsScrollColumn(
    modifier: Modifier = Modifier,
    maxVisibleItems: Int = DEFAULT_MAX_VISIBLE_DROPDOWN_OPTIONS,
    content: @Composable () -> Unit,
) {
    val spacing = ChremaThemeDefaults.spacing
    val scrollbarEndInset = spacing.xs
    val scrollbarVerticalInset = spacing.md
    val scrollbarGutter = scrollbarEndInset + DROPDOWN_SCROLLBAR_WIDTH + spacing.xxs
    val scrollBounds = remember { DropdownScrollBounds() }
    var scrollOffsetPx by remember { mutableFloatStateOf(0f) }
    val scrollableState = rememberScrollableState { delta ->
        val nextOffset = (scrollOffsetPx + delta).coerceIn(0f, scrollBounds.maxScrollPx)
        val consumed = nextOffset - scrollOffsetPx
        scrollOffsetPx = nextOffset
        consumed
    }

    val fadeColor = MenuDefaults.groupStandardContainerColor
    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val thumbColor by animateColorAsState(
        targetValue = if (scrollableState.isScrollInProgress) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
        },
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "dropdownScrollbarThumbColor",
    )

    Layout(
        content = content,
        modifier = modifier
            .scrollableArea(
                state = scrollableState,
                orientation = Orientation.Vertical,
            )
            .drawWithContent {
                drawContent()

                val maxScroll = scrollBounds.maxScrollPx
                val totalHeight = scrollBounds.totalHeightPx
                val viewportHeight = scrollBounds.viewportHeightPx
                if ((maxScroll > 0.5f) && (totalHeight > 0f) && (viewportHeight > 0f)) {
                    val fadeHeightPx = DROPDOWN_EDGE_FADE_HEIGHT.toPx()
                        .coerceAtMost(viewportHeight * 0.25f)
                    val topAlpha = (scrollOffsetPx / fadeHeightPx).coerceIn(0f, 1f)
                    val bottomAlpha = ((maxScroll - scrollOffsetPx) / fadeHeightPx)
                        .coerceIn(0f, 1f)

                    if (topAlpha > 0f) {
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(fadeColor.copy(alpha = topAlpha), Color.Transparent),
                                startY = 0f,
                                endY = fadeHeightPx,
                            ),
                            topLeft = Offset.Zero,
                            size = Size(width = size.width, height = fadeHeightPx),
                        )
                    }

                    if (bottomAlpha > 0f) {
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    fadeColor.copy(alpha = bottomAlpha),
                                ),
                                startY = size.height - fadeHeightPx,
                                endY = size.height,
                            ),
                            topLeft = Offset(x = 0f, y = size.height - fadeHeightPx),
                            size = Size(width = size.width, height = fadeHeightPx),
                        )
                    }

                    val scrollbarWidth = DROPDOWN_SCROLLBAR_WIDTH.toPx()
                    val endInset = scrollbarEndInset.toPx()
                    val verticalInset = scrollbarVerticalInset.toPx()
                    val trackHeight = (size.height - (verticalInset * 2f)).coerceAtLeast(0f)
                    if (trackHeight > 0f) {
                        val trackX = if (layoutDirection == LayoutDirection.Ltr) {
                            size.width - endInset - scrollbarWidth
                        } else {
                            endInset
                        }
                        val cornerRadius = CornerRadius(scrollbarWidth / 2f, scrollbarWidth / 2f)

                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset(x = trackX, y = verticalInset),
                            size = Size(width = scrollbarWidth, height = trackHeight),
                            cornerRadius = cornerRadius,
                        )

                        val minThumbHeight = DROPDOWN_SCROLLBAR_MIN_THUMB_HEIGHT.toPx()
                            .coerceAtMost(trackHeight)
                        val thumbHeight = ((viewportHeight / totalHeight) * trackHeight)
                            .coerceIn(minThumbHeight, trackHeight)
                        val scrollFraction = (scrollOffsetPx / maxScroll).coerceIn(0f, 1f)
                        val thumbY = verticalInset + ((trackHeight - thumbHeight) * scrollFraction)

                        drawRoundRect(
                            color = thumbColor,
                            topLeft = Offset(x = trackX, y = thumbY),
                            size = Size(width = scrollbarWidth, height = thumbHeight),
                            cornerRadius = cornerRadius,
                        )
                    }
                }
            },
    ) { measurables, constraints ->
        val hasOverflow = measurables.size > maxVisibleItems
        val scrollbarGutterPx = if (hasOverflow) scrollbarGutter.roundToPx() else 0
        val contentMaxWidth = if (constraints.hasBoundedWidth) {
            (constraints.maxWidth - scrollbarGutterPx).coerceAtLeast(0)
        } else {
            constraints.maxWidth
        }
        val itemConstraints = constraints.copy(
            minWidth = 0,
            maxWidth = contentMaxWidth,
            minHeight = 0,
            maxHeight = Constraints.Infinity,
        )
        val placeables = measurables.map { it.measure(itemConstraints) }

        val width = ((placeables.maxOfOrNull { it.width } ?: 0) + scrollbarGutterPx)
            .coerceIn(constraints.minWidth, constraints.maxWidth)

        val totalHeight = placeables.sumOf { it.height }
        val visibleHeight = placeables.asSequence()
            .take(maxVisibleItems)
            .sumOf { it.height }
        val layoutHeight = visibleHeight.coerceIn(constraints.minHeight, constraints.maxHeight)

        val nextMaxScroll = (totalHeight - layoutHeight).coerceAtLeast(0).toFloat()
        scrollBounds.maxScrollPx = nextMaxScroll
        scrollBounds.totalHeightPx = totalHeight.toFloat()
        scrollBounds.viewportHeightPx = layoutHeight.toFloat()
        Snapshot.withoutReadObservation {
            if (scrollOffsetPx > nextMaxScroll) {
                scrollOffsetPx = nextMaxScroll
            }
        }

        layout(width = width, height = layoutHeight) {
            var y = -scrollOffsetPx.roundToInt()
            placeables.forEach { placeable ->
                placeable.placeRelative(x = 0, y = y)
                y += placeable.height
            }
        }
    }
}
