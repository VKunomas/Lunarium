package app.lunarium.ui.sky

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tan
import kotlin.random.Random

private val WARM_DUST_INNER_TINT = Color(0xFFF3E4C6)
private val WARM_DUST_OUTER_TINT = Color(0xFFCBB696)
private val AMBER_DUST_INNER_TINT = Color(0xFFF6C97D)
private val AMBER_DUST_OUTER_TINT = Color(0xFFC78A3E)
private val TEAL_ION_CORE_TINT = Color(0xFFC8F4EE)
private val TEAL_ION_OUTER_TINT = Color(0xFF5CB8BA)

internal fun cometPassFade(progress: Float): Float {
    val edge = min(1f, min(progress / 0.10f, (1f - progress) / 0.10f)).coerceAtLeast(0f)
    return edge * edge * (3f - 2f * edge) * 0.96f
}

internal fun cometPassAt(
    sessionSec: Float, unlockedAurora: Boolean = false, sessionSalt: Int = 0, moonPhase: Double? = null,
    firstLaunchToday: Boolean = true,
): CometPass? {
    if (sessionSec < STARTUP_SPUTNIK_MORATORIUM_SEC) return null
    val cycleIdx = cometCycleIndexAt(sessionSec)
    val cycleStartSec = cometCycleStartSec(cycleIdx)
    val cycleEndSec = cycleStartSec + cometCycleWindowSec(cycleIdx)

    val salt = sessionSalt and 0x7FFF_FFFF
    val rng = Random(cycleIdx * 12997L + salt * 7919L + 31337L)
    val nominalStartSec = if (cycleIdx == 0) {
        COMET_FIRST_START_MIN_SEC + rng.nextFloat() * (COMET_FIRST_START_MAX_SEC - COMET_FIRST_START_MIN_SEC)
    } else {
        cycleStartSec + COMET_REPEAT_START_OFFSET_MIN_SEC + rng.nextFloat() * 5.2f
    }
    val dur = COMET_DURATION_MIN_SEC + rng.nextFloat() * (COMET_DURATION_MAX_SEC - COMET_DURATION_MIN_SEC)
    val sputnikWindows = collectSputnikWindowsInRange(
        cycleStartSec - COMET_SPUTNIK_SAFETY_GAP_SEC, cycleEndSec + COMET_SPUTNIK_SAFETY_GAP_SEC,
        salt, firstLaunchToday,
    )
    val window = resolveNonOverlappingCometWindow(nominalStartSec, dur, cycleEndSec, sputnikWindows) ?: return null
    val inPass = sessionSec - window.startSec
    if (inPass < 0f || inPass >= dur) return null

    val normMoon = moonPhase?.let { ((it % 1.0) + 1.0) % 1.0 }
    val dir = when {
        normMoon != null -> if (normMoon < 0.5) 1f else -1f
        else -> if (((cycleIdx + salt) and 1) == 0) -1f else 1f
    }
    val bandHash = { idx: Int -> ((((idx * 1103515245L + salt * 12345L) ushr 16) and 0x7FFFL) % 6L).toInt() }
    var band = bandHash(0)
    for (c in 1..cycleIdx) {
        val h = bandHash(c)
        band = if (h == band) (band + 1 + (c and 3)) % 6 else h
    }
    val yFrac = when (band) {
        0 -> 0.08f + rng.nextFloat() * 0.08f
        1 -> 0.17f + rng.nextFloat() * 0.09f
        2 -> 0.27f + rng.nextFloat() * 0.09f
        3 -> 0.38f + rng.nextFloat() * 0.10f
        4 -> 0.62f + rng.nextFloat() * 0.12f
        else -> 0.12f + rng.nextFloat() * 0.10f
    }
    val angleDeg = 3.0f + rng.nextFloat() * 4.5f
    val diveSign = when {
        yFrac < 0.27f -> 1f
        yFrac > 0.56f -> -1f
        else -> if (((cycleIdx + (salt ushr 2)) and 1) == 0) 1f else -1f
    }
    val slope = dir * diveSign * tan(angleDeg * (PI.toFloat() / 180f))
    val bendFrac = (if (((cycleIdx + (salt ushr 4)) and 1) == 0) 1f else -1f) * (0.006f + rng.nextFloat() * 0.012f)
    val scale = if (cycleIdx == 0) 0.90f + rng.nextFloat() * 0.15f else 0.58f + rng.nextFloat() * 0.47f
    val passId = cycleIdx + 1
    val profile = cometProfileForPass(passId, salt)
    val palShift = salt + (salt ushr 4)
    val palette = if (unlockedAurora && cycleIdx >= 1 && (cycleIdx + palShift) % 3 == 1) CometPalette.AURORA_OPAL
        else PASS_COMET_PALETTES[(cycleIdx + palShift) % PASS_COMET_PALETTES.size]

    val sizeFactor = 0.86f + 0.24f * ((scale - 0.58f) / 0.47f)
    val premiereLenMul = if (cycleIdx == 0) 1.18f else 1f
    val baseIon = 232f + rng.nextFloat() * 48f
    val baseDust = 212f + rng.nextFloat() * 42f
    val fanBase = profile.fanBaseMinDp + rng.nextFloat() * profile.fanBaseJitterDp

    return CometPass(
        passId = passId, elapsed = inPass, dur = dur, yFrac = yFrac, dir = dir,
        slope = slope, bendFrac = bendFrac, scale = scale, shape = profile.shape, palette = palette,
        ionLenDp = (baseIon * profile.ionLenMul * sizeFactor * premiereLenMul).coerceIn(100f, 410f),
        dustLenDp = (baseDust * profile.dustLenMul * sizeFactor * premiereLenMul).coerceIn(90f, 355f),
        dustFanWidthDp = (fanBase * sizeFactor).coerceIn(15f, 70f),
        dustAngleRad = profile.dustAngleRad,
        particleCount = 22 + rng.nextInt(10) + if (cycleIdx == 0) 6 else 0,
        gossamerBoost = unlockedAurora,
    )
}

