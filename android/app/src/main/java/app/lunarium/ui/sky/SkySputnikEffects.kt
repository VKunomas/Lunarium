package app.lunarium.ui.sky

import androidx.compose.runtime.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import kotlin.math.*
import kotlin.random.Random

internal const val SPUTNIK_RING_IDLE_HOLD_SEC = 1.00f
internal const val SPUTNIK_RING_IDLE_FADE_END_SEC = 3.40f
internal const val SPUTNIK_TAP_PATTERN_DURATION_SEC = 3.40f
internal const val SPUTNIK_WIDE_WAVE_MAX_VIEWPORT_FRAC = 0.45f
internal const val SPUTNIK_WIDE_WAVE_STROKE_START_DP = 1.30f; internal const val SPUTNIK_WIDE_WAVE_STROKE_END_DP = 0.45f
internal const val SPUTNIK_DISCHARGE_DURATION_SEC = 0.72f
internal const val SPUTNIK_MAX_RINGS = 3

internal enum class SputnikSignalPattern {
    RADIO_RIPPLE, ORBITAL_ARC, RETICLE_CROSS, STAR_FLARE, CONSTELLATION_DOTS,
    MORSE_RING, TWIN_LOBES, HARMONIC_WEB,
}

internal enum class SputnikRingShade(val color: Color) {
    LUNAR_GOLD(Color(0xFFDCC38E)),
    ICE_SILVER(Color(0xFFC8D6E8)),
    MIST_LAVENDER(Color(0xFFC2BAD8)),
    PALE_COPPER(Color(0xFFD4AD92)),
}

internal data class SputnikRingTapStep(val newRingCount: Int, val triggeredDischarge: Boolean)

internal fun nextRandomSputnikPattern(previous: SputnikSignalPattern?, rng: Random = Random.Default): SputnikSignalPattern {
    val all = SputnikSignalPattern.entries
    if (previous == null) return all[rng.nextInt(all.size)]
    val candidates = all.filter { it != previous }
    return candidates[rng.nextInt(candidates.size)]
}

internal fun advanceSputnikRingCount(currentCount: Int): SputnikRingTapStep =
    if (currentCount >= SPUTNIK_MAX_RINGS) SputnikRingTapStep(0, triggeredDischarge = true)
    else SputnikRingTapStep(currentCount.coerceAtLeast(0) + 1, triggeredDischarge = false)

internal fun computeSputnikRingFade(nowSec: Float, lastTapSec: Float, currentPassId: Int, tappedPassId: Int): Float {
    if (tappedPassId != currentPassId || lastTapSec < 0f || nowSec < lastTapSec) return 0f
    val dt = nowSec - lastTapSec
    return when {
        dt <= SPUTNIK_RING_IDLE_HOLD_SEC -> 1f
        dt < SPUTNIK_RING_IDLE_FADE_END_SEC -> {
            val u = (1f - (dt - SPUTNIK_RING_IDLE_HOLD_SEC) / (SPUTNIK_RING_IDLE_FADE_END_SEC - SPUTNIK_RING_IDLE_HOLD_SEC)).coerceIn(0f, 1f)
            u * u * (3f - 2f * u)
        }
        else -> 0f
    }
}

internal fun computeSputnikDischargeProgress(nowSec: Float, dischargeStartSec: Float, currentPassId: Int, dischargePassId: Int): Float {
    if (dischargePassId != currentPassId || dischargeStartSec < 0f || nowSec < dischargeStartSec) return -1f
    val p = (nowSec - dischargeStartSec) / SPUTNIK_DISCHARGE_DURATION_SEC
    return if (p in 0f..1f) p else -1f
}

internal fun selectSputnikRingShades(count: Int, passId: Int): List<SputnikRingShade> {
    val n = count.coerceIn(0, SPUTNIK_MAX_RINGS)
    val all = SputnikRingShade.entries
    val start = ((passId - 1) % all.size + all.size) % all.size
    return List(n) { i -> all[(start + i) % all.size] }
}

internal object SkySputnikEffectState {
    var ringCount by mutableIntStateOf(0)
    var ringPassId by mutableIntStateOf(-1)
    var lastRingTapSec by mutableFloatStateOf(-100f)
    var activePattern by mutableStateOf<SputnikSignalPattern?>(null)
    var patternSeed by mutableIntStateOf(0)
    var dischargeStartSec by mutableFloatStateOf(-100f)
    var dischargePassId by mutableIntStateOf(-1)

