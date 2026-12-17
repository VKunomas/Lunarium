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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.PersonalDailySynthesis
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunarTarotCopy
import app.lunarium.ui.i18n.MyMoonK10Copy
import app.lunarium.ui.i18n.MyMoonK10bCopy
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.launch

private const val HOLD_REVEAL_MS = 2000f
private val CARD_FIXED_HEIGHT = 220.dp

/**
 * Calm Luxury fixed-height Daily Arcana card: engraved lunar card back, 2000ms contour charge,
 * smooth drain, and LunariumExpandCircleButton on reveal.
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
    seenSanctuaryCue: Boolean = true,
    onRevealed: () -> Unit = {},
    onOpenDetail: () -> Unit = {},
    lang: AppLanguage = if (k10bCopy.tarotSectionTitle.any { it in '\u0400'..'\u04FF' }) AppLanguage.RU else AppLanguage.EN,
) {
    if (copy.majorArcana.isEmpty()) return
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val arcana = copy.majorArcana[synthesis.arcanaIndex % copy.majorArcana.size]
    val ui = remember(lang) { LunarTarotCopy.ui(lang) }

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
    val sanctuaryPulse = rememberAmbientCuePulse(active = revealed && !seenSanctuaryCue, reducedMotion = reducedMotion)
    val revealBloom = remember(synthesis.arcanaIndex) { Animatable(0f) }
    LaunchedEffect(revealed, reducedMotion) {
        if (!revealed) {
            revealBloom.snapTo(0f)
            return@LaunchedEffect
        }
        if (reducedMotion) {
            revealBloom.snapTo(0.65f)
            return@LaunchedEffect
        }
        revealBloom.snapTo(0f)
        revealBloom.animateTo(1f, tween(durationMillis = 380, easing = FastOutSlowInEasing))
        revealBloom.animateTo(0f, tween(durationMillis = 1420, easing = FastOutSlowInEasing))
    }
    val sanctuaryGlow = maxOf(revealBloom.value, sanctuaryPulse)
    val sanctuaryHint = if (revealed && !seenSanctuaryCue) (if (lang == AppLanguage.RU) "Толкование и расклады" else "Lore & spreads") else null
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
        color = if (showRevealedFace) Color(0xE0111019) else Color(0xD40C1122),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            0.95.dp,
            if (showRevealedFace) LunariumColors.AccentGold.copy(alpha = 0.44f)
            else LunariumColors.AccentGold.copy(alpha = 0.34f + charge * 0.45f + pulse * 0.20f),
        ),
        modifier = modifier.fillMaxWidth().height(CARD_FIXED_HEIGHT)
            .graphicsLayer { rotationY = displayRotation; cameraDistance = 12f * density }
            .clip(RoundedCornerShape(18.dp)).then(interactionMod),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (!showRevealedFace) {
                FoldedTarotFace(
                    title = ui.feedCardTitle,
                    prompt = ui.feedHoldPrompt,
                    numeral = arcana.numeral,
                    breathAlpha = breathAlpha,
                    chargeProgress = (charge + pulse * 0.18f).coerceIn(0f, 1f),
                )
            } else {
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x2AD4A64A), Color.Transparent),
                            center = Offset(64.dp.toPx(), size.height * 0.5f),
                            radius = size.height * 0.85f,
                        ),
                    )
                }
                Box(
                    modifier = Modifier.fillMaxSize().padding(7.dp)
                        .border(0.7.dp, LunariumColors.AccentGold.copy(alpha = 0.24f), RoundedCornerShape(13.dp))
                        .padding(horizontal = 11.dp, vertical = 9.dp),
                ) {
                    MyMoonTarotRevealedFace(
                        arcanaIndex = synthesis.arcanaIndex,
                        sectionTitle = ui.feedCardTitle,
                        numeral = arcana.numeral,
                        name = arcana.name,
                        insight = arcana.insight,
                        mysticDetail = mysticDetail?.takeIf { it.isNotBlank() },
                        detailCd = k10bCopy.tarotSectionTitle,
                        sanctuaryHint = sanctuaryHint,
                        sanctuaryGlow = sanctuaryGlow,
                        reducedMotion = reducedMotion,
                        onOpenDetail = { if (curHaptics) LunariumHaptics.tickSoftTap(view); curOnOpenDetail() },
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
    if (reducedMotion) return 0.36f
    val transition = rememberInfiniteTransition(label = "tarot_back_breath")
    val animated by transition.animateFloat(
        initialValue = 0.22f, targetValue = 0.58f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 2600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "tarot_glow_alpha",
    )
    return animated
}

@Composable
private fun FoldedTarotFace(title: String, prompt: String, numeral: String, breathAlpha: Float, chargeProgress: Float) {
    Box(modifier = Modifier.fillMaxSize()) {
        LunarTarotCardBackCanvas(chargeProgress = chargeProgress, breathAlpha = breathAlpha, modifier = Modifier.fillMaxSize())
        Text(
            text = title.uppercase(),
            color = LunariumColors.AccentGold.copy(alpha = 0.78f + chargeProgress * 0.20f),
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.4.sp,
            maxLines = 1,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 18.dp),
        )
        Text(
            text = numeral,
            color = LunariumColors.AccentGold.copy(alpha = 0.42f + chargeProgress * 0.46f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 2.sp,
            maxLines = 1,
            modifier = Modifier.align(Alignment.TopEnd).padding(top = 16.dp, end = 20.dp),
        )
        Text(
            text = prompt,
            color = LunariumColors.AccentSilver.copy(alpha = 0.86f),
            fontSize = 11.5.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 24.dp, vertical = 16.dp),
        )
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
