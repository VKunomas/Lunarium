package app.lunarium.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.ui.theme.LunariumColors

private const val ICON_ECHO_STAGGER_MS = 240f
private const val HARMONIC_BEATS = 2
private const val HARMONIC_CYCLE_MS = (CALM_CUE_CYCLE_MS * HARMONIC_BEATS).toInt()
private const val SWEEP_START_MS = 120f
private const val SWEEP_END_MS = 2_600f
private const val SWEEP_DUR_MS = SWEEP_END_MS - SWEEP_START_MS
private const val HINT_START_MS = 280f
private const val HINT_END_MS = 4_800f
private const val QUIET_SHIMMER_CYCLE_MS = 2_800

val LocalObservatoryAccentMode = compositionLocalOf { OnboardingAccentMode.FULL_HINT }

@Immutable
data class ObservatoryCapsuleFxState(
    val iconSparkles: List<Float>,
    val sweepProgress: Float,
    val sweepAlpha: Float,
    val hintAlpha: Float = 0f,
)

private val IDLE_CAPSULE_FX = ObservatoryCapsuleFxState(
    iconSparkles = listOf(0f, 0f, 0f),
    sweepProgress = 0f,
    sweepAlpha = 0f,
    hintAlpha = 0f,
)

@Composable
fun rememberObservatoryCapsuleFxState(
    hasSeenObservatoryBadge: Boolean,
    reducedMotion: Boolean,
): ObservatoryCapsuleFxState {
    val accentMode = LocalObservatoryAccentMode.current
    if (hasSeenObservatoryBadge || reducedMotion || accentMode == OnboardingAccentMode.NONE) return IDLE_CAPSULE_FX
    if (accentMode == OnboardingAccentMode.QUIET_GLOW_ONLY) {
        val clockMs = remember { Animatable(0f) }
        LaunchedEffect(Unit) {
            clockMs.snapTo(0f)
            clockMs.animateTo(QUIET_SHIMMER_CYCLE_MS.toFloat(), tween(QUIET_SHIMMER_CYCLE_MS, easing = LinearEasing))
        }
        return if (clockMs.value >= QUIET_SHIMMER_CYCLE_MS.toFloat()) IDLE_CAPSULE_FX
        else computeCapsuleFx(clockMs.value, showHint = false)
    }
    val transition = rememberInfiniteTransition(label = "observatoryCapsuleFx")
    val clockMs by transition.animateFloat(
        initialValue = 0f,
        targetValue = HARMONIC_CYCLE_MS.toFloat(),
        animationSpec = infiniteRepeatable(tween(HARMONIC_CYCLE_MS, easing = LinearEasing), RepeatMode.Restart),
        label = "observatoryCapsuleClockMs",
    )
    return computeCapsuleFx(clockMs, showHint = true)
}

internal fun computeCapsuleFx(clockMs: Float, showHint: Boolean = true): ObservatoryCapsuleFxState {
    val beatMs = clockMs % CALM_CUE_CYCLE_MS
    val sparkles = List(3) { iconIdx ->
        calmCueGlowFactor(beatMs - iconIdx * ICON_ECHO_STAGGER_MS, reducedMotion = false)
    }
    val activeSweep = clockMs >= SWEEP_START_MS && clockMs < SWEEP_END_MS
    val activeHint = showHint && clockMs >= HINT_START_MS && clockMs < HINT_END_MS
    if (!activeSweep && !activeHint) {
        return ObservatoryCapsuleFxState(sparkles, sweepProgress = 0f, sweepAlpha = 0f, hintAlpha = 0f)
    }
    val smoothProgress: Float
    val sweepAlpha: Float
    if (activeSweep) {
        val raw = ((clockMs - SWEEP_START_MS) / SWEEP_DUR_MS).coerceIn(0f, 1f)
        smoothProgress = raw * raw * (3f - 2f * raw)
        val fadeIn = (raw / 0.16f).coerceIn(0f, 1f)
        val fadeOut = ((1f - raw) / 0.24f).coerceIn(0f, 1f)
        sweepAlpha = 0.48f * fadeIn * fadeOut
    } else {
        smoothProgress = 0f
        sweepAlpha = 0f
    }
    val hintAlpha = if (activeHint) {
        val hintIn = ((clockMs - HINT_START_MS) / 620f).coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }
        val hintOut = ((HINT_END_MS - clockMs) / 1_000f).coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }
        (hintIn * hintOut).coerceIn(0f, 1f)
    } else {
        0f
    }
    return ObservatoryCapsuleFxState(sparkles, smoothProgress, sweepAlpha, hintAlpha)
}

@Composable
fun ObservatoryInstrumentButton(
    cd: String,
    sparkle: Float,
    onClick: () -> Unit,
    icon: @Composable (Color) -> Unit,
) {
    val s = sparkle.coerceIn(0f, 1f)
    val borderColor = lerp(LunariumNavTokens.GoldBorder, Color(0xFFFFE59E), s * 0.48f)
    val borderWidth = (1f + 0.30f * s).dp
    val fillColor = lerp(LunariumNavTokens.DarkCircleFill, LunariumColors.AccentGold.copy(alpha = 0.14f), s * 0.45f)
    val iconColor = lerp(LunariumNavTokens.GoldTint, Color(0xFFFFF4CF), s * 0.46f)

    Box(
        modifier = Modifier
            .size(LunariumNavTokens.CircleDiameter)
            .clip(CircleShape)
            .background(fillColor)
            .border(borderWidth, borderColor, CircleShape)
            .semantics { contentDescription = cd }
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        icon(iconColor)
    }
}

@Composable
fun ObservatoryInviteHint(alpha: Float, isRu: Boolean, modifier: Modifier = Modifier) {
    val clamped = alpha.coerceIn(0f, 1f)
    if (clamped <= 0.01f) return
    Text(
        text = if (isRu) "Планетарий" else "Planetarium",
        color = LunariumColors.AccentGold.copy(alpha = clamped * 0.88f),
        fontSize = 9.5.sp,
        lineHeight = 11.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        softWrap = false,
        modifier = modifier.wrapContentWidth(unbounded = true),
    )
}

@Composable
fun ObservatoryInviteHint(visible: Boolean, reducedMotion: Boolean, isRu: Boolean, modifier: Modifier = Modifier) {
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(if (reducedMotion) 0 else 400),
        label = "observatoryInviteHintAlpha",
    )
    ObservatoryInviteHint(alpha = alpha, isRu = isRu, modifier = modifier)
}
