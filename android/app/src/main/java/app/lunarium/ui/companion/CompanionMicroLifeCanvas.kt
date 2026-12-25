package app.lunarium.ui.companion

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.BreathingVibrationLevel
import app.lunarium.domain.companion.CompanionRoomMicroState
import app.lunarium.domain.companion.memory.ClosenessTier
import app.lunarium.ui.haptics.CompanionHaptics
import app.lunarium.ui.haptics.TactileMoment
import app.lunarium.ui.haptics.TactileStyle
import app.lunarium.ui.theme.LunariumColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val AmberEmber = Color(0xFFFFCA7A); private val SoftHoney = Color(0xFFF5D89B)
private val DewPearl = Color(0xFFEAF4FF); private val RayIvory = Color(0xFFFFF8E8)
private val SoftBeaconDot = CompanionSurfaceTokens.SoftGoldAccent

internal fun closenessWarmthShift(tier: ClosenessTier): Float = when (tier) {
    ClosenessTier.FIRST_MEETING -> 0f; ClosenessTier.EARLY_HABITS -> 0.18f
    ClosenessTier.CONNECTING_DOTS -> 0.42f; ClosenessTier.CLOSE_PRESENCE -> 0.68f
}

internal fun roomOpennessDelta(microState: CompanionRoomMicroState): Float = when {
    microState.isRestoreHalfClose -> -0.14f
    microState.isPeakWindowGlow || microState.isFullMoonGlow -> 0.08f
    microState.warmthAfterglowActive -> 0.04f
    else -> 0f
}

internal fun quietFindBeaconCenter(width: Float, height: Float, u: Float): Offset = Offset(
    (width * 0.5f + u * 0.92f).coerceAtMost((width - u * 0.22f).coerceAtLeast(width * 0.5f)),
    (height * 0.52f - u * 0.72f).coerceAtLeast(u * 0.18f),
)

internal fun completionSurgeOffset(progress: Float, reducedMotion: Boolean): Float {
    val t = progress.coerceIn(0f, 1f)
    if (t <= 0f || t >= 1f) return 0f
    if (reducedMotion) return sin(t * PI.toFloat()).coerceIn(0f, 1f) * 0.05f
    return if (t < 0.45f) {
        sin((t / 0.45f) * (PI.toFloat() * 0.5f)) * 0.16f
    } else {
        val r = (t - 0.45f) / 0.55f
        cos(r * PI.toFloat() * 1.15f) * 0.16f * (1f - r)
    }
}

internal fun DrawScope.drawPeakDoubleLunarHalo(
    cx: Float, cy: Float, u: Float, microState: CompanionRoomMicroState,
    isSleeping: Boolean, breath: Float, px: Float,
) {
    if (!microState.isFullMoonGlow && !microState.isPeakWindowGlow) return
    val baseAlpha = when {
        isSleeping -> 0.11f
        microState.isFullMoonGlow && microState.isPeakWindowGlow -> 0.34f
        microState.isFullMoonGlow -> 0.28f
        else -> 0.22f
    }
    val innerTint = if (microState.isFullMoonGlow) LunariumColors.ScrubGold else SoftHoney
    drawCircle(innerTint.copy(alpha = baseAlpha), u * (1.14f + 0.025f * breath), Offset(cx, cy), style = Stroke(px * 1.1f))
    drawCircle(LunariumColors.AccentSilver.copy(alpha = baseAlpha * 0.72f), u * (1.28f + 0.04f * breath), Offset(cx, cy), style = Stroke(px * 0.85f))
}