    fun reset() {
        ringCount = 0; ringPassId = -1; lastRingTapSec = -100f
        activePattern = null; patternSeed = 0
        dischargeStartSec = -100f; dischargePassId = -1
    }

    fun recordTap(passId: Int, nowSec: Float, rng: Random = Random.Default): SputnikRingTapStep {
        val currentFade = computeSputnikRingFade(nowSec, lastRingTapSec, passId, ringPassId)
        val baseCount = if (passId == ringPassId && currentFade > 0.001f) ringCount else 0
        val step = advanceSputnikRingCount(baseCount)
        activePattern = nextRandomSputnikPattern(activePattern, rng)
        patternSeed += 1; ringPassId = passId; lastRingTapSec = nowSec; ringCount = step.newRingCount
        if (step.triggeredDischarge) { dischargeStartSec = nowSec; dischargePassId = passId }
        return step
    }

    fun effectiveRingFade(passId: Int, nowSec: Float = SkySessionClock.frameTimeSec): Float =
        if (ringCount <= 0) 0f else computeSputnikRingFade(nowSec, lastRingTapSec, passId, ringPassId)

    fun effectiveRingCount(passId: Int, nowSec: Float = SkySessionClock.frameTimeSec): Int =
        if (effectiveRingFade(passId, nowSec) > 0.001f) ringCount else 0

    fun dischargeProgress(passId: Int, nowSec: Float = SkySessionClock.frameTimeSec): Float =
        computeSputnikDischargeProgress(nowSec, dischargeStartSec, passId, dischargePassId)
}

internal const val SPUTNIK_CHROME_BAND_TILT_DEG = -22f; internal const val SPUTNIK_CHROME_BAND_ALPHA_MAX = 0.95f
internal const val SPUTNIK_GLINT_CADENCE_SEC = 2.05f
internal const val SPUTNIK_GLINT_MIN_RAY_FACTOR = 1.45f; internal const val SPUTNIK_GLINT_MAX_RAY_FACTOR = 2.35f
internal const val SPUTNIK_TAP_FLASH_MAX_CENTER_ALPHA = 0.14f
internal const val SPUTNIK_SEAM_DARK_DP = 0.72f; internal const val SPUTNIK_SEAM_LIGHT_DP = 0.60f
internal val SPUTNIK_CHROME_BAND_COLOR = Color(0xFF050914); internal val SPUTNIK_CHROME_BAND_EDGE_COLOR = Color(0xFF0D1528)
internal val SPUTNIK_CHROME_LEFT_RIM_DARK = Color(0xFF647490); internal val SPUTNIK_CHROME_LEFT_RIM_COOL = Color(0xFF9EB0CC)
internal val SPUTNIK_CHROME_SUN_CHAMPAGNE = Color(0xFFFFF5DC)
internal data class SputnikChromeVariant(val tiltDeg: Float, val goldWarmth: Float, val glintBiasY: Float)
internal fun sputnikChromeVariantFor(seed: Int): SputnikChromeVariant = when (seed and 3) {
    0 -> SputnikChromeVariant(-24f, 0.25f, -0.30f); 1 -> SputnikChromeVariant(-14f, 0.90f, -0.18f)
    2 -> SputnikChromeVariant(-34f, 0.45f, -0.36f); else -> SputnikChromeVariant(16f, 0.72f, 0.16f)
}

internal data class SputnikGlossState(
    val metallicMix: Float, val crescentAlpha: Float, val horizonBandAlpha: Float, val warmBounceAlpha: Float,
    val solarGlintOffsetX: Float, val solarGlintOffsetY: Float, val solarGlintAlpha: Float, val starFlareAlpha: Float,
)

internal data class SputnikFlashRing(val centerAlpha: Float, val rimAlpha: Float, val radiusFactor: Float)

internal fun computeSputnikGlintRayLength(bodyR: Float, starFlareAlpha: Float): Float =
    bodyR * (SPUTNIK_GLINT_MIN_RAY_FACTOR + (SPUTNIK_GLINT_MAX_RAY_FACTOR - SPUTNIK_GLINT_MIN_RAY_FACTOR) * starFlareAlpha.coerceIn(0f, 1f))

