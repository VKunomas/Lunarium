package app.lunarium.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import app.lunarium.domain.astronomy.*
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.*
import app.lunarium.ui.sky.NasaEarthOrb
import app.lunarium.ui.theme.LunariumColors
import kotlin.math.*

data class LunariumOrbitPoint(
    val x: Float, val y: Float, val z: Float,
    val radius: Float, val perspectiveScale: Float, val inFront: Boolean,
)

object LunariumOrreryMath {
    const val VISUAL_ECCENTRICITY = 0.18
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

    /** Kepler's 2nd-law true-anomaly shaping (θ_true = M + 2e·sin M) relative to Perigee. */
    fun keplerTruePhase(
        meanPhase: Double,
        perigeePhase: Double,
        eccentricity: Double = VISUAL_ECCENTRICITY,
    ): Double {
        val e = eccentricity.coerceIn(0.0, 0.30)
        val m = 2.0 * PI * positiveMod(meanPhase - perigeePhase, 1.0)
        val trueAnomaly = m + 2.0 * e * sin(m)
        return positiveMod(perigeePhase + trueAnomaly / (2.0 * PI), 1.0)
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

    /** Generates a periodic lunation cycle closed smoothly across the synodic wrap seam. */
    fun periodicDanceFrames(anchorEpochMillis: Long, frameCount: Int = 60): List<MoonDanceFrame> {
        val raw = LunarLibrationAndBinocularsMath.generateMoonDanceFrames(anchorEpochMillis, frameCount)
        val synMs = (MoonEphemerisTables.SYN * MoonEphemerisTables.MS_PER_DAY_LONG).roundToLong()
        val endEpoch = anchorEpochMillis + synMs
        val endInfo = MoonCalculator.info(endEpoch)
        val endLib = LunarLibrationAndBinocularsMath.computeLibration(endEpoch)
        val diam0 = LunarDistanceAndEvents.angularDiameterArcmin(raw[0].distanceKm)
        val meanArcmin = if (raw[0].scaleFactor > 1e-6) diam0 / raw[0].scaleFactor else 31.08
        val endScale = LunarDistanceAndEvents.angularDiameterArcmin(LunarDistanceAndEvents.distanceKm(endEpoch)) / meanArcmin

        val unwrapped = DoubleArray(frameCount)
        var acc = raw[0].phase
        unwrapped[0] = acc
        for (k in 1 until frameCount) {
            var d = positiveMod(raw[k].phase - raw[k - 1].phase, 1.0)
            if (d > 0.5) d -= 1.0
            acc += d
            unwrapped[k] = acc
        }
        var dEnd = positiveMod(endInfo.phase - raw[frameCount - 1].phase, 1.0)
        if (dEnd > 0.5) dEnd -= 1.0
        val endUnwrapped = acc + dEnd

        val closed = List(frameCount) { k ->
            val f = raw[k]
            val w = k.toDouble() / frameCount.toDouble()
            f.copy(
                phase = positiveMod(unwrapped[k] + (raw[0].phase + 1.0 - endUnwrapped) * w, 1.0),
                illum = (f.illum + (raw[0].illum - endInfo.illum) * w).coerceIn(0.0, 1.0),
                librationLonDeg = f.librationLonDeg + (raw[0].librationLonDeg - endLib.librationLonDeg) * w,
                librationLatDeg = f.librationLatDeg + (raw[0].librationLatDeg - endLib.librationLatDeg) * w,
                scaleFactor = f.scaleFactor + (raw[0].scaleFactor - endScale) * w,
            )
        }
        val brightShift = closed.indices.maxByOrNull { closed[it].illum } ?: 0
        return List(frameCount) { idx -> closed[(brightShift + idx) % frameCount] }
    }
}

private data class OrreryStar(val xFrac: Float, val yFrac: Float, val rDp: Float, val alpha: Float, val speed: Float, val phase: Float, val warm: Boolean)
private data class OrbitLayout(val focus: Offset, val orbitScale: Float)

private fun smoothStep(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

private fun buildOrreryStars(count: Int = 70): List<OrreryStar> {
    var seed = 0x4C554E41L
    fun nextFloat(): Float {
        seed = seed * 6364136223846793005L + 1442695040888963407L
        return ((seed ushr 40).toInt() and 0xFFFFFF) / 16777215f
    }
    return List(count) { idx ->
        OrreryStar(0.02f + nextFloat() * 0.96f, 0.06f + nextFloat() * 0.88f, 0.65f + nextFloat() * 0.95f, 0.20f + nextFloat() * 0.50f, 1.2f + nextFloat() * 2.2f, nextFloat() * 6.28318f, idx % 5 == 0)
    }
}

@Composable
fun LunariumOrreryCard(
    phase: Double, perigeePhase: Double, scaleFactor: Float, reducedMotion: Boolean,
    isRu: Boolean, modifier: Modifier = Modifier,
    seenTidalLockHint: Boolean = true,
    onMarkTidalLockHintSeen: () -> Unit = {},
) {
    val context = LocalContext.current
    val view = LocalView.current
    val lang = if (isRu) AppLanguage.RU else AppLanguage.EN
    val copy = remember(lang) { exploreCopyFor(lang) }
    val polish = remember(lang) { polishCopyFor(lang) }
    val stars = remember { buildOrreryStars(70) }
    val textMeasurer = rememberTextMeasurer()
    var animSec by remember { mutableFloatStateOf(0f) }
    var showTidalHint by remember { mutableStateOf(false) }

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
    val hintAlpha by animateFloatAsState(
        targetValue = if (showTidalHint) 1f else 0f,
        animationSpec = if (reducedMotion) snap() else tween(if (showTidalHint) 240 else 360, easing = FastOutSlowInEasing),
        label = "orrery_tidal_hint_alpha",
    )

    val earthSpinDeg = if (reducedMotion) 36.0 else 36.0 + animSec * 14.0
    val apogeePhase = LunariumOrreryMath.positiveMod(perigeePhase + 0.5, 1.0)
    val displayPhase = LunariumOrreryMath.positiveMod(phase, 1.0)
    val moonPt = LunariumOrreryMath.orbitPoint(displayPhase, perigeePhase)
    val moonBitmap = rememberOrreryMoonBitmap(context, displayPhase)
    val perigeeLabel = if (isRu) "Перигей" else "Perigee"
    val apogeeLabel = if (isRu) "Апогей" else "Apogee"

    BoxWithConstraints(modifier = modifier) {
        val earthShiftX = maxWidth * 0.05f
        val earthShiftY = -maxHeight * 0.07f
        Canvas(Modifier.fillMaxSize()) {
            drawStarsAndLeftSun(stars, animSec, reducedMotion)
            drawOrbitLayer(displayPhase, moonPt, moonBitmap, perigeePhase, apogeePhase, scaleFactor, perigeeLabel, apogeeLabel, frontLayer = false, hintAlpha = hintAlpha, textMeasurer)
        }
        NasaEarthOrb(
            moonPhase = 0.25, spinLonDeg = earthSpinDeg, orbSize = 64.dp, fixedSunLeft = true,
            modifier = Modifier.align(Alignment.Center).offset(x = earthShiftX, y = earthShiftY),
        )
        Canvas(Modifier.fillMaxSize()) {
            drawOrbitLayer(displayPhase, moonPt, moonBitmap, perigeePhase, apogeePhase, scaleFactor, perigeeLabel, apogeeLabel, frontLayer = true, hintAlpha = hintAlpha, textMeasurer)
        }
        TidalLockActiveTetherCaption(
            isRu = isRu,
            orbitalPeriodHint = copy.tidalLockHint,
            alpha = hintAlpha,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, end = 80.dp, bottom = 18.dp),
        )
        TidalLockHintControl(
            isRu = isRu,
            active = showTidalHint,
            seenTidalLockHint = seenTidalLockHint,
            reducedMotion = reducedMotion,
            contentDescription = polish.danceSameSideCd,
            onClick = {
                LunariumHaptics.tickSoftTap(view)
                onMarkTidalLockHintSeen()
                showTidalHint = !showTidalHint
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(start = 12.dp, end = 14.dp, bottom = 16.dp),
        )
    }
}

private fun computeOrbitLayout(canvasSize: Size, density: Float): OrbitLayout {
    val focus = Offset(canvasSize.width * 0.55f, canvasSize.height * 0.43f)
    val rightRoom = canvasSize.width * 0.45f - 24f * density
    val leftRoom = canvasSize.width * 0.55f - 34f * density
    val maxRx = min(rightRoom, leftRoom) / (1f + LunariumOrreryMath.VISUAL_ECCENTRICITY.toFloat())
    val topRoom = canvasSize.height * 0.43f - 18f * density
    val bottomRoom = canvasSize.height * 0.57f - 62f * density
    val maxRy = min(topRoom, bottomRoom).coerceAtLeast(36f * density) / 0.56f
    val orbitScale = min(canvasSize.width * 0.42f, canvasSize.height * 0.74f).coerceAtMost(min(maxRx, maxRy))
    return OrbitLayout(focus, orbitScale)
}

private fun toScreen(focus: Offset, orbitScale: Float, pt: LunariumOrbitPoint): Offset =
    Offset(focus.x + pt.x * orbitScale * pt.perspectiveScale, focus.y + pt.y * orbitScale * pt.perspectiveScale)

private fun phaseDist(a: Double, b: Double): Double {
    val d = abs(LunariumOrreryMath.positiveMod(a, 1.0) - LunariumOrreryMath.positiveMod(b, 1.0))
    return min(d, 1.0 - d)
}

private val APSIS_LABEL_WHITE = Color(0xFFEDF2FA)
private val CARDINAL_PHASES = doubleArrayOf(0.0, 0.25, 0.50, 0.75)

private fun DrawScope.drawOrbitLayer(
    displayPhase: Double, moonPt: LunariumOrbitPoint, moonBitmap: ImageBitmap?,
    perigeePhase: Double, apogeePhase: Double, scaleFactor: Float,
    perigeeLabel: String, apogeeLabel: String, frontLayer: Boolean, hintAlpha: Float, textMeasurer: TextMeasurer,
) {
    val (focus, orbitScale) = computeOrbitLayout(size, density)
    drawOrbitHalf(focus, orbitScale, perigeePhase, frontLayer)
    drawPhaseSymbolsIfLayer(focus, orbitScale, displayPhase, perigeePhase, frontLayer)
    drawApsisIfLayer(focus, orbitScale, perigeePhase, perigeePhase, perigeeLabel, APSIS_LABEL_WHITE, frontLayer, textMeasurer)
    drawApsisIfLayer(focus, orbitScale, apogeePhase, perigeePhase, apogeeLabel, APSIS_LABEL_WHITE, frontLayer, textMeasurer)
    val moonPos = toScreen(focus, orbitScale, moonPt)
    val moonR = (8.0.dp.toPx() * moonPt.perspectiveScale * (1f + (scaleFactor - 1f) * 0.65f)).coerceIn(6.0.dp.toPx(), 10.7.dp.toPx())
    if (moonPt.inFront == frontLayer) {
        drawOrreryMiniMoon(moonPos, moonR, moonBitmap)
        if (hintAlpha > 0.01f) drawTidalLockTether(focus, moonPos, moonR, earthR = 30.dp.toPx(), hintAlpha = hintAlpha)
    }
}

private fun DrawScope.drawPhaseSymbolsIfLayer(
    focus: Offset, orbitScale: Float, displayPhase: Double, perigeePhase: Double, frontLayer: Boolean,
) {
    val radialGap = 13.dp.toPx(); val maxR = 5.6.dp.toPx(); val pad = maxR + 4.dp.toPx()
    for (cardinal in CARDINAL_PHASES) {
        val active = smoothStep(0.095f, 0.0f, phaseDist(displayPhase, cardinal).toFloat())
        if (active <= 0.005f) continue
        val pt = LunariumOrreryMath.orbitPoint(cardinal, perigeePhase)
        if (pt.inFront != frontLayer) continue
        val pos = toScreen(focus, orbitScale, pt)
        val dx = pos.x - focus.x; val dy = pos.y - focus.y
        val len = hypot(dx, dy).coerceAtLeast(1f)
        val cx = (pos.x + (dx / len) * radialGap).coerceIn(pad, size.width - pad)
        val cy = (pos.y + (dy / len) * radialGap).coerceIn(pad, size.height - pad)
        val center = Offset(cx, cy)
        val r = (4.2f + 1.4f * active).dp.toPx(); val alpha = active.coerceIn(0f, 1f)
        val haloColor = when (cardinal) { 0.50 -> Color(0xFFF6F8FF); 0.0 -> Color(0xFFAEC6F5); else -> Color(0xFFDCE6FA) }
        val haloR = r * 2.25f
        drawCircle(Brush.radialGradient(0.0f to haloColor.copy(alpha = 0.34f * alpha), 0.55f to haloColor.copy(alpha = 0.14f * alpha), 1.0f to Color.Transparent, center = center, radius = haloR), haloR, center)
        when (cardinal) {
            0.50 -> drawCircle(Color(0xFFF6F8FF).copy(alpha = 0.96f * alpha), r, center)
            0.0 -> {
                drawCircle(Color(0xFF0A0E18).copy(alpha = 0.92f * alpha), r, center)
                drawCircle(Color(0xFFEAF1FF).copy(alpha = 0.96f * alpha), r, center, style = Stroke(1.05.dp.toPx()))
            }
            else -> {
                drawCircle(Color(0xFF0A0E18).copy(alpha = 0.92f * alpha), r, center)
                drawArc(Color(0xFFF2F5FC).copy(alpha = 0.96f * alpha), 90f, 180f, true, Offset(cx - r, cy - r), Size(r * 2f, r * 2f))
                drawCircle(Color(0xFFDCE4F2).copy(alpha = 0.88f * alpha), r, center, style = Stroke(0.9.dp.toPx()))
            }
        }
    }
}

private fun DrawScope.drawStarsAndLeftSun(stars: List<OrreryStar>, animSec: Float, reducedMotion: Boolean) {
    val nebulaCenter = Offset(size.width * 0.52f, size.height * 0.52f)
    val nebulaR = max(size.width * 0.56f, size.height * 0.85f)
    drawCircle(Brush.radialGradient(0.0f to Color(0x550B1224), 0.62f to Color(0x28080D1A), 1.0f to Color.Transparent, center = nebulaCenter, radius = nebulaR), nebulaR, nebulaCenter)
    val sunCenter = Offset(15.dp.toPx(), size.height * 0.5f)
    val glowR = max(size.height * 0.92f, size.width * 0.38f)
    drawCircle(Brush.radialGradient(0.0f to Color(0x46FFC86B), 0.28f to Color(0x20FFA63D), 0.65f to Color(0x0AFF8C24), 1.0f to Color.Transparent, center = sunCenter, radius = glowR), glowR, sunCenter)
    for (s in stars) {
        val vFade = smoothStep(0.0f, 0.16f, s.yFrac) * smoothStep(1.0f, 0.80f, s.yFrac)
        val hFade = smoothStep(0.0f, 0.08f, s.xFrac) * smoothStep(1.0f, 0.92f, s.xFrac)
        val twinkle = if (reducedMotion) 1f else 0.58f + 0.42f * sin(animSec * s.speed + s.phase)
        val c = if (s.warm) Color(0xFFFFE7C2) else Color(0xFFD8E4FF)
        drawCircle(c.copy(alpha = (s.alpha * twinkle * vFade * hFade).coerceIn(0.0f, 0.80f)), s.rDp.dp.toPx(), Offset(s.xFrac * size.width, s.yFrac * size.height))
    }
    val sunR = 4.7.dp.toPx()
    drawCircle(Color(0x44FFD685), sunR * 2.5f, sunCenter)
    drawCircle(Color(0xFFFFE6A3), sunR, sunCenter)
    for (k in 0 until 8) {
        val a = k * (PI / 4.0)
        drawLine(Color(0xAAFFD98E), Offset(sunCenter.x + (cos(a) * sunR * 1.25f).toFloat(), sunCenter.y + (sin(a) * sunR * 1.25f).toFloat()), Offset(sunCenter.x + (cos(a) * sunR * 2.05f).toFloat(), sunCenter.y + (sin(a) * sunR * 2.05f).toFloat()), 1.15.dp.toPx(), StrokeCap.Round)
    }
}

private fun DrawScope.drawOrbitHalf(focus: Offset, orbitScale: Float, perigeePhase: Double, frontHalf: Boolean) {
    val segs = 96; var prevPt = LunariumOrreryMath.orbitPoint(0.0, perigeePhase); var prevPos = toScreen(focus, orbitScale, prevPt)
    val strokeW = (if (frontHalf) 1.75f else 1.20f).dp.toPx()
    val strokeColor = if (frontHalf) Color(0xB8E6D7B8) else LunariumColors.AccentSilver.copy(alpha = 0.24f)
    for (i in 1..segs) {
        val pt = LunariumOrreryMath.orbitPoint(i.toDouble() / segs.toDouble(), perigeePhase); val pos = toScreen(focus, orbitScale, pt)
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
    drawCircle(tint.copy(alpha = if (frontLayer) 0.72f else 0.45f), 2.7.dp.toPx(), pos)
    val layout = textMeasurer.measure(label, TextStyle(fontSize = 9.sp, fontWeight = FontWeight.Medium))
    val dx = pos.x - focus.x; val dy = pos.y - focus.y
    val len = hypot(dx, dy).coerceAtLeast(1f); val ux = dx / len; val uy = dy / len
    val minCardDist = CARDINAL_PHASES.minOf { phaseDist(targetPhase, it) }
    val tangBoost = if (minCardDist < 0.08) ((0.08 - minCardDist) / 0.08).toFloat() * 20.dp.toPx() else 0f
    val pad = 8.dp.toPx()
    val tx = (pos.x + ux * 10.dp.toPx() - uy * tangBoost - layout.size.width * 0.5f).coerceIn(30.dp.toPx(), size.width - layout.size.width - pad)
    val ty = (pos.y + uy * 9.dp.toPx() + ux * tangBoost - layout.size.height * 0.5f).coerceIn(pad, size.height - layout.size.height - pad)
    drawText(layout, color = tint.copy(alpha = if (frontLayer) 0.72f else 0.50f), topLeft = Offset(tx, ty))
}
