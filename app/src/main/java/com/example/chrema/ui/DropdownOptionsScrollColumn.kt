package com.example.chrema.ui

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.scrollableArea
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

private const val DEFAULT_MAX_VISIBLE_DROPDOWN_OPTIONS = 4
private const val OVERFLOW_PEEK_ITEM_FRACTION = 0.65f
private val DROPDOWN_EDGE_FADE_HEIGHT = 40.dp

private class DropdownScrollBounds(
    var maxScrollPx: Float = 0f,
    var viewportHeightPx: Float = 0f,
)

@Composable
fun DropdownOptionsScrollColumn(
    modifier: Modifier = Modifier,
    maxVisibleItems: Int = DEFAULT_MAX_VISIBLE_DROPDOWN_OPTIONS,
    content: @Composable () -> Unit,
) {
    val scrollBounds = remember { DropdownScrollBounds() }
    val scrollOffsetPx = remember { mutableFloatStateOf(0f) }
    val scrollableState = rememberScrollableState { delta ->
        val clampedCurrent = scrollOffsetPx.floatValue.coerceIn(0f, scrollBounds.maxScrollPx)
        val nextOffset = (clampedCurrent + delta).coerceIn(0f, scrollBounds.maxScrollPx)
        val consumed = nextOffset - clampedCurrent
        scrollOffsetPx.floatValue = nextOffset
        consumed
    }

    Layout(
        content = content,
        modifier = modifier
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithCache {
                val fadeHeightPx = DROPDOWN_EDGE_FADE_HEIGHT.toPx()
                    .coerceAtMost(size.height * 0.3f)
                val topBrush = Brush.verticalGradient(
                    0f to Color.Transparent,
                    0.45f to Color.Black.copy(alpha = 0.55f),
                    1f to Color.Black,
                    startY = 0f,
                    endY = fadeHeightPx,
                )
                val bottomBrush = Brush.verticalGradient(
                    0f to Color.Black,
                    0.55f to Color.Black.copy(alpha = 0.55f),
                    1f to Color.Transparent,
                    startY = size.height - fadeHeightPx,
                    endY = size.height,
                )

                onDrawWithContent {
                    drawContent()

                    val maxScroll = scrollBounds.maxScrollPx
                    if ((maxScroll > 0.5f) && (fadeHeightPx > 0f)) {
                        val currentOffset = scrollOffsetPx.floatValue.coerceIn(0f, maxScroll)
                        val topAlpha = (currentOffset / fadeHeightPx).coerceIn(0f, 1f)
                        val bottomAlpha = ((maxScroll - currentOffset) / fadeHeightPx)
                            .coerceIn(0f, 1f)

                        if (topAlpha > 0f) {
                            drawRect(
                                brush = topBrush,
                                topLeft = Offset.Zero,
                                size = Size(width = size.width, height = fadeHeightPx),
                                alpha = topAlpha,
                                blendMode = BlendMode.DstIn,
                            )
                        }

                        if (bottomAlpha > 0f) {
                            drawRect(
                                brush = bottomBrush,
                                topLeft = Offset(x = 0f, y = size.height - fadeHeightPx),
                                size = Size(width = size.width, height = fadeHeightPx),
                                alpha = bottomAlpha,
                                blendMode = BlendMode.DstIn,
                            )
                        }
                    }
                }
            }
            .scrollableArea(
                state = scrollableState,
                orientation = Orientation.Vertical,
            ),
    ) { measurables, constraints ->
        val itemConstraints = constraints.copy(
            minWidth = 0,
            minHeight = 0,
            maxHeight = Constraints.Infinity,
        )
        val placeables = measurables.map { it.measure(itemConstraints) }

        val width = (placeables.maxOfOrNull { it.width } ?: 0)
            .coerceIn(constraints.minWidth, constraints.maxWidth)

        val totalHeight = placeables.sumOf { it.height }
        val baseVisibleHeight = placeables.asSequence()
            .take(maxVisibleItems)
            .sumOf { it.height }
        val peekHeight = if (placeables.size > maxVisibleItems) {
            (placeables[maxVisibleItems].height * OVERFLOW_PEEK_ITEM_FRACTION).roundToInt()
        } else {
            0
        }
        val layoutHeight = (baseVisibleHeight + peekHeight)
            .coerceIn(constraints.minHeight, constraints.maxHeight)

        val nextMaxScroll = (totalHeight - layoutHeight).coerceAtLeast(0).toFloat()
        scrollBounds.maxScrollPx = nextMaxScroll
        scrollBounds.viewportHeightPx = layoutHeight.toFloat()

        layout(width = width, height = layoutHeight) {
            val clampedOffset = scrollOffsetPx.floatValue.coerceIn(0f, nextMaxScroll)
            var y = -clampedOffset.roundToInt()
            placeables.forEach { placeable ->
                placeable.placeRelative(x = 0, y = y)
                y += placeable.height
            }
        }
    }
}
