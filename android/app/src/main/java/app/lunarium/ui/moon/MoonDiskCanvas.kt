package app.lunarium.ui.moon

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import app.lunarium.domain.astronomy.MoonLighting
import app.lunarium.ui.sky.isSystemReducedMotion
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

private const val DEFAULT_MOON_RENDER_PX = 512

@Composable
fun MoonDiskCanvas(
    phase: Double,
    illum: Double,
    diskSize: Dp,
    accessibilityLabel: String,
    isDragging: Boolean = false,
    onDragStart: () -> Unit = {},
    onDragDeltaDays: (Double) -> Unit = {},
    onDragEnd: () -> Unit = {},
    onScrubActiveChange: (Boolean) -> Unit = {},
    interactive: Boolean = true,
    animateIdle: Boolean = true,
    modifier: Modifier = Modifier,
    renderSizePx: Int = DEFAULT_MOON_RENDER_PX,
    subsolarLatDeg: Double = 0.0,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val reducedMotion = remember(context) { isSystemReducedMotion(context) }
    val shouldAnimate = animateIdle && !reducedMotion
    val safeRenderSize = renderSizePx.coerceAtLeast(64)

    val textures = remember(context, safeRenderSize) {
        MoonTextureCache.getTexturePair(context, safeRenderSize)
    }
    val workPixels = remember(safeRenderSize) { IntArray(safeRenderSize * safeRenderSize) }
    val phaseKey = MoonLighting.quantizePhaseKey(phase, illum)
    val subsolarKey = (subsolarLatDeg * 10.0).roundToInt()

    val moonBitmap = remember(textures, phaseKey, subsolarKey) {
        MoonTextureCache.renderMoonImageBitmap(
            context = context,
            sizePx = safeRenderSize,
            phase = phase,
            illum = illum,
            subsolarLatDeg = subsolarLatDeg,
            outPixels = workPixels,
        )
    }

    val infinite = rememberInfiniteTransition(label = "moon_idle")
    val haloPulse by if (!shouldAnimate) {
        remember { mutableStateOf(0.5f) }
    } else {
        infinite.animateFloat(
            initialValue = 0f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(7000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "halo_pulse",
        )
    }
    val floatCycle by if (!shouldAnimate) {
        remember { mutableStateOf(0.5f) }
    } else {
        infinite.animateFloat(
            initialValue = 0f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(14000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "moon_float",
        )
    }
    val floatWeight by animateFloatAsState(
        targetValue = if (isDragging || !shouldAnimate) 0f else 1f,
        animationSpec = tween(250),
        label = "float_weight",
    )

    val pxPerDay = with(density) { MoonLighting.PX_PER_DAY_DP.dp.toPx() }
    val maxFloatPx = with(density) { 6.dp.toPx() }
    var activeDrag by remember { mutableStateOf(false) }

    val dragModifier = if (interactive) {
        Modifier.pointerInput(pxPerDay) {
            detectHorizontalDragGestures(
                onDragStart = { activeDrag = true; onScrubActiveChange(true); onDragStart() },
                onDragEnd = { if (activeDrag) { activeDrag = false; onScrubActiveChange(false); onDragEnd() } },
                onDragCancel = { if (activeDrag) { activeDrag = false; onScrubActiveChange(false); onDragEnd() } },
                onHorizontalDrag = { change, dragAmount ->
                    change.consume()
                    onDragDeltaDays(MoonLighting.dragDeltaToDays(dragAmount, pxPerDay))
                },
            )
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .size(diskSize)
            .semantics { contentDescription = accessibilityLabel; role = Role.Image }
            .then(dragModifier),
        contentAlignment = Alignment.Center,
    ) {
        val haloScale = if (!shouldAnimate) 1.0f else (0.98f + 0.06f * haloPulse)
        val haloAlpha = if (!shouldAnimate) 0.72f else (0.55f + 0.45f * haloPulse)

        Canvas(Modifier.fillMaxSize().graphicsLayer { scaleX = haloScale; scaleY = haloScale }) {
            val haloRadius = size.minDimension * 0.57f
            if (haloRadius <= 0f) return@Canvas
            drawCircle(
                brush = Brush.radialGradient(
                    0f to Color(0xFFE1DCC8).copy(alpha = 0.20f * haloAlpha),
                    0.52f to Color(0xFFE1DCC8).copy(alpha = 0.20f * haloAlpha),
                    0.64f to Color(0xFFDCE0E8).copy(alpha = 0.12f * haloAlpha),
                    0.74f to Color(0xFFDCE0E8).copy(alpha = 0.05f * haloAlpha),
                    1f to Color.Transparent,
                    center = center,
                    radius = haloRadius,
                ),
                radius = haloRadius,
                center = center,
            )
        }

        Canvas(
            Modifier.fillMaxSize().graphicsLayer {
                translationY = -maxFloatPx * floatCycle * floatWeight
                rotationZ = (-1.2f + 2.4f * floatCycle) * floatWeight
            },
        ) {
            if (size.width <= 0f || size.height <= 0f) return@Canvas
            drawImage(
                image = moonBitmap,
                dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                filterQuality = FilterQuality.High,
            )
            val rimRadius = size.minDimension * 0.5f * MoonLighting.DISK_RADIUS_RATIO.toFloat()
            if (rimRadius > 0f) {
                val normPhase = ((phase % 1.0) + 1.0) % 1.0
                val litSide = if (normPhase < 0.5) 1f else -1f
                val illumF = illum.toFloat().coerceIn(0f, 1f)
                val fullSheen = ((illumF - 0.92f) / 0.08f).coerceIn(0f, 1f)
                val crescentGain = (illumF / 0.06f).coerceIn(0.14f, 1f)
                val sunAlpha = (0.42f * crescentGain) * (1f - fullSheen) + 0.30f * fullSheen
                val midAlpha = (0.22f * crescentGain * (0.35f + 0.65f * illumF)) * (1f - fullSheen) + 0.24f * fullSheen
                val termAlpha = (0.10f + 0.06f * crescentGain * illumF) * (1f - fullSheen) + 0.20f * fullSheen
                val darkAlpha = 0.13f * (1f - fullSheen) + 0.18f * fullSheen
                val latTilt = sin(subsolarLatDeg * PI / 180.0).toFloat() * 0.30f
                val sunEdge = Offset(center.x + litSide * rimRadius, center.y - latTilt * rimRadius)
                val darkEdge = Offset(center.x - litSide * rimRadius, center.y + latTilt * rimRadius)
                val strokePx = 1.15.dp.toPx()
                val strokeRadius = (rimRadius * 0.992f - strokePx * 0.25f).coerceAtLeast(1f)
                drawCircle(
                    brush = Brush.linearGradient(
                        0.00f to Color(0xFFFFF7E6).copy(alpha = sunAlpha),
                        0.22f to Color(0xFFFFF7E6).copy(alpha = midAlpha),
                        0.50f to Color(0xFFE8ECF4).copy(alpha = termAlpha),
                        0.78f to Color(0xFFDCE2EE).copy(alpha = darkAlpha * 1.1f),
                        1.00f to Color(0xFFDCE2EE).copy(alpha = darkAlpha),
                        start = sunEdge,
                        end = darkEdge,
                    ),
                    radius = strokeRadius,
                    center = center,
                    style = Stroke(width = strokePx),
                )
            }
        }
    }
}
