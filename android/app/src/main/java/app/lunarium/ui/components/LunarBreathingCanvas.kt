package app.lunarium.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import app.lunarium.domain.astronomy.BreathFrame
import app.lunarium.domain.astronomy.BreathPhaseKind
import app.lunarium.domain.astronomy.BreathingProtocol
import app.lunarium.domain.astronomy.BreathingVisualTheme
import app.lunarium.ui.theme.LunariumColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class HoldMote(
    val angleDeg: Float,
    val radiusMul: Float,
    val sizeDp: Float,
    val driftDeg: Float,
    val phase: Float,
)

private val HOLD_MOTES = List(14) { i ->
    HoldMote(i * (360f / 14f), 0.86f + (i % 3) * 0.14f, 1.2f + (i % 3) * 0.55f, if (i % 2 == 0) 14f else -11f, i * 0.85f)
}

/**
 * Breathing studio canvas with deep starry sky, live current Moon phase core,
 * 3 visual themes (Lunar Lotus, Star Pollen, Tidal Orbits), top-off shimmer, and 4-quarter rim beam.
 */
@Composable
fun LunarBreathingCanvas(
    protocol: BreathingProtocol,
    frame: BreathFrame,
    isRunning: Boolean,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
    theme: BreathingVisualTheme = BreathingVisualTheme.LUNAR_LOTUS,
    moonBitmap: ImageBitmap? = null,
    moonPhase: Double = 0.5,
    moonIllum: Double = 1.0,
) {
    val ultraDim = protocol.ultraDimOled
    val stars = remember { BREATHING_SKY_STARS }
    val rawLevel = frame.breathLevel.coerceIn(0f, 1f)
    val level = if (reducedMotion) lerp(0.22f, 0.80f, rawLevel) else rawLevel

    Canvas(modifier = modifier.fillMaxSize()) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val minDim = size.minDimension
        if (minDim <= 0f) return@Canvas

        drawBreathingNightSky(center, minDim, ultraDim, stars, frame, level, isRunning, reducedMotion)

        val orbitR = minDim * lerp(0.066f, 0.166f, level)
        val petalR = minDim * lerp(0.116f, 0.172f, level)
        val outerExtent = orbitR + petalR
        val coreR = minDim * lerp(0.096f, 0.138f, level)

        when (theme) {
            BreathingVisualTheme.LUNAR_LOTUS ->
                drawLunarLotusTheme(center, orbitR, petalR, outerExtent, level, ultraDim, reducedMotion)
            BreathingVisualTheme.STAR_POLLEN ->
                drawStarPollenTheme(center, coreR, outerExtent, level, ultraDim, reducedMotion, frame, isRunning)
            BreathingVisualTheme.TIDAL_ORBITS ->
                drawTidalOrbitsTheme(center, coreR, outerExtent, level, ultraDim, reducedMotion, frame, isRunning)
        }

        drawLiveLunarCore(center, coreR, level, ultraDim, moonBitmap, moonPhase, moonIllum)

        if (isRunning && frame.kind == BreathPhaseKind.INHALE_TOP_UP) {
            drawTopUpShimmerRing(center, outerExtent, frame.segmentFraction, ultraDim)
        }
        if (isRunning && (frame.kind == BreathPhaseKind.HOLD_FULL || frame.kind == BreathPhaseKind.HOLD_EMPTY)) {
            drawHoldStardustMotes(center, outerExtent, frame, ultraDim, reducedMotion)
        }
        if (protocol.quarterBeam) {
            drawQuarterRimBeam(center, minDim * 0.368f, frame.segmentIndex, frame.segmentFraction, isRunning, ultraDim)
        }
    }
}

private fun DrawScope.drawTopUpShimmerRing(center: Offset, outerExtent: Float, segFrac: Float, ultraDim: Boolean) {
    val frac = segFrac.coerceIn(0f, 1f)
    val pulse = sin(frac * PI).toFloat().coerceIn(0f, 1f)
    val ringR = outerExtent * (1.02f + 0.07f * frac)
    val pearl = if (ultraDim) Color(0xFFB5A47D) else Color(0xFFFFF6DC)
    val gold = if (ultraDim) Color(0xFF8E7B54) else Color(0xFFF5D482)
    val alphaMul = if (ultraDim) 0.52f else 1f
    drawCircle(gold.copy(alpha = (0.28f * pulse * alphaMul).coerceIn(0f, 0.4f)), ringR, center, style = Stroke(width = 6.dp.toPx()))
    drawCircle(pearl.copy(alpha = (0.85f * pulse * alphaMul).coerceIn(0f, 0.9f)), ringR, center, style = Stroke(width = 1.8.dp.toPx()))
}

