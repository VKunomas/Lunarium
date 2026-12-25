package app.lunarium.ui.companion

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import app.lunarium.ui.theme.LunariumColors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

internal val IvoryPetal = Color(0xFFF3EFE4); internal val MistSilver = Color(0xFFBCC7DA)
internal val DeepIndigoPetal = Color(0xFF283450); internal val SageStem = Color(0xFF6B817C)
internal val SleepPearl = Color(0xFFD8E0EE); internal val CrystalCore = Color(0xFFEFF4FC)
internal val CrystalIce = Color(0xFFBAC8DF); internal val CrystalDepth = Color(0xFF202C48)
internal val CrystalMist = Color(0xFFD5DFEE)

/**
 * True optical vertical center offset from the canvas midpoint for each growth stage (1..7)
 * so aura, filigree ornament, halo, gratitude wave, and rising sparks align concentrically.
 */
internal fun companionVisualCenterOffsetY(isFlower: Boolean, stage: Int, u: Float): Float = u * if (isFlower) {
    when (stage.coerceIn(1, 7)) {
        1 -> 0.04f; 2 -> 0.20f; 3 -> 0.14f; 4 -> 0.08f
        5 -> 0.04f; 6 -> -0.04f; else -> -0.06f
    }
} else {
    when (stage.coerceIn(1, 7)) {
        1 -> 0.04f; 2 -> 0.04f; 3 -> -0.04f; 4 -> -0.09f
        5 -> -0.14f; 6 -> -0.15f; else -> -0.16f
    }
}

/**
 * Procedural 7-stage Flower drawing: 1=warm glowing seed, 2=tiny emerging sprout,
 * 3=taller tender stem, 4=first small leaf, 5=pair of balanced leaves,
 * 6=closed glowing bud, 7=full radiant bloom.
 */
