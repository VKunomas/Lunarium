package app.lunarium.ui.companion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalViewConfiguration
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin

private val IvoryPetal = Color(0xFFF3EFE4); private val MistSilver = Color(0xFFBCC7DA)
private val DeepIndigoPetal = Color(0xFF283450); private val SageStem = Color(0xFF6B817C)
private val SleepPearl = Color(0xFFD8E0EE); private val CrystalCore = Color(0xFFEFF4FC)
private val CrystalIce = Color(0xFFBAC8DF); private val CrystalDepth = Color(0xFF202C48)
private val CrystalMist = Color(0xFFD5DFEE); private const val BREATH_PERIOD_MS = 5882 // ~0.17 Hz

@Composable
fun CompanionVisualCanvas(
    isFlower: Boolean, stage: Int, isSleeping: Boolean, illumination: Float, lunarPhase: Float,
    isFullMoon: Boolean, isNewMoon: Boolean, holdProgress: Float, rippleSeq: Int,
    tiltX: Float, tiltY: Float, reducedMotion: Boolean, modifier: Modifier = Modifier,
    onTapRipple: () -> Unit = {}, onGlideStep: () -> Unit = {}, onHoldChanged: (Boolean, Float) -> Unit = { _, _ -> },
    nodSeq: Int = 0,
) {
    val safeStage = stage.coerceIn(1, 5); val safeIllum = illumination.coerceIn(0f, 1f)
    val smoothHold by animateFloatAsState(holdProgress.coerceIn(0f, 1f), tween(if (reducedMotion) 0 else 120), label = "hold")
    val rippleAnim = remember { Animatable(1f) }
    val nodAnim = remember { Animatable(0f) }
    LaunchedEffect(rippleSeq) { if (rippleSeq > 0) { rippleAnim.snapTo(0f); rippleAnim.animateTo(1f, tween(if (reducedMotion) 280 else 1100, easing = LinearEasing)) } }
    LaunchedEffect(nodSeq) { if (nodSeq > 0) { nodAnim.snapTo(0f); nodAnim.animateTo(1f, tween(if (reducedMotion) 220 else 420, easing = LinearEasing)); nodAnim.snapTo(0f) } }
    val nodPulse = sin(nodAnim.value * PI.toFloat()).coerceIn(0f, 1f)
    val breathPhase: Float; val shimmerPhase: Float
    if (reducedMotion) { breathPhase = 0.5f; shimmerPhase = 0.35f } else {
        val inf = rememberInfiniteTransition(label = "companionBreath")
        val cycle by inf.animateFloat(0f, (2f * PI).toFloat(), infiniteRepeatable(tween(BREATH_PERIOD_MS, easing = LinearEasing), RepeatMode.Restart), label = "bRad")
        val drift by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(11200, easing = LinearEasing), RepeatMode.Restart), label = "shim")
        breathPhase = sin(cycle) * 0.5f + 0.5f; shimmerPhase = drift
    }
    var dragX by remember { mutableFloatStateOf(0f) }; var dragY by remember { mutableFloatStateOf(0f) }
    val tapCb by rememberUpdatedState(onTapRipple); val glideCb by rememberUpdatedState(onGlideStep); val holdCb by rememberUpdatedState(onHoldChanged)
    val touchSlop = LocalViewConfiguration.current.touchSlop; val scope = rememberCoroutineScope()

    val gestures = Modifier.pointerInput(touchSlop) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            var lastGlide = down.position; var lastGlideMs = 0L; var dragged = false; var holding = false; var holdProg = 0f
            val holdJob = scope.launch {
                delay(200L); holding = true; val t0 = System.currentTimeMillis()
                while (true) {
                    holdProg = ((System.currentTimeMillis() - t0) / 3200f).coerceIn(0f, 1f)
                    holdCb(true, holdProg); delay(33L)
                }
            }
            try {
                while (true) {
                    val ev = awaitPointerEvent()
                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: ev.changes.firstOrNull()
                    if (ch == null || !ch.pressed) {
                        holdJob.cancel()
                        if (holding) { holdCb(false, 0f); if (holdProg > 0.14f) tapCb() } else if (!dragged) tapCb()
                        break
                    }
                    dragX = ((ch.position.x - size.width * 0.5f) / (size.width * 0.45f).coerceAtLeast(1f)).coerceIn(-1f, 1f)
                    dragY = ((ch.position.y - size.height * 0.5f) / (size.height * 0.45f).coerceAtLeast(1f)).coerceIn(-1f, 1f)
                    if (!holding && hypot(ch.position.x - down.position.x, ch.position.y - down.position.y) > touchSlop) {
                        dragged = true; holdJob.cancel()
                        val now = System.currentTimeMillis()
                        if (now - lastGlideMs >= 85L && hypot(ch.position.x - lastGlide.x, ch.position.y - lastGlide.y) >= touchSlop * 0.85f) {
                            lastGlideMs = now; lastGlide = ch.position; glideCb()
                        }
                    }
                    ch.consume()
                }
            } finally {
                holdJob.cancel(); if (holding) holdCb(false, 0f); dragX = 0f; dragY = 0f
            }
        }
    }

    val effX = (tiltX * 2.35f + dragX * 0.78f).coerceIn(-1f, 1f)
    val effY = (tiltY * 2.35f + dragY * 0.78f).coerceIn(-1f, 1f)
    Canvas(modifier = modifier.fillMaxSize().then(gestures)) {
        val cx = size.width * 0.5f; val cy = size.height * 0.52f; val u = minOf(size.width, size.height) * 0.44f
        drawCompanionAura(cx, cy, u, safeIllum, lunarPhase, isFullMoon, isNewMoon, isSleeping, isFlower, breathPhase, smoothHold, rippleAnim.value, effX, effY, shimmerPhase, reducedMotion, nodPulse)
        if (isFlower) drawMoonFlower(cx, cy, u, safeStage, isSleeping, safeIllum, isFullMoon, isNewMoon, breathPhase, smoothHold, effX, effY, shimmerPhase, if (reducedMotion) 0f else nodPulse)
        else drawMoonCrystal(cx, cy, u, safeStage, isSleeping, safeIllum, isFullMoon, isNewMoon, breathPhase, smoothHold, effX, effY, shimmerPhase, if (reducedMotion) 0f else nodPulse)
    }
}

