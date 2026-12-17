package app.lunarium.ui.components

import android.os.SystemClock
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.PersonalDailySynthesis
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.MyMoonK10Copy
import app.lunarium.ui.i18n.MyMoonK10bCopy
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.launch

private const val HOLD_REVEAL_MS = 2000f
private val CARD_FIXED_HEIGHT = 220.dp

/**
 * Calm Luxury fixed-height Daily Arcana card: 2000ms contour charge, smooth drain, and LunariumExpandCircleButton on reveal.
 */
@Composable
fun MyMoonTarotRevealCard(
    synthesis: PersonalDailySynthesis,
    copy: MyMoonK10Copy,
    k10bCopy: MyMoonK10bCopy,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") holdPrompt: String? = null,
    mysticDetail: String? = null,
    hapticsEnabled: Boolean = true,
    onRevealed: () -> Unit = {},
    onOpenDetail: () -> Unit = {},
) {
    if (copy.majorArcana.isEmpty()) return
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val arcana = copy.majorArcana[synthesis.arcanaIndex % copy.majorArcana.size]

    var revealed by remember(synthesis.arcanaIndex) { mutableStateOf(false) }
    val chargeProgress = remember(synthesis.arcanaIndex) { Animatable(0f) }
    val earlyPulse = remember(synthesis.arcanaIndex) { Animatable(0f) }
    val curRevealed by rememberUpdatedState(revealed)
    val curReduced by rememberUpdatedState(reducedMotion)
    val curHaptics by rememberUpdatedState(hapticsEnabled)
    val curOnRevealed by rememberUpdatedState(onRevealed)
    val curOnOpenDetail by rememberUpdatedState(onOpenDetail)

    val flipAngle by animateFloatAsState(
        targetValue = if (revealed) 180f else 0f,
        animationSpec = if (reducedMotion) snap() else tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "tarot_reveal_flip",
    )
    val showRevealedFace = flipAngle >= 90f
    val displayRotation = if (showRevealedFace) flipAngle - 180f else flipAngle
    val breathAlpha = rememberTarotBreathAlpha(reducedMotion)
    val charge = chargeProgress.value
    val pulse = earlyPulse.value

    val interactionMod = if (!revealed) {
        Modifier.pointerInput(synthesis.arcanaIndex) {
            val touchSlop = viewConfiguration.touchSlop
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val startPos = down.position; val downMs = SystemClock.uptimeMillis()
                var revealedByHold = false
                var f15 = false; var f40 = false; var f65 = false; var f85 = false
                val holdJob = scope.launch {
                    earlyPulse.snapTo(0f)
                    while (true) {
                        val p = ((SystemClock.uptimeMillis() - downMs).coerceAtLeast(0L) / HOLD_REVEAL_MS).coerceIn(0f, 1f)
                        chargeProgress.snapTo(if (curReduced) (if (p >= 1f) 1f else 0f) else p)
                        if (curHaptics) {
                            if (!f15 && p >= 0.15f) { f15 = true; haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                            if (!f40 && p >= 0.40f) { f40 = true; haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                            if (!f65 && p >= 0.65f) { f65 = true; haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                            if (!f85 && p >= 0.85f) { f85 = true; haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
                        }
                        if (p >= 1f) {
                            revealed = true; revealedByHold = true
                            if (curHaptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            curOnRevealed(); break
                        }
                        withFrameNanos { }
                    }
                }
                try {
                    while (true) {
                        val ch = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        if (!ch.pressed || (ch.position - startPos).getDistance() > touchSlop) break
                    }
                } finally { holdJob.cancel() }
                if (!revealedByHold && !curRevealed) {
                    if (curHaptics) LunariumHaptics.tickSoftTap(view)
                    scope.launch { earlyPulse.snapTo(1f); earlyPulse.animateTo(0f, tween(if (curReduced) 0 else 240)) }
                    scope.launch { chargeProgress.animateTo(0f, tween(if (curReduced) 0 else 360, easing = FastOutSlowInEasing)) }
                }
            }
        }
    } else {
        Modifier.clickable(role = Role.Button) {
            if (curHaptics) LunariumHaptics.tickSoftTap(view)
            curOnOpenDetail()
        }
    }

    Surface(
        color = Color(0xD40C1122),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(0.95.dp, if (showRevealedFace) LunariumColors.Border else LunariumColors.AccentGold.copy(alpha = 0.34f + charge * 0.45f + pulse * 0.20f)),
        modifier = modifier.fillMaxWidth().height(CARD_FIXED_HEIGHT)
            .graphicsLayer { rotationY = displayRotation; cameraDistance = 12f * density }
            .clip(RoundedCornerShape(18.dp)).then(interactionMod),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(7.dp)
                    .border(0.7.dp, if (showRevealedFace) LunariumColors.Border.copy(alpha = 0.55f) else LunariumColors.AccentGold.copy(alpha = 0.24f + charge * 0.30f), RoundedCornerShape(13.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                if (!showRevealedFace) {
                    FoldedTarotFace(arcana.numeral, breathAlpha, charge, pulse)
                } else {
                    RevealedTarotFace(
                        k10bCopy.tarotSectionTitle, arcana.numeral, arcana.name, arcana.insight,
                        mysticDetail?.takeIf { it.isNotBlank() }, k10bCopy.tarotSectionTitle,
                        onOpenDetail = {
                            if (curHaptics) LunariumHaptics.tickSoftTap(view)
                            curOnOpenDetail()
                        },
                    )
                }
            }
            if (!showRevealedFace && charge > 0.004f) {
                TarotCardProgressBorder(chargeProgress = charge, modifier = Modifier.matchParentSize())
            }
        }
    }
}

@Composable
private fun rememberTarotBreathAlpha(reducedMotion: Boolean): Float {
    if (reducedMotion) return 0.38f
    val transition = rememberInfiniteTransition(label = "tarot_star_breath")
    val animated by transition.animateFloat(
        initialValue = 0.24f, targetValue = 0.62f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 2500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "tarot_glow_alpha",
    )
    return animated
}

@Composable
private fun FoldedTarotFace(numeral: String, breathAlpha: Float, chargeProgress: Float, earlyPulse: Float) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f; val cy = size.height / 2f
            val auraAlpha = (0.08f + breathAlpha * 0.14f + chargeProgress * 0.42f + earlyPulse * 0.16f).coerceIn(0f, 0.78f)
            val auraRadius = size.minDimension * (0.58f + chargeProgress * 0.42f)
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE59E).copy(alpha = auraAlpha), Color.Transparent), Offset(cx, cy), auraRadius), auraRadius, Offset(cx, cy))
            val orbitR = size.minDimension * 0.40f
            val arcColor = LunariumColors.AccentGold.copy(alpha = 0.16f + chargeProgress * 0.34f)
            val arcSize = Size(orbitR * 2f, orbitR * 2f); val arcTopLeft = Offset(cx - orbitR, cy - orbitR)
            drawArc(arcColor, -55f, 110f, false, arcTopLeft, arcSize, style = Stroke(0.9.dp.toPx(), cap = StrokeCap.Round))
            drawArc(arcColor, 125f, 110f, false, arcTopLeft, arcSize, style = Stroke(0.9.dp.toPx(), cap = StrokeCap.Round))
            val moonR = 5.5.dp.toPx(); val moonOff = orbitR * 1.18f
            val moonCol = LunariumColors.AccentGold.copy(alpha = 0.25f + chargeProgress * 0.45f)
            drawCircle(moonCol, moonR, Offset(cx - moonOff, cy), style = Stroke(0.9.dp.toPx()))
            drawCircle(moonCol, moonR, Offset(cx + moonOff, cy), style = Stroke(0.9.dp.toPx()))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(numeral, color = LunariumColors.AccentGold.copy(alpha = 0.34f + chargeProgress * 0.48f), fontSize = 14.sp, fontWeight = FontWeight.Medium, letterSpacing = 3.sp, maxLines = 1)
            Spacer(Modifier.height(10.dp))
            TarotFourPointStarEmblem(breathAlpha = breathAlpha, holdProgress = chargeProgress, modifier = Modifier.size(72.dp))
        }
    }
}