@Suppress("LongParameterList", "UNUSED_PARAMETER")
internal fun DrawScope.drawMoonFlower7Stage(
    cx: Float, cy: Float, u: Float, stage: Int, sleeping: Boolean, illum: Float,
    isFull: Boolean, isNew: Boolean, breath: Float, hold: Float,
    tiltX: Float, tiltY: Float, shimmer: Float, gratefulPulse: Float, opennessDelta: Float,
    nodProgress: Float = 0f,
) {
    val s = stage.coerceIn(1, 7); val px = (u * 0.008f).coerceAtLeast(1f)
    val warm = hold.coerceIn(0f, 1f)
    val bowSway = if (nodProgress > 0f && nodProgress < 1f) {
        sin(nodProgress * 2f * PI.toFloat()) * sin(nodProgress * PI.toFloat()) * 4.5f
    } else 0f
    val heartGlow = if (nodProgress > 0f && nodProgress < 1f) {
        sin(nodProgress * PI.toFloat()).coerceIn(0f, 1f) * 0.45f
    } else 0f
    val sway = (tiltX * 1.4f + sin(shimmer * 2f * PI).toFloat() * 0.45f).coerceIn(-2.1f, 2.1f) + bowSway
    val headTilt = (tiltX * 10f + sin(shimmer * 2f * PI).toFloat() * 0.85f).coerceIn(-10f, 10f)
    val sc = 0.96f + 0.045f * breath + 0.075f * hold + opennessDelta * 0.10f
    val stemBaseY = cy + u * 0.62f; val sa = if (sleeping) 0.58f else 0.90f

    rotate(sway, Offset(cx, stemBaseY)) {
        if (s == 1) {
            drawFlowerSeed(cx, cy + u * 0.04f, u, sc, warm, sleeping, breath, px)
            drawCoreHeartGlow(cx, cy + u * 0.04f, u * 0.44f, heartGlow, Color(0xFFFFF0C4))
            return@rotate
        }
        val tipBase = when (s) { 2 -> 0.30f; 3 -> 0.03f; 4 -> -0.02f; 5 -> -0.07f; 6 -> -0.10f; else -> -0.08f }
        val tipY = cy + u * tipBase - u * (0.025f * breath) + tiltY * u * 0.04f
        val stemPath = Path().apply {
            moveTo(cx, stemBaseY)
            quadraticTo(cx + tiltX * u * 0.035f, (stemBaseY + tipY) * 0.52f, cx, tipY + if (s >= 6) u * 0.14f else 0f)
        }
        drawPath(stemPath, SageStem.copy(alpha = sa), style = Stroke(u * (if (s == 2) 0.018f else 0.023f), cap = StrokeCap.Round))

        if (s <= 3) {
            val baseC = Offset(cx, stemBaseY - u * 0.02f)
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF0C6).copy(alpha = (0.36f + 0.34f * warm).coerceAtMost(0.82f)), Color.Transparent), baseC, u * 0.16f), u * 0.16f, baseC)
            drawOval(IvoryPetal.copy(alpha = if (sleeping) 0.44f else 0.68f), Offset(cx - u * 0.06f, stemBaseY - u * 0.06f), Size(u * 0.12f, u * 0.09f))
        }
        when (s) {
            2 -> {
                drawLeaf(cx, tipY + u * 0.06f, u * 0.13f * sc, -32f - tiltX * 2f, sa * 0.96f, px)
                drawLeaf(cx, tipY + u * 0.06f, u * 0.11f * sc, 34f - tiltX * 2f, sa * 0.88f, px)
                drawTipSpark(cx, tipY, u * 0.09f * sc, warm, sleeping, px)
            }
            3 -> {
                drawTipSpark(cx, tipY, u * 0.13f * sc, warm, sleeping, px)
                drawLeaf(cx, tipY + u * 0.08f, u * 0.09f * sc, -18f - tiltX * 1.5f, sa * 0.72f, px)
            }
            4 -> {
                drawLeaf(cx, cy + u * 0.34f, u * 0.23f * sc, -48f - tiltX * 2f, sa, px)
                drawTipSpark(cx, tipY, u * 0.14f * sc, warm, sleeping, px)
            }
            5 -> {
                drawLeaf(cx, cy + u * 0.37f, u * 0.27f * sc, -46f - tiltX * 2f, sa, px)
                drawLeaf(cx, cy + u * 0.33f, u * 0.24f * sc, 48f - tiltX * 2f, sa * 0.95f, px)
                drawTipSpark(cx, tipY, u * 0.17f * sc, warm, sleeping, px)
            }
            6 -> {
                drawLeaf(cx, cy + u * 0.38f, u * 0.29f * sc, -48f - tiltX * 2f, sa, px)
                drawLeaf(cx, cy + u * 0.34f, u * 0.27f * sc, 48f - tiltX * 2f, sa * 0.95f, px)
                rotate(headTilt, Offset(cx, tipY + u * 0.12f)) {
                    drawClosedBud(cx, tipY + u * 0.12f, u * sc, sleeping, warm, breath, px)
                }
            }
            else -> {
                drawLeaf(cx, cy + u * 0.41f, u * 0.32f * sc, -48f - tiltX * 2f, sa, px)
                drawLeaf(cx, cy + u * 0.37f, u * 0.29f * sc, 48f - tiltX * 2f, sa * 0.95f, px)
                rotate(headTilt, Offset(cx, tipY + u * 0.12f)) {
                    drawFullBloom(cx, tipY + u * 0.12f, u * sc, sleeping, illum, isFull, isNew, breath, warm, shimmer, opennessDelta, px)
                }
            }
        }
        drawCoreHeartGlow(cx, if (s >= 6) tipY + u * 0.02f else tipY, u * 0.42f, heartGlow, Color(0xFFFFF0C4))
    }
}

private fun DrawScope.drawCoreHeartGlow(cx: Float, cy: Float, radius: Float, alpha: Float, tint: Color) {
    if (alpha <= 0.01f) return
    val center = Offset(cx, cy)
    drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF6DC).copy(alpha = alpha), tint.copy(alpha = alpha * 0.58f), Color.Transparent), center, radius), radius, center)
}

private fun DrawScope.drawFlowerSeed(
    cx: Float, cy: Float, u: Float, sc: Float, warm: Float, sleeping: Boolean, breath: Float, px: Float,
) {
    val sr = u * (0.20f * sc); val glow = (0.46f + 0.26f * warm + 0.10f * breath).coerceAtMost(0.92f)
    val hr = sr * 2.5f
    drawCircle(Brush.radialGradient(listOf((if (sleeping) SleepPearl else Color(0xFFFFF0C6)).copy(alpha = glow), LunariumColors.AccentGold.copy(alpha = glow * 0.56f), Color.Transparent), Offset(cx, cy), hr), hr, Offset(cx, cy))
    drawOval(Brush.verticalGradient(listOf(if (sleeping) SleepPearl else Color(0xFFFFF8E6), if (sleeping) MistSilver else Color(0xFFDCC9A3))), Offset(cx - sr * 0.56f, cy - sr * 0.78f), Size(sr * 1.12f, sr * 1.62f))
    drawArc(LunariumColors.AccentSilver.copy(alpha = 0.44f), 20f, 140f, false, Offset(cx - u * 0.34f, cy - u * 0.14f), Size(u * 0.68f, u * 0.52f), style = Stroke(px * 1.15f, cap = StrokeCap.Round))
}