private fun sparkHash(seed: Int, salt: Int): Float {
    var h = seed * 374761393 + salt * 668265263
    h = (h xor (h ushr 13)) * 1274126177
    return ((h xor (h ushr 16)) and 0x7FFFFFFF) / 2147483647f
}

private fun DrawScope.drawHoldSparks(cx: Float, cy: Float, u: Float, px: Float, hold: Float, shimmer: Float, coreTint: Color) {
    for (i in 0 until 14) {
        val density = ((hold * 1.28f - i / 16f) * 3.6f).coerceIn(0f, 1f)
        if (density <= 0.01f) continue
        val freq = 4 + (i % 4)
        val raw = shimmer * freq + sparkHash(i, 17)
        val life = raw - floor(raw)
        val bucket = (floor(raw).toInt() % freq) * 19 + i * 7
        val ang = sparkHash(bucket, 3) * 2f * PI.toFloat()
        val dist = u * (0.18f + 0.90f * sparkHash(bucket, 11)) * (0.76f + 0.34f * hold)
        val sx = cx + cos(ang) * dist + (sparkHash(bucket, 23) - 0.5f) * life * u * 0.14f
        val sy = cy + sin(ang) * dist * 0.88f - (0.04f + 0.12f * sparkHash(bucket, 29)) * life * u
        val s = sin(life * PI.toFloat()); val env = s * s * s * density
        val alpha = (env * (0.38f + 0.60f * hold)).coerceAtMost(0.95f)
        if (alpha <= 0.02f) continue
        val r = px * (1.2f + 1.9f * sparkHash(bucket, 37) + 1.4f * hold)
        val sparkColor = lerp(LunariumColors.ScrubGold, coreTint, sparkHash(bucket, 41))
        drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = alpha), sparkColor.copy(alpha = alpha * 0.55f), Color.Transparent), Offset(sx, sy), r * 3.1f), r * 3.1f, Offset(sx, sy))
        drawCircle(Color.White.copy(alpha = (alpha * 0.95f).coerceAtMost(1f)), r * 0.52f, Offset(sx, sy))
        if (i % 3 == 0 && env > 0.42f) {
            val g = r * (2.2f + 0.8f * hold)
            drawLine(coreTint.copy(alpha = alpha * 0.72f), Offset(sx - g, sy), Offset(sx + g, sy), strokeWidth = px * 0.75f)
            drawLine(coreTint.copy(alpha = alpha * 0.72f), Offset(sx, sy - g), Offset(sx, sy + g), strokeWidth = px * 0.75f)
        }
    }
}