internal fun cometHeadPosition(pass: CometPass, width: Float, height: Float, density: Float): Offset =
    cometPosAt(pass, pass.progress, width, height, density)

private fun cometPosAt(pass: CometPass, tLinear: Float, width: Float, height: Float, density: Float): Offset {
    val t = tLinear.coerceIn(0f, 1f)
    val margin = 240f * density
    val x = if (pass.dir > 0f) -margin + t * (width + 2f * margin) else width + margin - t * (width + 2f * margin)
    val y = height * pass.yFrac + pass.slope * (x - width * 0.5f) + height * pass.bendFrac * sin(PI.toFloat() * t)
    return Offset(x, y)
}

private fun cometHeadAndHeading(pass: CometPass, width: Float, height: Float, density: Float): Pair<Offset, Float> {
    val k = pass.progress
    val p = cometPosAt(pass, k, width, height, density)
    val a = cometPosAt(pass, max(0f, k - 0.002f), width, height, density)
    val b = cometPosAt(pass, min(1f, k + 0.002f), width, height, density)
    return p to atan2(b.y - a.y, b.x - a.x)
}

internal fun cometTapAnchorOffsets(pass: CometPass, width: Float, height: Float, density: Float): List<Offset> {
    val (p, angRad) = cometHeadAndHeading(pass, width, height, density)
    val cosA = cos(angRad); val sinA = sin(angRad)
    val curve = cometTrailCurve(pass, density)
    return buildList(4) {
        add(p)
        for (u in floatArrayOf(0.28f, 0.56f, 0.82f)) {
            val ip = quadPoint(u, curve.ionCtrlX, curve.ionCtrlY, curve.ionEndX, curve.ionEndY)
            val dp = quadPoint(u, curve.dustCtrlX, curve.dustCtrlY, curve.dustEndX, curve.dustEndY)
            val mx = (ip.x + dp.x) * 0.5f; val my = (ip.y + dp.y) * 0.5f
            add(Offset(p.x + mx * cosA - my * sinA, p.y + mx * sinA + my * cosA))
        }
    }
}