internal fun computeSputnikFlashRing(p: Float, durationFrac: Float, fade: Float): SputnikFlashRing {
    if (p !in 0f..durationFrac || fade <= 0.01f) return SputnikFlashRing(0f, 0f, 1.06f)
    val u = (1f - p / durationFrac).coerceIn(0f, 1f)
    return SputnikFlashRing((SPUTNIK_TAP_FLASH_MAX_CENTER_ALPHA * u * fade).coerceIn(0f, 0.18f), (0.82f * u * fade).coerceIn(0f, 1f), 1.06f + 0.94f * (1f - u))
}

internal fun computeSputnikTapPatternFade(progress: Float): Float {
    if (progress !in 0f..1f) return 0f
    return if (progress <= 0.294f) 1f else {
        val u = (1f - (progress - 0.294f) / 0.706f).coerceIn(0f, 1f)
        u * u * (3f - 2f * u)
    }
}

internal fun computeSputnikWideWaveRadius(bodyR: Float, viewportMinPx: Float, progress: Float): Float {
    val p = progress.coerceIn(0f, 1f); val e = 1f - (1f - p).pow(2.2f)
    val targetR = if (viewportMinPx > 0f) viewportMinPx * SPUTNIK_WIDE_WAVE_MAX_VIEWPORT_FRAC else bodyR * 14f
    return bodyR * 1.35f + (max(bodyR * 1.5f, targetR) - bodyR * 1.35f) * e
}

internal fun computeSputnikWideWaveStrokeDp(progress: Float): Float =
    SPUTNIK_WIDE_WAVE_STROKE_START_DP + (SPUTNIK_WIDE_WAVE_STROKE_END_DP - SPUTNIK_WIDE_WAVE_STROKE_START_DP) * progress.coerceIn(0f, 1f)

internal fun computeSputnikWideWaveAlpha(progress: Float, fade: Float): Float =
    ((1f - progress.coerceIn(0f, 1f)).pow(2.0f) * fade).coerceIn(0f, 1f)

internal fun computeSputnikGlossState(aura: Float, rho: Float, elapsedSec: Float, chromeSeed: Int = 0): SputnikGlossState {
    val a = aura.coerceIn(0f, 1f); val v = sputnikChromeVariantFor(chromeSeed)
    if (a <= 0.001f) return SputnikGlossState(0f, 0f, 0f, 0f, 0.34f, v.glintBiasY, 0f, 0f)
    val omega = (2f * PI.toFloat()) / SPUTNIK_GLINT_CADENCE_SEC
    val sweep = sin(elapsedSec * 2.1f + rho * 0.9f)
    val glintBurst = (0.5f + 0.5f * cos(elapsedSec * omega + rho * 1.1f)).pow(3f)
    val rollFlash = max(0f, cos(rho - 0.6f)).pow(8f)
    val flarePeak = (0.38f + 0.62f * max(glintBurst, rollFlash)).coerceIn(0f, 1f)
    return SputnikGlossState(
        metallicMix = a,
        crescentAlpha = (0.94f * a).coerceIn(0f, 1f),
        horizonBandAlpha = (SPUTNIK_CHROME_BAND_ALPHA_MAX * a).coerceIn(0f, 1f),
        warmBounceAlpha = (0.86f * a).coerceIn(0f, 1f),
        solarGlintOffsetX = 0.34f + 0.10f * sweep,
        solarGlintOffsetY = v.glintBiasY + 0.08f * cos(elapsedSec * 1.8f + rho * 0.6f),
        solarGlintAlpha = (a * (0.54f + 0.46f * flarePeak)).coerceIn(0f, 1f),
        starFlareAlpha = (a * flarePeak).coerceIn(0f, 1f),
    )
}

private fun DrawScope.drawSputnikDiamondStar(arm: Float, waist: Float, color: Color, rotateDeg: Float = 0f) {
    val n = waist * 0.55f
    val path = Path().apply {
        moveTo(0f, -arm); lineTo(n, -n); lineTo(arm, 0f); lineTo(n, n)
        lineTo(0f, arm); lineTo(-n, n); lineTo(-arm, 0f); lineTo(-n, -n); close()
    }
    if (rotateDeg != 0f) withTransform({ rotate(rotateDeg, Offset.Zero) }) { drawPath(path, color) }
    else drawPath(path, color)
}

