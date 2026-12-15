package app.lunarium.ui.moon

import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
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
import app.lunarium.R
import app.lunarium.domain.astronomy.MoonLighting
import app.lunarium.ui.sky.isSystemReducedMotion
import kotlin.math.roundToInt

private const val MOON_TEX_SIZE = 240

private class CachedMoonTextures(
    val geometry: MoonLighting.SphereGeometry,
    val basePixels: IntArray,
    val workPixels: IntArray,
) {
    var lastKey: Int = Int.MIN_VALUE
    var cachedImage: ImageBitmap? = null

    fun bitmapFor(phase: Double, illum: Double): ImageBitmap {
        val key = MoonLighting.quantizePhaseKey(phase, illum)
        val existing = cachedImage
        if (existing != null && key == lastKey) return existing
        MoonLighting.renderCompositeDisk(geometry, basePixels, workPixels, phase, illum)
        val bmp = Bitmap.createBitmap(
            workPixels, MOON_TEX_SIZE, MOON_TEX_SIZE, Bitmap.Config.ARGB_8888,
        ).asImageBitmap()
        lastKey = key
        cachedImage = bmp
        return bmp
    }
}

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
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val reducedMotion = remember(context) { isSystemReducedMotion(context) }
    val shouldAnimate = animateIdle && !reducedMotion

    val textures = remember(context) {
        val decoded = BitmapFactory.decodeResource(context.resources, R.drawable.moon_full)
        val scaled = if (decoded.width == MOON_TEX_SIZE && decoded.height == MOON_TEX_SIZE) {
            decoded
        } else {
            Bitmap.createScaledBitmap(decoded, MOON_TEX_SIZE, MOON_TEX_SIZE, true)
        }
        val basePixels = IntArray(MOON_TEX_SIZE * MOON_TEX_SIZE)
        scaled.getPixels(basePixels, 0, MOON_TEX_SIZE, 0, 0, MOON_TEX_SIZE, MOON_TEX_SIZE)
        if (scaled !== decoded) scaled.recycle()
        decoded.recycle()
        CachedMoonTextures(
            geometry = MoonLighting.createSphereGeometry(MOON_TEX_SIZE),
            basePixels = basePixels,
            workPixels = IntArray(MOON_TEX_SIZE * MOON_TEX_SIZE),
        )
    }

    val moonBitmap = remember(textures, MoonLighting.quantizePhaseKey(phase, illum)) {
        textures.bitmapFor(phase, illum)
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
                    0.64f to Color(0xFFC8CDEB).copy(alpha = 0.12f * haloAlpha),
                    0.74f to Color(0xFFA0B4F0).copy(alpha = 0.05f * haloAlpha),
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
                drawCircle(
                    brush = Brush.radialGradient(
                        0f to Color.Transparent,
                        0.91f to Color.Transparent,
                        0.976f to Color(0xFFC8D6F4).copy(alpha = 0.16f),
                        0.988f to Color(0xFFDCE6FA).copy(alpha = 0.09f),
                        1f to Color.Transparent,
                        center = center,
                        radius = rimRadius,
                    ),
                    radius = rimRadius,
                    center = center,
                )
            }
        }
    }
}