internal fun cometTapHitDistance(tap: Offset, pass: CometPass, width: Float, height: Float, density: Float): Float {
    val (p, angRad) = cometHeadAndHeading(pass, width, height, density)
    val cosA = cos(angRad); val sinA = sin(angRad)
    val ionLen = pass.ionLenDp * density; val dustLen = pass.dustLenDp * density
    val dustSign = if (pass.bendFrac >= 0f) 1f else -1f
    var best = (tap - p).getDistance()
    for (u in floatArrayOf(0.18f, 0.38f, 0.58f, 0.78f)) {
        val ix = -ionLen * u; val iy = -dustSign * ionLen * 0.025f * u
        best = min(best, (tap - Offset(p.x + ix * cosA - iy * sinA, p.y + ix * sinA + iy * cosA)).getDistance())
        val dx = -dustLen * cos(pass.dustAngleRad) * u; val dy = dustLen * sin(pass.dustAngleRad) * dustSign * u * 0.78f
        best = min(best, (tap - Offset(p.x + dx * cosA - dy * sinA, p.y + dx * sinA + dy * cosA)).getDistance())
    }
    return best
}

internal fun lerpCometColorSet(a: CometColorSet, b: CometColorSet, t: Float): CometColorSet {
    val k = t.coerceIn(0f, 1f)
    if (k <= 0f) return a
    if (k >= 1f) return b
    return CometColorSet(
        lerp(a.comaCore, b.comaCore, k), lerp(a.comaHalo, b.comaHalo, k),
        lerp(a.ionCore, b.ionCore, k), lerp(a.ionOuter, b.ionOuter, k),
        lerp(a.dustInner, b.dustInner, k), lerp(a.dustOuter, b.dustOuter, k),
    )
}

internal fun resolveCometColorsAndSplit(
    pass: CometPass, paletteOverride: CometPalette?, colorBlend: Float, sessionSalt: Int,
): Pair<CometColorSet, Float> {
    val tapBlend = if (paletteOverride != null) colorBlend.coerceIn(0f, 1f) else 0f
    val natural = naturalCometShimmer(pass, sessionSalt)
    val baseSplit = natural?.blend ?: 0f
    val baseColors = if (natural != null) blendCometSplitColors(pass.palette, natural.duo, natural.blend) else blendCometPalette(pass.palette, null, 0f)
    if (paletteOverride == null || tapBlend <= 0f) return baseColors to baseSplit
    val tapTarget = blendCometSplitColors(pass.palette, splitDuoForPalette(paletteOverride), 1f)
    return lerpCometColorSet(baseColors, tapTarget, tapBlend) to (baseSplit + (1f - baseSplit) * tapBlend)
}

internal fun DrawScope.drawCometPass(
    pass: CometPass, flareBoost: Float = 0f, paletteOverride: CometPalette? = null,
    sparkProgress: Float = -1f, sparkSeed: Int = 0,
    colorBlend: Float = if (paletteOverride != null) 1f else 0f, sparkIntensity: Float = 1f,
    sessionSalt: Int = 0,
) {
    val fade = cometPassFade(pass.progress)
    if (fade <= 0.005f) return
    val profile = cometProfileFor(pass.shape)
    val tapBlend = if (paletteOverride != null) colorBlend.coerceIn(0f, 1f) else 0f
    val (colors, splitBlend) = resolveCometColorsAndSplit(pass, paletteOverride, tapBlend, sessionSalt)
    val flare = flareBoost.coerceIn(0f, 1f)
    val shimmer = if (pass.gossamerBoost) 1.12f + 0.10f * sin(pass.elapsed * 2.1f) else 1f
    val premiereBoost = if (pass.passId == 1) 1.32f else 1f
    val boost = ((1f + 0.24f * flare + 0.08f * (sparkIntensity.coerceIn(1f, 1.5f) - 1f) * tapBlend) * shimmer * premiereBoost).coerceAtMost(1.52f)
    val comaFade = if (pass.passId == 1) (fade * 1.24f).coerceAtMost(1.24f) else fade
    val (p, angRad) = cometHeadAndHeading(pass, size.width, size.height, density)
    val curve = cometTrailCurve(pass, density, flare)
    withTransform({ translate(p.x, p.y); rotate(angRad * (180f / PI.toFloat()), pivot = Offset.Zero) }) {
        drawDustMist(pass, profile, curve, fade * boost, colors, splitBlend)
        drawIonMist(pass, profile, curve, fade * boost, colors, splitBlend)
        drawCometDustMotes(pass, profile, curve, fade * boost, colors)
        drawCometComa(pass, profile, comaFade, flare, colors, splitBlend)
        if (sparkProgress in 0f..1f) drawCometSparkles(pass, curve, fade, sparkProgress, sparkSeed, colors, sparkIntensity, splitActive = splitBlend > 0.05f)
    }
}

