package app.lunarium.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.ui.sky.NasaEarthOrb
import app.lunarium.ui.theme.LunariumColors
import kotlin.math.*

data class LunariumOrbitPoint(
    val x: Float, val y: Float, val z: Float,
    val radius: Float, val perspectiveScale: Float, val inFront: Boolean,
)

object LunariumOrreryMath {
    const val VISUAL_ECCENTRICITY = 0.22
    const val TILT_DEG = 24.0
    const val ROLL_DEG = -6.0
    private const val DEG_TO_RAD = PI / 180.0

    fun positiveMod(value: Double, modulus: Double): Double = ((value % modulus) + modulus) % modulus

    fun lerpPhase(a: Double, b: Double, t: Double): Double {
        val aMod = positiveMod(a, 1.0); val bMod = positiveMod(b, 1.0)
        var delta = bMod - aMod
        if (delta > 0.5) delta -= 1.0
        if (delta < -0.5) delta += 1.0
        return positiveMod(aMod + delta * t.coerceIn(0.0, 1.0), 1.0)
    }

    fun orbitPoint(
        phase: Double, perigeePhase: Double,
        eccentricity: Double = VISUAL_ECCENTRICITY, tiltDeg: Double = TILT_DEG, rollDeg: Double = ROLL_DEG,
    ): LunariumOrbitPoint {
        val theta = 2.0 * PI * positiveMod(phase, 1.0)
        val thetaP = 2.0 * PI * positiveMod(perigeePhase, 1.0)
        val e = eccentricity.coerceIn(0.0, 0.45)
        val r = (1.0 - e * e) / (1.0 + e * cos(theta - thetaP))
        val orbX = -r * cos(theta); val orbZ = r * sin(theta)
        val tiltRad = tiltDeg * DEG_TO_RAD; val rollRad = rollDeg * DEG_TO_RAD
        val x1 = orbX; val y1 = orbZ * sin(tiltRad); val z1 = orbZ * cos(tiltRad)
        val x2 = x1 * cos(rollRad) - y1 * sin(rollRad)
        val y2 = x1 * sin(rollRad) + y1 * cos(rollRad)
        val persp = (6.0 / (6.0 - z1)).toFloat().coerceIn(0.80f, 1.25f)
        return LunariumOrbitPoint(x2.toFloat(), y2.toFloat(), z1.toFloat(), r.toFloat(), persp, z1 >= 0.0)
    }
}

private data class OrreryStar(val xFrac: Float, val yFrac: Float, val rDp: Float, val alpha: Float, val speed: Float, val phase: Float, val warm: Boolean)

private fun buildOrreryStars(count: Int = 60): List<OrreryStar> {
    var seed = 0x4C554E41L
    fun nextFloat(): Float {
        seed = seed * 6364136223846793005L + 1442695040888963407L
        return ((seed ushr 40).toInt() and 0xFFFFFF) / 16777215f
    }
    return List(count) { idx ->
        OrreryStar(0.03f + nextFloat() * 0.94f, 0.06f + nextFloat() * 0.88f, 0.65f + nextFloat() * 0.95f, 0.18f + nextFloat() * 0.48f, 1.2f + nextFloat() * 2.2f, nextFloat() * 6.28318f, idx % 5 == 0)
    }
}

@Composable
fun LunariumOrreryCard(
    phase: Double, perigeePhase: Double, scaleFactor: Float, reducedMotion: Boolean,
    isRu: Boolean, activeLandmarkLabel: String?, landmarkAlpha: Float, modifier: Modifier = Modifier,
) {
    val stars = remember { buildOrreryStars(60) }
    val textMeasurer = rememberTextMeasurer()
    var animSec by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                val dt = if (lastNs == 0L) 0f else ((ns - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNs = ns; animSec += dt
            }
        }
    }

    val shape = RoundedCornerShape(18.dp)
    val earthShiftX = 10.dp
    val earthSpinDeg = if (reducedMotion) 36.0 else 36.0 + animSec * 14.0
    val apogeePhase = LunariumOrreryMath.positiveMod(perigeePhase + 0.5, 1.0)
    val perigeeLabel = if (isRu) "Перигей" else "Perigee"
    val apogeeLabel = if (isRu) "Апогей" else "Apogee"

    Box(
        modifier = modifier.clip(shape)
            .background(Brush.horizontalGradient(0.0f to Color(0xFF100E15), 0.28f to Color(0xFF080C17), 1.0f to Color(0xFF060912)))
            .border(1.dp, LunariumColors.Border, shape),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawStarsAndLeftSun(stars, animSec, reducedMotion)
            drawOrbitLayer(earthShiftX.toPx(), phase, perigeePhase, apogeePhase, scaleFactor, perigeeLabel, apogeeLabel, frontLayer = false, textMeasurer)
        }
        NasaEarthOrb(
            moonPhase = 0.25, spinLonDeg = earthSpinDeg, orbSize = 46.dp, fixedSunLeft = true,
            modifier = Modifier.align(Alignment.Center).offset(x = earthShiftX),
        )
        Canvas(Modifier.fillMaxSize()) {
            drawOrbitLayer(earthShiftX.toPx(), phase, perigeePhase, apogeePhase, scaleFactor, perigeeLabel, apogeeLabel, frontLayer = true, textMeasurer)
        }
        if (activeLandmarkLabel != null && landmarkAlpha > 0.01f) {
            Text(
                text = activeLandmarkLabel, color = LunariumColors.AccentGold, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.TopEnd).padding(top = 8.dp, end = 10.dp)
                    .graphicsLayer { alpha = landmarkAlpha }.clip(CircleShape).background(Color(0xCC0D111A))
                    .border(1.dp, LunariumColors.AccentGold.copy(alpha = 0.52f), CircleShape).padding(horizontal = 9.dp, vertical = 3.dp),
            )
        }
    }
}