private fun DrawScope.drawCompanionAura(
    cx: Float, cy: Float, u: Float, illum: Float, phase: Float, isFull: Boolean, isNew: Boolean,
    sleeping: Boolean, isFlower: Boolean, breath: Float, hold: Float, ripple: Float, tiltX: Float, tiltY: Float, shimmer: Float,
    reducedMotion: Boolean, nod: Float,
) {
    val bs = 0.96f + 0.08f * breath + 0.14f * hold + (if (reducedMotion) 0f else 0.04f * nod); val px = (u * 0.008f).coerceAtLeast(1f)
    val a = (if (sleeping) 0.16f else 0.24f + 0.12f * illum + 0.16f * hold) + 0.14f * nod
    val tint = when { isFull && !sleeping -> LunariumColors.ScrubGold; isNew -> MistSilver; sleeping -> SleepPearl; else -> LunariumColors.AccentGold }
    val osc = shimmer * 2f * PI.toFloat()
    val back = Offset(cx - tiltX * u * 0.42f + sin(osc) * u * 0.06f, cy - tiltY * u * 0.28f + cos(osc) * u * 0.04f)
    val wash = Offset(cx - tiltX * u * 0.24f - cos(osc) * u * 0.08f, cy - tiltY * u * 0.18f + sin(osc) * u * 0.05f)
    val roomTint = if (sleeping) SleepPearl else if (isFlower) Color(0xFFFFF0C8) else Color(0xFFDCEBFF)
    drawCircle(Brush.radialGradient(listOf(tint.copy(alpha = a.coerceAtMost(0.68f)), LunariumColors.AccentGold.copy(alpha = a * 0.44f), LunariumColors.AccentSilver.copy(alpha = a * 0.14f), Color.Transparent), Offset(cx, cy), u * 1.40f * bs), u * 1.40f * bs, Offset(cx, cy))
    drawCircle(Brush.radialGradient(listOf(roomTint.copy(alpha = (a * 0.62f + 0.16f * hold).coerceAtMost(0.58f)), Color.Transparent), back, u * (0.98f + 0.16f * hold)), u * (0.98f + 0.16f * hold), back)
    drawCircle(Brush.radialGradient(listOf(LunariumColors.AccentSilver.copy(alpha = (if (sleeping) 0.08f else 0.16f + 0.06f * sin(osc))), Color.Transparent), wash, u * 0.88f), u * 0.88f, wash)
    if (nod > 0.01f) {
        val nr = u * (0.72f + if (reducedMotion) 0f else 0.18f * nod)
        drawCircle(Brush.radialGradient(listOf(roomTint.copy(alpha = 0.28f * nod), LunariumColors.ScrubGold.copy(alpha = 0.12f * nod), Color.Transparent), Offset(cx, cy), nr), nr, Offset(cx, cy))
    }
    if (hold > 0.01f) {
        val h2 = hold * hold; val coreTint = if (isFlower) Color(0xFFFFF3C8) else Color(0xFFEAF3FF); val haloR = u * (0.64f + 0.46f * hold)
        drawCircle(Brush.radialGradient(listOf(coreTint.copy(alpha = (0.34f + 0.44f * h2).coerceAtMost(0.78f)), LunariumColors.ScrubGold.copy(alpha = (0.24f + 0.34f * hold).coerceAtMost(0.58f)), LunariumColors.AccentGold.copy(alpha = 0.18f * hold), Color.Transparent), Offset(cx, cy), haloR * 1.24f), haloR * 1.24f, Offset(cx, cy))
        drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.40f * h2), coreTint.copy(alpha = 0.26f * hold), Color.Transparent), Offset(cx, cy), u * (0.30f + 0.24f * hold)), u * (0.30f + 0.24f * hold), Offset(cx, cy))
        drawCircle(LunariumColors.ScrubGold.copy(alpha = (0.20f + 0.42f * hold).coerceAtMost(0.64f)), haloR, Offset(cx, cy), style = Stroke(px * (1.1f + 1.1f * hold)))
        if (!reducedMotion) drawHoldSparks(cx, cy, u, px, hold, shimmer, coreTint)
    }
    drawCircle(tint.copy(alpha = if (sleeping) 0.10f else 0.18f + 0.14f * hold), u * (1.06f + 0.03f * breath), Offset(cx, cy), style = Stroke(px * 1.0f))
    if (isFull || isNew) {
        val r = u * (0.94f + 0.03f * breath)
        drawCircle(if (isFull) LunariumColors.ScrubGold.copy(alpha = if (sleeping) 0.20f else 0.42f) else LunariumColors.AccentSilver.copy(alpha = 0.28f), r, Offset(cx, cy), style = Stroke(if (isFull) px * 1.4f else px))
        if (isNew) drawCircle(LunariumColors.Bg.copy(alpha = 0.24f), r * 0.94f, Offset(cx + (phase - 0.5f) * u * 0.06f, cy))
    }
    if (ripple < 0.99f) {
        val ra = (1f - ripple) * (1f - ripple) * 0.48f
        drawCircle((if (sleeping) SleepPearl else LunariumColors.AccentGold).copy(alpha = ra), u * (0.24f + 0.98f * ripple), Offset(cx, cy), style = Stroke(px * 1.5f * (1f - ripple * 0.5f)))
        if (ripple > 0.12f) drawCircle(LunariumColors.AccentSilver.copy(alpha = ra * 0.55f), u * (0.14f + 0.74f * ripple), Offset(cx, cy), style = Stroke(px))
    }
}