private fun DrawScope.drawTipSpark(cx: Float, cy: Float, r: Float, warm: Float, sleeping: Boolean, px: Float) {
    val tint = if (sleeping) SleepPearl else Color(0xFFFFF0C4)
    drawCircle(Brush.radialGradient(listOf(tint.copy(alpha = (0.42f + 0.34f * warm).coerceAtMost(0.90f)), LunariumColors.AccentGold.copy(alpha = 0.26f + 0.22f * warm), Color.Transparent), Offset(cx, cy), r * 1.9f), r * 1.9f, Offset(cx, cy))
    drawCircle(tint.copy(alpha = if (sleeping) 0.62f else 0.90f), r * 0.38f, Offset(cx, cy))
    drawCircle(Color.White.copy(alpha = 0.42f * warm), r * 0.58f, Offset(cx, cy), style = Stroke(px * 0.7f))
}

private fun DrawScope.drawClosedBud(
    cx: Float, baseY: Float, u: Float, sleeping: Boolean, warm: Float, breath: Float, px: Float,
) {
    val glowR = u * (0.28f + 0.10f * warm); val glowTint = if (sleeping) SleepPearl else Color(0xFFFFEFC4)
    val gc = Offset(cx, baseY - u * 0.18f)
    drawCircle(Brush.radialGradient(listOf(glowTint.copy(alpha = (0.50f + 0.30f * warm).coerceAtMost(0.88f)), LunariumColors.AccentGold.copy(alpha = 0.24f + 0.20f * warm), Color.Transparent), gc, glowR), glowR, gc)
    val len = u * (0.42f + 0.02f * breath); val lit = !sleeping && warm > 0.20f
    drawPetal(cx, baseY, len * 0.96f, u * 0.14f, -15f, sleeping, 0.80f, lit, px)
    drawPetal(cx, baseY, len * 0.96f, u * 0.14f, 15f, sleeping, 0.80f, lit, px)
    drawPetal(cx, baseY, len * 1.04f, u * 0.16f, -5f, sleeping, 0.94f, lit, px)
    drawPetal(cx, baseY, len * 1.04f, u * 0.16f, 5f, sleeping, 0.94f, lit, px)
    drawCircle(glowTint.copy(alpha = if (sleeping) 0.28f else 0.46f), u * 0.055f, Offset(cx, baseY - len * 0.56f))
}

@Suppress("LongParameterList")
private fun DrawScope.drawFullBloom(
    cx: Float, baseY: Float, u: Float, sleeping: Boolean, illum: Float, isFull: Boolean,
    isNew: Boolean, breath: Float, warm: Float, shimmer: Float, opennessDelta: Float, px: Float,
) {
    val open = if (sleeping) 0.22f else (0.96f + 0.08f * breath + 0.06f * warm + opennessDelta).coerceIn(0.6f, 1.12f)
    val outerLen = u * 0.59f; val outerWid = u * (if (sleeping) 0.14f else 0.22f)
    val warmPetal = (isFull || warm > 0.28f) && !sleeping
    for (i in 0 until 8) drawPetal(cx, baseY, outerLen, outerWid, (i - 3.5f) * (if (sleeping) 11f else 31f + 10f * open), sleeping, if (sleeping) 0.72f else 0.92f, warmPetal, px)
    for (i in 0 until 6) drawPetal(cx, baseY - u * 0.02f, outerLen * (if (sleeping) 0.86f else 0.74f), outerWid * 0.82f, (i - 2.5f) * (if (sleeping) 8f else 25f + 8f * open), sleeping, if (sleeping) 0.86f else 0.97f, warmPetal && warm > 0.25f, px)
    if (!sleeping) {
        val cr = u * (0.15f + 0.03f * illum + 0.07f * warm); val cc = Offset(cx, baseY - u * 0.10f)
        drawCircle(Brush.radialGradient(listOf(LunariumColors.ScrubGold.copy(alpha = (0.86f + 0.14f * warm).coerceAtMost(1f)), LunariumColors.AccentGold.copy(alpha = 0.44f + 0.26f * warm), Color.Transparent), cc, cr * 2.5f), cr * 2.5f, cc)
        for (m in 0 until 9) {
            val ang = shimmer * 2f * PI.toFloat() + m * (2f * PI.toFloat() / 9f); val d = u * (0.18f + 0.34f * ((m % 3 + 1) / 3f))
            drawCircle(LunariumColors.ScrubGold.copy(alpha = (0.42f + 0.32f * sin(ang).coerceAtLeast(0f)).coerceAtMost(0.96f)), px * 1.8f, Offset(cx + cos(ang) * d, baseY - u * 0.20f + sin(ang) * d * 0.58f))
        }
    } else drawCircle(SleepPearl.copy(alpha = 0.36f + 0.14f * breath), u * 0.09f, Offset(cx, baseY - u * 0.14f))
    if (isNew) drawArc(MistSilver.copy(alpha = 0.44f), 205f, 130f, false, Offset(cx - u * 0.44f, baseY - u * 0.50f), Size(u * 0.88f, u * 0.76f), style = Stroke(px * 1.1f))
}

