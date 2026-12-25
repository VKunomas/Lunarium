package app.lunarium.ui.companion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.dp
import app.lunarium.domain.companion.CompanionRoomMicroState
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin

private const val BREATH_PERIOD_MS = 5882 // ~0.17 Hz

@Composable
fun CompanionVisualCanvas(
    isFlower: Boolean, stage: Int, isSleeping: Boolean, illumination: Float, lunarPhase: Float,
    isFullMoon: Boolean, isNewMoon: Boolean, holdProgress: Float, rippleSeq: Int,
    tiltX: Float, tiltY: Float, reducedMotion: Boolean, modifier: Modifier = Modifier,
    onTapRipple: () -> Unit = {}, onGlideStep: () -> Unit = {}, onHoldChanged: (Boolean, Float) -> Unit = { _, _ -> },
    onGlideTick: () -> Unit = {},
    nodSeq: Int = 0,
    microState: CompanionRoomMicroState = CompanionRoomMicroState(),
    onQuietFindTap: (() -> Unit)? = null,
    isRu: Boolean = true,
    showInlineQuietFindPill: Boolean = true,
    auraMood: CompanionAuraMood = CompanionAuraMood.CALM,
) {
    val safeStage = stage.coerceIn(1, 7)
    val safeIllum = illumination.coerceIn(0f, 1f)
    val breathPeriodMs = (microState.breathCycleSeconds.coerceIn(4.2f, 9.0f) * 1000f).toInt().takeIf { it > 0 } ?: BREATH_PERIOD_MS
    val opennessDelta by animateFloatAsState(
        targetValue = roomOpennessDelta(microState),
        animationSpec = tween(if (reducedMotion) 0 else 750, easing = EaseInOutSine),
        label = "openness",
    )
    val warmthShift = closenessWarmthShift(microState.closenessTier)

    // Fast rise while holding; slow viscous decay on release into the persistent afterglow ember.
    val targetHold = holdProgress.coerceIn(0f, 1f)
    val smoothHold by animateFloatAsState(
        targetValue = targetHold,
        animationSpec = when {
            reducedMotion -> tween(0)
            targetHold > 0.001f -> tween(120)
            else -> tween(1150, easing = FastOutSlowInEasing)
        },
        label = "hold",
    )

    val rippleAnim = remember { Animatable(1f) }
    val nodAnim = remember { Animatable(0f) }
    val surgeAnim = remember { Animatable(0f) }
    var surgeFired by remember { mutableStateOf(false) }; var surgeSeq by remember { mutableStateOf(0) }
    LaunchedEffect(targetHold >= 0.96f, targetHold < 0.20f) {
        if (targetHold >= 0.96f && !surgeFired) { surgeFired = true; surgeSeq += 1 }
        else if (targetHold < 0.20f) surgeFired = false
    }
    LaunchedEffect(surgeSeq) {
        if (surgeSeq > 0) {
            surgeAnim.snapTo(0f)
            surgeAnim.animateTo(1f, tween(if (reducedMotion) 280 else 880, easing = EaseInOutSine))
            surgeAnim.snapTo(0f)
        }
    }
    val surgeGlow = if (surgeAnim.value > 0f && surgeAnim.value < 1f) sin(surgeAnim.value * PI.toFloat()).coerceIn(0f, 1f).pow(1.4f) else 0f
    val surgeOffset = surgeGlow * if (reducedMotion) 0.04f else 0.10f
    LaunchedEffect(rippleSeq) {
        if (rippleSeq > 0) {
            rippleAnim.snapTo(0f)
            rippleAnim.animateTo(1f, tween(if (reducedMotion) 280 else 1100, easing = LinearEasing))
        }
    }
    LaunchedEffect(nodSeq) {
        if (nodSeq > 0) {
            nodAnim.snapTo(0f)
            nodAnim.animateTo(1f, tween(if (reducedMotion) 300 else 1100, easing = EaseInOutSine))
            nodAnim.snapTo(0f)
        }
    }
    val gratefulPulse = if (nodAnim.value > 0f && nodAnim.value < 1f) sin(nodAnim.value * PI.toFloat()).coerceIn(0f, 1f) else 0f

    val breathPhase: Float
    val shimmerPhase: Float
    if (reducedMotion) {
        breathPhase = 0.5f; shimmerPhase = 0.35f
    } else {
        val inf = rememberInfiniteTransition(label = "companionBreath")
        val cycle by inf.animateFloat(0f, (2f * PI).toFloat(), infiniteRepeatable(tween(breathPeriodMs, easing = LinearEasing), RepeatMode.Restart), label = "bRad")
        val drift by inf.animateFloat(0f, 1f, infiniteRepeatable(tween(11200, easing = LinearEasing), RepeatMode.Restart), label = "shim")
        breathPhase = sin(cycle) * 0.5f + 0.5f; shimmerPhase = drift
    }

    var targetDragX by remember { mutableFloatStateOf(0f) }
    var targetDragY by remember { mutableFloatStateOf(0f) }
    val dragX by animateFloatAsState(
        targetValue = targetDragX,
        animationSpec = when {
            reducedMotion -> tween(0)
            targetDragX == 0f -> tween(420, easing = FastOutSlowInEasing)
            else -> tween(48, easing = LinearEasing)
        },
        label = "dragX",
    )
    val dragY by animateFloatAsState(
        targetValue = targetDragY,
        animationSpec = when {
            reducedMotion -> tween(0)
            targetDragY == 0f -> tween(420, easing = FastOutSlowInEasing)
            else -> tween(48, easing = LinearEasing)
        },
        label = "dragY",
    )
    val tapCb by rememberUpdatedState(onTapRipple)
    val glideCb by rememberUpdatedState(onGlideStep)
    val glideTickCb by rememberUpdatedState(onGlideTick)
    val holdCb by rememberUpdatedState(onHoldChanged)
    val touchSlop = LocalViewConfiguration.current.touchSlop
    val glideStepPx = with(LocalDensity.current) { 42.dp.toPx() }
    val scope = rememberCoroutineScope()

    val gestures = Modifier.pointerInput(touchSlop, glideStepPx) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = true)
            var lastPos = down.position; var glideDist = 0f; var lastGlideMs = 0L; var dragged = false; var holding = false
            val holdJob = scope.launch {
                delay(200L); holding = true; val t0 = System.currentTimeMillis()
                while (true) {
                    val holdProg = ((System.currentTimeMillis() - t0) / 3200f).coerceIn(0f, 1f)
                    holdCb(true, holdProg); delay(33L)
                }
            }
            try {
                while (true) {
                    val ev = awaitPointerEvent()
                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: ev.changes.firstOrNull()
                    if (ch == null || !ch.pressed) {
                        holdJob.cancel()
                        if (holding) holdCb(false, 0f) else if (!dragged) tapCb()
                        break
                    }
                    targetDragX = ((ch.position.x - size.width * 0.5f) / (size.width * 0.45f).coerceAtLeast(1f)).coerceIn(-1f, 1f)
                    targetDragY = ((ch.position.y - size.height * 0.5f) / (size.height * 0.45f).coerceAtLeast(1f)).coerceIn(-1f, 1f)
                    val stepDist = hypot(ch.position.x - lastPos.x, ch.position.y - lastPos.y)
                    lastPos = ch.position
                    if (!holding && hypot(ch.position.x - down.position.x, ch.position.y - down.position.y) > touchSlop) {
                        dragged = true; holdJob.cancel()
                        glideDist += stepDist
                        val now = System.currentTimeMillis()
                        if (glideDist >= glideStepPx && now - lastGlideMs >= 55L) {
                            lastGlideMs = now; glideDist %= glideStepPx; glideCb(); glideTickCb()
                        }
                    }
                    ch.consume()
                }
            } finally {
                holdJob.cancel(); if (holding) holdCb(false, 0f); targetDragX = 0f; targetDragY = 0f
            }
        }
    }

    val effX = (tiltX * 2.35f + dragX * 0.78f).coerceIn(-1f, 1f)
    val effY = (tiltY * 2.35f + dragY * 0.78f).coerceIn(-1f, 1f)
    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize().then(gestures)) {
            val cx = size.width * 0.5f; val cy = size.height * 0.50f; val u = minOf(size.width, size.height) * 0.385f
            val heroCy = cy + companionVisualCenterOffsetY(isFlower, safeStage, u)
            val px = (u * 0.008f).coerceAtLeast(1f)
            val effGrateful = if (reducedMotion) gratefulPulse * 0.55f else gratefulPulse
            drawCompanionAura(cx, heroCy, u, safeIllum, lunarPhase, isFullMoon, isNewMoon, isSleeping, isFlower, breathPhase, smoothHold, rippleAnim.value, effX, effY, shimmerPhase, reducedMotion, warmthShift, surgeOffset, surgeGlow)
            drawCompanionAuraOrnament(cx, heroCy, u, isFlower, safeStage, auraMood, smoothHold, effGrateful, shimmerPhase, reducedMotion, surgeOffset)
            drawPeakDoubleLunarHalo(cx, heroCy, u, microState, isSleeping, breathPhase, px)
            if (!reducedMotion) drawGratefulGlowWave(cx, heroCy, u, isFlower, nodAnim.value, effGrateful, px)
            val bowProg = if (reducedMotion) 0f else nodAnim.value
            if (isFlower) drawMoonFlower7Stage(cx, cy, u, safeStage, isSleeping, safeIllum, isFullMoon, isNewMoon, breathPhase, smoothHold, effX, effY, shimmerPhase, 0f, opennessDelta, bowProg)
            else drawMoonCrystal7Stage(cx, cy, u, safeStage, isSleeping, safeIllum, isFullMoon, isNewMoon, breathPhase, smoothHold, effX, effY, shimmerPhase, 0f, opennessDelta, bowProg)
            if (microState.warmthAfterglowActive) drawWarmthAfterglowEmber(cx, heroCy, u, isFlower, safeStage, isSleeping, breathPhase, shimmerPhase, reducedMotion, px)
            if (microState.showMorningDewOrRay) drawMorningDewOrRay(cx, cy, u, isFlower, safeStage, isSleeping, shimmerPhase, px)
            if (showInlineQuietFindPill && microState.hasUnreadQuietFind && onQuietFindTap == null) drawQuietFindBeacon(size.width, size.height, u, isFlower, breathPhase, shimmerPhase, px)
        }
        if (showInlineQuietFindPill && microState.hasUnreadQuietFind && onQuietFindTap != null) {
            QuietFindBeaconPill(
                isRu = isRu, isFlower = isFlower, breath = breathPhase, reducedMotion = reducedMotion,
                onClick = onQuietFindTap, modifier = Modifier.align(Alignment.TopEnd).padding(top = 4.dp, end = 4.dp),
            )
        }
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