internal fun DrawScope.drawSputnikSphereBody(bodyR: Float, rho: Float, elapsedSec: Float, fade: Float, aura: Float, chromeSeed: Int = 0) {
    val gloss = computeSputnikGlossState(aura, rho, elapsedSec, chromeSeed); val v = sputnikChromeVariantFor(chromeSeed)
    val mix = gloss.metallicMix; val sunTint = lerp(Color(0xFFEAF3FF), Color(0xFFFFE6A8), v.goldWarmth)
    drawCircle(
        brush = Brush.radialGradient(
            0.00f to lerp(Color(0xFFEEF3FB), Color.White, mix),
            0.44f to lerp(Color(0xFF98A3B6), lerp(Color(0xFFDCE8FA), Color(0xFFF6E7C8), v.goldWarmth * 0.45f), mix),
            0.78f to lerp(Color(0xFF424A5A), Color(0xFF1A253C), mix),
            1.00f to lerp(Color(0xFF424A5A), SPUTNIK_CHROME_LEFT_RIM_DARK, mix),
            center = Offset(bodyR * 0.34f, bodyR * v.glintBiasY), radius = bodyR * 1.42f,
        ),
        radius = bodyR, center = Offset.Zero, alpha = fade,
    )
    if (mix > 0.01f) {
        val spherePath = Path().apply { addOval(Rect(center = Offset.Zero, radius = bodyR)) }
        val bandPath = Path().apply {
            moveTo(-bodyR * 0.62f, -bodyR * 1.28f); quadraticTo(-bodyR * 0.34f, 0f, -bodyR * 0.62f, bodyR * 1.28f)
            lineTo(-bodyR * 0.14f, bodyR * 1.28f); quadraticTo(bodyR * 0.18f, 0f, -bodyR * 0.14f, -bodyR * 1.28f); close()
        }
        clipPath(spherePath) {
            withTransform({ rotate(v.tiltDeg, pivot = Offset.Zero) }) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        0.00f to SPUTNIK_CHROME_LEFT_RIM_DARK.copy(alpha = 0.90f * mix * fade),
                        0.24f to SPUTNIK_CHROME_LEFT_RIM_COOL.copy(alpha = 0.92f * mix * fade),
                        0.38f to SPUTNIK_CHROME_BAND_EDGE_COLOR.copy(alpha = gloss.horizonBandAlpha * fade),
                        0.50f to lerp(Color(0xFFDCE8FA), sunTint, v.goldWarmth * 0.35f).copy(alpha = 0.94f * mix * fade),
                        0.72f to sunTint.copy(alpha = gloss.warmBounceAlpha * fade),
                        1.00f to Color.White.copy(alpha = 0.96f * mix * fade), startX = -bodyR, endX = bodyR,
                    ),
                    topLeft = Offset(-bodyR * 1.35f, -bodyR * 1.35f), size = Size(bodyR * 2.7f, bodyR * 2.7f),
                )
                drawPath(
                    path = bandPath,
                    brush = Brush.horizontalGradient(
                        0.00f to SPUTNIK_CHROME_BAND_EDGE_COLOR.copy(alpha = gloss.horizonBandAlpha * 0.96f * fade),
                        0.32f to SPUTNIK_CHROME_BAND_COLOR.copy(alpha = gloss.horizonBandAlpha * fade),
                        0.78f to Color(0xFF070C1B).copy(alpha = gloss.horizonBandAlpha * fade),
                        1.00f to SPUTNIK_CHROME_BAND_EDGE_COLOR.copy(alpha = gloss.horizonBandAlpha * 0.95f * fade), startX = -bodyR * 0.62f, endX = bodyR * 0.18f,
                    ),
                )
            }
            val sheenC = Offset(bodyR * 0.34f, bodyR * v.glintBiasY)
            drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = gloss.crescentAlpha * 0.86f * fade), Color.Transparent), sheenC, bodyR * 0.28f), bodyR * 0.28f, sheenC)
            drawCircle(Color(0xFFEAF3FF).copy(alpha = 0.52f * mix * fade), radius = bodyR - 0.5f * density, center = Offset.Zero, style = Stroke(0.88f * density))
            val rimIn = bodyR * 0.06f; val rimTl = Offset(-bodyR + rimIn, -bodyR + rimIn); val rimSz = Size((bodyR - rimIn) * 2f, (bodyR - rimIn) * 2f); val arcBase = v.tiltDeg - 54f
            drawArc(Color.White.copy(alpha = gloss.crescentAlpha * fade), arcBase, 92f, false, rimTl, rimSz, style = Stroke(1.30f * density, cap = StrokeCap.Round))
            drawArc(sunTint.copy(alpha = gloss.warmBounceAlpha * 0.85f * fade), arcBase + 56f, 52f, false, rimTl, rimSz, style = Stroke(1.00f * density, cap = StrokeCap.Round))
            drawArc(SPUTNIK_CHROME_LEFT_RIM_COOL.copy(alpha = 0.62f * mix * fade), 135f, 82f, false, rimTl, rimSz, style = Stroke(0.90f * density, cap = StrokeCap.Round))
        }
    }
    val seamHalf = bodyR * 0.95f
    drawLine(lerp(Color(0xFF282F3D), Color(0xFF070B15), mix).copy(alpha = (0.58f + 0.24f * mix) * fade), Offset(-0.32f * density, -seamHalf), Offset(-0.32f * density, seamHalf), (0.60f + (SPUTNIK_SEAM_DARK_DP - 0.60f) * mix) * density, StrokeCap.Round)
    drawLine(lerp(Color(0xFFEAF0FA), sunTint, mix).copy(alpha = (0.48f + 0.36f * mix) * fade), Offset(0.36f * density, -seamHalf), Offset(0.36f * density, seamHalf), (0.50f + (SPUTNIK_SEAM_LIGHT_DP - 0.50f) * mix) * density, StrokeCap.Round)
    val baseGlint = max(0f, cos(rho - 0.6f)).pow(20f)
    if (baseGlint > 0.02f && mix < 0.95f) {
        drawCircle(Color.White.copy(alpha = baseGlint * (1f - mix) * fade), bodyR * 0.55f, Offset(bodyR * 0.30f, bodyR * v.glintBiasY))
    }
    if (gloss.solarGlintAlpha > 0.02f) {
        val gPos = Offset(gloss.solarGlintOffsetX * bodyR, gloss.solarGlintOffsetY * bodyR)
        val rayLen = computeSputnikGlintRayLength(bodyR, gloss.starFlareAlpha)
        val haloR = bodyR * (0.28f + 0.14f * gloss.starFlareAlpha)
        drawCircle(
            Brush.radialGradient(listOf(Color.White.copy(alpha = gloss.solarGlintAlpha * 0.85f * fade), lerp(Color(0xFFDCEBFF), Color(0xFFFFE296), v.goldWarmth).copy(alpha = gloss.solarGlintAlpha * 0.28f * fade), Color.Transparent), gPos, haloR),
            radius = haloR, center = gPos,
        )
        val flareColor = Color(0xFFFFFEF8).copy(alpha = (0.48f + 0.52f * gloss.starFlareAlpha) * mix * fade)
        val waist = (0.95f + 0.65f * gloss.starFlareAlpha) * density
        withTransform({ translate(gPos.x, gPos.y); rotate(12f + sin(elapsedSec * 1.1f) * 7f, Offset.Zero) }) {
            drawSputnikDiamondStar(rayLen, waist, flareColor)
            drawSputnikDiamondStar(rayLen * 0.40f, waist * 0.58f, flareColor.copy(alpha = flareColor.alpha * 0.62f), rotateDeg = 45f)
            drawCircle(Color.White.copy(alpha = gloss.solarGlintAlpha * fade), 1.35f * density, Offset.Zero)
        }
    }
}

