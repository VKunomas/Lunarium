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
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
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
private val CARD_MIN_HEIGHT = 220.dp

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

internal fun isDailyTarotRevealedForDay(savedYmd: String, todayYmd: String): Boolean =
    savedYmd.isNotBlank() && savedYmd == todayYmd

/**
 * Calm Luxury flexible-height Daily Arcana card: engraved lunar card back, 2000ms contour charge,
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
    initialRevealed: Boolean = false,
    isTurned: Boolean = false,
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
    val turnedHint = remember(synthesis.arcanaIndex, isTurned, lang) {
        if (isTurned) LunarTarotCopy.arcana(synthesis.arcanaIndex, lang).turnedAspectHint.takeIf { it.isNotBlank() } else null
    }

    var revealed by remember(synthesis.arcanaIndex, initialRevealed) { mutableStateOf(initialRevealed) }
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
        modifier = modifier.fillMaxWidth().heightIn(min = CARD_MIN_HEIGHT)
            .graphicsLayer { rotationY = displayRotation; cameraDistance = 12f * density }
            .clip(RoundedCornerShape(18.dp)).then(interactionMod),
    ) {
        if (!showRevealedFace) {
            FoldedTarotFace(
                title = ui.feedCardTitle,
                prompt = ui.feedHoldPrompt,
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
                modifier = Modifier.fillMaxWidth().heightIn(min = CARD_MIN_HEIGHT - 14.dp).padding(7.dp)
                    .border(0.9.dp, Color(0x9EF2D28E), RoundedCornerShape(13.dp))
                    .padding(horizontal = 11.dp, vertical = 9.dp),
            ) {
                MyMoonTarotRevealedFace(
                    arcanaIndex = synthesis.arcanaIndex,
                    sectionTitle = ui.feedCardTitle,
                    numeral = arcana.numeral,
                    name = arcana.name,
                    insight = arcana.insight,
                    mysticDetail = turnedHint ?: mysticDetail?.takeIf { it.isNotBlank() },
                    detailCd = k10bCopy.tarotSectionTitle,
                    sanctuaryHint = sanctuaryHint,
                    sanctuaryGlow = sanctuaryGlow,
                    reducedMotion = reducedMotion,
                    onOpenDetail = { if (curHaptics) LunariumHaptics.tickSoftTap(view); curOnOpenDetail() },
                    isTurned = isTurned,
                    lang = lang,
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