@Suppress("LongParameterList")
private fun DrawScope.drawCompanionAura(
    cx: Float, cy: Float, u: Float, illum: Float, phase: Float, isFull: Boolean, isNew: Boolean,
    sleeping: Boolean, isFlower: Boolean, breath: Float, hold: Float, ripple: Float, tiltX: Float, tiltY: Float, shimmer: Float,
    reducedMotion: Boolean, warmthShift: Float = 0f, surgeOffset: Float = 0f, surgeGlow: Float = 0f,
) {
    val bs = 0.96f + 0.08f * breath + 0.14f * hold + surgeOffset * 0.72f; val px = (u * 0.008f).coerceAtLeast(1f)
    val a = if (sleeping) 0.16f else 0.24f + 0.12f * illum + 0.16f * hold + 0.06f * warmthShift + 0.14f * surgeGlow
    val baseTint = when { isFull && !sleeping -> LunariumColors.ScrubGold; isNew -> MistSilver; sleeping -> SleepPearl; else -> LunariumColors.AccentGold }
    val tint = if (sleeping || isNew) baseTint else lerp(baseTint, Color(0xFFFFD88A), warmthShift * 0.45f)
    val osc = shimmer * 2f * PI.toFloat()
    val back = Offset(cx - tiltX * u * 0.42f + sin(osc) * u * 0.06f, cy - tiltY * u * 0.28f + cos(osc) * u * 0.04f)
    val wash = Offset(cx - tiltX * u * 0.24f - cos(osc) * u * 0.08f, cy - tiltY * u * 0.18f + sin(osc) * u * 0.05f)
    val roomTint = if (sleeping) SleepPearl else lerp(if (isFlower) Color(0xFFFFF0C8) else Color(0xFFDCEBFF), Color(0xFFFFE1A8), warmthShift * 0.42f)
    drawCircle(Brush.radialGradient(listOf(tint.copy(alpha = a.coerceAtMost(0.68f)), LunariumColors.AccentGold.copy(alpha = a * 0.44f), LunariumColors.AccentSilver.copy(alpha = a * 0.14f), Color.Transparent), Offset(cx, cy), u * 1.28f * bs), u * 1.28f * bs, Offset(cx, cy))
    drawCircle(Brush.radialGradient(listOf(roomTint.copy(alpha = (a * 0.62f + 0.16f * hold).coerceAtMost(0.58f)), Color.Transparent), back, u * (0.98f + 0.16f * hold)), u * (0.98f + 0.16f * hold), back)
    drawCircle(Brush.radialGradient(listOf(LunariumColors.AccentSilver.copy(alpha = (if (sleeping) 0.08f else 0.16f + 0.06f * sin(osc))), Color.Transparent), wash, u * 0.88f), u * 0.88f, wash)
    if (hold > 0.01f || surgeGlow > 0.01f) {
        val h = maxOf(hold, surgeGlow * 0.85f); val h2 = h * h; val coreTint = if (isFlower) Color(0xFFFFF3C8) else Color(0xFFEAF3FF)
        val haloR = u * (0.64f + 0.46f * h + surgeOffset * 0.82f)
        drawCircle(Brush.radialGradient(listOf(coreTint.copy(alpha = (0.34f + 0.44f * h2).coerceAtMost(0.78f)), LunariumColors.ScrubGold.copy(alpha = (0.24f + 0.34f * h).coerceAtMost(0.58f)), LunariumColors.AccentGold.copy(alpha = 0.18f * h), Color.Transparent), Offset(cx, cy), haloR * 1.28f), haloR * 1.28f, Offset(cx, cy))
        drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.40f * h2), coreTint.copy(alpha = 0.26f * h), Color.Transparent), Offset(cx, cy), u * (0.30f + 0.24f * h)), u * (0.30f + 0.24f * h), Offset(cx, cy))
        drawCircle(LunariumColors.ScrubGold.copy(alpha = (0.14f + 0.26f * h + 0.14f * surgeGlow).coerceAtMost(0.46f)), haloR, Offset(cx, cy), style = Stroke(px * (0.82f + 0.65f * h)))
        if (!reducedMotion && hold > 0.01f) drawHoldSparks(cx, cy, u, px, hold, shimmer, coreTint)
    }
    val memR = u * (1.06f + 0.03f * breath + surgeOffset)
    val memAlpha = if (sleeping) 0.06f else (0.10f + 0.10f * hold + 0.10f * surgeGlow).coerceAtMost(0.32f)
    drawCircle(Brush.radialGradient(0.76f to Color.Transparent, 0.90f to tint.copy(alpha = memAlpha * 0.72f), 1.0f to Color.Transparent, center = Offset(cx, cy), radius = memR * 1.14f), memR * 1.14f, Offset(cx, cy))
    drawCircle(tint.copy(alpha = memAlpha), memR, Offset(cx, cy), style = Stroke(px * 0.72f))
    if (isFull || isNew) {
        val r = u * (0.94f + 0.03f * breath + surgeOffset * 0.65f)
        drawCircle(if (isFull) LunariumColors.ScrubGold.copy(alpha = if (sleeping) 0.14f else 0.28f) else LunariumColors.AccentSilver.copy(alpha = 0.20f), r, Offset(cx, cy), style = Stroke(if (isFull) px * 1.05f else px * 0.8f))
        if (isNew) drawCircle(LunariumColors.Bg.copy(alpha = 0.24f), r * 0.94f, Offset(cx + (phase - 0.5f) * u * 0.06f, cy))
    }
    if (ripple < 0.99f) {
        val ra = (1f - ripple) * (1f - ripple) * 0.48f
        drawCircle((if (sleeping) SleepPearl else LunariumColors.AccentGold).copy(alpha = ra), u * (0.24f + 0.98f * ripple), Offset(cx, cy), style = Stroke(px * 1.5f * (1f - ripple * 0.5f)))
        if (ripple > 0.12f) drawCircle(LunariumColors.AccentSilver.copy(alpha = ra * 0.55f), u * (0.14f + 0.74f * ripple), Offset(cx, cy), style = Stroke(px))
    }
}