internal fun DrawScope.drawSputnikAccumulatedRings(
    bodyR: Float, fade: Float, ringCount: Int, ringFade: Float, passId: Int, elapsedSec: Float,
) {
    val alphaBase = (fade * ringFade).coerceIn(0f, 1f)
    if (ringCount <= 0 || alphaBase <= 0.01f) return
    selectSputnikRingShades(ringCount, passId).forEachIndexed { idx, shade ->
        val breathe = 0.86f + 0.14f * sin(elapsedSec * (1.8f + idx * 0.45f) + idx * 1.9f)
        val radius = bodyR * (1.42f + idx * 0.44f)
        drawCircle(shade.color.copy(alpha = (0.48f - idx * 0.06f) * alphaBase * breathe), radius, Offset.Zero, style = Stroke((1.15f - idx * 0.12f) * density))
    }
}

internal fun DrawScope.drawSputnikDischargeBurst(bodyR: Float, fade: Float, dischargeProgress: Float, passId: Int) {
    if (dischargeProgress !in 0f..1f || fade <= 0.01f) return
    val p = dischargeProgress.coerceIn(0f, 1f)
    val shades = selectSputnikRingShades(SPUTNIK_MAX_RINGS, passId)
    val collapseFactor = if (p < 0.24f) 1f - 0.55f * (p / 0.24f) else 0.45f + 4.8f * ((p - 0.24f) / 0.76f).pow(0.75f)
    val ringAlpha = (1f - p).pow(1.35f) * 0.72f * fade
    shades.forEachIndexed { idx, shade ->
        drawCircle(shade.color.copy(alpha = ringAlpha * (1f - idx * 0.14f)), bodyR * (1.42f + idx * 0.44f) * collapseFactor, Offset.Zero, style = Stroke(1.3f * density))
    }
    if (p < 0.45f) {
        val f = computeSputnikFlashRing(p, 0.45f, fade)
        val gR = bodyR * (f.radiusFactor + 0.65f + 0.55f * p)
        drawCircle(
            Brush.radialGradient(0.00f to Color.White.copy(alpha = f.centerAlpha), 0.38f to Color.Transparent, 0.66f to Color.White.copy(alpha = f.rimAlpha * 0.58f), 0.84f to SputnikRingShade.LUNAR_GOLD.color.copy(alpha = f.rimAlpha * 0.42f), 1.00f to Color.Transparent, center = Offset.Zero, radius = gR),
            radius = gR, center = Offset.Zero,
        )
        drawCircle(Color(0xFFFFF2CF).copy(alpha = f.rimAlpha * 0.85f), bodyR * (1.06f + 1.35f * p), Offset.Zero, style = Stroke(1.25f * density))
    }
    val sparkR = bodyR * (1.3f + 4.2f * (1f - (1f - p).pow(2f)))
    for (i in 0 until 8) {
        val a = i * (PI.toFloat() / 4f) + p * 0.6f
        drawCircle(shades[i % shades.size].color.copy(alpha = (1f - p) * 0.78f * fade), (1.3f - 0.5f * p) * density, Offset(cos(a) * sparkR, sin(a) * sparkR))
    }
}