private fun DrawScope.drawMoonFlower(
    cx: Float, cy: Float, u: Float, stage: Int, sleeping: Boolean, illum: Float,
    isFull: Boolean, isNew: Boolean, breath: Float, hold: Float, tiltX: Float, tiltY: Float, shimmer: Float, nod: Float = 0f,
) {
    val px = (u * 0.008f).coerceAtLeast(1f)
    val stemSway = (tiltX * 1.5f + sin(shimmer * 2f * PI).toFloat() * 0.4f).coerceIn(-2f, 2f)
    val headTilt = (tiltX * 11f + sin(shimmer * 2f * PI).toFloat() * 0.9f).coerceIn(-11f, 11f)
    val headY = cy - u * (0.04f + 0.03f * breath - 0.025f * nod) + tiltY * u * 0.05f
    val sc = 0.96f + 0.05f * breath + 0.08f * hold + 0.035f * nod
    val open = if (sleeping) 0.20f else when (stage) { 1 -> 0f; 2 -> 0.10f; 3 -> 0.36f; 4 -> 0.74f + 0.12f * breath; else -> 0.96f + 0.08f * breath + 0.06f * hold }
    rotate(stemSway, Offset(cx, cy + u * 0.64f)) {
        if (stage == 1) {
            val sr = u * (0.20f * sc)
            drawCircle(Brush.radialGradient(listOf(IvoryPetal, LunariumColors.AccentGold.copy(alpha = 0.48f + 0.22f * hold), Color.Transparent), Offset(cx, cy + u * 0.04f), sr * 2.2f), sr * 2.2f, Offset(cx, cy + u * 0.04f))
            drawOval(Brush.verticalGradient(listOf(IvoryPetal, MistSilver)), Offset(cx - sr * 0.56f, cy - sr * 0.76f), Size(sr * 1.12f, sr * 1.66f))
            drawArc(LunariumColors.AccentSilver.copy(alpha = 0.48f), 25f, 130f, false, Offset(cx - u * 0.32f, cy - u * 0.18f), Size(u * 0.64f, u * 0.56f), style = Stroke(px * 1.2f, cap = StrokeCap.Round))
            return@rotate
        }
        val stem = Path().apply { moveTo(cx, cy + u * 0.64f); quadraticTo(cx + tiltX * u * 0.025f, cy + u * 0.34f, cx, headY + u * 0.14f) }
        val sa = if (sleeping) 0.58f else 0.88f
        drawPath(stem, SageStem.copy(alpha = sa), style = Stroke(u * 0.024f, cap = StrokeCap.Round))
        drawLeaf(cx, cy + u * 0.42f, u * (0.27f + 0.05f * stage.coerceAtMost(3)), -46f - tiltX * 2f, sa, px)
        drawLeaf(cx, cy + u * 0.38f, u * (0.23f + 0.05f * stage.coerceAtMost(3)), 48f - tiltX * 2f, sa * 0.94f, px)
        rotate(headTilt, Offset(cx, headY + u * 0.12f)) {
            if (stage == 2 && !sleeping) {
                drawPetal(cx, headY + u * 0.14f, u * 0.24f * sc, u * 0.11f, -10f, false, 0.82f, hold > 0.25f, px)
                drawPetal(cx, headY + u * 0.14f, u * 0.26f * sc, u * 0.11f, 8f, false, 0.94f, hold > 0.25f, px)
                return@rotate
            }
            val outerN = when { stage >= 5 -> 8; stage == 4 -> 6; else -> 4 }
            val outerLen = u * (if (stage >= 5) 0.60f else if (stage == 4) 0.54f else 0.50f) * sc
            val outerWid = u * (if (sleeping) 0.14f else if (stage == 3) 0.24f else 0.22f)
            for (i in 0 until outerN) {
                val baseAng = (i - (outerN - 1) / 2f) * (if (sleeping) 11f else if (outerN == 4) 21f else 28f + 10f * open)
                drawPetal(cx, headY + u * 0.12f, outerLen, outerWid, baseAng * (if (stage >= 5 && !sleeping) 1.12f else 1f), sleeping, if (sleeping) 0.72f else 0.90f, (isFull || hold > 0.35f) && !sleeping, px)
            }
            if (stage >= 4 || sleeping) {
                val innerN = if (stage >= 5) 6 else 4
                for (i in 0 until innerN) {
                    val ang = (i - (innerN - 1) / 2f) * (if (sleeping) 8f else 24f + 8f * open)
                    drawPetal(cx, headY + u * 0.10f, outerLen * (if (sleeping) 0.86f else 0.74f), outerWid * 0.82f, ang, sleeping, if (sleeping) 0.86f else 0.96f, false, px)
                }
            }
            if (!sleeping && stage >= 4) {
                val cr = u * (0.14f + 0.03f * illum + 0.06f * hold)
                drawCircle(Brush.radialGradient(listOf(LunariumColors.ScrubGold.copy(alpha = (0.86f + 0.14f * hold).coerceAtMost(1f)), LunariumColors.AccentGold.copy(alpha = 0.42f + 0.24f * hold), Color.Transparent), Offset(cx, headY + u * 0.02f), cr * 2.4f), cr * 2.4f, Offset(cx, headY + u * 0.02f))
                val motes = if (stage >= 5) 9 else 5
                for (m in 0 until motes) {
                    val ang = shimmer * 2f * PI.toFloat() + m * (2f * PI.toFloat() / motes)
                    val d = u * (0.18f + 0.34f * ((m % 3 + 1) / 3f))
                    drawCircle(LunariumColors.ScrubGold.copy(alpha = 0.42f + 0.32f * sin(ang).coerceAtLeast(0f)), px * 1.9f, Offset(cx + cos(ang) * d, headY - u * 0.08f + sin(ang) * d * 0.58f))
                }
            } else if (sleeping) drawCircle(SleepPearl.copy(alpha = 0.34f + 0.14f * breath), u * 0.09f, Offset(cx, headY - u * 0.04f))
            if (isNew && stage >= 3) drawArc(MistSilver.copy(alpha = 0.42f), 205f, 130f, false, Offset(cx - u * 0.44f, headY - u * 0.38f), Size(u * 0.88f, u * 0.76f), style = Stroke(px * 1.1f))
        }
    }
}

