package app.lunarium.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import app.lunarium.domain.astronomy.SkyDomeMath
import kotlin.math.*
import kotlin.random.Random

internal const val FIELD_STAR_COUNT = 4500
internal const val DEEP_TIER3_STAR_COUNT = 9000
internal const val DEEP_TIER4_STAR_COUNT = 15000
internal const val TOTAL_FIELD_STAR_COUNT = FIELD_STAR_COUNT + DEEP_TIER3_STAR_COUNT + DEEP_TIER4_STAR_COUNT

private const val TIER3_START_FOV_DEG = 56.0
private const val TIER3_FULL_FOV_DEG = 36.0
private const val TIER4_START_FOV_DEG = 44.0
private const val TIER4_FULL_FOV_DEG = 26.0
private const val DEEP_DUST_SEED = 19391

internal data class DeepStarfieldReveal(
    val activeStarCount: Int,
    val tier1Gain: Float,
    val tier2Gain: Float,
)

private fun smoothstep01(raw: Double): Float {
    val t = raw.coerceIn(0.0, 1.0)
    return (t * t * (3.0 - 2.0 * t)).toFloat()
}

private fun sanitizeFovDeg(fovDeg: Double): Double =
    if (fovDeg.isFinite()) {
        fovDeg.coerceIn(SkyDomeMath.COMPASS_MIN_FOV_DEG, SkyDomeMath.MAX_ATLAS_FOV_DEG)
    } else {
        SkyDomeMath.MAX_ATLAS_FOV_DEG
    }

internal fun computeDeepStarfieldReveal(fovDeg: Double): DeepStarfieldReveal {
    val safeFov = sanitizeFovDeg(fovDeg)
    val tier1Gain = smoothstep01((TIER3_START_FOV_DEG - safeFov) / (TIER3_START_FOV_DEG - TIER3_FULL_FOV_DEG))
    val tier2Gain = smoothstep01((TIER4_START_FOV_DEG - safeFov) / (TIER4_START_FOV_DEG - TIER4_FULL_FOV_DEG))
    val activeCount = when {
        tier2Gain > 0f -> TOTAL_FIELD_STAR_COUNT
        tier1Gain > 0f -> FIELD_STAR_COUNT + DEEP_TIER3_STAR_COUNT
        else -> FIELD_STAR_COUNT
    }
    return DeepStarfieldReveal(
        activeStarCount = activeCount,
        tier1Gain = tier1Gain,
        tier2Gain = tier2Gain,
    )
}

private data class DustGrain(
    val hx: Float,
    val hy: Float,
    val hz: Float,
    val rDp: Float,
    val alpha: Float,
    val phase: Float,
    val tier: Byte,
    val color: Color,
)

private val DUST_TINTS = arrayOf(
    Color(0xFFFFFFFF),
    Color(0xFFD2E1FF),
    Color(0xFFBBD2FF),
    Color(0xFFFFECC9),
    Color(0xFFE6ECF8),
)

private class FieldStarBuffer(count: Int) {
    val hx = FloatArray(count)
    val hy = FloatArray(count)
    val hz = FloatArray(count)
    val rDp = FloatArray(count)
    val alpha = FloatArray(count)
    val phase = FloatArray(count)
    val tier = ByteArray(count)
    val color = Array(count) { Color.White }

    fun set(i: Int, g: DustGrain) {
        hx[i] = g.hx; hy[i] = g.hy; hz[i] = g.hz
        rDp[i] = g.rDp; alpha[i] = g.alpha; phase[i] = g.phase
        tier[i] = g.tier; color[i] = g.color
    }
}

private fun FieldStarBuffer.populateDeepTier(
    rng: Random,
    startIndex: Int,
    count: Int,
    tier: Byte,
    minR: Float,
    spanR: Float,
    minAlpha: Float,
    spanAlpha: Float,
) {
    for (offset in 0 until count) {
        val i = startIndex + offset
        val sinAlt = 0.005 + rng.nextDouble() * 0.995
        val cosAlt = sqrt(max(0.0, 1.0 - sinAlt * sinAlt))
        val azRad = rng.nextDouble() * 2.0 * PI
        set(
            i,
            DustGrain(
                hx = (cosAlt * cos(azRad)).toFloat(),
                hy = (cosAlt * sin(azRad)).toFloat(),
                hz = sinAlt.toFloat(),
                rDp = minR + rng.nextFloat() * spanR,
                alpha = minAlpha + rng.nextFloat() * spanAlpha,
                phase = rng.nextFloat() * 6.283f,
                tier = tier,
                color = DUST_TINTS[i % DUST_TINTS.size],
            ),
        )
    }
}