internal fun DrawScope.drawGratefulGlowWave(
    cx: Float, cy: Float, u: Float, isFlower: Boolean, progress: Float, pulse: Float, px: Float,
) {
    val t = progress.coerceIn(0f, 1f)
    if (t <= 0.005f || t >= 0.995f) return
    val env = sin(t * PI.toFloat()).coerceIn(0f, 1f)
    val strength = pulse.coerceIn(0f, 1f).let { if (it > 0f) it else env }
    val ringPeak = (0.56f * strength).coerceIn(0f, 0.56f)
    val bloomPeak = (0.36f * strength).coerceIn(0f, 0.36f)
    if (ringPeak <= 0.004f) return
    val waveTint = if (isFlower) Color(0xFFFFD898) else Color(0xFFEDD6B0)
    val coreTint = Color(0xFFFFE8BE)
    val outerR = u * (0.38f + 1.07f * t)
    val ringFade = (1f - t * t).coerceIn(0f, 1f)
    val coreR = u * (0.36f + 0.32f * env)
    drawCircle(
        Brush.radialGradient(listOf(coreTint.copy(alpha = bloomPeak), waveTint.copy(alpha = bloomPeak * 0.52f), Color.Transparent), Offset(cx, cy), coreR),
        coreR, Offset(cx, cy),
    )
    drawCircle(
        Brush.radialGradient(listOf(Color.Transparent, waveTint.copy(alpha = ringPeak * 0.56f), LunariumColors.AccentGold.copy(alpha = ringPeak * 0.24f), Color.Transparent), Offset(cx, cy), outerR),
        outerR, Offset(cx, cy),
    )
    drawCircle(waveTint.copy(alpha = ringPeak * (0.45f + 0.55f * ringFade)), outerR * 0.90f, Offset(cx, cy), style = Stroke(px * (1.20f + 0.45f * env)))
    if (t > 0.14f) {
        val innerR = u * (0.28f + 0.92f * ((t - 0.14f) / 0.86f))
        drawCircle(SoftHoney.copy(alpha = ringPeak * 0.42f * ringFade), innerR, Offset(cx, cy), style = Stroke(px * 0.85f))
    }
    // Launch all 7 rising golden sparks strictly from inside the Seed/Flower/Crystal core, fanning upward.
    val startXs = floatArrayOf(-0.12f, -0.08f, -0.04f, 0.0f, 0.04f, 0.08f, 0.12f)
    val startYs = floatArrayOf(0.05f, -0.01f, 0.03f, -0.04f, 0.02f, -0.02f, 0.06f)
    val fanXs = floatArrayOf(-0.34f, -0.22f, -0.10f, 0.0f, 0.11f, 0.23f, 0.35f)
    val sparkDelays = floatArrayOf(0.04f, 0.12f, 0.02f, 0.08f, 0.16f, 0.06f, 0.19f)
    for (i in startXs.indices) {
        val localT = ((t - sparkDelays[i]) / 0.72f).coerceIn(0f, 1f)
        if (localT <= 0.01f || localT >= 0.99f) continue
        val sa = (sin(localT * PI.toFloat()).coerceIn(0f, 1f) * 0.88f).coerceAtMost(0.92f)
        val sx = cx + u * (startXs[i] + fanXs[i] * localT) + sin(localT * 2f * PI.toFloat() + i) * u * 0.02f
        val sy = cy + u * (startYs[i] - 0.78f * localT)
        val sr = px * (2.1f + (i % 3) * 0.55f)
        drawCircle(Brush.radialGradient(listOf(AmberEmber.copy(alpha = sa * 0.74f), Color.Transparent), Offset(sx, sy), sr * 3.2f), sr * 3.2f, Offset(sx, sy))
        drawCircle(Color(0xFFFFF4D2).copy(alpha = sa), sr * 0.78f, Offset(sx, sy))
    }
}

internal fun DrawScope.drawWarmthAfterglowEmber(
    cx: Float, cy: Float, u: Float, isFlower: Boolean, stage: Int,
    isSleeping: Boolean, breath: Float, shimmer: Float, reducedMotion: Boolean, px: Float,
) {
    if (isSleeping) return
    val pulse = 0.88f + 0.16f * breath
    val center = Offset(cx, cy)
    val r = u * (if (isFlower) 0.24f else 0.20f) * pulse
    drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF2D1).copy(alpha = 0.48f), AmberEmber.copy(alpha = 0.32f), LunariumColors.AccentGold.copy(alpha = 0.12f), Color.Transparent), center, r * 1.95f), r * 1.95f, center)
    drawCircle(AmberEmber.copy(alpha = 0.58f + 0.18f * breath), px * (2.6f + 0.9f * breath), center)
    if (!reducedMotion) {
        val osc = shimmer * 2f * PI.toFloat()
        for (i in 0 until 2) {
            val t = (shimmer + i * 0.5f) % 1f
            val ma = sin(t * PI.toFloat()).coerceIn(0f, 1f) * 0.55f
            if (ma > 0.03f) drawCircle(SoftHoney.copy(alpha = ma), px * 1.45f, Offset(center.x + sin(osc + i * 2.1f) * u * 0.08f, center.y - t * u * 0.28f))
        }
    }
}

