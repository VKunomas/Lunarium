package app.lunarium.ui.sky

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tan
import kotlin.random.Random

internal enum class CometShape { SLENDER_VEIL, TWIN_VEIL, CURVING_PLUME, MISTY_TEARDROP }

internal enum class CometPalette(
    val comaCore: Color, val comaHalo: Color, val ionCore: Color, val ionOuter: Color, val dustInner: Color, val dustOuter: Color,
) {
    ICE_SILVER(Color(0xFFF0F5F9), Color(0xFFB5CFD6), Color(0xFFD5E4EC), Color(0xFF8CAFC4), Color(0xFFE3E7EC), Color(0xFF9EAAB8)),
    PALE_SAPPHIRE(Color(0xFFF2F6FC), Color(0xFFB8C9E2), Color(0xFFD2E0F4), Color(0xFF7E99C2), Color(0xFFE2E7F0), Color(0xFF9AA7BC)),
    TEAL_MIST(Color(0xFFEFF7F6), Color(0xFFA9CFCB), Color(0xFFC8E0DF), Color(0xFF78A4A6), Color(0xFFE3EAE8), Color(0xFF9BA9A8)),
    CHAMPAGNE_WHISPER(Color(0xFFF7F2EA), Color(0xFFD4C2A8), Color(0xFFC9D8EA), Color(0xFF839AB8), Color(0xFFE6D8C3), Color(0xFFB2A088)),
    AURORA_OPAL(Color(0xFFFFF5DF), Color(0xFFE9C98E), Color(0xFFC4F5EF), Color(0xFF66C7CE), Color(0xFFF3E0C0), Color(0xFFBFA68E)),
}

private val BASE_COMET_PALETTES = listOf(
    CometPalette.ICE_SILVER, CometPalette.PALE_SAPPHIRE, CometPalette.TEAL_MIST, CometPalette.CHAMPAGNE_WHISPER,
)

internal data class CometPass(
    val passId: Int,
    val elapsed: Float,
    val dur: Float,
    val yFrac: Float,
    val dir: Float,
    val slope: Float,
    val bendFrac: Float,
    val scale: Float,
    val shape: CometShape,
    val palette: CometPalette,
    val ionLenDp: Float,
    val dustLenDp: Float,
    val dustFanWidthDp: Float,
    val dustAngleRad: Float,
    val particleCount: Int,
    val gossamerBoost: Boolean = false,
) {
    val progress: Float get() = if (dur > 0f) (elapsed / dur).coerceIn(0f, 1f) else 0f
}

internal fun cometPassFade(progress: Float): Float {
    val edge = min(1f, min(progress / 0.10f, (1f - progress) / 0.10f)).coerceAtLeast(0f)
    return edge * edge * (3f - 2f * edge) * 0.96f
}

private fun distantDriftProgress(k: Float): Float =
    (k - 0.045f * sin(2f * PI.toFloat() * k)).coerceIn(0f, 1f)

