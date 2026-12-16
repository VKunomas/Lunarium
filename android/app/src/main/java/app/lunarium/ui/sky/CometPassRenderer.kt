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

private fun distantDriftProgress(k: Float): Float = k.coerceIn(0f, 1f)

internal fun cometPassAt(sessionSec: Float, unlockedAurora: Boolean = false): CometPass? {
    if (sessionSec < STARTUP_SPUTNIK_MORATORIUM_SEC) return null
    val rel = sessionSec - STARTUP_SPUTNIK_MORATORIUM_SEC
    val cycleSec = 6f * RARE_EVENT_SLOT_SEC
    val cycleIdx = (rel / cycleSec).toInt()
    val inCycle = rel - cycleIdx * cycleSec

    val rng = Random(cycleIdx * 12997L + 31337L)
    val startOffset = if (cycleIdx == 0) 9.5f + rng.nextFloat() * 3.0f else 16.0f + rng.nextFloat() * 5.2f
    val dur = 28f + rng.nextFloat() * 8.0f
    val inPass = inCycle - startOffset
    if (inPass < 0f || inPass >= dur) return null

    val dir = if (cycleIdx % 2 == 0) -1f else 1f
    val yFrac = when (cycleIdx % 4) {
        0 -> 0.09f + rng.nextFloat() * 0.11f
        1 -> 0.63f + rng.nextFloat() * 0.14f
        2 -> 0.23f + rng.nextFloat() * 0.11f
        else -> 0.50f + rng.nextFloat() * 0.10f
    }
    val angleDeg = when (cycleIdx % 3) {
        0 -> 8f + rng.nextFloat() * 6f
        1 -> 23f + rng.nextFloat() * 9f
        else -> 15f + rng.nextFloat() * 7f
    }
    val diveSign = when {
        yFrac < 0.26f -> 1f
        yFrac > 0.56f -> -1f
        else -> if (cycleIdx % 2 == 0) 1f else -1f
    }
    val slope = dir * diveSign * tan(angleDeg * (PI.toFloat() / 180f))
    val bendFrac = (if (cycleIdx % 2 == 0) 1f else -1f) * (0.025f + rng.nextFloat() * 0.045f)
    val scale = 0.58f + rng.nextFloat() * 0.47f
    val shape = CometShape.entries[cycleIdx % CometShape.entries.size]
    val palette = if (unlockedAurora && cycleIdx % 3 == 1) {
        CometPalette.AURORA_OPAL
    } else {
        BASE_COMET_PALETTES[(cycleIdx + 1) % BASE_COMET_PALETTES.size]
    }

    val sizeFactor = 0.86f + 0.24f * ((scale - 0.58f) / 0.47f)
    val baseIon = 232f + rng.nextFloat() * 48f
    val baseDust = 212f + rng.nextFloat() * 42f
    val (ionMul, dustMul, fanBase, angleRad) = when (shape) {
        CometShape.SLENDER_VEIL -> floatArrayOf(1.14f, 0.88f, 26f + rng.nextFloat() * 5f, 0.05f)
        CometShape.TWIN_VEIL -> floatArrayOf(1.06f, 0.96f, 34f + rng.nextFloat() * 6f, 0.24f)
        CometShape.CURVING_PLUME -> floatArrayOf(0.94f, 1.12f, 44f + rng.nextFloat() * 12f, 0.26f)
        CometShape.MISTY_TEARDROP -> floatArrayOf(0.96f, 1.02f, 38f + rng.nextFloat() * 10f, 0.14f)
    }

    return CometPass(
        passId = cycleIdx + 1, elapsed = inPass, dur = dur, yFrac = yFrac, dir = dir,
        slope = slope, bendFrac = bendFrac, scale = scale, shape = shape, palette = palette,
        ionLenDp = (baseIon * ionMul * sizeFactor).coerceIn(215f, 340f),
        dustLenDp = (baseDust * dustMul * sizeFactor).coerceIn(195f, 315f),
        dustFanWidthDp = fanBase * sizeFactor, dustAngleRad = angleRad,
        particleCount = 22 + rng.nextInt(10),
        gossamerBoost = unlockedAurora,
    )
}

internal fun cometHeadPosition(pass: CometPass, width: Float, height: Float, density: Float): Offset =
    cometPosAt(pass, pass.progress, width, height, density)