private fun DrawScope.drawPetal(cx: Float, baseY: Float, len: Float, wid: Float, ang: Float, sleeping: Boolean, alpha: Float, warm: Boolean, px: Float) {
    rotate(ang, Offset(cx, baseY)) {
        val p = Path().apply { moveTo(cx, baseY); cubicTo(cx - wid, baseY - len * 0.38f, cx - wid * 0.78f, baseY - len * 0.84f, cx, baseY - len); cubicTo(cx + wid * 0.78f, baseY - len * 0.84f, cx + wid, baseY - len * 0.38f, cx, baseY); close() }
        val tip = when { sleeping -> SleepPearl; warm -> Color(0xFFFFF3D4); else -> IvoryPetal }.copy(alpha = alpha)
        drawPath(p, Brush.verticalGradient(listOf(tip, (if (sleeping) DeepIndigoPetal else Color(0xFF394666)).copy(alpha = alpha * 0.86f)), startY = baseY - len, endY = baseY))
        drawPath(p, MistSilver.copy(alpha = if (sleeping) 0.54f else 0.38f), style = Stroke(px))
    }
}

private fun DrawScope.drawLeaf(cx: Float, baseY: Float, len: Float, ang: Float, alpha: Float, px: Float) {
    rotate(ang, Offset(cx, baseY)) {
        val p = Path().apply { moveTo(cx, baseY); quadraticTo(cx - len * 0.32f, baseY - len * 0.55f, cx, baseY - len); quadraticTo(cx + len * 0.32f, baseY - len * 0.55f, cx, baseY); close() }
        drawPath(p, Brush.verticalGradient(listOf(MistSilver.copy(alpha = alpha * 0.54f), SageStem.copy(alpha = alpha * 0.78f)), startY = baseY - len, endY = baseY))
        drawPath(p, LunariumColors.AccentSilver.copy(alpha = alpha * 0.28f), style = Stroke(px * 0.85f))
    }
}

/**
 * Procedural 7-stage Crystal drawing: 1=seed spark shard, 2=tiny emerging prism, 3=slender spire,
 * 4=twin facet glint, 5=left companion prism, 6=rising crown prism, 7=full luminous cluster.
 */