private fun DrawScope.drawPetal(cx: Float, baseY: Float, len: Float, wid: Float, ang: Float, sleeping: Boolean, alpha: Float, warm: Boolean, px: Float) {
    rotate(ang, Offset(cx, baseY)) {
        val p = Path().apply { moveTo(cx, baseY); cubicTo(cx - wid, baseY - len * 0.38f, cx - wid * 0.78f, baseY - len * 0.84f, cx, baseY - len); cubicTo(cx + wid * 0.78f, baseY - len * 0.84f, cx + wid, baseY - len * 0.38f, cx, baseY); close() }
        val tip = when { sleeping -> SleepPearl; warm -> Color(0xFFFFF3D4); else -> IvoryPetal }.copy(alpha = alpha)
        val base = (if (sleeping) DeepIndigoPetal else Color(0xFF394666)).copy(alpha = alpha * 0.86f)
        drawPath(p, Brush.verticalGradient(listOf(tip, base), startY = baseY - len, endY = baseY))
        drawPath(p, MistSilver.copy(alpha = if (sleeping) 0.54f else 0.38f), style = Stroke(px))
    }
}

private fun DrawScope.drawLeaf(cx: Float, baseY: Float, len: Float, ang: Float, alpha: Float, px: Float) {
    rotate(ang, Offset(cx, baseY)) {
        val p = Path().apply { moveTo(cx, baseY); quadraticTo(cx - len * 0.32f, baseY - len * 0.55f, cx, baseY - len); quadraticTo(cx + len * 0.32f, baseY - len * 0.55f, cx, baseY); close() }
        drawPath(p, Brush.verticalGradient(listOf(MistSilver.copy(alpha = alpha * 0.52f), SageStem.copy(alpha = alpha * 0.75f)), startY = baseY - len, endY = baseY))
        drawPath(p, LunariumColors.AccentSilver.copy(alpha = alpha * 0.28f), style = Stroke(px * 0.85f))
    }
}

