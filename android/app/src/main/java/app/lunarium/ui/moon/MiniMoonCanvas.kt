package app.lunarium.ui.moon

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private val MARIA_ELLIPSES = arrayOf(
    floatArrayOf(-30f, -38f, 20f, 16f),
    floatArrayOf(8f, -50f, 14f, 11f),
    floatArrayOf(30f, -20f, 17f, 14f),
    floatArrayOf(-12f, -8f, 13f, 10f),
    floatArrayOf(40f, 22f, 12f, 10f),
    floatArrayOf(-40f, 18f, 11f, 9f),
    floatArrayOf(-5f, 40f, 16f, 12f),
    floatArrayOf(22f, 52f, 9f, 7f),
)

private val CRATER_RINGS = arrayOf(
    floatArrayOf(-55f, -5f, 4f),
    floatArrayOf(50f, -48f, 3f),
    floatArrayOf(-20f, 62f, 3.5f),
    floatArrayOf(62f, 5f, 2.5f),
)

@Composable
fun MiniMoonCanvas(
    phase: Double,
    illum: Double,
    modifier: Modifier = Modifier,
    size: Dp = 30.dp,
    popProgress: Float = 0f,
) {
    val pulse = if (popProgress > 0f) sin(PI * popProgress.coerceIn(0f, 1f)).toFloat() else 0f
    val scale = 1f + 0.15f * pulse

    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer { scaleX = scale; scaleY = scale },
    ) {
        if (this.size.minDimension <= 0f) return@Canvas
        val factor = this.size.minDimension / 220f
        val cx = 110f
        val cy = 110f
        val r = 100f
        val clip = Path().apply { addOval(Rect(cx - r, cy - r, cx + r, cy + r)) }
        val litBrush = Brush.radialGradient(
            0f to Color(0xFFF6F1DF),
            0.70f to Color(0xFFDED6BD),
            1f to Color(0xFFB9B097),
            center = Offset(90f, 80f),
            radius = 150f,
        )

        withTransform({ scale(factor, factor, pivot = Offset.Zero) }) {
            if (pulse > 0.01f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFF0E6BE).copy(alpha = 0.42f * pulse), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = 122f,
                    ),
                    radius = 122f,
                    center = Offset(cx, cy),
                )
            }
            drawCircle(Color(0xFF171C2C), radius = r, center = Offset(cx, cy))

            clipPath(clip) {
                if (illum >= 0.995) {
                    drawCircle(brush = litBrush, radius = r, center = Offset(cx, cy))
                } else if (illum > 0.004) {
                    val waxing = ((phase % 1.0) + 1.0) % 1.0 < 0.5
                    val rx = abs(r * (1.0 - 2.0 * illum)).toFloat()
                    val gibbous = illum > 0.5
                    val limbSweep = if (waxing) 180f else -180f
                    val termSweep = if (if (waxing) gibbous else !gibbous) 180f else -180f
                    val path = Path().apply {
                        moveTo(cx, cy - r)
                        arcTo(Rect(cx - r, cy - r, cx + r, cy + r), -90f, limbSweep, false)
                        if (rx < 0.35f) {
                            lineTo(cx, cy - r)
                        } else {
                            arcTo(Rect(cx - rx, cy - r, cx + rx, cy + r), 90f, termSweep, false)
                        }
                        close()
                    }
                    drawPath(path, brush = litBrush)
                }

                val mariaColor = Color(0x295A5546)
                for (m in MARIA_ELLIPSES) {
                    drawOval(
                        color = mariaColor,
                        topLeft = Offset(cx + m[0] - m[2], cy + m[1] - m[3]),
                        size = Size(m[2] * 2f, m[3] * 2f),
                    )
                }
                val craterColor = Color(0x38504B3C)
                for (c in CRATER_RINGS) {
                    drawCircle(
                        color = craterColor,
                        radius = c[2],
                        center = Offset(cx + c[0], cy + c[1]),
                        style = Stroke(width = 1.2f),
                    )
                }
            }

            drawCircle(
                color = Color(0x2EA0AAC8),
                radius = r - 0.5f,
                center = Offset(cx, cy),
                style = Stroke(width = 1f),
            )
        }
    }
}