@Composable
private fun RevealedTarotFace(
    sectionTitle: String,
    numeral: String,
    name: String,
    insight: String,
    mysticDetail: String?,
    detailCd: String,
    onOpenDetail: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        LunariumExpandCircleButton(
            contentDescription = detailCd,
            onClick = onOpenDetail,
            modifier = Modifier.align(Alignment.TopEnd),
        )
        Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(sectionTitle.uppercase(), color = LunariumColors.Muted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.1.sp, maxLines = 1)
            Spacer(Modifier.height(7.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                Box(
                    modifier = Modifier.widthIn(min = 38.dp)
                        .background(LunariumColors.AccentGold.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                        .border(0.85.dp, LunariumColors.AccentGold.copy(alpha = 0.55f), RoundedCornerShape(10.dp)).padding(horizontal = 10.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(numeral, color = LunariumColors.AccentGold, fontSize = 15.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp, maxLines = 1) }
                Spacer(Modifier.width(8.dp))
                Text(name, color = LunariumColors.Text, fontSize = 16.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(8.dp))
            Text(insight, color = LunariumColors.AccentSilver.copy(alpha = 0.92f), fontSize = if (mysticDetail != null) 12.5.sp else 13.5.sp, fontStyle = FontStyle.Italic, lineHeight = if (mysticDetail != null) 16.5.sp else 18.5.sp, textAlign = TextAlign.Center, maxLines = if (mysticDetail != null) 2 else 4, overflow = TextOverflow.Ellipsis)
            if (mysticDetail != null) {
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier.fillMaxWidth().background(Color(0x3D12182D), RoundedCornerShape(10.dp))
                        .border(0.7.dp, LunariumColors.Border, RoundedCornerShape(10.dp)).padding(horizontal = 10.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(mysticDetail, color = LunariumColors.Text.copy(alpha = 0.88f), fontSize = 11.5.sp, lineHeight = 15.sp, textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis) }
            }
        }
    }
}

@Composable
private fun TarotCardProgressBorder(chargeProgress: Float, modifier: Modifier = Modifier) {
    val borderPath = remember { Path() }; val arcPath = remember { Path() }; val measure = remember { PathMeasure() }
    Canvas(modifier = modifier) {
        val inset = 1.2.dp.toPx(); val r = (18.dp.toPx() - inset).coerceAtLeast(0f)
        borderPath.reset(); borderPath.addRoundRect(RoundRect(inset, inset, size.width - inset, size.height - inset, CornerRadius(r, r)), Path.Direction.Clockwise)
        measure.setPath(borderPath, forceClosed = true)
        val total = measure.length; if (total <= 0f) return@Canvas
        val p = chargeProgress.coerceIn(0f, 1f); val stop = (total * p).coerceIn(0f, total)
        arcPath.reset()
        if (stop > 0f && measure.getSegment(0f, stop, arcPath, true)) {
            drawPath(arcPath, Color(0xFFFFD87A).copy(alpha = 0.24f + 0.24f * p), style = Stroke(8.dp.toPx(), cap = StrokeCap.Round))
            drawPath(arcPath, Color(0xFFFFE59E).copy(alpha = 0.55f + 0.35f * p), style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
            drawPath(arcPath, Color(0xFFFFF4CC).copy(alpha = 0.96f), style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))
        }
        val tip = measure.getPosition(stop)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF4CC).copy(alpha = 0.85f), Color.Transparent), tip, 9.dp.toPx()), 9.dp.toPx(), tip)
        drawCircle(Color(0xFFFFFAEB), radius = 2.8.dp.toPx(), center = tip)
    }
}

