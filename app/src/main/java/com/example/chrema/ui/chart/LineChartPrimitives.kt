package com.example.chrema.ui.chart

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import kotlin.math.roundToInt

@Immutable
data class ChartAxisTick(
    val index: Int,
    val label: String,
)

/**
 * Builds a Fritsch–Carlson monotone cubic spline directly into [targetPath] using primitive
 * coordinate arrays to avoid boxed [Offset] allocations.
 */
fun populateMonotoneCubicPath(
    xs: FloatArray,
    ys: FloatArray,
    pointCount: Int,
    targetPath: Path,
): Path {
    targetPath.rewind()
    if (pointCount <= 0) return targetPath
    targetPath.moveTo(xs[0], ys[0])
    if (pointCount == 1) return targetPath
    if (pointCount == 2) {
        targetPath.lineTo(xs[1], ys[1])
        return targetPath
    }

    val segments = pointCount - 1
    val dx = FloatArray(segments) { i -> xs[i + 1] - xs[i] }
    val slopes = FloatArray(segments) { i ->
        if (dx[i] == 0f) 0f else (ys[i + 1] - ys[i]) / dx[i]
    }
    val tangents = FloatArray(pointCount)
    tangents[0] = slopes[0]
    tangents[pointCount - 1] = slopes[segments - 1]

    for (i in 1 until segments) {
        val prevSlope = slopes[i - 1]
        val nextSlope = slopes[i]
        tangents[i] = if ((prevSlope * nextSlope) <= 0f) {
            0f
        } else {
            val w1 = (2f * dx[i]) + dx[i - 1]
            val w2 = dx[i] + (2f * dx[i - 1])
            (w1 + w2) / ((w1 / prevSlope) + (w2 / nextSlope))
        }
    }

    for (i in 0 until segments) {
        val stepX = dx[i] / 3f
        val x0 = xs[i]
        val y0 = ys[i]
        val x1 = xs[i + 1]
        val y1 = ys[i + 1]
        targetPath.cubicTo(
            x1 = x0 + stepX,
            y1 = y0 + (tangents[i] * stepX),
            x2 = x1 - stepX,
            y2 = y1 - (tangents[i + 1] * stepX),
            x3 = x1,
            y3 = y1,
        )
    }
    return targetPath
}

fun DrawScope.drawCachedSeriesWithFill(
    linePath: Path,
    fillPath: Path,
    fillBrush: Brush,
    lineColor: Color,
    stroke: Stroke,
    alpha: Float = 1f,
) {
    drawPath(
        path = fillPath,
        brush = fillBrush,
        alpha = alpha,
    )
    drawPath(
        path = linePath,
        color = lineColor,
        style = stroke,
        alpha = alpha,
    )
}

fun DrawScope.drawCachedPinnedLabel(
    layoutResult: TextLayoutResult,
    backdropColor: Color,
    x: Float,
    anchorY: Float,
    backdropPadX: Float,
    backdropPadY: Float,
    cornerRadiusPx: Float,
    backdropAlpha: Float = 0.92f,
    alpha: Float = 1f,
) {
    if (alpha <= 0.001f) return
    val textWidth = layoutResult.size.width.toFloat()
    val textHeight = layoutResult.size.height.toFloat()
    val maxX = (size.width - textWidth).coerceAtLeast(0f)
    val clampedX = x.coerceIn(0f, maxX)
    val y = (anchorY - textHeight).coerceIn(0f, (size.height - textHeight).coerceAtLeast(0f))
    drawRoundRect(
        color = backdropColor.copy(alpha = backdropAlpha * alpha),
        topLeft = Offset(x = clampedX - backdropPadX, y = y - backdropPadY),
        size = Size(
            width = textWidth + (2f * backdropPadX),
            height = textHeight + (2f * backdropPadY),
        ),
        cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
    )
    drawText(
        textLayoutResult = layoutResult,
        topLeft = Offset(x = clampedX, y = y),
        alpha = alpha,
    )
}

fun selectUniformAxisIndices(
    pointCount: Int,
    maxLabels: Int,
): List<Int> {
    if ((pointCount <= 0) || (maxLabels <= 0)) return emptyList()
    if (pointCount == 1) return listOf(0)
    if (pointCount <= maxLabels) return List(pointCount) { it }

    val count = maxLabels.coerceAtLeast(2)
    val lastIndex = pointCount - 1
    return (0 until count)
        .asSequence()
        .map { step -> ((step.toFloat() / (count - 1)) * lastIndex).roundToInt() }
        .distinct()
        .toList()
}
