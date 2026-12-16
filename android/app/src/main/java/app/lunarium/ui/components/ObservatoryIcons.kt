package app.lunarium.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp

/**
 * Refined monochrome Canvas observatory icons (no Material Icons dependency).
 */
@Composable
fun BigDipperIcon(
    color: Color,
    modifier: Modifier = Modifier.size(20.dp),
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stars = listOf(
            Offset(0.11f * w, 0.36f * h), // Alkaid
            Offset(0.26f * w, 0.27f * h), // Mizar
            Offset(0.41f * w, 0.36f * h), // Alioth
            Offset(0.55f * w, 0.44f * h), // Megrez
            Offset(0.59f * w, 0.72f * h), // Phecda
            Offset(0.84f * w, 0.74f * h), // Merak
            Offset(0.89f * w, 0.40f * h), // Dubhe
        )
        val lineColor = color.copy(alpha = 0.58f)
        val lineStroke = 1.05.dp.toPx()
        val edges = listOf(0 to 1, 1 to 2, 2 to 3, 3 to 4, 4 to 5, 5 to 6, 6 to 3)
        for ((a, b) in edges) {
            drawLine(lineColor, stars[a], stars[b], strokeWidth = lineStroke, cap = StrokeCap.Round)
        }
        stars.forEachIndexed { idx, pt ->
            val coreR = if (idx == 0 || idx == 2 || idx == 6) 1.55.dp.toPx() else 1.25.dp.toPx()
            drawCircle(color.copy(alpha = 0.24f), radius = coreR * 1.9f, center = pt)
            drawCircle(color, radius = coreR, center = pt)
        }
    }
}

@Composable
fun TelescopeIcon(
    color: Color,
    modifier: Modifier = Modifier.size(20.dp),
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = 1.35.dp.toPx()
        val thinStroke = 1.05.dp.toPx()

        // Tripod legs from mount pivot
        val pivot = Offset(0.47f * w, 0.53f * h)
        drawLine(color.copy(alpha = 0.80f), pivot, Offset(0.25f * w, 0.88f * h), stroke, StrokeCap.Round)
        drawLine(color.copy(alpha = 0.80f), pivot, Offset(0.69f * w, 0.88f * h), stroke, StrokeCap.Round)
        drawLine(color.copy(alpha = 0.50f), pivot, Offset(0.47f * w, 0.83f * h), thinStroke, StrokeCap.Round)

        // Refractor barrel angled skyward (-34 deg)
        val tubePath = Path().apply {
            moveTo(0.23f * w, 0.62f * h)
            lineTo(0.73f * w, 0.25f * h)
            lineTo(0.81f * w, 0.35f * h)
            lineTo(0.29f * w, 0.70f * h)
            close()
        }
        drawPath(tubePath, color = color.copy(alpha = 0.14f))
        drawPath(
            tubePath,
            color = color,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )

        // Objective dew-shield rim & eyepiece
        drawLine(color, Offset(0.74f * w, 0.22f * h), Offset(0.84f * w, 0.35f * h), stroke * 1.15f, StrokeCap.Round)
        drawLine(color.copy(alpha = 0.85f), Offset(0.25f * w, 0.66f * h), Offset(0.16f * w, 0.72f * h), stroke, StrokeCap.Round)
        drawCircle(color, radius = 1.5.dp.toPx(), center = pivot)
    }
}

@Composable
fun MoonDanceOrbitalIcon(
    color: Color,
    modifier: Modifier = Modifier.size(20.dp),
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val orbitW = w * 0.84f
        val orbitH = h * 0.42f
        val topLeft = Offset(cx - orbitW / 2f, cy - orbitH / 2f)
        val orbitSize = Size(orbitW, orbitH)

        rotate(degrees = -26f, pivot = Offset(cx, cy)) {
            // Subtle secondary motion arc
            drawArc(
                color = color.copy(alpha = 0.34f),
                startAngle = 155f,
                sweepAngle = 125f,
                useCenter = false,
                topLeft = Offset(topLeft.x - 1.5.dp.toPx(), topLeft.y - 1.5.dp.toPx()),
                size = Size(orbitW + 3.dp.toPx(), orbitH + 3.dp.toPx()),
                style = Stroke(width = 0.9.dp.toPx(), cap = StrokeCap.Round),
            )
            // Slender elliptical orbit ring
            drawOval(
                color = color.copy(alpha = 0.68f),
                topLeft = topLeft,
                size = orbitSize,
                style = Stroke(width = 1.15.dp.toPx()),
            )
            // Central focal point (Earth)
            drawCircle(color = color.copy(alpha = 0.45f), radius = 1.35.dp.toPx(), center = Offset(cx, cy))
            // Luminous Moon disk on upper-right side of orbit
            val moonPos = Offset(cx + orbitW * 0.36f, cy - orbitH * 0.34f)
            drawCircle(color = color.copy(alpha = 0.26f), radius = 4.2.dp.toPx(), center = moonPos)
            drawCircle(color = color, radius = 2.4.dp.toPx(), center = moonPos)
        }
    }
}