internal fun cometPassAt(sessionSec: Float, unlockedAurora: Boolean = false): CometPass? {
    if (sessionSec < STARTUP_SPUTNIK_MORATORIUM_SEC) return null
    val rel = sessionSec - STARTUP_SPUTNIK_MORATORIUM_SEC
    val cycleSec = 6f * RARE_EVENT_SLOT_SEC
    val cycleIdx = (rel / cycleSec).toInt()
    val inCycle = rel - cycleIdx * cycleSec

    val rng = Random(cycleIdx * 12997L + 31337L)
    val startOffset = if (cycleIdx == 0) 27.5f + rng.nextFloat() * 3.0f else 16.0f + rng.nextFloat() * 14.5f
    val dur = 20f + rng.nextFloat() * 7.0f
    val inPass = inCycle - startOffset
    if (inPass < 0f || inPass >= dur) return null

    val dir = if ((cycleIdx + (cycleIdx / 2)) % 2 == 0) -1f else 1f
    val yFrac = 0.08f + rng.nextFloat() * 0.60f
    val angleDeg = 6f + rng.nextFloat() * 24f
    val diveSign = when {
        yFrac < 0.25f -> 1f
        yFrac > 0.55f -> -1f
        rng.nextFloat() < 0.5f -> 1f
        else -> -1f
    }
    val slope = dir * diveSign * tan(angleDeg * (PI.toFloat() / 180f))
    val bendFrac = (if (rng.nextFloat() < 0.5f) -1f else 1f) * (0.025f + rng.nextFloat() * 0.045f)
    val scale = 0.45f + rng.nextFloat() * 0.33f
    val shape = CometShape.entries[cycleIdx % CometShape.entries.size]
    val palette = if (unlockedAurora && cycleIdx % 3 == 1) {
        CometPalette.AURORA_OPAL
    } else {
        BASE_COMET_PALETTES[(cycleIdx + 1) % BASE_COMET_PALETTES.size]
    }

    val sizeFactor = 0.80f + 0.26f * ((scale - 0.45f) / 0.33f)
    val baseIon = 152f + rng.nextFloat() * 20f
    val baseDust = 148f + rng.nextFloat() * 18f
    val (ionMul, dustMul, fanBase, angleRad) = when (shape) {
        CometShape.SLENDER_VEIL -> floatArrayOf(1.06f, 0.93f, 12f + rng.nextFloat() * 4f, 0.07f)
        CometShape.TWIN_VEIL -> floatArrayOf(1.00f, 0.97f, 20f + rng.nextFloat() * 6f, 0.24f)
        CometShape.CURVING_PLUME -> floatArrayOf(0.94f, 1.06f, 26f + rng.nextFloat() * 8f, 0.22f)
        CometShape.MISTY_TEARDROP -> floatArrayOf(0.96f, 1.00f, 28f + rng.nextFloat() * 8f, 0.14f)
    }

    return CometPass(
        passId = cycleIdx + 1, elapsed = inPass, dur = dur, yFrac = yFrac, dir = dir,
        slope = slope, bendFrac = bendFrac, scale = scale, shape = shape, palette = palette,
        ionLenDp = (baseIon * ionMul * sizeFactor).coerceIn(110f, 195f),
        dustLenDp = (baseDust * dustMul * sizeFactor).coerceIn(110f, 195f),
        dustFanWidthDp = fanBase * sizeFactor, dustAngleRad = angleRad,
        particleCount = 14 + rng.nextInt(7),
        gossamerBoost = unlockedAurora,
    )
}

internal fun cometHeadPosition(pass: CometPass, width: Float, height: Float, density: Float): Offset =
    cometPosAt(pass, pass.progress, width, height, density)

private fun cometPosAt(pass: CometPass, tLinear: Float, width: Float, height: Float, density: Float): Offset {
    val t = distantDriftProgress(tLinear)
    val margin = 165f * density
    val span = width + 2f * margin
    val x = if (pass.dir > 0f) -margin + t * span else width + margin - t * span
    val y = height * pass.yFrac + pass.slope * (x - width * 0.5f) + height * pass.bendFrac * sin(PI.toFloat() * t)
    return Offset(x, y)
}

internal fun DrawScope.drawCometPass(pass: CometPass, flareBoost: Float = 0f) {
    val k = pass.progress
    val fade = cometPassFade(k)
    if (fade <= 0.005f) return

    val flare = flareBoost.coerceIn(0f, 1f)
    val shimmer = if (pass.gossamerBoost) 1.12f + 0.10f * sin(pass.elapsed * 2.1f) else 1f
    val boost = (1f + 0.24f * flare) * shimmer
    val p = cometPosAt(pass, k, size.width, size.height, density)
    val a = cometPosAt(pass, max(0f, k - 0.002f), size.width, size.height, density)
    val b = cometPosAt(pass, min(1f, k + 0.002f), size.width, size.height, density)
    val angDeg = atan2(b.y - a.y, b.x - a.x) * (180f / PI.toFloat())

    val ionLen = pass.ionLenDp * density * (1f + 0.06f * flare)
    val dustLen = pass.dustLenDp * density * (1f + 0.05f * flare)
    val dustEndX = -dustLen * cos(pass.dustAngleRad)
    val dustEndY = dustLen * sin(pass.dustAngleRad) * (if (pass.bendFrac >= 0f) 1f else -1f)
    val ctrlX = dustEndX * 0.44f
    val ctrlY = dustEndY * (if (pass.shape == CometShape.MISTY_TEARDROP) 0.18f else 0.34f)

    withTransform({ translate(p.x, p.y); rotate(angDeg, pivot = Offset.Zero) }) {
        drawDustMist(pass, dustLen, dustEndX, dustEndY, ctrlX, ctrlY, fade * boost)
        drawIonMist(pass, ionLen, fade * boost)
        drawCometDustMotes(pass, dustEndX, dustEndY, ctrlX, ctrlY, fade * boost)
        drawCometComa(pass, fade, flare)
    }
}

private fun quadPoint(u: Float, ctrlX: Float, ctrlY: Float, endX: Float, endY: Float): Offset {
    val oneMinusU = 1f - u
    return Offset(2f * oneMinusU * u * ctrlX + u * u * endX, 2f * oneMinusU * u * ctrlY + u * u * endY)
}