private val SKY_DUST_GRAINS: FieldStarBuffer = Random(7919).let { rng ->
    FieldStarBuffer(TOTAL_FIELD_STAR_COUNT).apply {
        for (i in 0 until FIELD_STAR_COUNT) {
            val sinAlt = 0.005 + rng.nextDouble() * 0.995
            val cosAlt = sqrt(max(0.0, 1.0 - sinAlt * sinAlt))
            val azRad = rng.nextDouble() * 2.0 * PI
            val bucket = i % 100
            val (tier, rDp, alpha) = when {
                bucket < 58 -> Triple(0.toByte(), 0.22f + rng.nextFloat() * 0.22f, 0.30f + rng.nextFloat() * 0.28f)
                bucket < 88 -> Triple(1.toByte(), 0.45f + rng.nextFloat() * 0.27f, 0.48f + rng.nextFloat() * 0.28f)
                else -> Triple(2.toByte(), 0.72f + rng.nextFloat() * 0.36f, 0.68f + rng.nextFloat() * 0.24f)
            }
            set(
                i,
                DustGrain(
                    hx = (cosAlt * cos(azRad)).toFloat(),
                    hy = (cosAlt * sin(azRad)).toFloat(),
                    hz = sinAlt.toFloat(),
                    rDp = rDp,
                    alpha = alpha,
                    phase = rng.nextFloat() * 6.283f,
                    tier = tier,
                    color = DUST_TINTS[i % DUST_TINTS.size],
                ),
            )
        }
        val deepRng = Random(DEEP_DUST_SEED)
        populateDeepTier(deepRng, FIELD_STAR_COUNT, DEEP_TIER3_STAR_COUNT, 3.toByte(), 0.30f, 0.26f, 0.38f, 0.30f)
        populateDeepTier(deepRng, FIELD_STAR_COUNT + DEEP_TIER3_STAR_COUNT, DEEP_TIER4_STAR_COUNT, 4.toByte(), 0.24f, 0.20f, 0.30f, 0.28f)
    }
}

internal fun DrawScope.drawBackgroundDust(
    viewAzDeg: Double,
    viewAltDeg: Double,
    fovDeg: Double,
    density: Float,
    timeSec: Float,
    reducedMotion: Boolean,
    emphasis: Float,
) {
    val azRad = viewAzDeg * PI / 180.0
    val altRad = SkyDomeMath.clampRenderAlt(viewAltDeg) * PI / 180.0
    val cosAlt = cos(altRad); val sinAlt = sin(altRad)
    val cosAz = cos(azRad); val sinAz = sin(azRad)

    val fx = (cosAlt * cosAz).toFloat(); val fy = (cosAlt * sinAz).toFloat(); val fz = sinAlt.toFloat()
    val rx = (-sinAz).toFloat(); val ry = cosAz.toFloat()
    val ux = (-sinAlt * cosAz).toFloat(); val uy = (-sinAlt * sinAz).toFloat(); val uz = cosAlt.toFloat()
    val safeFov = sanitizeFovDeg(fovDeg)
    val reveal = computeDeepStarfieldReveal(safeFov)
    val rHalf = (2.0 * tan((safeFov * 0.5) * PI / 180.0 * 0.5)).toFloat()

    val cx = size.width * 0.5f; val cy = size.height * 0.5f
    val halfSpan = min(size.width, size.height) * 0.5f
    if (halfSpan <= 0f) return
    val dim = 1f - 0.18f * emphasis
    val pad = 6f * density
    val maxProjR = rHalf * ((hypot(cx, cy) + pad) / halfSpan)
    val halfDiagRad = 2.0 * atan((maxProjR * 0.5).toDouble())
    val minDot = cos((halfDiagRad + 0.12).coerceAtMost(PI * 0.5)).toFloat().coerceAtLeast(0.02f)
    val buf = SKY_DUST_GRAINS

    for (i in 0 until reveal.activeStarCount) {
        val x = buf.hx[i]; val y = buf.hy[i]; val z = buf.hz[i]
        val fDot = fx * x + fy * y + fz * z
        if (fDot < minDot) continue
        val k = 2f / (1f + fDot)
        val px = cx + ((rx * x + ry * y) * k / rHalf) * halfSpan
        if (px < -pad || px > size.width + pad) continue
        val py = cy - ((ux * x + uy * y + uz * z) * k / rHalf) * halfSpan
        if (py < -pad || py > size.height + pad) continue

        val tier = buf.tier[i].toInt()
        val horizonFade = if (z < 0.08f) 0.65f + 0.35f * (z / 0.08f).coerceIn(0f, 1f) else 1f
        val a = if (tier <= 2) {
            val wave = if (reducedMotion || tier == 0) 1f else 0.86f + 0.14f * sin(timeSec * 0.92f + buf.phase[i])
            (buf.alpha[i] * wave * dim * horizonFade).coerceIn(0.08f, 0.96f)
        } else {
            val gain = if (tier == 3) reveal.tier1Gain else reveal.tier2Gain
            val wave = if (reducedMotion || tier != 3) 1f else 0.90f + 0.10f * sin(timeSec * 0.78f + buf.phase[i])
            (buf.alpha[i] * gain * wave * dim * horizonFade).coerceIn(0f, 0.96f)
        }
        if (a <= 0.008f) continue
        val r = buf.rDp[i] * density
        val c = buf.color[i]
        val center = Offset(px, py)

        if (tier == 2) {
            drawCircle(c.copy(alpha = a * 0.15f), r * 2.35f, center)
            drawCircle(c.copy(alpha = a * 0.32f), r * 1.45f, center)
        }
        drawCircle(c.copy(alpha = a), r, center)
    }
}