@Suppress("LongParameterList", "UNUSED_PARAMETER")
internal fun DrawScope.drawMoonCrystal7Stage(
    cx: Float, cy: Float, u: Float, stage: Int, sleeping: Boolean, illum: Float,
    isFull: Boolean, isNew: Boolean, breath: Float, hold: Float,
    tiltX: Float, tiltY: Float, shimmer: Float, gratefulPulse: Float, opennessDelta: Float,
    nodProgress: Float = 0f,
) {
    val st = stage.coerceIn(1, 7); val px = (u * 0.008f).coerceAtLeast(1f)
    val warm = hold.coerceIn(0f, 1f)
    val bowSway = if (nodProgress > 0f && nodProgress < 1f) {
        sin(nodProgress * 2f * PI.toFloat()) * sin(nodProgress * PI.toFloat()) * 4.5f
    } else 0f
    val heartGlow = if (nodProgress > 0f && nodProgress < 1f) {
        sin(nodProgress * PI.toFloat()).coerceIn(0f, 1f) * 0.45f
    } else 0f
    val fy = cy + (when (st) { 1 -> 0.10f; 2 -> 0.12f; 3 -> 0.08f; 4 -> 0.05f; else -> 0.01f } * u)
    val s = 0.98f + 0.02f * breath + 0.045f * hold + opennessDelta * 0.09f
    val lx = tiltX * u * 0.44f; val ly = tiltY * u * 0.28f; val osc = shimmer * 2f * PI.toFloat()
    val warmEdge = (isFull || warm > 0.30f) && !sleeping

    drawOval(LunariumColors.AccentSilver.copy(alpha = 0.13f + 0.05f * breath), Offset(cx - u * 0.44f, cy + u * 0.56f), Size(u * 0.88f, u * 0.16f))
    rotate(bowSway, Offset(cx, cy + u * 0.56f)) {
        if (st >= 5) drawCrystalSpire(cx - u * 0.28f, fy + u * 0.08f, u * 0.155f * s, u * (if (st == 5) 0.40f else 0.47f) * s, -18f, sleeping, lx, ly, px, false, st >= 7, warmEdge && st >= 7, 0f, warm)
        if (st >= 6) drawCrystalSpire(cx + u * 0.29f, fy + u * 0.11f, u * 0.14f * s, u * (if (st == 6) 0.34f else 0.44f) * s, 21f, sleeping, lx, ly, px, false, st >= 7, warmEdge && st >= 7, 0f, warm)
        if (st >= 7) drawCrystalSpire(cx + u * 0.09f, fy - u * 0.14f, u * 0.12f * s, u * 0.36f * s, 8f, sleeping, lx, ly, px, false, true, warmEdge, 0.04f, warm)

        val mw = u * (when (st) { 1 -> 0.13f; 2 -> 0.17f; 3 -> 0.20f; 4 -> 0.24f; 5 -> 0.26f; 6 -> 0.29f; else -> 0.32f }) * s
        val mh = u * (when (st) { 1 -> 0.30f; 2 -> 0.44f; 3 -> 0.62f; 4 -> 0.72f; 5 -> 0.78f; 6 -> 0.82f; else -> 0.88f }) * s
        drawCrystalSpire(cx, fy, mw, mh, if (st == 1) -6f else 0f, sleeping, lx, ly, px, st >= 2, st >= 4, warmEdge, if (st == 1) 0.16f else 0f, warm)

        if (sleeping) {
            drawCircle(Brush.radialGradient(listOf(CrystalMist.copy(alpha = 0.40f), Color.Transparent), Offset(cx + lx * 0.22f, fy + ly * 0.18f), u * 0.56f), u * 0.56f, Offset(cx + lx * 0.22f, fy + ly * 0.18f))
        } else {
            val opX = cx + (sin(osc) * 0.26f + tiltX * 0.60f).coerceIn(-0.78f, 0.78f) * mw * 0.68f
            val opY = fy - mh * 0.14f + (cos(osc) * 0.22f + tiltY * 0.46f).coerceIn(-0.78f, 0.78f) * mh * 0.26f
            val opTint = if (isFull) Color(0xFFFFF0C8) else Color(0xFFDCEBFF)
            drawCircle(Brush.radialGradient(listOf(opTint.copy(alpha = (0.34f + 0.22f * illum + 0.30f * warm).coerceAtMost(0.86f)), Color(0xFFFFE9F5).copy(alpha = 0.12f + 0.16f * warm), Color.Transparent), Offset(opX, opY), u * (0.28f + 0.14f * warm)), u * (0.28f + 0.14f * warm), Offset(opX, opY))
            val glintColor = if (isFull || warm > 0.30f) LunariumColors.ScrubGold else if (isNew) MistSilver else LunariumColors.AccentGold
            drawStarGlint(opX, opY, u * (if (st == 1) 0.08f else 0.11f), glintColor, (0.58f + 0.26f * warm).coerceAtMost(0.95f), px)
            if (st >= 4) {
                val gx2 = cx - (sin(osc) * 0.34f + tiltX * 0.55f).coerceIn(-0.85f, 0.85f) * mw * 0.56f
                drawStarGlint(gx2, fy - mh * 0.36f + cos(osc * 1.1f) * u * 0.06f, u * (if (st >= 7) 0.12f else 0.09f), glintColor, (0.50f + 0.28f * warm).coerceAtMost(0.92f), px)
            }
        }
        drawCoreHeartGlow(cx, fy - mh * 0.20f, u * 0.44f, heartGlow, Color(0xFFFFEFC8))
    }
}