private fun toScreen(focus: Offset, orbitScale: Float, pt: LunariumOrbitPoint): Offset =
    Offset(focus.x + pt.x * orbitScale * pt.perspectiveScale, focus.y + pt.y * orbitScale * pt.perspectiveScale)

private fun DrawScope.drawOrbitLayer(
    earthShiftPx: Float, phase: Double, perigeePhase: Double, apogeePhase: Double, scaleFactor: Float,
    perigeeLabel: String, apogeeLabel: String, frontLayer: Boolean, textMeasurer: TextMeasurer,
) {
    val focus = Offset(size.width * 0.5f + earthShiftPx, size.height * 0.5f)
    val orbitScale = min(size.width * 0.34f, size.height * 0.63f)
    drawOrbitHalf(focus, orbitScale, perigeePhase, frontLayer)
    drawApsisIfLayer(focus, orbitScale, perigeePhase, perigeePhase, perigeeLabel, Color(0xFFE9C272), frontLayer, textMeasurer)
    drawApsisIfLayer(focus, orbitScale, apogeePhase, perigeePhase, apogeeLabel, LunariumColors.AccentSilver, frontLayer, textMeasurer)
    val moonPt = LunariumOrreryMath.orbitPoint(phase, perigeePhase)
    if (moonPt.inFront == frontLayer) {
        val moonPos = toScreen(focus, orbitScale, moonPt)
        drawLine(LunariumColors.AccentSilver.copy(alpha = if (frontLayer) 0.36f else 0.22f), focus, moonPos, 0.85.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 5f)))
        drawMiniMoon(focus, moonPos, moonPt.perspectiveScale, scaleFactor)
    }
}

