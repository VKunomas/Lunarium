package app.lunarium.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.hypot

internal const val MODAL_ENTER_MS = 420
internal const val MODAL_EXIT_MS = 580
internal const val OBSERVATORY_HALLS_EXIT_MS = 1_400
internal const val MODAL_REDUCED_ENTER_MS = 100
internal const val MODAL_REDUCED_EXIT_MS = 80
internal val OBSERVATORY_DARK_VEIL = Color(0xFF04060D)
internal val PLANETARIUM_ENTER_EASING = CubicBezierEasing(0.25f, 0.1f, 0.25f, 1.0f)
internal val PLANETARIUM_DIMMER_EASING = CubicBezierEasing(0.22f, 0.08f, 0.18f, 1.0f)
internal val MODAL_COLLAPSE_ORIGIN = TransformOrigin(0.08f, 0.04f)

/** Pure-Kotlin enter animation values for center-out bloom (or calm fade under reduced motion). */
data class ModalEnterMetrics(val alpha: Float, val scale: Float, val scrimAlphaFactor: Float)

/** Pure-Kotlin exit animation values for top-left radial collapse, swipe-down, or reduced motion. */
data class ModalCollapseMetrics(
    val contentAlpha: Float, val scale: Float,
    val translationXDp: Float, val translationYDp: Float,
    val radiusFactor: Float, val centerKeepAlpha: Float, val outerVeilAlpha: Float,
)

fun modalEnterTween(reducedMotion: Boolean) = tween<Float>(
    durationMillis = if (reducedMotion) MODAL_REDUCED_ENTER_MS else MODAL_ENTER_MS,
    easing = PLANETARIUM_ENTER_EASING,
)

fun modalExitTween(reducedMotion: Boolean, durationMillis: Int = MODAL_EXIT_MS) = tween<Float>(
    durationMillis = if (reducedMotion) MODAL_REDUCED_EXIT_MS else durationMillis,
    easing = PLANETARIUM_DIMMER_EASING,
)

fun computeModalEnterMetrics(enterProgress: Float, reducedMotion: Boolean = false): ModalEnterMetrics {
    val p = if (enterProgress.isFinite()) enterProgress.coerceIn(0f, 1f) else 0f
    if (reducedMotion) return ModalEnterMetrics(alpha = p, scale = 1f, scrimAlphaFactor = p)
    val bloom = p * p * (3f - 2f * p)
    return ModalEnterMetrics(alpha = p, scale = 0.90f + 0.10f * bloom, scrimAlphaFactor = p)
}

fun computeModalCollapseMetrics(
    exitProgress: Float, reducedMotion: Boolean = false, dismissViaSwipe: Boolean = false,
    contentFadeEnd: Float = 0.72f, maxScaleDrop: Float = 0.18f,
    maxShiftXDp: Float = 22f, maxShiftYDp: Float = 16f,
): ModalCollapseMetrics {
    val p = if (exitProgress.isFinite()) exitProgress.coerceIn(0f, 1f) else 0f
    if (reducedMotion) return ModalCollapseMetrics(1f - p, 1f, 0f, 0f, 1f, 1f - p, 0f)
    if (dismissViaSwipe) {
        return ModalCollapseMetrics((1f - p / 0.85f).coerceIn(0f, 1f), 1f - 0.04f * p, 0f, 36f * p, 1f, 1f - p, 0f)
    }
    val fadeT = (p / contentFadeEnd.coerceIn(0.2f, 1f)).coerceIn(0f, 1f)
    return ModalCollapseMetrics(
        contentAlpha = ((1f - fadeT) * (1f - 0.35f * fadeT)).coerceIn(0f, 1f),
        scale = 1f - maxScaleDrop * p,
        translationXDp = -maxShiftXDp * p, translationYDp = -maxShiftYDp * p,
        radiusFactor = (1.12f * (1f - p)).coerceAtLeast(0f),
        centerKeepAlpha = 1f - ((p - 0.58f) / 0.42f).coerceIn(0f, 1f),
        outerVeilAlpha = 0.72f * (1f - p * 0.5f),
    )
}