@Composable
private fun TarotFourPointStarEmblem(breathAlpha: Float, holdProgress: Float, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f; val cy = size.height / 2f; val r = size.minDimension * 0.42f
        val glow = (breathAlpha + holdProgress * 0.72f).coerceIn(0f, 1.25f)
        val haloRadius = size.minDimension * (0.50f + holdProgress * 0.12f)
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE59E).copy(alpha = (glow * 0.58f).coerceAtMost(0.95f)), Color.Transparent), Offset(cx, cy), haloRadius), haloRadius, Offset(cx, cy))
        drawCircle(LunariumColors.AccentGold.copy(alpha = (0.34f + glow * 0.28f).coerceAtMost(0.95f)), r * 0.86f, Offset(cx, cy), style = Stroke(1.1.dp.toPx()))
        if (holdProgress > 0.004f) {
            val ringD = r * 1.72f; val topLeft = Offset(cx - ringD / 2f, cy - ringD / 2f)
            drawArc(Color(0xFFFFE59E).copy(alpha = 0.42f * holdProgress), -90f, 360f * holdProgress, false, topLeft, Size(ringD, ringD), style = Stroke(4.2.dp.toPx(), cap = StrokeCap.Round))
            drawArc(Color(0xFFFFF4CC).copy(alpha = 0.96f), -90f, 360f * holdProgress, false, topLeft, Size(ringD, ringD), style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
        }
        val outer = r * 0.76f
        val starPath = Path().apply {
            moveTo(cx, cy - outer); quadraticTo(cx, cy, cx + outer, cy)
            quadraticTo(cx, cy, cx, cy + outer); quadraticTo(cx, cy, cx - outer, cy)
            quadraticTo(cx, cy, cx, cy - outer); close()
        }
        drawPath(starPath, color = LunariumColors.AccentGold.copy(alpha = (0.24f + glow * 0.36f).coerceIn(0f, 0.92f)))
        drawPath(starPath, color = Color(0xFFFFE8A6).copy(alpha = (0.85f + holdProgress * 0.15f).coerceAtMost(1f)), style = Stroke(1.2.dp.toPx()))
        drawCircle(LunariumColors.ScrubGold.copy(alpha = 0.92f), radius = r * 0.09f, center = Offset(cx, cy))
    }
}
