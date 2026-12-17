package app.lunarium.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.ui.theme.LunariumColors
import kotlin.math.PI
import kotlin.math.cos

private const val TIDAL_CYCLE_MS = 12_600f
private const val TIDAL_GLOW_START_MS = 700f
private const val TIDAL_GLOW_END_MS = 4_100f
private const val TIDAL_HINT_START_MS = 1_100f
private const val TIDAL_HINT_END_MS = 5_400f

@Immutable
private data class TidalLockFxState(
    val glow: Float,
    val hintAlpha: Float,
)

private val IDLE_TIDAL_FX = TidalLockFxState(glow = 0f, hintAlpha = 0f)

@Composable
private fun rememberTidalLockFxState(
    seenTidalLockHint: Boolean,
    reducedMotion: Boolean,
): TidalLockFxState {
    if (seenTidalLockHint || reducedMotion) return IDLE_TIDAL_FX
    val transition = rememberInfiniteTransition(label = "tidalLockHintFx")
    val clockMs by transition.animateFloat(
        initialValue = 0f,
        targetValue = TIDAL_CYCLE_MS,
        animationSpec = infiniteRepeatable(
            animation = tween(TIDAL_CYCLE_MS.toInt(), easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "tidalLockClockMs",
    )
    return computeTidalLockFx(clockMs)
}

private fun computeTidalLockFx(localMs: Float): TidalLockFxState {
    val glow = if (localMs in TIDAL_GLOW_START_MS..TIDAL_GLOW_END_MS) {
        val dur = TIDAL_GLOW_END_MS - TIDAL_GLOW_START_MS
        0.5f * (1f - cos(2f * PI.toFloat() * (localMs - TIDAL_GLOW_START_MS) / dur))
    } else {
        0f
    }
    val hintAlpha = if (localMs in TIDAL_HINT_START_MS..TIDAL_HINT_END_MS) {
        val fadeIn = ((localMs - TIDAL_HINT_START_MS) / 500f).coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }
        val fadeOut = ((TIDAL_HINT_END_MS - localMs) / 800f).coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }
        (fadeIn * fadeOut).coerceIn(0f, 1f)
    } else {
        0f
    }
    return TidalLockFxState(glow = glow, hintAlpha = hintAlpha)
}

@Composable
internal fun TidalLockHintControl(
    isRu: Boolean,
    active: Boolean,
    seenTidalLockHint: Boolean,
    reducedMotion: Boolean,
    explanationText: String,
    explanationAlpha: Float,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val fx = rememberTidalLockFxState(seenTidalLockHint, reducedMotion)
    val buttonLabel = if (isRu) "Луна всегда одной стороной к Земле" else "Moon always shows one side to Earth"
    val firstTimePrompt = if (isRu) "Почему у Луны всегда одно лицо?" else "Why does the Moon always show one face?"

    val showExplanation = explanationAlpha > 0.01f
    val floatingText = when {
        showExplanation -> explanationText
        !seenTidalLockHint && !reducedMotion && fx.hintAlpha > 0.01f -> firstTimePrompt
        else -> null
    }
    val floatingAlpha = if (showExplanation) explanationAlpha else fx.hintAlpha

    val glow = fx.glow.coerceIn(0f, 1f)
    val baseFill = if (active) Color(0xE8161D30) else Color(0xDC0B101D)
    val fillColor = lerp(baseFill, LunariumColors.AccentGold.copy(alpha = 0.22f), glow * 0.52f)
    val baseBorder = if (active) LunariumColors.AccentGold.copy(alpha = 0.88f) else LunariumColors.AccentGold.copy(alpha = 0.50f)
    val borderColor = lerp(baseBorder, Color(0xFFFFE69F), glow * 0.85f)
    val borderWidth = (if (active) 1.25f else 1.0f + 0.55f * glow).dp
    val pillShape = RoundedCornerShape(19.dp)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (floatingText != null && floatingAlpha > 0.01f) {
            TidalLockFloatingPill(
                text = floatingText,
                alpha = floatingAlpha,
                isPrompt = !showExplanation,
            )
        }
        Surface(
            color = Color.Transparent,
            shape = pillShape,
            shadowElevation = if (active || glow > 0.1f) 6.dp else 3.dp,
            modifier = Modifier.height(38.dp),
        ) {
            Row(
                modifier = Modifier
                    .height(38.dp)
                    .clip(pillShape)
                    .background(fillColor)
                    .border(borderWidth, borderColor, pillShape)
                    .clickable(role = Role.Button, onClick = onClick)
                    .semantics { this.contentDescription = contentDescription }
                    .padding(start = 10.dp, end = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TidalLockOrbitGlyph(active = active, glow = glow)
                Text(
                    text = buttonLabel,
                    color = if (active) Color(0xFFFFF4CF) else lerp(LunariumColors.Text.copy(alpha = 0.94f), Color(0xFFFFF2C9), glow * 0.65f),
                    fontSize = 11.sp,
                    lineHeight = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun TidalLockOrbitGlyph(active: Boolean, glow: Float) {
    val baseTint = if (active) LunariumColors.AccentGold else LunariumColors.AccentSilver.copy(alpha = 0.92f)
    val tint = lerp(baseTint, Color(0xFFFFEBA8), glow * 0.72f)
    Canvas(Modifier.size(22.dp)) {
        val cx = size.width * 0.43f
        val cy = size.height * 0.52f
        val rx = size.width * 0.40f
        val ry = size.height * 0.27f
        drawOval(
            color = tint.copy(alpha = if (active) 0.64f else 0.40f + 0.24f * glow),
            topLeft = Offset(cx - rx, cy - ry),
            size = Size(rx * 2f, ry * 2f),
            style = Stroke(1.05.dp.toPx()),
        )
        val earthC = Offset(cx - rx * 0.14f, cy)
        val moonC = Offset(cx + rx * 0.96f, cy - ry * 0.18f)
        val rayColor = if (active) LunariumColors.AccentGold else lerp(tint.copy(alpha = 0.76f), LunariumColors.AccentGold, glow)
        drawLine(rayColor, moonC, earthC, 1.15.dp.toPx(), StrokeCap.Round, PathEffect.dashPathEffect(floatArrayOf(3.0f, 2.4f)))
        drawCircle(tint.copy(alpha = 0.88f), 2.5.dp.toPx(), earthC)
        if (active || glow > 0.08f) {
            val haloAlpha = if (active) 0.30f else 0.28f * glow
            drawCircle(LunariumColors.AccentGold.copy(alpha = haloAlpha), 3.9.dp.toPx(), moonC)
        }
        drawCircle(tint, 2.15.dp.toPx(), moonC)
        drawCircle(LunariumColors.AccentGold, 1.15.dp.toPx(), Offset(moonC.x - 1.6.dp.toPx(), moonC.y))
    }
}

@Composable
private fun TidalLockFloatingPill(
    text: String,
    alpha: Float,
    isPrompt: Boolean,
) {
    val clamped = alpha.coerceIn(0f, 1f)
    Surface(
        color = Color(0xDE090E1B),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(0.75.dp, LunariumColors.AccentGold.copy(alpha = if (isPrompt) 0.56f else 0.42f)),
        modifier = Modifier.graphicsLayer {
            this.alpha = clamped
            translationY = (1f - clamped) * 4.dp.toPx()
        },
    ) {
        Text(
            text = text,
            color = if (isPrompt) Color(0xFFFFEAB5) else LunariumColors.Text.copy(alpha = 0.92f),
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp),
        )
    }
}