internal fun quadPoint(u: Float, ctrlX: Float, ctrlY: Float, endX: Float, endY: Float): Offset {
    val oneMinusU = 1f - u
    return Offset(2f * oneMinusU * u * ctrlX + u * u * endX, 2f * oneMinusU * u * ctrlY + u * u * endY)
}

private fun quadTangentAngle(u: Float, ctrlX: Float, ctrlY: Float, endX: Float, endY: Float): Float {
    val oneMinusU = 1f - u
    return atan2(2f * oneMinusU * ctrlY + 2f * u * (endY - ctrlY), 2f * oneMinusU * ctrlX + 2f * u * (endX - ctrlX))
}

/** Draws an elongated radial-gradient mist cloud so both axial and lateral edges dissolve smoothly. */
private fun DrawScope.drawMistPuff(center: Offset, angleRad: Float, longR: Float, latR: Float, color: Color, alpha: Float) {
    if (alpha <= 0.004f || longR <= 0.5f || latR <= 0.5f) return
    val a = alpha.coerceIn(0f, 0.72f)
    val scaleY = (latR / longR).coerceIn(0.08f, 1.5f)
    withTransform({ translate(center.x, center.y); rotate(angleRad * (180f / PI.toFloat()), pivot = Offset.Zero); scale(1f, scaleY, pivot = Offset.Zero) }) {
        drawCircle(
            Brush.radialGradient(
                0.00f to color.copy(alpha = a * 0.86f), 0.26f to color.copy(alpha = a * 0.50f),
                0.56f to color.copy(alpha = a * 0.20f), 0.82f to color.copy(alpha = a * 0.05f),
                1.00f to Color.Transparent, center = Offset.Zero, radius = longR,
            ),
            radius = longR, center = Offset.Zero,
        )
    }
}

private fun DrawScope.drawDustMist(
    pass: CometPass, profile: CometProfileSpec, curve: CometTrailCurve,
    alphaMul: Float, colors: CometColorSet, colorBlend: Float,
) {
    if (profile.dustOuterAlpha <= 0f && profile.dustInnerAlpha <= 0f && profile.dustHaloAlpha <= 0f) return
    val cb = colorBlend.coerceIn(0f, 1f)
    val mistAlphaMul = alphaMul * (1f + 0.35f * cb)
    val warmBias = (profile.dustWarmBias * (1f - cb)).coerceIn(0f, 1f)
    val innerTint = if (pass.shape == CometShape.CRESCENT_AMBER_SWEEP) AMBER_DUST_INNER_TINT else WARM_DUST_INNER_TINT
    val outerTint = if (pass.shape == CometShape.CRESCENT_AMBER_SWEEP) AMBER_DUST_OUTER_TINT else WARM_DUST_OUTER_TINT
    val dustInnerCol = lerp(colors.dustInner, innerTint, warmBias)
    val dustOuterCol = lerp(colors.dustOuter, outerTint, warmBias)
    val steps = if (pass.shape == CometShape.MISTY_TEARDROP) 18 else 30
    val stepSpan = curve.dustLen / steps
    val halfFan = pass.dustFanWidthDp * 0.94f * density
    val baseLat = 4.0f * pass.scale * density
    val isPlume = pass.shape == CometShape.PURE_DUST_PLUME || pass.shape == CometShape.CRESCENT_AMBER_SWEEP
    val isTeardrop = pass.shape == CometShape.MISTY_TEARDROP
    for (i in 0 until steps) {
        val u = 0.015f + (i.toFloat() / (steps - 1)) * 0.955f
        val pt = quadPoint(u, curve.dustCtrlX, curve.dustCtrlY, curve.dustEndX, curve.dustEndY)
        val ang = quadTangentAngle(u, curve.dustCtrlX, curve.dustCtrlY, curve.dustEndX, curve.dustEndY)
        val envelope = when {
            isTeardrop -> (1f - u * 0.78f).pow(0.85f) * (0.45f + 0.55f * sin(PI.toFloat() * u.pow(0.60f)))
            isPlume -> 0.22f + 0.84f * sin(PI.toFloat() * (u * 0.86f).pow(0.72f))
            else -> 0.20f + 0.80f * u.pow(0.72f)
        }
        val latR = baseLat + halfFan * envelope
        val longR = max(latR * (if (isTeardrop) 1.35f else 1.85f), stepSpan * 2.15f)
        val fadeTail = (1f - u).pow(if (isTeardrop) 1.25f else 1.05f)
        if (profile.dustHaloAlpha > 0f) {
            drawMistPuff(pt, ang, longR * 1.24f, latR * 1.54f, dustOuterCol, (profile.dustHaloAlpha * fadeTail * mistAlphaMul).coerceAtMost(0.95f))
        }
        drawMistPuff(pt, ang, longR, latR, if (u < 0.36f) dustInnerCol else dustOuterCol, (profile.dustOuterAlpha * fadeTail * mistAlphaMul).coerceAtMost(0.95f))
        if (profile.hasInnerDustCore && profile.dustInnerAlpha > 0f && u <= 0.72f) {
            drawMistPuff(pt, ang, longR * 0.94f, latR * 0.48f, dustInnerCol, (profile.dustInnerAlpha * (1f - u / 0.74f).pow(1.10f) * mistAlphaMul).coerceAtMost(0.95f))
        }
    }
}