private fun DrawScope.drawStarsAndLeftSun(stars: List<OrreryStar>, animSec: Float, reducedMotion: Boolean) {
    val sunCenter = Offset(10.dp.toPx(), size.height * 0.5f)
    val glowR = max(size.height * 0.92f, size.width * 0.32f)
    drawCircle(
        brush = Brush.radialGradient(0.0f to Color(0x46FFC86B), 0.28f to Color(0x20FFA63D), 0.65f to Color(0x0AFF8C24), 1.0f to Color.Transparent, center = sunCenter, radius = glowR),
        radius = glowR, center = sunCenter,
    )
    for (s in stars) {
        val twinkle = if (reducedMotion) 1f else 0.58f + 0.42f * sin(animSec * s.speed + s.phase)
        val c = if (s.warm) Color(0xFFFFE7C2) else Color(0xFFD8E4FF)
        drawCircle(c.copy(alpha = (s.alpha * twinkle).coerceIn(0.05f, 0.78f)), s.rDp.dp.toPx(), Offset(s.xFrac * size.width, s.yFrac * size.height))
    }
    val sunR = 3.6.dp.toPx()
    drawCircle(Color(0x44FFD685), sunR * 2.5f, sunCenter)
    drawCircle(Color(0xFFFFE6A3), sunR, sunCenter)
    for (k in 0 until 8) {
        val a = k * (PI / 4.0)
        drawLine(
            Color(0xAAFFD98E),
            Offset(sunCenter.x + (cos(a) * sunR * 1.25f).toFloat(), sunCenter.y + (sin(a) * sunR * 1.25f).toFloat()),
            Offset(sunCenter.x + (cos(a) * sunR * 2.05f).toFloat(), sunCenter.y + (sin(a) * sunR * 2.05f).toFloat()),
            0.9.dp.toPx(), StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawOrbitHalf(focus: Offset, orbitScale: Float, perigeePhase: Double, frontHalf: Boolean) {
    val segs = 96
    var prevPt = LunariumOrreryMath.orbitPoint(0.0, perigeePhase)
    var prevPos = toScreen(focus, orbitScale, prevPt)
    val strokeW = (if (frontHalf) 1.55f else 1.05f).dp.toPx()
    val strokeColor = if (frontHalf) Color(0xB8E6D7B8) else LunariumColors.AccentSilver.copy(alpha = 0.24f)
    for (i in 1..segs) {
        val pt = LunariumOrreryMath.orbitPoint(i.toDouble() / segs.toDouble(), perigeePhase)
        val pos = toScreen(focus, orbitScale, pt)
        if (((prevPt.z + pt.z) * 0.5f >= 0f) == frontHalf) drawLine(strokeColor, prevPos, pos, strokeW, StrokeCap.Round)
        prevPt = pt; prevPos = pos
    }
}

private fun DrawScope.drawApsisIfLayer(
    focus: Offset, orbitScale: Float, targetPhase: Double, perigeePhase: Double,
    label: String, tint: Color, frontLayer: Boolean, textMeasurer: TextMeasurer,
) {
    val pt = LunariumOrreryMath.orbitPoint(targetPhase, perigeePhase)
    if (pt.inFront != frontLayer) return
    val pos = toScreen(focus, orbitScale, pt)
    drawCircle(tint.copy(alpha = if (frontLayer) 0.85f else 0.45f), 2.3.dp.toPx(), pos)
    val layout = textMeasurer.measure(label, TextStyle(fontSize = 8.5.sp, fontWeight = FontWeight.Medium))
    val dx = pos.x - focus.x; val dy = pos.y - focus.y
    val len = hypot(dx, dy).coerceAtLeast(1f)
    val pad = 6.dp.toPx()
    val tx = (pos.x + (dx / len) * 8.dp.toPx() - layout.size.width * 0.5f).coerceIn(24.dp.toPx(), size.width - layout.size.width - pad)
    val ty = (pos.y + (dy / len) * 7.dp.toPx() - layout.size.height * 0.5f).coerceIn(pad, size.height - layout.size.height - pad)
    drawText(layout, color = tint.copy(alpha = if (frontLayer) 0.78f else 0.50f), topLeft = Offset(tx, ty))
}

private fun DrawScope.drawMiniMoon(focus: Offset, pos: Offset, perspectiveScale: Float, scaleFactor: Float) {
    val r = (6.2.dp.toPx() * perspectiveScale * (1f + (scaleFactor - 1f) * 0.65f)).coerceIn(4.6.dp.toPx(), 8.2.dp.toPx())
    drawCircle(Color(0x28E8DEC2), r * 1.45f, pos)
    val circlePath = Path().apply { addOval(Rect(pos.x - r, pos.y - r, pos.x + r, pos.y + r)) }
    clipPath(circlePath) {
        drawCircle(Color(0xFF141824), r, pos)
        drawRect(
            brush = Brush.horizontalGradient(
                0.0f to Color(0xFFFFF8E8), 0.44f to Color(0xFFDAD3C3), 0.53f to Color(0xFF3E4558),
                0.70f to Color(0xFF171C2A), 1.0f to Color(0xFF121622),
                startX = pos.x - r, endX = pos.x + r,
            ),
            topLeft = Offset(pos.x - r, pos.y - r), size = Size(r * 2f, r * 2f),
        )
        drawCircle(Brush.radialGradient(0.70f to Color.Transparent, 1.0f to Color(0x7004060D), center = pos, radius = r), r, pos)
    }
    drawCircle(Color(0x55E2D9C4), r, pos, style = Stroke(0.6.dp.toPx()))
    val dx = focus.x - pos.x; val dy = focus.y - pos.y
    val dist = hypot(dx, dy).coerceAtLeast(1f)
    val ux = dx / dist; val uy = dy / dist
    drawLine(
        LunariumColors.AccentGold.copy(alpha = 0.85f),
        Offset(pos.x + ux * (r * 0.72f), pos.y + uy * (r * 0.72f)),
        Offset(pos.x + ux * (r * 1.18f), pos.y + uy * (r * 1.18f)),
        1.2.dp.toPx(), StrokeCap.Round,
    )
}