private fun DrawScope.drawStarGlint(x: Float, y: Float, r: Float, tint: Color, alpha: Float, px: Float) {
    drawCircle(Brush.radialGradient(listOf(tint.copy(alpha = alpha), Color.Transparent), Offset(x, y), r * 2.1f), r * 2.1f, Offset(x, y))
    drawLine(Color.White.copy(alpha = alpha * 0.82f), Offset(x - r, y), Offset(x + r, y), strokeWidth = px * 1.1f, cap = StrokeCap.Round)
    drawLine(Color.White.copy(alpha = alpha * 0.72f), Offset(x, y - r), Offset(x, y + r), strokeWidth = px * 1.1f, cap = StrokeCap.Round)
}

@Suppress("LongParameterList")
private fun DrawScope.drawCrystalSpire(
    cx: Float, cy: Float, w: Float, h: Float, tiltDeg: Float, sleeping: Boolean,
    lx: Float, ly: Float, px: Float, hero: Boolean, crown: Boolean, warm: Boolean, skew: Float, hold: Float,
) {
    rotate(tiltDeg, Offset(cx, cy + h * 0.36f)) {
        val top = Offset(cx + w * skew, cy - h); val bot = Offset(cx - w * skew * 0.4f, cy + h * 0.62f)
        val mL = Offset(cx - w, cy - h * 0.22f); val mR = Offset(cx + w, cy - h * 0.22f)
        val lL = Offset(cx - w * 0.80f, cy + h * 0.30f); val lR = Offset(cx + w * 0.80f, cy + h * 0.30f); val ridge = Offset(cx, cy - h * 0.16f)
        val bias = (0.5f + lx / (w * 1.4f).coerceAtLeast(1f)).coerceIn(0.05f, 0.95f); val vBias = (0.5f + ly / (h * 1.2f).coerceAtLeast(1f)).coerceIn(0.15f, 0.85f)
        val sL = if (sleeping) CrystalMist.copy(alpha = 0.58f) else lerp(CrystalDepth, CrystalCore, (0.34f + 0.62f * (1f - bias) + 0.14f * hold).coerceAtMost(1f))
        val sR = if (sleeping) Color(0xFF475776).copy(alpha = 0.62f) else lerp(CrystalDepth, CrystalIce, (0.20f + 0.70f * bias + 0.12f * hold).coerceAtMost(1f))
        val fL = Path().apply { moveTo(top.x, top.y); lineTo(mL.x, mL.y); lineTo(lL.x, lL.y); lineTo(bot.x, bot.y); lineTo(ridge.x, ridge.y); close() }
        val fR = Path().apply { moveTo(top.x, top.y); lineTo(mR.x, mR.y); lineTo(lR.x, lR.y); lineTo(bot.x, bot.y); lineTo(ridge.x, ridge.y); close() }
        drawPath(fL, Brush.verticalGradient(listOf(sL, CrystalDepth.copy(alpha = 0.84f)), top.y, bot.y))
        drawPath(fR, Brush.verticalGradient(listOf(sR, CrystalDepth.copy(alpha = 0.88f)), top.y, bot.y))
        if (!sleeping) {
            val sp = Offset(cx + (bias - 0.5f) * w * 1.1f, cy + (vBias - 0.5f) * h * 0.7f)
            drawPath(fL, Brush.radialGradient(listOf(Color.White.copy(alpha = 0.24f * (1f - bias) + 0.16f * hold), Color.Transparent), sp, h * 0.72f))
            drawPath(fR, Brush.radialGradient(listOf(Color(0xFFEAF3FF).copy(alpha = 0.26f * bias + 0.16f * hold), Color.Transparent), sp, h * 0.72f))
        }
        if (crown) {
            val c = Path().apply { moveTo(top.x, top.y); lineTo(mL.x * 0.45f + cx * 0.55f, cy - h * 0.34f); lineTo(ridge.x, ridge.y); lineTo(mR.x * 0.45f + cx * 0.55f, cy - h * 0.34f); close() }
            drawPath(c, Color.White.copy(alpha = if (sleeping) 0.14f else 0.24f + 0.24f * abs(bias - 0.5f) + 0.14f * hold))
        }
        val edge = if (warm) LunariumColors.ScrubGold.copy(alpha = 0.68f) else LunariumColors.AccentSilver.copy(alpha = if (hero) 0.68f else 0.46f)
        drawPath(fL, edge, style = Stroke(if (hero) px * 1.25f else px * 0.9f))
        drawPath(fR, edge, style = Stroke(if (hero) px * 1.25f else px * 0.9f))
        drawLine(Color.White.copy(alpha = if (sleeping) 0.28f else 0.62f + 0.22f * hold), top, ridge, strokeWidth = if (hero) px * 1.25f else px * 0.85f)
    }
}