private fun DrawScope.drawRayPuffs(
    len: Float, angRad: Float, steps: Int, baseLatDp: Float, widenDp: Float, scale: Float,
    color: Color, alpha: Float, forward: Boolean = false, yOffsetPx: Float = 0f,
) {
    if (alpha <= 0.004f || len <= 1f) return
    val signX = if (forward) 1f else -1f
    val dx = signX * cos(angRad); val dy = sin(angRad)
    val drawAng = atan2(dy, dx); val span = len / steps
    for (j in 0 until steps) {
        val u = 0.03f + (j.toFloat() / (steps - 1)) * 0.92f
        val latR = (baseLatDp + widenDp * u.pow(0.75f)) * scale * density
        val longR = max(latR * 2.25f, span * 2.0f)
        val fade = (1f - u).pow(if (forward) 1.18f else 1.08f)
        drawMistPuff(Offset(dx * len * u, dy * len * u + yOffsetPx), drawAng, longR, latR, color, (fade * alpha).coerceAtMost(0.95f))
    }
}

private fun DrawScope.drawIonMist(
    pass: CometPass, profile: CometProfileSpec, curve: CometTrailCurve,
    alphaMul: Float, colors: CometColorSet, colorBlend: Float,
) {
    val hasAnyIon = profile.ionOuterAlpha > 0f || profile.ionCoreAlpha > 0f ||
        profile.secondaryProngAlpha > 0f || profile.wingAlpha > 0f
    if (!hasAnyIon) return
    val cb = colorBlend.coerceIn(0f, 1f)
    val mistAlphaMul = alphaMul * (1f + 0.35f * cb)
    val tealBias = (profile.ionTealBias * (1f - cb)).coerceIn(0f, 1f)
    val ionCoreCol = lerp(colors.ionCore, TEAL_ION_CORE_TINT, tealBias)
    val ionOuterCol = lerp(colors.ionOuter, TEAL_ION_OUTER_TINT, tealBias)
    val coreBoost = if (pass.gossamerBoost) 1.20f else 1f
    if (profile.parallelGapDp > 0f) {
        val halfGap = profile.parallelGapDp * 0.5f * pass.scale * density
        val secOuter = lerp(ionOuterCol, colors.dustOuter, cb)
        val secCore = lerp(ionCoreCol, colors.dustInner, cb)
        drawRayPuffs(curve.ionLen, 0f, 22, 1.9f, profile.ionWidenDp, pass.scale, ionOuterCol, profile.ionOuterAlpha * mistAlphaMul, yOffsetPx = -halfGap)
        drawRayPuffs(curve.ionLen, 0f, 22, 1.1f, profile.ionWidenDp * 0.5f, pass.scale, ionCoreCol, profile.ionCoreAlpha * coreBoost * mistAlphaMul, yOffsetPx = -halfGap)
        drawRayPuffs(curve.ionLen * profile.secondaryProngLenMul, 0f, 20, 1.9f, profile.ionWidenDp, pass.scale, secOuter, profile.secondaryProngAlpha * 0.85f * mistAlphaMul, yOffsetPx = halfGap)
        drawRayPuffs(curve.ionLen * profile.secondaryProngLenMul, 0f, 20, 1.1f, profile.ionWidenDp * 0.5f, pass.scale, secCore, profile.secondaryProngAlpha * coreBoost * mistAlphaMul, yOffsetPx = halfGap)
        return
    }
    if (profile.ionOuterAlpha > 0f || profile.ionCoreAlpha > 0f) {
        val steps = 26; val stepSpan = curve.ionLen / steps
        for (i in 0 until steps) {
            val u = 0.015f + (i.toFloat() / (steps - 1)) * 0.950f
            val pt = quadPoint(u, curve.ionCtrlX, curve.ionCtrlY, curve.ionEndX, curve.ionEndY)
            val ang = quadTangentAngle(u, curve.ionCtrlX, curve.ionCtrlY, curve.ionEndX, curve.ionEndY)
            val latR = (2.2f + profile.ionWidenDp * u.pow(0.72f)) * pass.scale * density
            val longR = max(latR * 2.2f, stepSpan * 2.1f)
            if (profile.ionOuterAlpha > 0f) drawMistPuff(pt, ang, longR, latR, ionOuterCol, (profile.ionOuterAlpha * (1f - u).pow(1.05f) * mistAlphaMul).coerceAtMost(0.95f))
            if (profile.ionCoreAlpha > 0f && u <= 0.88f) drawMistPuff(pt, ang, longR * 0.98f, latR * 0.48f, ionCoreCol, (profile.ionCoreAlpha * coreBoost * (1f - u / 0.90f).pow(1.08f) * mistAlphaMul).coerceAtMost(0.95f))
        }
    }
    if (profile.secondaryProngAlpha > 0f && profile.secondaryProngLenMul > 0f) {
        val subLen = curve.ionLen * profile.secondaryProngLenMul
        val isForked = pass.shape == CometShape.SHARP_V_FORK
        val forkSign = if (pass.bendFrac >= 0f) -1f else 1f
        val rays = if (isForked) floatArrayOf(forkSign * profile.secondaryProngAngleOffsetRad, -forkSign * (profile.ionSplayRad * 0.55f))
            else floatArrayOf(-profile.ionSplayRad, profile.ionSplayRad)
        val secCol = lerp(ionOuterCol, colors.dustInner, cb)
        for (idx in rays.indices) {
            val rayAlpha = if (isForked && idx == 0) profile.secondaryProngAlpha else profile.secondaryProngAlpha * 0.68f
            val rayCol = if (isForked && idx == 0) secCol else lerp(ionOuterCol, colors.dustOuter, cb * 0.7f)
            drawRayPuffs(subLen, rays[idx], 16, 1.9f, 3.2f, pass.scale, rayCol, rayAlpha * mistAlphaMul)
        }
    }
    if (profile.wingAlpha > 0f && profile.wingLenMul > 0f) {
        val wingLen = curve.ionLen * profile.wingLenMul
        val wingCol = lerp(ionOuterCol, colors.dustInner, cb)
        drawRayPuffs(wingLen, profile.wingAngleRad, 15, 2.0f, 3.8f, pass.scale, wingCol, profile.wingAlpha * mistAlphaMul)
        drawRayPuffs(wingLen, -profile.wingAngleRad, 15, 2.0f, 3.8f, pass.scale, wingCol, profile.wingAlpha * mistAlphaMul)
    }
    if (profile.antiTailAlpha > 0f && profile.antiTailLenMul > 0f) {
        drawRayPuffs(curve.ionLen * profile.antiTailLenMul, 0.04f, 12, 1.3f, 1.8f, pass.scale, lerp(colors.dustInner, colors.comaCore, 0.5f), profile.antiTailAlpha * mistAlphaMul, forward = true)
    }
}

