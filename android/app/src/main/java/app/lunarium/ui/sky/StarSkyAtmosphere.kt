package app.lunarium.ui.sky

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.sin

private data class NebulaVeil(
    val xFrac: Float,
    val yFrac: Float,
    val rxFrac: Float,
    val ryFrac: Float,
    val rotDeg: Float,
    val parallaxDp: Float,
    val tiltScale: Float,
    val color: Color,
    val peakAlpha: Float,
)

private data class BeaconStar(
    val xFrac: Float,
    val yFrac: Float,
    val coreDp: Float,
    val haloDp: Float,
    val glintDp: Float,
    val color: Color,
    val baseAlpha: Float,
    val phase: Float,
    val speed: Float,
    val parallaxDp: Float,
)

private val VELVET_GRADIENT_STOPS = arrayOf(
    0.00f to Color(0xFF020307),
    0.58f to Color(0xFF03050C),
    1.00f to Color(0xFF04060D),
)

private val SAPPHIRE_GRADIENT_STOPS = arrayOf(
    0.00f to Color(0xFF030612),
    0.58f to Color(0xFF060B1E),
    1.00f to Color(0xFF0B1126),
)

private val VELVET_DUST_VEILS = listOf(
    NebulaVeil(0.28f, 0.24f, 0.62f, 0.30f, -24f, 14f, 0.85f, Color(0xFFB8B6BE), 0.036f),
    NebulaVeil(0.76f, 0.44f, 0.56f, 0.28f, 19f, 18f, 1.00f, Color(0xFFBAC4D6), 0.032f),
    NebulaVeil(0.48f, 0.78f, 0.64f, 0.24f, -11f, 22f, 1.15f, Color(0xFFAEBBD4), 0.026f),
)

private val SAPPHIRE_NEBULA_VEILS = listOf(
    NebulaVeil(0.28f, 0.24f, 0.62f, 0.30f, -24f, 14f, 0.85f, Color(0xFF1A4F70), 0.135f),
    NebulaVeil(0.76f, 0.44f, 0.56f, 0.28f, 19f, 18f, 1.00f, Color(0xFF14355C), 0.115f),
    NebulaVeil(0.48f, 0.78f, 0.64f, 0.24f, -11f, 22f, 1.15f, Color(0xFF102A4A), 0.090f),
)

private val BEACON_STARS = listOf(
    BeaconStar(0.14f, 0.16f, 1.85f, 11.5f, 8.5f, Color(0xFFDCE8FF), 0.84f, 0.4f, 0.48f, 24f),
    BeaconStar(0.81f, 0.14f, 1.75f, 10.5f, 7.5f, Color(0xFFFFE3B0), 0.80f, 1.7f, 0.38f, 28f),
    BeaconStar(0.36f, 0.29f, 1.50f, 8.5f, 6.2f, Color(0xFFECEFF8), 0.74f, 2.9f, 0.55f, 20f),
    BeaconStar(0.67f, 0.33f, 1.65f, 9.8f, 7.0f, Color(0xFFFFCCA8), 0.76f, 4.1f, 0.44f, 26f),
    BeaconStar(0.19f, 0.54f, 1.55f, 9.0f, 6.5f, Color(0xFFDCE8FF), 0.75f, 5.2f, 0.41f, 30f),
    BeaconStar(0.88f, 0.57f, 1.80f, 11.0f, 8.0f, Color(0xFFECEFF8), 0.82f, 0.9f, 0.46f, 25f),
    BeaconStar(0.44f, 0.71f, 1.60f, 9.5f, 6.8f, Color(0xFFFFE3B0), 0.73f, 3.5f, 0.51f, 32f),
    BeaconStar(0.73f, 0.82f, 1.48f, 8.2f, 6.0f, Color(0xFFFFCCA8), 0.70f, 2.2f, 0.43f, 22f),
)

