package com.amine.anvil.ui.prs

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.amine.anvil.data.db.E1rmPoint

/**
 * Estimated 1RM over time. Deliberately axis-free: the number that matters is
 * already shown as a headline above, and this is here to answer "is the line
 * going up" at a glance rather than to be read off precisely.
 */
@Composable
fun E1rmChart(
    points: List<E1rmPoint>,
    modifier: Modifier = Modifier,
) {
    if (points.size < 2) {
        Box(
            modifier = modifier.fillMaxWidth().height(160.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (points.isEmpty()) "No sets logged yet"
                else "One session so far - the line starts after the next one",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }

    val line = MaterialTheme.colorScheme.primary
    val fillTop = line.copy(alpha = 0.28f)
    val fillBottom = line.copy(alpha = 0f)
    val dot = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Canvas(modifier = modifier.fillMaxWidth().height(160.dp)) {
        val padding = 12f
        val w = size.width - padding * 2
        val h = size.height - padding * 2

        val minValue = points.minOf { it.e1rm }
        val maxValue = points.maxOf { it.e1rm }
        // A flat run of identical PRs would divide by zero, so give it headroom.
        val span = (maxValue - minValue).takeIf { it > 0.001 } ?: (maxValue * 0.1 + 1)
        val lower = minValue - span * 0.15
        val upper = maxValue + span * 0.15
        val range = (upper - lower).toFloat()

        val minTime = points.first().performedAt
        val maxTime = points.last().performedAt
        val timeSpan = (maxTime - minTime).coerceAtLeast(1L).toFloat()

        fun x(p: E1rmPoint) = padding + (p.performedAt - minTime) / timeSpan * w
        fun y(p: E1rmPoint) = padding + h - ((p.e1rm - lower).toFloat() / range) * h

        // Baseline so the fill has something to sit on visually.
        drawLine(
            color = gridColor,
            start = Offset(padding, padding + h),
            end = Offset(padding + w, padding + h),
            strokeWidth = 1f,
        )

        val stroke = Path().apply {
            moveTo(x(points.first()), y(points.first()))
            for (p in points.drop(1)) lineTo(x(p), y(p))
        }

        val fill = Path().apply {
            addPath(stroke)
            lineTo(x(points.last()), padding + h)
            lineTo(x(points.first()), padding + h)
            close()
        }

        drawPath(
            path = fill,
            brush = Brush.verticalGradient(
                colors = listOf(fillTop, fillBottom),
                startY = padding,
                endY = padding + h,
            ),
        )
        drawPath(path = stroke, color = line, style = Stroke(width = 5f))

        // Only the latest point gets a marker -- that is the one you care about.
        val last = points.last()
        drawCircle(color = dot, radius = 8f, center = Offset(x(last), y(last)))
    }
}
