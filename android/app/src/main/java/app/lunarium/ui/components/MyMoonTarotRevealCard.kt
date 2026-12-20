package app.lunarium.ui.components

import android.os.SystemClock
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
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
import app.lunarium.ui.theme.MyMoonDarkLeather
import app.lunarium.ui.theme.MyMoonLeatherCard
import kotlinx.coroutines.launch

private const val HOLD_REVEAL_MS = 2000f
private val CARD_FIXED_HEIGHT = 220.dp

internal const val TAROT_TITLE_COLOR_HEX: Long = 0xFFFFF5D6L
internal const val TAROT_PROMPT_COLOR_HEX: Long = 0xFFFFF3DAL
internal const val TAROT_PROMPT_FLASH_COLOR_HEX: Long = 0xFFFFFDF2L
internal const val TAROT_TITLE_SCRIM_ALPHA: Float = 0.62f
internal const val TAROT_PROMPT_SCRIM_ALPHA: Float = 0.66f
internal const val TAROT_TEXT_SHADOW_ALPHA: Float = 0.90f
internal const val TAROT_TEXT_SHADOW_BLUR_PX: Float = 7f
internal const val TAROT_TEXT_SHADOW_OFFSET_Y_PX: Float = 1.5f

internal const val TAROT_PROMPT_SHAKE_DURATION_MS: Int = 320
internal const val TAROT_PROMPT_REDUCED_FLASH_MS: Int = 180
internal const val TAROT_PROMPT_SCALE_PEAK: Float = 1.06f
internal val TAROT_PROMPT_SHAKE_KEYFRAMES_DP: FloatArray = floatArrayOf(0f, 5f, -4.5f, 3f, -1.5f, 0f)
internal val TAROT_PROMPT_SHAKE_KEYFRAME_FRACS: FloatArray = floatArrayOf(0f, 0.16f, 0.36f, 0.58f, 0.80f, 1f)

internal fun evaluateTarotPromptShakeOffsetDp(progress: Float, reducedMotion: Boolean): Float {
    if (reducedMotion || progress <= 0f || progress >= 1f) return 0f
    for (i in 0 until TAROT_PROMPT_SHAKE_KEYFRAME_FRACS.lastIndex) {
        val t0 = TAROT_PROMPT_SHAKE_KEYFRAME_FRACS[i]
        val t1 = TAROT_PROMPT_SHAKE_KEYFRAME_FRACS[i + 1]
        if (progress in t0..t1) {
            val frac = (progress - t0) / (t1 - t0)
            val v0 = TAROT_PROMPT_SHAKE_KEYFRAMES_DP[i]
            val v1 = TAROT_PROMPT_SHAKE_KEYFRAMES_DP[i + 1]
            return v0 + (v1 - v0) * frac
        }
    }
    return 0f
}

internal fun evaluateTarotPromptScale(progress: Float, reducedMotion: Boolean): Float {
    if (reducedMotion || progress <= 0f || progress >= 1f) return 1f
    return if (progress <= 0.25f) {
        1f + (TAROT_PROMPT_SCALE_PEAK - 1f) * (progress / 0.25f)
    } else {
        val tail = (progress - 0.25f) / 0.75f
        1f + (TAROT_PROMPT_SCALE_PEAK - 1f) * (1f - tail) * (1f - tail)
    }
}