private fun DrawScope.drawCometDustMotes(pass: CometPass, profile: CometProfileSpec, curve: CometTrailCurve, alphaMul: Float, colors: CometColorSet) {
    if (profile.dustOuterAlpha <= 0f) return
    val rng = Random(pass.passId * 7907L + 131L)
    val fanHalfPx = pass.dustFanWidthDp * 0.92f * density
    val moteCount = (pass.particleCount * 1.5f).toInt()
    for (i in 0 until moteCount) {
        val u = 0.05f + rng.nextFloat() * 0.87f
        val pt = quadPoint(u, curve.dustCtrlX, curve.dustCtrlY, curve.dustEndX, curve.dustEndY)
        val spread = (rng.nextFloat() * 2f - 1f) * fanHalfPx * (0.24f + 0.78f * u)
        val phase = rng.nextFloat() * (2f * PI.toFloat())
        val drift = 0.58f + 0.42f * (0.5f + 0.5f * sin(pass.elapsed * (0.9f + rng.nextFloat() * 1.3f) + phase))
        val pAlpha = ((1f - u).pow(1.05f) * 0.22f * drift * alphaMul).coerceIn(0f, 0.24f)
        if (pAlpha <= 0.015f) continue
        drawCircle((if (i % 3 == 0) colors.ionCore else colors.dustInner).copy(alpha = pAlpha), (0.30f + rng.nextFloat() * 0.38f) * density, Offset(pt.x, pt.y + spread + 1.6f * density * sin(pass.elapsed * 0.8f + phase)))
    }
}