private fun DrawScope.drawHoldStardustMotes(
    center: Offset,
    outerExtent: Float,
    frame: BreathFrame,
    ultraDim: Boolean,
    reducedMotion: Boolean,
) {
    val frac = frame.segmentFraction.coerceIn(0f, 1f)
    val envelope = sin(frac * PI).toFloat().coerceIn(0.15f, 1f)
    val moteColor = if (ultraDim) Color(0xFF9C9178) else Color(0xFFFFF2CF)
    for (m in HOLD_MOTES) {
        val drift = if (reducedMotion) 0f else m.driftDeg * frac
        val rad = (m.angleDeg + drift) * (PI / 180.0)
        val r = outerExtent * m.radiusMul
        val pos = Offset(center.x + r * cos(rad).toFloat(), center.y + r * sin(rad).toFloat())
        val twinkle = if (reducedMotion) 0.8f else 0.55f + 0.45f * sin(frac * 6.28f + m.phase)
        val alpha = (0.72f * envelope * twinkle * if (ultraDim) 0.36f else 0.88f).coerceIn(0.05f, 0.85f)
        drawCircle(moteColor.copy(alpha = alpha), m.sizeDp.dp.toPx(), pos)
    }
}

private fun DrawScope.drawQuarterRimBeam(
    center: Offset,
    ringRadius: Float,
    segmentIndex: Int,
    segmentFraction: Float,
    isRunning: Boolean,
    ultraDim: Boolean,
) {
    val activeSeg = segmentIndex.coerceIn(0, 3)
    val frac = segmentFraction.coerceIn(0f, 1f)
    val topLeft = Offset(center.x - ringRadius, center.y - ringRadius)
    val arcSize = Size(ringRadius * 2f, ringRadius * 2f)
    val beamStroke = 2.6.dp.toPx()
    val gold = if (ultraDim) Color(0xFFB59F72) else LunariumColors.ScrubGold

    drawCircle(gold.copy(alpha = 0.14f), ringRadius, center, style = Stroke(width = 1.dp.toPx()))
    for (q in 0..3) {
        val rad = (-90.0 + q * 90.0) * PI / 180.0
        val p1 = Offset(center.x + (ringRadius - 3.dp.toPx()) * cos(rad).toFloat(), center.y + (ringRadius - 3.dp.toPx()) * sin(rad).toFloat())
        val p2 = Offset(center.x + (ringRadius + 3.dp.toPx()) * cos(rad).toFloat(), center.y + (ringRadius + 3.dp.toPx()) * sin(rad).toFloat())
        drawLine(gold.copy(alpha = 0.35f), p1, p2, strokeWidth = 1.1.dp.toPx(), cap = StrokeCap.Round)
    }
    if (isRunning && activeSeg > 0) {
        drawArc(gold.copy(alpha = 0.38f), -90f, activeSeg * 90f, false, topLeft, arcSize, style = Stroke(beamStroke * 0.75f, cap = StrokeCap.Round))
    }
    val activeSweep = if (isRunning) (90f * frac).coerceAtLeast(2f) else 90f
    drawArc(gold.copy(alpha = if (isRunning) 0.92f else 0.38f), -90f + activeSeg * 90f, activeSweep, false, topLeft, arcSize, style = Stroke(beamStroke, cap = StrokeCap.Round))
    if (isRunning) {
        val tipRad = (-90.0 + (activeSeg + frac) * 90.0) * PI / 180.0
        val tip = Offset(center.x + ringRadius * cos(tipRad).toFloat(), center.y + ringRadius * sin(tipRad).toFloat())
        drawCircle(gold.copy(alpha = 0.35f), 7.dp.toPx(), tip)
        drawCircle(Color(0xFFFFF6D6), 2.8.dp.toPx(), tip)
    }
}