private fun DrawScope.drawMoonCrystal(
    cx: Float, cy: Float, u: Float, stage: Int, sleeping: Boolean, illum: Float,
    isFull: Boolean, isNew: Boolean, breath: Float, hold: Float, tiltX: Float, tiltY: Float, shimmer: Float, nod: Float = 0f,
) {
    val px = (u * 0.008f).coerceAtLeast(1f)
    val fy = cy + (if (stage <= 3) u * 0.07f else 0f) + u * 0.015f * nod
    val s = 0.98f + 0.02f * breath + 0.04f * hold + 0.028f * nod
    val lx = tiltX * u * 0.44f; val ly = tiltY * u * 0.28f; val osc = shimmer * 2f * PI.toFloat()
    drawOval(LunariumColors.AccentSilver.copy(alpha = 0.14f + 0.05f * breath), Offset(cx - u * 0.42f, cy + u * 0.56f), Size(u * 0.84f, u * 0.16f))
    if (stage >= 3) drawCrystalSpire(cx - u * 0.28f, fy + u * 0.08f, u * 0.16f * s, u * (if (stage == 3) 0.40f else 0.46f) * s, -18f, sleeping, lx, ly, px, false, false, false, 0f, (hold + nod * 0.5f).coerceAtMost(1f))
    if (stage >= 5) drawCrystalSpire(cx + u * 0.30f, fy + u * 0.12f, u * 0.15f * s, u * 0.42f * s, 21f, sleeping, lx, ly, px, false, false, false, 0f, (hold + nod * 0.5f).coerceAtMost(1f))
    val mw = u * (0.19f + 0.044f * stage.coerceAtMost(4)) * s
    val mh = u * (when (stage) { 1 -> 0.52f; 2 -> 0.60f; 3 -> 0.68f; else -> 0.86f }) * s
    drawCrystalSpire(cx, fy, mw, mh, 0f, sleeping, lx, ly, px, true, stage >= 4, (isFull || hold > 0.35f) && !sleeping, if (stage == 1) 0.12f else 0f, (hold + nod * 0.6f).coerceAtMost(1f))
    if (sleeping) {
        val sx = cx + lx * 0.24f; val sy = fy + ly * 0.18f
        drawCircle(Brush.radialGradient(listOf(CrystalMist.copy(alpha = 0.42f), Color.Transparent), Offset(sx, sy), u * 0.56f), u * 0.56f, Offset(sx, sy))
    } else {
        val opX = cx + (sin(osc) * 0.28f + tiltX * 0.62f).coerceIn(-0.78f, 0.78f) * mw * 0.68f
        val opY = fy - mh * 0.14f + (cos(osc) * 0.24f + tiltY * 0.48f).coerceIn(-0.78f, 0.78f) * mh * 0.26f
        val opTint = if (isFull) Color(0xFFFFF0C8) else Color(0xFFDCEBFF)
        drawCircle(Brush.radialGradient(listOf(opTint.copy(alpha = (0.34f + 0.24f * illum + 0.30f * hold).coerceAtMost(0.84f)), Color(0xFFFFE9F5).copy(alpha = 0.12f + 0.16f * hold), Color.Transparent), Offset(opX, opY), u * (0.30f + 0.14f * hold)), u * (0.30f + 0.14f * hold), Offset(opX, opY))
        if (stage >= 2) {
            val gx = cx + (sin(osc) * 0.38f + tiltX * 0.72f).coerceIn(-0.90f, 0.90f) * mw * 0.72f
            val gy = fy - mh * 0.16f + (cos(osc) * 0.30f + tiltY * 0.56f).coerceIn(-0.90f, 0.90f) * mh * 0.28f
            val fc = if (isFull || hold > 0.35f) LunariumColors.ScrubGold else if (isNew) MistSilver else LunariumColors.AccentGold
            drawCircle(Brush.radialGradient(listOf(fc.copy(alpha = (0.60f + 0.22f * illum + 0.24f * hold).coerceAtMost(0.95f)), Color.Transparent), Offset(gx, gy), u * 0.26f), u * 0.26f, Offset(gx, gy))
            drawLine(Color.White.copy(alpha = 0.62f), Offset(gx - u * 0.12f, gy), Offset(gx + u * 0.12f, gy), strokeWidth = px * 1.15f)
            drawLine(Color.White.copy(alpha = 0.54f), Offset(gx, gy - u * 0.12f), Offset(gx, gy + u * 0.12f), strokeWidth = px * 1.15f)
        }
    }
}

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
            drawPath(c, Color.White.copy(alpha = if (sleeping) 0.14f else 0.22f + 0.24f * kotlin.math.abs(bias - 0.5f) + 0.14f * hold))
        }
        val edge = if (warm) LunariumColors.ScrubGold.copy(alpha = 0.66f) else LunariumColors.AccentSilver.copy(alpha = if (hero) 0.68f else 0.46f)
        drawPath(fL, edge, style = Stroke(if (hero) px * 1.25f else px * 0.9f))
        drawPath(fR, edge, style = Stroke(if (hero) px * 1.25f else px * 0.9f))
        drawLine(Color.White.copy(alpha = if (sleeping) 0.28f else 0.62f + 0.22f * hold), top, ridge, strokeWidth = if (hero) px * 1.25f else px * 0.85f)
    }
}