internal fun evaluateTarotPromptFlash(progress: Float): Float {
    if (progress <= 0f || progress >= 1f) return 0f
    return if (progress <= 0.20f) progress / 0.20f else ((1f - progress) / 0.80f).coerceIn(0f, 1f)
}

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
    pureAstronomy: Boolean = false,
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
    val promptShake = remember(synthesis.arcanaIndex) { Animatable(0f) }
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
                    promptShake.snapTo(0f)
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
                    scope.launch {
                        promptShake.snapTo(0f)
                        promptShake.animateTo(1f, tween(if (curReduced) TAROT_PROMPT_REDUCED_FLASH_MS else TAROT_PROMPT_SHAKE_DURATION_MS, easing = LinearEasing))
                        promptShake.snapTo(0f)
                    }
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

    val outerBorderColor = when {
        pureAstronomy -> MyMoonDarkLeather.border
        showRevealedFace -> Color(0xC2F2D28E)
        charge > 0.004f || pulse > 0.004f ->
            Color(0xFFFFE29A).copy(alpha = (0.72f + charge * 0.24f + pulse * 0.04f).coerceIn(0f, 1f))
        else -> Color(0xC2F2D28E)
    }

    MyMoonLeatherCard(
        cornerRadius = 18.dp,
        borderColor = outerBorderColor,
        modifier = modifier.fillMaxWidth().height(CARD_FIXED_HEIGHT)
            .graphicsLayer { rotationY = displayRotation; cameraDistance = 12f * density }
            .clip(RoundedCornerShape(18.dp)).then(interactionMod),
    ) {
        if (!showRevealedFace) {
            FoldedTarotFace(
                title = ui.feedCardTitle,
                prompt = ui.feedHoldPrompt,
                numeral = arcana.numeral,
                breathAlpha = breathAlpha,
                chargeProgress = (charge + pulse * 0.18f).coerceIn(0f, 1f),
                earlyReleaseProgress = promptShake.value,
                reducedMotion = reducedMotion,
            )
        } else {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x38F4D48A), Color.Transparent),
                        center = Offset(64.dp.toPx(), size.height * 0.5f),
                        radius = size.height * 0.92f,
                    ),
                )
                drawTarotCornerTicks(
                    inset = 10.dp.toPx(),
                    tickLen = 11.dp.toPx(),
                    color = Color(0xCCFFEAB0),
                    strokeWidth = 1.2.dp.toPx(),
                )
            }
            Box(
                modifier = Modifier.fillMaxSize().padding(7.dp)
                    .border(0.9.dp, Color(0x9EF2D28E), RoundedCornerShape(13.dp))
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

private fun Modifier.tarotWarmTextScrim(peakAlpha: Float): Modifier = drawBehind {
    val rx = size.width * 0.56f
    val ry = size.height * 0.72f
    if (rx <= 1f || ry <= 1f) return@drawBehind
    scale(scaleX = 1f, scaleY = ry / rx, pivot = center) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF140C07).copy(alpha = peakAlpha), Color(0xFF1A0F08).copy(alpha = peakAlpha * 0.55f), Color.Transparent),
                center = center,
                radius = rx,
            ),
            radius = rx,
            center = center,
        )
    }
}

@Composable
private fun FoldedTarotFace(
    title: String, prompt: String, numeral: String, breathAlpha: Float, chargeProgress: Float,
    earlyReleaseProgress: Float, reducedMotion: Boolean,
) {
    val titleColor = Color(TAROT_TITLE_COLOR_HEX).copy(alpha = (0.97f + chargeProgress * 0.03f).coerceIn(0f, 1f))
    val numeralColor = Color(TAROT_TITLE_COLOR_HEX).copy(alpha = (0.86f + chargeProgress * 0.14f).coerceIn(0f, 1f))
    val promptFlash = evaluateTarotPromptFlash(earlyReleaseProgress)
    val promptScale = evaluateTarotPromptScale(earlyReleaseProgress, reducedMotion)
    val promptShakeDp = evaluateTarotPromptShakeOffsetDp(earlyReleaseProgress, reducedMotion)
    val promptColor = lerp(Color(TAROT_PROMPT_COLOR_HEX), Color(TAROT_PROMPT_FLASH_COLOR_HEX), promptFlash)
        .copy(alpha = (0.94f + promptFlash * 0.06f).coerceIn(0f, 1f))
    val textShadow = remember {
        Shadow(
            color = Color(0xFF0E0804).copy(alpha = TAROT_TEXT_SHADOW_ALPHA),
            offset = Offset(0f, TAROT_TEXT_SHADOW_OFFSET_Y_PX),
            blurRadius = TAROT_TEXT_SHADOW_BLUR_PX,
        )
    }
    Box(modifier = Modifier.fillMaxSize()) {
        LunarTarotCardBackCanvas(
            chargeProgress = chargeProgress,
            breathAlpha = breathAlpha,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 14.dp)
                .tarotWarmTextScrim(TAROT_TITLE_SCRIM_ALPHA)
                .padding(horizontal = 14.dp, vertical = 4.dp),
        ) {
            Text(
                text = title.uppercase(), color = titleColor, fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold, letterSpacing = 1.4.sp, maxLines = 1,
                style = TextStyle(shadow = textShadow),
            )
        }
        Text(
            text = numeral, color = numeralColor, fontSize = 12.sp,
            fontWeight = FontWeight.Medium, letterSpacing = 2.sp, maxLines = 1,
            style = TextStyle(shadow = textShadow),
            modifier = Modifier.align(Alignment.TopEnd).padding(top = 16.dp, end = 20.dp),
        )
        Box(
            modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 10.dp, vertical = 12.dp)
                .graphicsLayer {
                    translationX = promptShakeDp * density
                    scaleX = promptScale
                    scaleY = promptScale
                }
                .tarotWarmTextScrim(TAROT_PROMPT_SCRIM_ALPHA)
                .padding(horizontal = 14.dp, vertical = 4.dp),
        ) {
            Text(
                text = prompt, color = promptColor, fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium, textAlign = TextAlign.Center,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = TextStyle(shadow = textShadow),
            )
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
