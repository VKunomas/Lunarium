package app.lunarium.ui.moon

import androidx.compose.animation.core.CubicBezierEasing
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.DrawScope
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
import app.lunarium.domain.astronomy.PerceptionMode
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
    personalResonance: Float = 0f,
    auraGain: Float = 1f,
    perceptionMode: PerceptionMode = PerceptionMode.RHYTHM,
    arrivalBloom: Float = 0f,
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

    val idleRampEasing = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }
    val idleFloatWeight by animateFloatAsState(
        targetValue = if (!shouldAnimate) 0f else 1f,
        animationSpec = tween(if (reducedMotion) 0 else if (shouldAnimate) 900 else 480, easing = idleRampEasing),
        label = "idle_float_weight",
    )
    val keepIdleAlive = shouldAnimate || (!reducedMotion && idleFloatWeight > 0.001f)
    val lastHaloPulse = remember { mutableFloatStateOf(0.5f) }
    val lastFloatCycle = remember { mutableFloatStateOf(0.5f) }
    val haloPulse: Float
    val floatCycle: Float
    if (keepIdleAlive) {
        val infinite = rememberInfiniteTransition(label = "moon_idle")
        val p by infinite.animateFloat(
            initialValue = 0f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(7000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "halo_pulse",
        )
        val f by infinite.animateFloat(
            initialValue = 0f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(14000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "moon_float",
        )
        haloPulse = p
        floatCycle = f
        lastHaloPulse.floatValue = p
        lastFloatCycle.floatValue = f
    } else {
        haloPulse = lastHaloPulse.floatValue
        floatCycle = lastFloatCycle.floatValue
    }
    val targetAura = when (perceptionMode) {
        PerceptionMode.SCIENCE -> 0f
        PerceptionMode.RHYTHM ->
            if (personalResonance > 0.01f) ((personalResonance * 0.78f + 0.08f) * auraGain).coerceIn(0f, 1.5f) else 0f
        PerceptionMode.MYSTIC ->
            if (personalResonance > 0.005f) ((0.22f + personalResonance * 0.85f) * auraGain).coerceIn(0f, 1.5f) else 0f
    }
    val effectiveAura by animateFloatAsState(
        targetValue = targetAura,
        animationSpec = tween(520),
        label = "personal_aura",
    )

    val pxPerDay = with(density) { MoonLighting.PX_PER_DAY_DP.dp.toPx() }
    val maxFloatPx = with(density) { 3.5.dp.toPx() }
    val floatOffsetY = (-0.5f + floatCycle) * maxFloatPx * idleFloatWeight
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
        val animatedHaloScale = 0.98f + 0.06f * haloPulse
        val animatedHaloAlpha = 0.55f + 0.45f * haloPulse
        val haloScale = 1.0f + (animatedHaloScale - 1.0f) * idleFloatWeight
        val haloAlpha = 0.72f + (animatedHaloAlpha - 0.72f) * idleFloatWeight
        val illumF = illum.toFloat().coerceIn(0f, 1f)
        val bloom = arrivalBloom.coerceIn(0f, 1f)

        Canvas(Modifier.fillMaxSize().graphicsLayer {
            scaleX = haloScale
            scaleY = haloScale
            translationY = floatOffsetY
        }) {
            val haloRadius = size.minDimension * 0.57f
            if (haloRadius <= 0f) return@Canvas
            val diskHalf = 0.5f * MoonLighting.DISK_RADIUS_RATIO.toFloat()
            when (perceptionMode) {
                PerceptionMode.SCIENCE -> {
                    val a = (0.04f + 0.14f * illumF) * (0.78f + 0.22f * haloAlpha)
                    drawRadialStops(haloRadius, 0f to Color(0xFFB8D4F8).copy(alpha = a), 0.55f to Color(0xFFB8D4F8).copy(alpha = a * 0.85f), 0.74f to Color(0xFF9AC0F5).copy(alpha = a * 0.36f))
                }
                PerceptionMode.RHYTHM -> {
                    drawRadialStops(haloRadius, 0f to Color(0xFFE1DCC8).copy(alpha = 0.095f * haloAlpha), 0.52f to Color(0xFFE1DCC8).copy(alpha = 0.095f * haloAlpha), 0.64f to Color(0xFFDCE0E8).copy(alpha = 0.055f * haloAlpha), 0.74f to Color(0xFFDCE0E8).copy(alpha = 0.024f * haloAlpha))
                    if (effectiveAura > 0.02f) {
                        val a = (0.26f * effectiveAura.coerceAtMost(1.35f)) * (0.86f + 0.14f * haloAlpha)
                        drawCoronaStops(size.minDimension * 0.63f, (diskHalf / 0.63f).coerceIn(0.58f, 0.84f), Color(0xFFE9C46A), Color(0xFFD4A34A), a)
                    }
                }
                PerceptionMode.MYSTIC -> {
                    val mistA = (0.065f + 0.28f * effectiveAura.coerceAtMost(1.3f)) * (0.72f + 0.28f * haloAlpha)
                    drawRadialStops(size.minDimension * 0.70f, 0f to Color(0xFFD9953B).copy(alpha = mistA), 0.52f to Color(0xFFD9953B).copy(alpha = mistA * 0.68f), 0.78f to Color(0xFFD9953B).copy(alpha = mistA * 0.22f))
                    val coronaA = (0.030f + 0.36f * effectiveAura.coerceAtMost(1.35f)) * (0.80f + 0.20f * haloAlpha)
                    drawCoronaStops(size.minDimension * 0.64f, (diskHalf / 0.64f).coerceIn(0.58f, 0.84f), Color(0xFFF6D580), Color(0xFFD9953B), coronaA)
                }
            }
            if (bloom > 0.005f) {
                val diskRadius = size.minDimension * diskHalf
                val bloomRadius = diskRadius * (1.16f + 0.52f * bloom)
                val (innerCol, outerCol, maxA) = when (perceptionMode) {
                    PerceptionMode.SCIENCE -> Triple(Color(0xFFD6E7FF), Color(0xFFA6C8F7), 0.30f)
                    PerceptionMode.RHYTHM -> Triple(Color(0xFFF8DD92), Color(0xFFE9C46A), 0.43f)
                    PerceptionMode.MYSTIC -> Triple(Color(0xFFFFE5A3), Color(0xFFD9953B), 0.50f)
                }
                drawCoronaStops(bloomRadius, (diskRadius / bloomRadius).coerceIn(0.54f, 0.88f), innerCol, outerCol, maxA * bloom)
            }
        }

        Canvas(
            Modifier.fillMaxSize().graphicsLayer {
                translationY = floatOffsetY
                rotationZ = (-1.2f + 2.4f * floatCycle) * idleFloatWeight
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
                val sunRimColor = when (perceptionMode) {
                    PerceptionMode.SCIENCE -> Color(0xFFEBF3FF)
                    PerceptionMode.RHYTHM -> Color(0xFFFFF7E6)
                    PerceptionMode.MYSTIC -> Color(0xFFFFEAB3)
                }
                val termRimColor = if (perceptionMode == PerceptionMode.SCIENCE) Color(0xFFD4E4FB) else Color(0xFFE8ECF4)
                val darkRimColor = if (perceptionMode == PerceptionMode.SCIENCE) Color(0xFFC4D8F6) else Color(0xFFDCE2EE)
                drawCircle(
                    brush = Brush.linearGradient(
                        0.00f to sunRimColor.copy(alpha = sunAlpha),
                        0.22f to sunRimColor.copy(alpha = midAlpha),
                        0.50f to termRimColor.copy(alpha = termAlpha),
                        0.78f to darkRimColor.copy(alpha = darkAlpha * 1.1f),
                        1.00f to darkRimColor.copy(alpha = darkAlpha),
                        start = sunEdge,
                        end = darkEdge,
                    ),
                    radius = strokeRadius,
                    center = center,
                    style = Stroke(width = strokePx),
                )
                if (bloom > 0.005f) {
                    val (breathColor, breathAlpha) = when (perceptionMode) {
                        PerceptionMode.SCIENCE -> Color(0xFFD6E7FF) to 0.36f
                        PerceptionMode.RHYTHM -> Color(0xFFF8DD92) to 0.43f
                        PerceptionMode.MYSTIC -> Color(0xFFFFE5A3) to 0.46f
                    }
                    drawCircle(
                        color = breathColor.copy(alpha = (breathAlpha * 0.70f * bloom).coerceIn(0f, 0.34f)),
                        radius = strokeRadius,
                        center = center,
                        style = Stroke(width = 1.8.dp.toPx() + 1.8.dp.toPx() * bloom),
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawRadialStops(radius: Float, vararg stops: Pair<Float, Color>) {
    drawCircle(
        brush = Brush.radialGradient(*stops, 1f to Color.Transparent, center = center, radius = radius),
        radius = radius,
        center = center,
    )
}

private fun DrawScope.drawCoronaStops(
    radius: Float,
    diskEdgeStop: Float,
    innerColor: Color,
    outerColor: Color,
    alpha: Float,
) {
    val midStop = (diskEdgeStop + (1f - diskEdgeStop) * 0.34f).coerceAtMost(0.90f)
    val tailStop = (diskEdgeStop + (1f - diskEdgeStop) * 0.68f).coerceAtMost(0.96f)
    drawRadialStops(
        radius,
        0f to innerColor.copy(alpha = alpha * 0.82f),
        diskEdgeStop * 0.92f to innerColor.copy(alpha = alpha * 0.72f),
        diskEdgeStop to innerColor.copy(alpha = alpha * 0.54f),
        midStop to outerColor.copy(alpha = alpha * 0.28f),
        tailStop to outerColor.copy(alpha = alpha * 0.10f),
    )
}