internal fun DrawScope.drawMorningDewOrRay(
    cx: Float, cy: Float, u: Float, isFlower: Boolean, stage: Int,
    isSleeping: Boolean, shimmer: Float, px: Float,
) {
    if (isSleeping) return
    if (isFlower) {
        val dx = cx + u * (if (stage <= 3) 0.16f else 0.26f); val dy = cy + u * (if (stage <= 3) 0.08f else 0.22f); val r = u * 0.044f
        drawCircle(Brush.radialGradient(listOf(DewPearl.copy(alpha = 0.24f), Color.Transparent), Offset(dx, dy), r * 2.6f), r * 2.6f, Offset(dx, dy))
        val drop = teardropPath(dx, dy, r, 1.25f, 0.95f, 1.0f)
        drawPath(drop, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.72f), DewPearl.copy(alpha = 0.34f)), dy - r, dy + r))
        drawPath(drop, Color.White.copy(alpha = 0.56f), style = Stroke(px * 0.75f))
        drawCircle(Color.White.copy(alpha = 0.90f), r * 0.26f, Offset(dx - r * 0.22f, dy - r * 0.14f))
    } else {
        val sweep = sin(shimmer * 2f * PI.toFloat()) * u * 0.08f
        val start = Offset(cx - u * 0.24f + sweep, cy - u * 0.44f); val end = Offset(cx + u * 0.22f + sweep, cy + u * 0.08f)
        drawLine(RayIvory.copy(alpha = 0.16f), start, end, strokeWidth = u * 0.055f, cap = StrokeCap.Round)
        drawLine(Color.White.copy(alpha = 0.46f), start, end, strokeWidth = px * 1.15f, cap = StrokeCap.Round)
    }
}

internal fun DrawScope.drawQuietFindBeacon(
    width: Float, height: Float, u: Float, isFlower: Boolean, breath: Float, shimmer: Float, px: Float,
) {
    val pos = quietFindBeaconCenter(width, height, u)
    val haloR = u * 0.22f * (0.85f + 0.18f * breath); val r = u * 0.060f * (0.94f + 0.08f * breath)
    drawCircle(Brush.radialGradient(listOf(SoftBeaconDot.copy(alpha = 0.44f), AmberEmber.copy(alpha = 0.20f), Color.Transparent), pos, haloR), haloR, pos)
    if (isFlower) {
        val drop = teardropPath(pos.x, pos.y, r, 1.4f, 1.15f, 1.15f)
        drawPath(drop, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.94f), SoftBeaconDot.copy(alpha = 0.82f)), pos.y - r, pos.y + r))
        drawPath(drop, LunariumColors.ScrubGold.copy(alpha = 0.72f), style = Stroke(px * 0.9f))
    } else rotate(sin(shimmer * 2f * PI.toFloat()) * 6f, pos) {
        val facet = Path().apply { moveTo(pos.x, pos.y - r * 1.35f); lineTo(pos.x + r * 0.98f, pos.y); lineTo(pos.x, pos.y + r * 1.35f); lineTo(pos.x - r * 0.98f, pos.y); close() }
        drawPath(facet, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.94f), DewPearl.copy(alpha = 0.80f), SoftBeaconDot.copy(alpha = 0.65f)), pos.y - r, pos.y + r))
        drawPath(facet, Color.White.copy(alpha = 0.76f), style = Stroke(px * 0.85f))
    }
}

private fun teardropPath(cx: Float, cy: Float, r: Float, topMul: Float, sideMul: Float, botMul: Float): Path = Path().apply {
    moveTo(cx, cy - r * topMul)
    cubicTo(cx + r * sideMul, cy - r * 0.12f, cx + r * (sideMul * 0.94f), cy + r * botMul, cx, cy + r * botMul)
    cubicTo(cx - r * (sideMul * 0.94f), cy + r * botMul, cx - r * sideMul, cy - r * 0.12f, cx, cy - r * topMul)
    close()
}

/**
 * Quiet warm-leather beacon pill matching all top room controls with text only.
 */
@Composable
internal fun QuietFindBeaconPill(
    isRu: Boolean, isFlower: Boolean, reducedMotion: Boolean,
    onClick: () -> Unit, modifier: Modifier = Modifier, breath: Float? = null,
    fixedHeight: androidx.compose.ui.unit.Dp? = null,
    vibration: BreathingVibrationLevel = BreathingVibrationLevel.SOFT,
) {
    val label = if (isRu) "Наблюдение" else "Note"
    val context = LocalContext.current
    val style = if (isFlower) TactileStyle.FLOWER_ORGANIC else TactileStyle.CRYSTAL_GLASS
    Surface(
        color = CompanionSurfaceTokens.ControlFill,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(CompanionSurfaceTokens.ControlBorderWidth, CompanionSurfaceTokens.ControlBorder),
        modifier = modifier
            .then(if (fixedHeight != null) Modifier.height(fixedHeight) else Modifier.heightIn(min = 34.dp))
            .clip(RoundedCornerShape(999.dp))
            .clickable(role = Role.Button) { CompanionHaptics.playMoment(context, style, TactileMoment.MATCH_NEUTRAL, vibration); onClick() }
            .semantics { contentDescription = label },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = if (fixedHeight != null) 0.dp else 6.dp),
        ) {
            Text(
                label,
                color = CompanionSurfaceTokens.TextPrimary,
                fontSize = 11.5.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium,
                maxLines = 1, softWrap = false,
            )
        }
    }
}