internal fun DrawScope.drawSputnikTapPattern(
    pattern: SputnikSignalPattern, bodyR: Float, fade: Float, progress: Float, aura: Float, seed: Int,
) {
    if (progress !in 0f..1f || fade <= 0.01f) return
    val p = progress.coerceIn(0f, 1f)
    val e = 1f - (1f - p).pow(2.2f)
    val baseTint = lerp(Color(0xFFC6D8EE), Color(0xFFE6CFA0), aura)
    val inv = computeSputnikTapPatternFade(p)
    val rWide = computeSputnikWideWaveRadius(bodyR, min(size.width, size.height), p)
    val wStroke = computeSputnikWideWaveStrokeDp(p) * density
    val wAlpha = computeSputnikWideWaveAlpha(p, fade)
    when (pattern) {
        SputnikSignalPattern.RADIO_RIPPLE -> {
            drawCircle(baseTint.copy(alpha = wAlpha * 0.58f), rWide, Offset.Zero, style = Stroke(wStroke))
            drawCircle(baseTint.copy(alpha = inv * 0.78f * fade), bodyR * (1.2f + 4.3f * e), Offset.Zero, style = Stroke(1.35f * density))
            if (p > 0.10f) {
                val e2 = 1f - (1f - ((p - 0.10f) / 0.90f).coerceIn(0f, 1f)).pow(2.1f)
                drawCircle(baseTint.copy(alpha = inv * 0.56f * fade), bodyR * (1.2f + 3.5f * e2), Offset.Zero, style = Stroke(1.05f * density))
            }
        }
        SputnikSignalPattern.ORBITAL_ARC -> {
            val r = bodyR * (1.8f + 2.9f * e); val oval = Size(r * 2f, r * 0.88f); val tl = Offset(-r, -r * 0.44f)
            for (tilt in floatArrayOf(28f, -28f)) {
                withTransform({ rotate(tilt + e * 30f * if (tilt > 0f) 1f else -1f, Offset.Zero) }) {
                    drawArc(baseTint.copy(alpha = inv * 0.74f * fade), 10f, 160f, false, tl, oval, style = Stroke(1.1f * density, cap = StrokeCap.Round))
                    drawArc(baseTint.copy(alpha = inv * 0.46f * fade), 190f, 140f, false, tl, oval, style = Stroke(0.9f * density, cap = StrokeCap.Round))
                }
            }
        }
        SputnikSignalPattern.RETICLE_CROSS -> {
            val inner = bodyR * (1.45f + 1.85f * e); val outer = inner + bodyR * (0.95f + 1.15f * e)
            drawCircle(baseTint.copy(alpha = inv * 0.44f * fade), inner * 1.15f, Offset.Zero, style = Stroke(0.85f * density))
            withTransform({ rotate(e * 36f, Offset.Zero) }) {
                for (i in 0 until 4) {
                    val a = i * (PI.toFloat() / 2f)
                    drawLine(baseTint.copy(alpha = inv * 0.80f * fade), Offset(cos(a) * inner, sin(a) * inner), Offset(cos(a) * outer, sin(a) * outer), 1.15f * density, StrokeCap.Round)
                }
            }
        }
        SputnikSignalPattern.STAR_FLARE -> {
            val mainArm = bodyR * (1.85f + 3.4f * e)
            val d = mainArm * 0.56f * 0.707f
            withTransform({ rotate((seed % 4) * 11f + e * 12f, Offset.Zero) }) {
                val c = baseTint.copy(alpha = inv * 0.84f * fade)
                drawLine(c, Offset(-mainArm, 0f), Offset(mainArm, 0f), 1.2f * density, StrokeCap.Round)
                drawLine(c, Offset(0f, -mainArm), Offset(0f, mainArm), 1.2f * density, StrokeCap.Round)
                drawLine(c.copy(alpha = c.alpha * 0.65f), Offset(-d, -d), Offset(d, d), 0.9f * density, StrokeCap.Round)
                drawLine(c.copy(alpha = c.alpha * 0.65f), Offset(-d, d), Offset(d, -d), 0.9f * density, StrokeCap.Round)
            }
        }
        SputnikSignalPattern.CONSTELLATION_DOTS -> {
            val rng = Random(seed * 4129L + 17L); val dist = bodyR * (1.7f + 2.6f * e)
            val pts = List(5) { i ->
                val a = i * (2f * PI.toFloat() / 5f) + (rng.nextFloat() - 0.5f) * 0.35f + e * 0.22f
                val rr = dist * (0.76f + 0.42f * rng.nextFloat())
                Offset(cos(a) * rr, sin(a) * rr)
            }
            val lineColor = baseTint.copy(alpha = inv * 0.48f * fade)
            for (i in 0 until pts.size - 1) drawLine(lineColor, pts[i], pts[i + 1], 0.85f * density, StrokeCap.Round)
            pts.forEach { drawCircle(Color.White.copy(alpha = inv * 0.86f * fade), 1.55f * density, it) }
        }
        SputnikSignalPattern.MORSE_RING -> {
            val rOut = bodyR * (1.40f + 3.25f * e); val rIn = bodyR * (1.18f + 2.20f * e)
            val szW = Size(rWide * 2f, rWide * 2f); val tlW = Offset(-rWide, -rWide)
            val szOut = Size(rOut * 2f, rOut * 2f); val tlOut = Offset(-rOut, -rOut); val szIn = Size(rIn * 2f, rIn * 2f); val tlIn = Offset(-rIn, -rIn)
            withTransform({ rotate(e * 20f, Offset.Zero) }) { for (i in 0 until 4) { val b = i * 90f; drawArc(baseTint.copy(alpha = wAlpha * 0.56f), b, 42f, false, tlW, szW, style = Stroke(wStroke, cap = StrokeCap.Round)); drawArc(Color.White.copy(alpha = wAlpha * 0.52f), b + 56f, 12f, false, tlW, szW, style = Stroke(wStroke, cap = StrokeCap.Round)) } }
            withTransform({ rotate(e * 34f, Offset.Zero) }) { for (i in 0 until 4) { val b = i * 90f; drawArc(baseTint.copy(alpha = inv * 0.82f * fade), b, 42f, false, tlOut, szOut, style = Stroke(1.30f * density, cap = StrokeCap.Round)); drawArc(Color.White.copy(alpha = inv * 0.78f * fade), b + 56f, 12f, false, tlOut, szOut, style = Stroke(1.50f * density, cap = StrokeCap.Round)) } }
            withTransform({ rotate(45f - e * 26f, Offset.Zero) }) { for (i in 0 until 4) { val b = i * 90f; drawArc(baseTint.copy(alpha = inv * 0.56f * fade), b, 28f, false, tlIn, szIn, style = Stroke(1.00f * density, cap = StrokeCap.Round)); drawArc(baseTint.copy(alpha = inv * 0.62f * fade), b + 46f, 10f, false, tlIn, szIn, style = Stroke(1.15f * density, cap = StrokeCap.Round)) } }
        }
        SputnikSignalPattern.TWIN_LOBES -> withTransform({ rotate((seed % 6) * 18f, Offset.Zero) }) {
            for (k in 0 until 3) {
                val pw = ((p - k * 0.11f) / 0.78f).coerceIn(0f, 1f); if (pw <= 0.001f) continue
                val r = bodyR * (1.28f + 3.25f * (1f - (1f - pw).pow(2f))); val sz = Size(r * 2f, r * 2f); val tl = Offset(-r, -r)
                val sweep = 66f + k * 8f; val la = inv * (0.82f - k * 0.14f) * fade; val st = Stroke((1.35f - k * 0.18f) * density, cap = StrokeCap.Round)
                drawArc(baseTint.copy(alpha = la), -sweep * 0.5f, sweep, false, tl, sz, style = st); drawArc(baseTint.copy(alpha = la), 180f - sweep * 0.5f, sweep, false, tl, sz, style = st)
            }
        }
        SputnikSignalPattern.HARMONIC_WEB -> {
            val sides = if (seed % 2 == 0) 6 else 8; val step = (2f * PI.toFloat()) / sides
            val rOut = bodyR * (1.42f + 2.95f * e); val rIn = rOut * 0.66f; val rot = e * 22f * (PI.toFloat() / 180f)
            val outerPts = List(sides) { i -> val a = i * step + rot; Offset(cos(a) * rOut, sin(a) * rOut) }
            val innerPts = List(sides) { i -> val a = i * step - rot * 0.8f; Offset(cos(a) * rIn, sin(a) * rIn) }
            for (i in 0 until sides) {
                val j = (i + 1) % sides
                drawLine(baseTint.copy(alpha = inv * 0.66f * fade), outerPts[i], outerPts[j], 0.95f * density, StrokeCap.Round)
                drawLine(baseTint.copy(alpha = inv * 0.42f * fade), innerPts[i], innerPts[j], 0.75f * density, StrokeCap.Round)
                drawLine(baseTint.copy(alpha = inv * 0.34f * fade), innerPts[i], outerPts[i], 0.65f * density, StrokeCap.Round)
            }
            outerPts.forEach { drawCircle(baseTint.copy(alpha = inv * 0.48f * fade), 2.35f * density, it); drawCircle(Color.White.copy(alpha = inv * 0.88f * fade), 1.15f * density, it) }
        }
    }
    if (p < 0.14f) {
        val f = computeSputnikFlashRing(p, 0.14f, fade)
        val gR = bodyR * (f.radiusFactor + 0.38f)
        drawCircle(
            Brush.radialGradient(0.00f to Color.White.copy(alpha = f.centerAlpha), 0.42f to Color.Transparent, 0.72f to Color.White.copy(alpha = f.rimAlpha * 0.65f), 0.86f to baseTint.copy(alpha = f.rimAlpha * 0.45f), 1.00f to Color.Transparent, center = Offset.Zero, radius = gR),
            radius = gR, center = Offset.Zero,
        )
        drawCircle(Color(0xFFFFF8E6).copy(alpha = f.rimAlpha), bodyR * f.radiusFactor, Offset.Zero, style = Stroke(1.35f * density))
    }
}
