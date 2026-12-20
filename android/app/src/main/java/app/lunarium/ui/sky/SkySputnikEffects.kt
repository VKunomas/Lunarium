package app.lunarium.ui.sky

import androidx.compose.runtime.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import kotlin.math.*
import kotlin.random.Random

internal const val SPUTNIK_RING_IDLE_HOLD_SEC = 5.0f
internal const val SPUTNIK_RING_IDLE_FADE_END_SEC = 7.5f
internal const val SPUTNIK_DISCHARGE_DURATION_SEC = 0.72f
internal const val SPUTNIK_MAX_RINGS = 3

internal enum class SputnikSignalPattern {
    RADIO_RIPPLE, ORBITAL_ARC, RETICLE_CROSS, STAR_FLARE, CONSTELLATION_DOTS,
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

internal data class SputnikGlossState(
    val metallicMix: Float,
    val crescentAlpha: Float,
    val horizonBandAlpha: Float,
    val warmBounceAlpha: Float,
    val solarGlintOffsetX: Float,
    val solarGlintOffsetY: Float,
    val solarGlintAlpha: Float,
    val starFlareAlpha: Float,
)

internal fun computeSputnikGlossState(aura: Float, rho: Float, elapsedSec: Float): SputnikGlossState {
    val a = aura.coerceIn(0f, 1f)
    if (a <= 0.001f) return SputnikGlossState(0f, 0f, 0f, 0f, -0.30f, -0.35f, 0f, 0f)
    val sweep = sin(elapsedSec * 2.2f + rho * 0.9f)
    val glintBurst = (0.5f + 0.5f * cos(elapsedSec * 3.1f + rho * 1.4f)).pow(3f)
    val rollFlash = max(0f, cos(rho - 0.6f)).pow(8f)
    val flarePeak = (0.35f + 0.65f * max(glintBurst, rollFlash)).coerceIn(0f, 1f)
    return SputnikGlossState(
        metallicMix = a,
        crescentAlpha = (0.86f * a).coerceIn(0f, 1f),
        horizonBandAlpha = (0.72f * a).coerceIn(0f, 1f),
        warmBounceAlpha = (0.58f * a).coerceIn(0f, 1f),
        solarGlintOffsetX = -0.28f + 0.24f * sweep,
        solarGlintOffsetY = -0.36f + 0.10f * cos(elapsedSec * 1.9f + rho * 0.6f),
        solarGlintAlpha = (a * (0.48f + 0.52f * flarePeak)).coerceIn(0f, 1f),
        starFlareAlpha = (a * flarePeak).coerceIn(0f, 1f),
    )
}

internal fun DrawScope.drawSputnikSphereBody(bodyR: Float, rho: Float, elapsedSec: Float, fade: Float, aura: Float) {
    val gloss = computeSputnikGlossState(aura, rho, elapsedSec)
    val mix = gloss.metallicMix
    drawCircle(
        brush = Brush.radialGradient(
            0.00f to lerp(Color(0xFFF6F9FF), Color.White, mix),
            0.46f to lerp(Color(0xFFA2ACBD), Color(0xFFDDE6F5), mix),
            0.84f to lerp(Color(0xFF454D5D), Color(0xFF1A253C), mix),
            1.00f to lerp(Color(0xFF454D5D), Color(0xFF3E4B66), mix),
            center = Offset(-bodyR * 0.25f, -bodyR * 0.25f),
            radius = bodyR * 1.4f,
        ),
        radius = bodyR, center = Offset.Zero, alpha = fade,
    )
    if (mix > 0.01f) {
        val spherePath = Path().apply { addOval(Rect(center = Offset.Zero, radius = bodyR)) }
        clipPath(spherePath) {
            withTransform({ rotate(-16f, pivot = Offset.Zero) }) {
                drawRect(
                    brush = Brush.verticalGradient(
                        0.00f to Color.Transparent,
                        0.38f to Color(0xFF162138).copy(alpha = gloss.horizonBandAlpha * 0.65f * fade),
                        0.55f to Color(0xFF0A1020).copy(alpha = gloss.horizonBandAlpha * fade),
                        0.72f to Color(0xFF283A5C).copy(alpha = gloss.horizonBandAlpha * 0.45f * fade),
                        1.00f to Color.Transparent,
                        startY = -bodyR, endY = bodyR,
                    ),
                    topLeft = Offset(-bodyR * 1.4f, -bodyR), size = Size(bodyR * 2.8f, bodyR * 2f),
                )
            }
            val bounceR = bodyR * 1.15f
            val bounceC = Offset(bodyR * 0.22f, bodyR * 0.92f)
            drawCircle(
                brush = Brush.radialGradient(
                    0.00f to Color(0xFFFFE6A3).copy(alpha = gloss.warmBounceAlpha * fade),
                    0.50f to Color(0xFFD9A34E).copy(alpha = gloss.warmBounceAlpha * 0.42f * fade),
                    1.00f to Color.Transparent,
                    center = bounceC, radius = bounceR,
                ),
                radius = bounceR, center = bounceC,
            )
            val sheenC = Offset(-bodyR * 0.36f, -bodyR * 0.42f)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color.White.copy(alpha = gloss.crescentAlpha * 0.72f * fade), Color(0xFFFFF2CF).copy(alpha = gloss.crescentAlpha * 0.22f * fade), Color.Transparent),
                    center = sheenC, radius = bodyR * 0.76f,
                ),
                radius = bodyR * 0.76f, center = sheenC,
            )
            val inset = bodyR * 0.14f
            drawArc(
                Color(0xFFFFFDF6).copy(alpha = gloss.crescentAlpha * 0.92f * fade), 194f, 82f, false,
                Offset(-bodyR + inset, -bodyR + inset), Size((bodyR - inset) * 2f, (bodyR - inset) * 2f),
                style = Stroke(1.65f * density * (0.65f + 0.35f * mix), cap = StrokeCap.Round),
            )
            val rimIn = bodyR * 0.12f
            drawArc(
                Color(0xFFFFDC8C).copy(alpha = gloss.warmBounceAlpha * 0.85f * fade), 22f, 88f, false,
                Offset(-bodyR + rimIn, -bodyR + rimIn), Size((bodyR - rimIn) * 2f, (bodyR - rimIn) * 2f),
                style = Stroke(1.15f * density, cap = StrokeCap.Round),
            )
        }
        drawCircle(Color(0xFFFFDC82).copy(alpha = 0.80f * aura * fade), radius = bodyR * 1.07f, center = Offset.Zero, style = Stroke(1.35f * density))
    }
    val seamHalf = bodyR * 0.94f
    drawLine(lerp(Color(0xFF282F3D), Color(0xFF101726), mix).copy(alpha = (0.62f + 0.24f * mix) * fade), Offset(-0.45f * density, -seamHalf), Offset(-0.45f * density, seamHalf), (0.95f + 0.20f * mix) * density, StrokeCap.Round)
    drawLine(lerp(Color(0xFFEAF0FA), Color(0xFFFFF4D6), mix).copy(alpha = (0.52f + 0.42f * mix) * fade), Offset(0.65f * density, -seamHalf), Offset(0.65f * density, seamHalf), (0.85f + 0.25f * mix) * density, StrokeCap.Round)
    val baseGlint = max(0f, cos(rho - 0.6f)).pow(20f)
    if (baseGlint > 0.02f && mix < 0.95f) {
        drawCircle(Color.White.copy(alpha = baseGlint * (1f - mix) * fade), bodyR * 0.55f, Offset(-bodyR * 0.3f, -bodyR * 0.35f))
    }
    if (gloss.solarGlintAlpha > 0.02f) {
        val gPos = Offset(gloss.solarGlintOffsetX * bodyR, gloss.solarGlintOffsetY * bodyR)
        val haloR = bodyR * (0.44f + 0.26f * gloss.starFlareAlpha)
        drawCircle(
            Brush.radialGradient(listOf(Color.White.copy(alpha = gloss.solarGlintAlpha * fade), Color(0xFFFFEAAC).copy(alpha = gloss.solarGlintAlpha * 0.45f * fade), Color.Transparent), gPos, haloR),
            radius = haloR, center = gPos,
        )
        val rayLen = bodyR * (0.40f + 0.52f * gloss.starFlareAlpha)
        val diagLen = rayLen * 0.36f * 0.707f
        val flareColor = Color(0xFFFFFDF4).copy(alpha = gloss.starFlareAlpha * 0.96f * fade)
        withTransform({ translate(gPos.x, gPos.y); rotate(14f + sin(elapsedSec * 1.1f) * 8f, Offset.Zero) }) {
            drawLine(flareColor, Offset(-rayLen, 0f), Offset(rayLen, 0f), 1.05f * density, StrokeCap.Round)
            drawLine(flareColor, Offset(0f, -rayLen), Offset(0f, rayLen), 1.05f * density, StrokeCap.Round)
            val sub = flareColor.copy(alpha = flareColor.alpha * 0.58f)
            drawLine(sub, Offset(-diagLen, -diagLen), Offset(diagLen, diagLen), 0.72f * density, StrokeCap.Round)
            drawLine(sub, Offset(-diagLen, diagLen), Offset(diagLen, -diagLen), 0.72f * density, StrokeCap.Round)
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
        val gA = (1f - p / 0.45f).pow(1.2f) * 0.86f * fade
        val gR = bodyR * (1.8f + 1.6f * p)
        drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = gA), SputnikRingShade.LUNAR_GOLD.color.copy(alpha = gA * 0.4f), Color.Transparent), Offset.Zero, gR), gR, Offset.Zero)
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
    val baseTint = lerp(Color(0xFFC6D8EE), Color(0xFFE6CFA0), aura)
    val inv = (1f - p).pow(1.35f)
    when (pattern) {
        SputnikSignalPattern.RADIO_RIPPLE -> {
            drawCircle(baseTint.copy(alpha = inv * 0.78f * fade), bodyR * (1.2f + 4.3f * p), Offset.Zero, style = Stroke(1.35f * density))
            if (p > 0.16f) {
                val p2 = ((p - 0.16f) / 0.84f).coerceIn(0f, 1f)
                drawCircle(baseTint.copy(alpha = (1f - p2).pow(1.35f) * 0.54f * fade), bodyR * (1.2f + 3.7f * p2), Offset.Zero, style = Stroke(1.05f * density))
            }
        }
        SputnikSignalPattern.ORBITAL_ARC -> {
            val r = bodyR * (1.8f + 2.9f * p); val oval = Size(r * 2f, r * 0.88f); val tl = Offset(-r, -r * 0.44f)
            for (tilt in floatArrayOf(28f, -28f)) {
                withTransform({ rotate(tilt + p * 26f * if (tilt > 0f) 1f else -1f, Offset.Zero) }) {
                    drawArc(baseTint.copy(alpha = inv * 0.74f * fade), 10f, 160f, false, tl, oval, style = Stroke(1.1f * density, cap = StrokeCap.Round))
                    drawArc(baseTint.copy(alpha = inv * 0.46f * fade), 190f, 140f, false, tl, oval, style = Stroke(0.9f * density, cap = StrokeCap.Round))
                }
            }
        }
        SputnikSignalPattern.RETICLE_CROSS -> {
            val inner = bodyR * (1.45f + 1.8f * p); val outer = inner + bodyR * (0.95f + 1.2f * p)
            drawCircle(baseTint.copy(alpha = inv * 0.42f * fade), inner * 1.15f, Offset.Zero, style = Stroke(0.85f * density))
            withTransform({ rotate(p * 32f, Offset.Zero) }) {
                for (i in 0 until 4) {
                    val a = i * (PI.toFloat() / 2f)
                    drawLine(baseTint.copy(alpha = inv * 0.80f * fade), Offset(cos(a) * inner, sin(a) * inner), Offset(cos(a) * outer, sin(a) * outer), 1.15f * density, StrokeCap.Round)
                }
            }
        }
        SputnikSignalPattern.STAR_FLARE -> {
            val mainArm = bodyR * (1.8f + 3.8f * sin(PI.toFloat() * p.coerceAtMost(0.65f) / 0.65f).coerceAtLeast(0f))
            val d = mainArm * 0.56f * 0.707f
            withTransform({ rotate((seed % 4) * 11f, Offset.Zero) }) {
                val c = baseTint.copy(alpha = inv * 0.84f * fade)
                drawLine(c, Offset(-mainArm, 0f), Offset(mainArm, 0f), 1.2f * density, StrokeCap.Round)
                drawLine(c, Offset(0f, -mainArm), Offset(0f, mainArm), 1.2f * density, StrokeCap.Round)
                drawLine(c.copy(alpha = c.alpha * 0.65f), Offset(-d, -d), Offset(d, d), 0.9f * density, StrokeCap.Round)
                drawLine(c.copy(alpha = c.alpha * 0.65f), Offset(-d, d), Offset(d, -d), 0.9f * density, StrokeCap.Round)
            }
        }
        SputnikSignalPattern.CONSTELLATION_DOTS -> {
            val rng = Random(seed * 4129L + 17L); val dist = bodyR * (1.7f + 2.6f * p)
            val pts = List(5) { i ->
                val a = i * (2f * PI.toFloat() / 5f) + (rng.nextFloat() - 0.5f) * 0.35f + p * 0.18f
                val rr = dist * (0.76f + 0.42f * rng.nextFloat())
                Offset(cos(a) * rr, sin(a) * rr)
            }
            val lineColor = baseTint.copy(alpha = inv * 0.48f * fade)
            for (i in 0 until pts.size - 1) drawLine(lineColor, pts[i], pts[i + 1], 0.85f * density, StrokeCap.Round)
            pts.forEach { drawCircle(Color.White.copy(alpha = inv * 0.86f * fade), 1.55f * density, it) }
        }
    }
    if (p < 0.38f) {
        val gAlpha = (1f - p / 0.38f) * 0.84f * fade; val gR = bodyR * 1.65f
        drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = gAlpha), baseTint.copy(alpha = gAlpha * 0.42f), Color.Transparent), Offset.Zero, gR), gR, Offset.Zero)
    }
}