private fun cometPosAt(pass: CometPass, tLinear: Float, width: Float, height: Float, density: Float): Offset {
    val t = distantDriftProgress(tLinear)
    val margin = 240f * density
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
    val ctrlY = dustEndY * when (pass.shape) {
        CometShape.MISTY_TEARDROP -> 0.16f
        CometShape.CURVING_PLUME -> 0.44f
        CometShape.SLENDER_VEIL -> 0.22f
        CometShape.TWIN_VEIL -> 0.32f
    }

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
        val softA = a.coerceAtMost(0.72f)
        drawCircle(
            brush = Brush.radialGradient(
                0.00f to color.copy(alpha = softA * 0.86f),
                0.26f to color.copy(alpha = softA * 0.50f),
                0.56f to color.copy(alpha = softA * 0.20f),
                0.82f to color.copy(alpha = softA * 0.05f),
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
    val steps = 30
    val stepSpan = dustLen / steps
    val halfFan = pass.dustFanWidthDp * 0.94f * density
    val baseLat = 4.0f * pass.scale * density
    val outerMul = when (pass.shape) {
        CometShape.SLENDER_VEIL -> 0.072f
        CometShape.CURVING_PLUME -> 0.120f
        else -> 0.102f
    }
    for (i in 0 until steps) {
        val u = 0.015f + (i.toFloat() / (steps - 1)) * 0.955f
        val pt = quadPoint(u, ctrlX, ctrlY, endX, endY)
        val ang = quadTangentAngle(u, ctrlX, ctrlY, endX, endY)
        val envelope = if (pass.shape == CometShape.MISTY_TEARDROP) {
            0.24f + 0.78f * sin(PI.toFloat() * u.pow(0.68f))
        } else {
            0.20f + 0.80f * u.pow(0.72f)
        }
        val latR = baseLat + halfFan * envelope
        val longR = max(latR * 1.85f, stepSpan * 2.15f)
        val fadeTail = (1f - u).pow(1.05f)
        val mistColor = if (u < 0.36f) pass.palette.dustInner else pass.palette.dustOuter
        drawMistPuff(pt, ang, longR * 1.24f, latR * 1.58f, pass.palette.dustOuter, 0.042f * fadeTail * alphaMul)
        drawMistPuff(pt, ang, longR, latR, mistColor, outerMul * fadeTail * alphaMul)
        if (u <= 0.72f && pass.shape != CometShape.SLENDER_VEIL) {
            val innerFade = (1f - u / 0.74f).pow(1.10f)
            drawMistPuff(pt, ang, longR * 0.94f, latR * 0.48f, pass.palette.dustInner, 0.062f * innerFade * alphaMul)
        }
    }
}

private fun DrawScope.drawIonMist(pass: CometPass, ionLen: Float, alphaMul: Float) {
    val steps = 26
    val stepSpan = ionLen / steps
    val bendSign = if (pass.bendFrac >= 0f) -1f else 1f
    val ionCtrlX = -ionLen * 0.48f
    val ionCtrlY = bendSign * ionLen * 0.018f
    val ionEndX = -ionLen
    val ionEndY = bendSign * ionLen * 0.040f
    val widen = when (pass.shape) {
        CometShape.SLENDER_VEIL -> 6.4f
        CometShape.TWIN_VEIL -> 8.8f
        CometShape.CURVING_PLUME -> 10.0f
        CometShape.MISTY_TEARDROP -> 11.6f
    }

    for (i in 0 until steps) {
        val u = 0.015f + (i.toFloat() / (steps - 1)) * 0.950f
        val pt = quadPoint(u, ionCtrlX, ionCtrlY, ionEndX, ionEndY)
        val ang = quadTangentAngle(u, ionCtrlX, ionCtrlY, ionEndX, ionEndY)
        val latR = (2.8f + widen * u.pow(0.72f)) * pass.scale * density
        val longR = max(latR * 2.2f, stepSpan * 2.1f)
        val fadeTail = (1f - u).pow(1.05f)
        drawMistPuff(pt, ang, longR, latR, pass.palette.ionOuter, 0.090f * fadeTail * alphaMul)
        if (u <= 0.86f) {
            val coreFade = (1f - u / 0.88f).pow(1.10f)
            val threadAlpha = (if (pass.gossamerBoost) 0.105f else 0.085f) * coreFade * alphaMul
            drawMistPuff(pt, ang, longR * 0.96f, latR * 0.58f, pass.palette.ionCore, threadAlpha)
        }
    }

    val splayRad = when (pass.shape) {
        CometShape.SLENDER_VEIL -> 0.024f
        CometShape.TWIN_VEIL -> 0.074f
        CometShape.CURVING_PLUME -> 0.048f
        CometShape.MISTY_TEARDROP -> 0.056f
    }
    val subLen = ionLen * 0.80f
    val subSteps = 14
    val subSpan = subLen / subSteps
    for (sign in floatArrayOf(-1f, 1f)) {
        val sx = -subLen * cos(splayRad)
        val sy = sign * subLen * sin(splayRad)
        val ang = atan2(sy, sx)
        for (j in 0 until subSteps) {
            val u = 0.04f + (j.toFloat() / (subSteps - 1)) * 0.90f
            val latR = (2.2f + 3.8f * u) * pass.scale * density
            val longR = max(latR * 2.3f, subSpan * 2.0f)
            val fadeSub = (1f - u).pow(1.15f) * (if (sign > 0f) 0.056f else 0.044f)
            drawMistPuff(Offset(sx * u, sy * u), ang, longR, latR, pass.palette.ionOuter, fadeSub * alphaMul)
        }
    }
}

private fun DrawScope.drawCometDustMotes(
    pass: CometPass, endX: Float, endY: Float, ctrlX: Float, ctrlY: Float, alphaMul: Float,
) {
    val rng = Random(pass.passId * 7907L + 131L)
    val fanHalfPx = pass.dustFanWidthDp * 0.92f * density
    val moteCount = (pass.particleCount * 1.5f).toInt()
    for (i in 0 until moteCount) {
        val u = 0.05f + rng.nextFloat() * 0.87f
        val pt = quadPoint(u, ctrlX, ctrlY, endX, endY)
        val spread = (rng.nextFloat() * 2f - 1f) * fanHalfPx * (0.24f + 0.78f * u)
        val rPx = (0.30f + rng.nextFloat() * 0.38f) * density
        val phase = rng.nextFloat() * (2f * PI.toFloat())
        val speed = 0.9f + rng.nextFloat() * 1.3f
        val drift = 0.58f + 0.42f * (0.5f + 0.5f * sin(pass.elapsed * speed + phase))
        val sway = 1.6f * density * sin(pass.elapsed * 0.8f + phase)
        val pAlpha = ((1f - u).pow(1.05f) * 0.22f * drift * alphaMul).coerceIn(0f, 0.24f)
        if (pAlpha <= 0.015f) continue
        val moteColor = if (i % 3 == 0) pass.palette.ionCore else pass.palette.dustInner
        drawCircle(color = moteColor.copy(alpha = pAlpha), radius = rPx, center = Offset(pt.x, pt.y + spread + sway))
    }
}

private fun DrawScope.drawCometComa(pass: CometPass, fade: Float, flare: Float) {
    val comaAlpha = (fade * (1f + 0.18f * flare)).coerceAtMost(0.98f)
    val outerR = 16.5f * pass.scale * (1f + 0.16f * flare) * density
    drawCircle(
        brush = Brush.radialGradient(
            0.00f to pass.palette.comaCore.copy(alpha = 0.44f * comaAlpha),
            0.30f to pass.palette.comaHalo.copy(alpha = 0.26f * comaAlpha),
            0.64f to pass.palette.ionOuter.copy(alpha = 0.10f * comaAlpha),
            1.00f to Color.Transparent,
            center = Offset.Zero,
            radius = outerR,
        ),
        radius = outerR,
        center = Offset.Zero,
    )
    val midR = 7.8f * pass.scale * (1f + 0.12f * flare) * density
    drawCircle(
        brush = Brush.radialGradient(
            0.00f to pass.palette.comaCore.copy(alpha = 0.64f * comaAlpha),
            0.44f to pass.palette.comaHalo.copy(alpha = 0.30f * comaAlpha),
            1.00f to Color.Transparent,
            center = Offset.Zero,
            radius = midR,
        ),
        radius = midR,
        center = Offset.Zero,
    )
    val pinR = (1.55f * pass.scale).coerceIn(0.85f, 1.35f) * (1f + 0.10f * flare) * density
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