fun DrawScope.drawExpressiveSkyBackdrop(
    parallaxX: Float,
    tilt: SkyTiltOffset,
    timeSec: Float,
    reducedMotion: Boolean,
    blueSpaceBackdrop: Boolean = false,
) {
    val stops = if (blueSpaceBackdrop) SAPPHIRE_GRADIENT_STOPS else VELVET_GRADIENT_STOPS
    val veils = if (blueSpaceBackdrop) SAPPHIRE_NEBULA_VEILS else VELVET_DUST_VEILS
    drawRect(
        brush = Brush.verticalGradient(
            colorStops = stops,
            startY = 0f,
            endY = size.height,
        ),
    )

    val tiltXPx = tilt.x * 16.dp.toPx()
    val tiltYPx = tilt.y * 12.dp.toPx()
    for (veil in veils) {
        val drift = if (reducedMotion) 0f else sin(timeSec * 0.18f + veil.rotDeg) * 6.dp.toPx()
        val cx = size.width * veil.xFrac - parallaxX * veil.parallaxDp * density + tiltXPx * veil.tiltScale + drift
        val cy = size.height * veil.yFrac - parallaxX * veil.parallaxDp * 0.24f * density + tiltYPx * veil.tiltScale
        val rx = max(1f, size.width * veil.rxFrac)
        val ry = max(1f, size.height * veil.ryFrac)
        withTransform({
            translate(cx, cy)
            rotate(veil.rotDeg, pivot = Offset.Zero)
            scale(scaleX = rx / ry, scaleY = 1f, pivot = Offset.Zero)
        }) {
            drawCircle(
                brush = Brush.radialGradient(
                    0.00f to veil.color.copy(alpha = veil.peakAlpha),
                    0.42f to veil.color.copy(alpha = veil.peakAlpha * 0.46f),
                    0.78f to veil.color.copy(alpha = veil.peakAlpha * 0.12f),
                    1.00f to Color.Transparent,
                    center = Offset.Zero,
                    radius = ry,
                ),
                radius = ry,
                center = Offset.Zero,
            )
        }
    }

    val beaconMargin = 28.dp.toPx()
    val wrapW = size.width + beaconMargin * 2f
    val wrapH = size.height + beaconMargin * 2f
    val beaconTiltX = tilt.x * 11.dp.toPx()
    val beaconTiltY = tilt.y * 8.dp.toPx()

    for (star in BEACON_STARS) {
        val rawX = size.width * star.xFrac - parallaxX * star.parallaxDp * density + beaconTiltX + beaconMargin
        val rawY = size.height * star.yFrac - parallaxX * star.parallaxDp * 0.24f * density + beaconTiltY + beaconMargin
        val x = ((rawX % wrapW) + wrapW) % wrapW - beaconMargin
        val y = ((rawY % wrapH) + wrapH) % wrapH - beaconMargin

        val wave = if (reducedMotion) 1f else 0.85f + 0.15f * sin(timeSec * star.speed + star.phase)
        val alpha = (star.baseAlpha * wave).coerceIn(0.28f, 1f)
        val pos = Offset(x, y)
        val haloR = star.haloDp.dp.toPx() * (0.90f + 0.18f * wave)
        val glintArm = star.glintDp.dp.toPx() * (0.85f + 0.28f * wave)
        val coreR = star.coreDp.dp.toPx() * (0.92f + 0.12f * wave)

        drawCircle(
            brush = Brush.radialGradient(
                0.00f to star.color.copy(alpha = alpha * 0.34f),
                0.45f to star.color.copy(alpha = alpha * 0.11f),
                1.00f to Color.Transparent,
                center = pos,
                radius = haloR,
            ),
            radius = haloR,
            center = pos,
        )
        drawBeaconGlint(pos, star.color, alpha * 0.62f, glintArm, max(1f, 0.75f * density))
        drawCircle(star.color.copy(alpha = alpha), coreR, pos)
        drawCircle(Color.White.copy(alpha = alpha * 0.72f), coreR * 0.48f, pos)
    }
}

private fun DrawScope.drawBeaconGlint(
    center: Offset,
    color: Color,
    alpha: Float,
    armPx: Float,
    strokePx: Float,
) {
    val stops = listOf(Color.Transparent, color.copy(alpha = alpha), Color.Transparent)
    val hA = Offset(center.x - armPx, center.y)
    val hB = Offset(center.x + armPx, center.y)
    drawLine(Brush.linearGradient(stops, hA, hB), hA, hB, strokePx, StrokeCap.Round)
    val vA = Offset(center.x, center.y - armPx)
    val vB = Offset(center.x, center.y + armPx)
    drawLine(Brush.linearGradient(stops, vA, vB), vA, vB, strokePx, StrokeCap.Round)
}
