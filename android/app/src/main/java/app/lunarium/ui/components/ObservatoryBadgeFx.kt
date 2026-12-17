package app.lunarium.ui.components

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
import androidx.compose.runtime.getValue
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
import kotlin.math.PI
import kotlin.math.cos

private const val CYCLE_MS = 16_200f
private const val SUPER_CYCLE_MS = 48_600
private const val SPARKLE_START_MS = 120f
private const val SPARKLE_GAP_MS = 860f
private const val SPARKLE_DUR_MS = 820f
private const val SWEEP_START_MS = 2_700f
private const val SWEEP_END_MS = 5_000f
private const val SWEEP_DUR_MS = SWEEP_END_MS - SWEEP_START_MS
private const val HINT_START_MS = SWEEP_START_MS + 500f
private const val HINT_END_MS = 6_000f

private val SHUFFLED_ORDERS = arrayOf(
    intArrayOf(1, 0, 2),
    intArrayOf(2, 1, 0),
    intArrayOf(0, 2, 1),
)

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
    if (hasSeenObservatoryBadge || reducedMotion) return IDLE_CAPSULE_FX
    val transition = rememberInfiniteTransition(label = "observatoryCapsuleFx")
    val clockMs by transition.animateFloat(
        initialValue = 0f,
        targetValue = SUPER_CYCLE_MS.toFloat(),
        animationSpec = infiniteRepeatable(tween(SUPER_CYCLE_MS, easing = LinearEasing), RepeatMode.Restart),
        label = "observatoryCapsuleClockMs",
    )
    val cycleIdx = (clockMs / CYCLE_MS).toInt().coerceIn(0, SHUFFLED_ORDERS.lastIndex)
    val order = SHUFFLED_ORDERS[cycleIdx]
    val localMs = clockMs % CYCLE_MS
    return computeCapsuleFx(localMs, order)
}

private fun computeCapsuleFx(localMs: Float, order: IntArray): ObservatoryCapsuleFxState {
    val sparkles = List(3) { iconIdx ->
        val rank = order.indexOf(iconIdx).coerceAtLeast(0)
        val start = SPARKLE_START_MS + rank * SPARKLE_GAP_MS
        if (localMs in start..(start + SPARKLE_DUR_MS)) {
            0.5f * (1f - cos(2f * PI.toFloat() * (localMs - start) / SPARKLE_DUR_MS))
        } else {
            0f
        }
    }
    val activeSweep = localMs >= SWEEP_START_MS && localMs < SWEEP_END_MS
    val activeHint = localMs >= HINT_START_MS && localMs < HINT_END_MS
    if (!activeSweep && !activeHint) {
        return ObservatoryCapsuleFxState(sparkles, sweepProgress = 0f, sweepAlpha = 0f, hintAlpha = 0f)
    }
    val smoothProgress: Float
    val sweepAlpha: Float
    if (activeSweep) {
        val raw = ((localMs - SWEEP_START_MS) / SWEEP_DUR_MS).coerceIn(0f, 1f)
        smoothProgress = raw * raw * (3f - 2f * raw)
        val fadeIn = (raw / 0.14f).coerceIn(0f, 1f)
        val fadeOut = ((1f - raw) / 0.22f).coerceIn(0f, 1f)
        sweepAlpha = 0.96f * fadeIn * fadeOut
    } else {
        smoothProgress = 0f
        sweepAlpha = 0f
    }
    val hintAlpha = if (activeHint) {
        val hintIn = ((localMs - HINT_START_MS) / 500f).coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }
        val hintOut = ((HINT_END_MS - localMs) / 800f).coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }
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
    val borderColor = lerp(LunariumNavTokens.GoldBorder, Color(0xFFFFE59E), s * 0.78f)
    val borderWidth = (1f + 0.50f * s).dp
    val fillColor = lerp(LunariumNavTokens.DarkCircleFill, LunariumColors.AccentGold.copy(alpha = 0.20f), s * 0.65f)
    val iconColor = lerp(LunariumNavTokens.GoldTint, Color(0xFFFFF4CF), s * 0.72f)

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