private fun quadTangentAngle(u: Float, ctrlX: Float, ctrlY: Float, endX: Float, endY: Float): Float {
    val oneMinusU = 1f - u
    return atan2(2f * oneMinusU * ctrlY + 2f * u * (endY - ctrlY), 2f * oneMinusU * ctrlX + 2f * u * (endX - ctrlX))
}

/** Draws an elongated radial-gradient mist cloud so both axial and lateral edges dissolve smoothly. */
private fun DrawScope.drawMistPuff(
    center: Offset, angleRad: Float, longR: Float, latR: Float, color: Color, alpha: Float,
) {
    if (alpha <= 0.004f || longR <= 0.5f || latR <= 0.5f) return
    val a = alpha.coerceIn(0f, 0.85f)
    val angDeg = angleRad * (180f / PI.toFloat())
    val scaleY = (latR / longR).coerceIn(0.08f, 1.5f)
    withTransform({ translate(center.x, center.y); rotate(angDeg, pivot = Offset.Zero); scale(1f, scaleY, pivot = Offset.Zero) }) {
        drawCircle(
            brush = Brush.radialGradient(
                0.00f to color.copy(alpha = a),
                0.35f to color.copy(alpha = a * 0.50f),
                0.70f to color.copy(alpha = a * 0.13f),
                1.00f to Color.Transparent,
                center = Offset.Zero,
                radius = longR,
            ),
            radius = longR,
            center = Offset.Zero,
        )
    }
}

private fun DrawScope.drawDustMist(
    pass: CometPass, dustLen: Float, endX: Float, endY: Float, ctrlX: Float, ctrlY: Float, alphaMul: Float,
) {
    val steps = 16
    val stepSpan = dustLen / steps
    val halfFan = pass.dustFanWidthDp * 0.5f * density
    val baseLat = 2.0f * pass.scale * density
    val outerMul = if (pass.shape == CometShape.SLENDER_VEIL) 0.11f else 0.16f
    for (i in 0 until steps) {
        val u = 0.025f + (i.toFloat() / (steps - 1)) * 0.935f
        val pt = quadPoint(u, ctrlX, ctrlY, endX, endY)
        val ang = quadTangentAngle(u, ctrlX, ctrlY, endX, endY)
        val envelope = if (pass.shape == CometShape.MISTY_TEARDROP) {
            0.22f + 0.88f * sin(PI.toFloat() * u.pow(0.70f))
        } else {
            0.20f + 0.80f * u.pow(0.72f)
        }
        val latR = baseLat + halfFan * envelope
        val longR = max(latR * 1.45f, stepSpan * 1.60f)
        val fadeTail = (1f - u).pow(1.90f)
        val mistColor = if (u < 0.36f) pass.palette.dustInner else pass.palette.dustOuter
        drawMistPuff(pt, ang, longR, latR, mistColor, outerMul * fadeTail * alphaMul)
        if (u <= 0.62f && pass.shape != CometShape.SLENDER_VEIL) {
            val innerFade = (1f - u / 0.65f).pow(1.65f)
            drawMistPuff(pt, ang, longR * 0.88f, latR * 0.46f, pass.palette.dustInner, 0.105f * innerFade * alphaMul)
        }
    }
}

