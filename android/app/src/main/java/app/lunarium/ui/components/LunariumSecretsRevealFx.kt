package app.lunarium.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import app.lunarium.ui.theme.LunariumColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val REVEAL_STAR_WHITE = Color(0xFFF4F6FB)

private data class SecretsRevealMeteor(
    val startXFrac: Float, val startYFrac: Float, val angleDeg: Float,
    val travelDp: Float, val tailDp: Float, val delayFrac: Float, val windowFrac: Float, val isGold: Boolean,
)

private data class SecretsSparkleStar(
    val xFrac: Float, val yFrac: Float, val radiusDp: Float, val delayFrac: Float,
    val twinkleSpeed: Float, val twinklePhase: Float, val isGold: Boolean,
)

private val SECRETS_REVEAL_METEORS = listOf(
    SecretsRevealMeteor(0.08f, 0.16f, 15f, 146f, 64f, 0.04f, 0.56f, true),
    SecretsRevealMeteor(0.90f, 0.11f, 160f, 152f, 68f, 0.22f, 0.56f, false),
    SecretsRevealMeteor(0.20f, 0.30f, -14f, 126f, 54f, 0.42f, 0.54f, true),
)

private val SECRETS_SPARKLE_STARS = listOf(
    SecretsSparkleStar(0.13f, 0.11f, 5.4f, 0.04f, 1.85f, 0.4f, true),
    SecretsSparkleStar(0.49f, 0.07f, 4.6f, 0.12f, 2.25f, 1.7f, false),
    SecretsSparkleStar(0.84f, 0.14f, 5.8f, 0.08f, 1.65f, 2.9f, true),
    SecretsSparkleStar(0.24f, 0.26f, 4.2f, 0.20f, 2.40f, 4.1f, false),
    SecretsSparkleStar(0.75f, 0.24f, 4.8f, 0.16f, 2.05f, 5.2f, false),
    SecretsSparkleStar(0.91f, 0.36f, 4.4f, 0.26f, 1.90f, 0.9f, true),
)

/** Full-backdrop starlight & shooting meteor reveal rendered behind the Secrets sheet. */
@Composable
internal fun SecretsSkyRevealFx(visible: Boolean, reducedMotion: Boolean, modifier: Modifier = Modifier) {
    val revealProgress = remember { Animatable(0f) }
    var twinkleSec by remember { mutableFloatStateOf(0f) }
    val masterFade by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = if (reducedMotion) snap() else tween(380, easing = FastOutSlowInEasing),
        label = "secrets_sky_fade",
    )
    LaunchedEffect(visible, reducedMotion) {
        if (!visible) return@LaunchedEffect
        if (reducedMotion) { revealProgress.snapTo(1f); return@LaunchedEffect }
        revealProgress.snapTo(0f)
        revealProgress.animateTo(1f, tween(1400, easing = LinearEasing))
    }
    LaunchedEffect(visible, reducedMotion) {
        if (!visible || reducedMotion) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                val dt = if (lastNs == 0L) 0f else ((ns - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNs = ns; twinkleSec += dt
            }
        }
    }
    if (masterFade <= 0.01f) return
    Canvas(modifier = modifier) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        val p = revealProgress.value
        for (star in SECRETS_SPARKLE_STARS) drawSparkleStar(star, p, twinkleSec, masterFade, reducedMotion)
        if (!reducedMotion && p > 0f && p < 1f) {
            for (meteor in SECRETS_REVEAL_METEORS) drawRevealMeteor(meteor, p, masterFade)
        }
    }
}

private fun DrawScope.drawSparkleStar(
    star: SecretsSparkleStar, revealProgress: Float, twinkleSec: Float, masterAlpha: Float, reducedMotion: Boolean,
) {
    val bloom = if (reducedMotion) 1f else {
        val raw = ((revealProgress - star.delayFrac) / 0.34f).coerceIn(0f, 1f)
        raw * raw * (3f - 2f * raw)
    }
    if (bloom <= 0.01f) return
    val twinkle = if (reducedMotion) 0.72f else 0.62f + 0.38f * sin(twinkleSec * star.twinkleSpeed + star.twinklePhase)
    val alpha = (masterAlpha * bloom * twinkle * 0.78f).coerceIn(0f, 0.86f)
    val center = Offset(size.width * star.xFrac, size.height * star.yFrac)
    val arm = star.radiusDp * density * (0.72f + 0.28f * twinkle)
    val waist = arm * 0.22f
    val color = if (star.isGold) LunariumColors.AccentGold else REVEAL_STAR_WHITE
    drawCircle(Brush.radialGradient(listOf(color.copy(alpha = alpha * 0.42f), Color.Transparent), center, arm * 1.9f), arm * 1.9f, center)
    val fourPoint = Path().apply {
        moveTo(center.x, center.y - arm); lineTo(center.x + waist, center.y - waist)
        lineTo(center.x + arm, center.y); lineTo(center.x + waist, center.y + waist)
        lineTo(center.x, center.y + arm); lineTo(center.x - waist, center.y + waist)
        lineTo(center.x - arm, center.y); lineTo(center.x - waist, center.y - waist); close()
    }
    drawPath(fourPoint, color = color.copy(alpha = alpha))
    drawCircle(REVEAL_STAR_WHITE.copy(alpha = alpha * 0.92f), waist * 0.68f, center)
}

private fun DrawScope.drawRevealMeteor(meteor: SecretsRevealMeteor, revealProgress: Float, masterAlpha: Float) {
    val u = ((revealProgress - meteor.delayFrac) / meteor.windowFrac).coerceIn(0f, 1f)
    if (u <= 0f || u >= 1f) return
    val eased = 1f - (1f - u) * (1f - u)
    val envelope = sin(u * PI.toFloat())
    val alpha = (envelope * masterAlpha * 0.84f).coerceIn(0f, 0.88f)
    val rad = meteor.angleDeg * (PI.toFloat() / 180f)
    val dx = cos(rad); val dy = sin(rad)
    val travelPx = meteor.travelDp * density * eased
    val tailPx = meteor.tailDp * density * (0.35f + 0.65f * envelope)
    val head = Offset(size.width * meteor.startXFrac + dx * travelPx, size.height * meteor.startYFrac + dy * travelPx)
    val tail = Offset(head.x - dx * tailPx, head.y - dy * tailPx)
    val tint = if (meteor.isGold) LunariumColors.AccentGold else REVEAL_STAR_WHITE
    drawLine(
        brush = Brush.linearGradient(0f to Color.Transparent, 0.65f to tint.copy(alpha = alpha * 0.48f), 1f to REVEAL_STAR_WHITE.copy(alpha = alpha), start = tail, end = head),
        start = tail, end = head, strokeWidth = 1.45.dp.toPx(), cap = StrokeCap.Round,
    )
    drawCircle(Brush.radialGradient(listOf(tint.copy(alpha = alpha * 0.72f), Color.Transparent), head, 4.8.dp.toPx()), 4.8.dp.toPx(), head)
    drawCircle(REVEAL_STAR_WHITE.copy(alpha = alpha), 1.35.dp.toPx(), head)
}