/** Offscreen `BlendMode.DstIn` radial mask collapsing toward the top-left "Lunarium" logo. */
fun Modifier.lunariumTopLeftCollapseMask(
    exitProgress: Float, statusBarTopPx: Float, reducedMotion: Boolean = false,
    dismissViaSwipe: Boolean = false, veilColor: Color = OBSERVATORY_DARK_VEIL,
    showLuminousSilhouette: Boolean = false,
): Modifier {
    val p = if (exitProgress.isFinite()) exitProgress.coerceIn(0f, 1f) else 0f
    if (p <= 0f || reducedMotion || dismissViaSwipe) return this
    val m = computeModalCollapseMetrics(p, reducedMotion = false, dismissViaSwipe = false)
    return this
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val focal = Offset(44.dp.toPx(), statusBarTopPx + 26.dp.toPx())
            val outerR = (hypot(size.width, size.height) * m.radiusFactor).coerceAtLeast(1f)
            if (showLuminousSilhouette) {
                val glowA = 0.24f * (1f - p * 0.4f) * m.centerKeepAlpha
                if (glowA > 0.005f) {
                    val glowR = outerR * 0.92f
                    val glowBrush = Brush.radialGradient(
                        0f to Color(0xFFFFEAB5).copy(alpha = glowA),
                        0.55f to Color(0xFFCBB88A).copy(alpha = glowA * 0.35f),
                        1f to Color.Transparent, center = focal, radius = glowR,
                    )
                    drawCircle(brush = glowBrush, radius = glowR, center = focal)
                }
            }
            val veilBrush = Brush.radialGradient(
                0f to Color.Transparent, 0.56f to Color.Transparent,
                1f to veilColor.copy(alpha = m.outerVeilAlpha), center = focal, radius = outerR,
            )
            drawCircle(brush = veilBrush, radius = outerR, center = focal)
            val maskBrush = Brush.radialGradient(
                0f to Color.Black.copy(alpha = m.centerKeepAlpha),
                0.56f to Color.Black.copy(alpha = m.centerKeepAlpha * 0.96f),
                1f to Color.Transparent, center = focal, radius = outerR,
            )
            drawRect(brush = maskBrush, blendMode = BlendMode.DstIn)
        }
}

/** Shared overlay host: 420ms center-out bloom enter, 580ms top-left radial collapse exit. */
@Composable
fun LunariumModalCollapseHost(
    visible: Boolean, modifier: Modifier = Modifier,
    scrimColor: Color = OBSERVATORY_DARK_VEIL, scrimAlpha: Float = 0.84f,
    contentAlignment: Alignment = Alignment.Center, dismissViaSwipe: Boolean = false,
    reducedMotion: Boolean = false, exitDurationMillis: Int = MODAL_EXIT_MS,
    showLuminousSilhouette: Boolean = true, onBackdropClick: (() -> Unit)? = null,
    backdropContent: @Composable BoxScope.() -> Unit = {},
    content: @Composable BoxScope.() -> Unit,
) {
    val density = LocalDensity.current
    val statusBarTopPx = WindowInsets.statusBars.getTop(density).toFloat()
    var retained by remember { mutableStateOf(visible) }
    if (visible) retained = true
    val enterProgress = remember { Animatable(if (visible) 1f else 0f) }
    val exitProgress = remember { Animatable(0f) }

    LaunchedEffect(visible, reducedMotion, exitDurationMillis) {
        if (visible) {
            if (exitProgress.value > 0f) {
                enterProgress.snapTo((1f - exitProgress.value).coerceIn(0f, 1f))
                exitProgress.snapTo(0f)
            }
            enterProgress.animateTo(1f, modalEnterTween(reducedMotion))
        } else if (retained) {
            exitProgress.snapTo(0f)
            exitProgress.animateTo(1f, modalExitTween(reducedMotion, exitDurationMillis))
            enterProgress.snapTo(0f)
            exitProgress.snapTo(0f)
            retained = false
        }
    }

    if (!retained) return
    val p = exitProgress.value
    val enter = computeModalEnterMetrics(enterProgress.value, reducedMotion)
    val exit = computeModalCollapseMetrics(p, reducedMotion, dismissViaSwipe)
    val radialExit = p > 0f && !reducedMotion && !dismissViaSwipe
    val scrimFactor = if (p > 0f) (if (radialExit) enter.scrimAlphaFactor else enter.scrimAlphaFactor * (1f - p)) else enter.scrimAlphaFactor

    Box(
        modifier = modifier
            .fillMaxSize()
            .lunariumTopLeftCollapseMask(p, statusBarTopPx, reducedMotion, dismissViaSwipe, scrimColor, showLuminousSilhouette),
        contentAlignment = contentAlignment,
    ) {
        val scrimMod = Modifier.fillMaxSize().background(scrimColor.copy(alpha = (scrimAlpha * scrimFactor).coerceIn(0f, 1f)))
        Box(
            modifier = if (onBackdropClick != null) {
                scrimMod.clickable(remember { MutableInteractionSource() }, null, onClick = onBackdropClick)
            } else scrimMod,
        )
        backdropContent()
        Box(
            modifier = Modifier.graphicsLayer {
                if (p > 0f) {
                    alpha = (enter.alpha * exit.contentAlpha).coerceIn(0f, 1f)
                    scaleX = exit.scale
                    scaleY = exit.scale
                    transformOrigin = if (dismissViaSwipe || reducedMotion) TransformOrigin.Center else MODAL_COLLAPSE_ORIGIN
                    translationX = exit.translationXDp.dp.toPx()
                    translationY = exit.translationYDp.dp.toPx()
                } else {
                    alpha = enter.alpha
                    scaleX = enter.scale
                    scaleY = enter.scale
                    transformOrigin = TransformOrigin.Center
                }
            },
            contentAlignment = contentAlignment,
            content = content,
        )
    }
}