private fun DrawScope.drawIonMist(pass: CometPass, ionLen: Float, alphaMul: Float) {
    val steps = 14
    val stepSpan = ionLen / steps
    val bendSign = if (pass.bendFrac >= 0f) -1f else 1f
    val ionCtrlX = -ionLen * 0.48f
    val ionCtrlY = bendSign * ionLen * 0.015f
    val ionEndX = -ionLen
    val ionEndY = bendSign * ionLen * 0.032f
    val widen = if (pass.shape == CometShape.SLENDER_VEIL) 2.8f else 3.8f

    for (i in 0 until steps) {
        val u = 0.02f + (i.toFloat() / (steps - 1)) * 0.93f
        val pt = quadPoint(u, ionCtrlX, ionCtrlY, ionEndX, ionEndY)
        val ang = quadTangentAngle(u, ionCtrlX, ionCtrlY, ionEndX, ionEndY)
        val latR = (1.9f + widen * u.pow(0.75f)) * pass.scale * density
        val longR = max(latR * 2.1f, stepSpan * 1.65f)
        val fadeTail = (1f - u).pow(1.85f)
        drawMistPuff(pt, ang, longR, latR, pass.palette.ionOuter, 0.125f * fadeTail * alphaMul)
        if (u <= 0.78f) {
            val coreFade = (1f - u / 0.80f).pow(1.65f)
            val threadAlpha = (if (pass.gossamerBoost) 0.21f else 0.175f) * coreFade * alphaMul
            drawMistPuff(pt, ang, longR * 0.92f, latR * 0.40f, pass.palette.ionCore, threadAlpha)
        }
    }

    val splayRad = when (pass.shape) {
        CometShape.SLENDER_VEIL -> 0.024f
        CometShape.TWIN_VEIL -> 0.052f
        CometShape.CURVING_PLUME -> 0.040f
        CometShape.MISTY_TEARDROP -> 0.046f
    }
    val subLen = ionLen * 0.68f
    val subSteps = 8
    val subSpan = subLen / subSteps
    for (sign in floatArrayOf(-1f, 1f)) {
        val sx = -subLen * cos(splayRad)
        val sy = sign * subLen * sin(splayRad)
        val ang = atan2(sy, sx)
        for (j in 0 until subSteps) {
            val u = 0.05f + (j.toFloat() / (subSteps - 1)) * 0.88f
            val latR = (1.3f + 2.2f * u) * pass.scale * density
            val longR = max(latR * 2.2f, subSpan * 1.65f)
            val fadeSub = (1f - u).pow(1.90f) * (if (sign > 0f) 0.070f else 0.055f)
            drawMistPuff(Offset(sx * u, sy * u), ang, longR, latR, pass.palette.ionOuter, fadeSub * alphaMul)
        }
    }
}

private fun DrawScope.drawCometDustMotes(
    pass: CometPass, endX: Float, endY: Float, ctrlX: Float, ctrlY: Float, alphaMul: Float,
) {
    val rng = Random(pass.passId * 7907L + 131L)
    val fanHalfPx = pass.dustFanWidthDp * 0.48f * density
    for (i in 0 until pass.particleCount) {
        val u = 0.06f + rng.nextFloat() * 0.80f
        val pt = quadPoint(u, ctrlX, ctrlY, endX, endY)
        val spread = (rng.nextFloat() * 2f - 1f) * fanHalfPx * (0.25f + 0.72f * u)
        val rPx = (0.35f + rng.nextFloat() * 0.40f) * density
        val phase = rng.nextFloat() * (2f * PI.toFloat())
        val speed = 1.0f + rng.nextFloat() * 1.4f
        val drift = 0.68f + 0.32f * (0.5f + 0.5f * sin(pass.elapsed * speed + phase))
        val pAlpha = ((1f - u).pow(1.55f) * 0.26f * drift * alphaMul).coerceIn(0f, 0.28f)
        if (pAlpha <= 0.015f) continue
        val moteColor = if (i % 3 == 0) pass.palette.ionCore else pass.palette.dustInner
        drawCircle(color = moteColor.copy(alpha = pAlpha), radius = rPx, center = Offset(pt.x, pt.y + spread))
    }
}

private fun DrawScope.drawCometComa(pass: CometPass, fade: Float, flare: Float) {
    val comaAlpha = (fade * (1f + 0.18f * flare)).coerceAtMost(0.98f)
    val outerR = 13.8f * pass.scale * (1f + 0.18f * flare) * density
    drawCircle(
        brush = Brush.radialGradient(
            0.00f to pass.palette.comaCore.copy(alpha = 0.50f * comaAlpha),
            0.28f to pass.palette.comaHalo.copy(alpha = 0.30f * comaAlpha),
            0.60f to pass.palette.ionOuter.copy(alpha = 0.11f * comaAlpha),
            1.00f to Color.Transparent,
            center = Offset.Zero,
            radius = outerR,
        ),
        radius = outerR,
        center = Offset.Zero,
    )
    val midR = 7.0f * pass.scale * (1f + 0.14f * flare) * density
    drawCircle(
        brush = Brush.radialGradient(
            0.00f to pass.palette.comaCore.copy(alpha = 0.68f * comaAlpha),
            0.42f to pass.palette.comaHalo.copy(alpha = 0.34f * comaAlpha),
            1.00f to Color.Transparent,
            center = Offset.Zero,
            radius = midR,
        ),
        radius = midR,
        center = Offset.Zero,
    )
    val pinR = (1.95f * pass.scale).coerceIn(0.95f, 1.60f) * (1f + 0.12f * flare) * density
    drawCircle(
        brush = Brush.radialGradient(
            0.00f to Color.White.copy(alpha = 0.94f * comaAlpha),
            0.48f to pass.palette.comaCore.copy(alpha = 0.52f * comaAlpha),
            1.00f to Color.Transparent,
            center = Offset.Zero,
            radius = pinR,
        ),
        radius = pinR,
        center = Offset.Zero,
    )
}