private fun DrawScope.drawCometComa(pass: CometPass, profile: CometProfileSpec, fade: Float, flare: Float, colors: CometColorSet, splitBlend: Float = 0f) {
    val comaAlpha = (fade * (1f + 0.18f * flare)).coerceAtMost(0.96f)
    val isDustDominant = profile.ionCoreAlpha <= 0f && profile.dustOuterAlpha > 0f
    val sb = splitBlend.coerceIn(0f, 1f)
    val outerTint = if (isDustDominant) lerp(colors.ionOuter, colors.ionCore, sb * 0.45f) else lerp(colors.ionOuter, colors.dustOuter, sb * 0.85f)
    val haloTint = if (isDustDominant) lerp(colors.comaHalo, colors.ionCore, sb * 0.55f) else colors.comaHalo
    val outerR = 16.5f * profile.comaOuterScale * pass.scale * (1f + 0.16f * flare) * density
    drawCircle(Brush.radialGradient(0.00f to colors.comaCore.copy(alpha = profile.comaPeakAlpha * comaAlpha), 0.30f to haloTint.copy(alpha = 0.28f * comaAlpha), 0.64f to outerTint.copy(alpha = 0.12f * comaAlpha), 1.00f to Color.Transparent, center = Offset.Zero, radius = outerR), outerR, Offset.Zero)
    val midR = 7.8f * (0.55f + 0.45f * profile.comaOuterScale) * pass.scale * (1f + 0.12f * flare) * density
    drawCircle(Brush.radialGradient(0.00f to colors.comaCore.copy(alpha = 0.64f * comaAlpha), 0.44f to colors.comaHalo.copy(alpha = 0.32f * comaAlpha), 1.00f to Color.Transparent, center = Offset.Zero, radius = midR), midR, Offset.Zero)
    val pinR = (1.55f * (0.80f + 0.25f * profile.comaOuterScale) * pass.scale).coerceIn(0.75f, 1.55f) * (1f + 0.10f * flare) * density
    drawCircle(Brush.radialGradient(0.00f to Color.White.copy(alpha = 0.94f * comaAlpha), 0.48f to colors.comaCore.copy(alpha = 0.52f * comaAlpha), 1.00f to Color.Transparent, center = Offset.Zero, radius = pinR), pinR, Offset.Zero)
}
