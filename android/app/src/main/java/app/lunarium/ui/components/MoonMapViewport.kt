package app.lunarium.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.LunarFeature
import app.lunarium.domain.astronomy.LunarFeatureKind
import app.lunarium.domain.astronomy.MoonLighting
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.moon.MoonTextureCache
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class MoonMapMarker(
    val feature: LunarFeature,
    val nx: Double,
    val ny: Double,
    val isPrimeTerminator: Boolean,
    val label: String,
)

private const val MOON_DIAMETER_KM = 3474f
private val SCALE_CANDIDATES_KM = intArrayOf(1000, 500, 250, 200, 100, 50)

private fun clampMapPan(pan: Offset, zoom: Float, halfSide: Float): Offset {
    if (halfSide <= 0f || zoom <= 1.01f) return Offset.Zero
    val maxPan = halfSide * zoom * 0.98f * ((zoom - 1f) / 0.15f).coerceIn(0f, 1f)
    return Offset(pan.x.coerceIn(-maxPan, maxPan), pan.y.coerceIn(-maxPan, maxPan))
}

@Composable
fun MoonMapViewport(
    phase: Double,
    illum: Double,
    subsolarLatDeg: Double,
    markers: List<MoonMapMarker>,
    selectedFeatureId: String?,
    resetSignal: Int,
    onSelectFeature: (String) -> Unit,
    onZoomChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    kmUnit: String = "km",
) {
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current.density
    val scope = rememberCoroutineScope()
    val textMeasurer = rememberTextMeasurer()

    val moonBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = MoonLighting.quantizePhaseKey(phase, illum),
        key2 = (subsolarLatDeg * 10.0).roundToInt(),
    ) {
        value = withContext(Dispatchers.Default) {
            MoonTextureCache.renderMoonImageBitmap(context, 1024, phase, illum, subsolarLatDeg)
        }
    }

    var vpW by remember { mutableFloatStateOf(0f) }
    var vpH by remember { mutableFloatStateOf(0f) }
    val sidePx = min(vpW, vpH)
    val zoomAnim = remember { Animatable(1f) }
    val panAnim = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    var lastZoomStep by remember { mutableIntStateOf(1) }
    val orderedMarkers = remember(markers, selectedFeatureId) {
        if (selectedFeatureId == null) markers else markers.sortedByDescending { it.feature.id == selectedFeatureId }
    }

    LaunchedEffect(zoomAnim.value) {
        val z = zoomAnim.value; onZoomChange(z)
        val step = z.toInt().coerceIn(1, 5)
        if (step != lastZoomStep) { lastZoomStep = step; LunariumHaptics.tickLensDetent(view) }
    }
    LaunchedEffect(resetSignal) {
        if (resetSignal > 0) coroutineScope { launch { zoomAnim.animateTo(1f, tween(340)) }; launch { panAnim.animateTo(Offset.Zero, tween(340)) } }
    }
    LaunchedEffect(selectedFeatureId, sidePx, markers) {
        val target = selectedFeatureId?.let { id -> markers.firstOrNull { it.feature.id == id } } ?: return@LaunchedEffect
        if (sidePx <= 0f) return@LaunchedEffect
        val tz = if (target.feature.kind == LunarFeatureKind.CRATER) 4.2f else 2.5f
        val half = sidePx * 0.5f
        val tp = clampMapPan(Offset((-target.nx * half * tz).toFloat(), (-target.ny * half * tz).toFloat()), tz, half)
        coroutineScope { launch { zoomAnim.animateTo(tz, tween(420)) }; launch { panAnim.animateTo(tp, tween(420)) } }
        if (target.feature.kind == LunarFeatureKind.CRATER) LunariumHaptics.tickLensDetent(view)
    }

    Box(
        modifier = modifier.fillMaxSize().clipToBounds()
            .onSizeChanged { vpW = it.width.toFloat(); vpH = it.height.toFloat() }
            .pointerInput(sidePx, vpW, vpH) {
                detectTransformGestures { centroid, pan, gestureZoom, _ ->
                    if (sidePx <= 0f) return@detectTransformGestures
                    val oldZ = zoomAnim.value; val newZ = (oldZ * gestureZoom).coerceIn(1f, 5f)
                    val relC = centroid - Offset(vpW * 0.5f, vpH * 0.5f)
                    val clamped = clampMapPan((panAnim.value - relC) * (newZ / oldZ) + relC + pan, newZ, sidePx * 0.5f)
                    scope.launch { zoomAnim.snapTo(newZ); panAnim.snapTo(clamped) }
                }
            }
            .pointerInput(markers, sidePx, vpW, vpH) {
                detectTapGestures(
                    onDoubleTap = { tap ->
                        if (sidePx <= 0f) return@detectTapGestures
                        val curZ = zoomAnim.value; val targetZ = if (curZ > 1.8f) 1f else 3.8f
                        val center = Offset(vpW * 0.5f, vpH * 0.5f)
                        val targetPan = if (targetZ == 1f) Offset.Zero else clampMapPan(-((tap - center - panAnim.value) / curZ) * targetZ, targetZ, sidePx * 0.5f)
                        scope.launch { launch { zoomAnim.animateTo(targetZ, tween(340)) }; launch { panAnim.animateTo(targetPan, tween(340)) } }
                    },
                    onTap = { tap ->
                        if (sidePx <= 0f) return@detectTapGestures
                        val z = zoomAnim.value; val half = sidePx * 0.5f
                        val center = Offset(vpW * 0.5f, vpH * 0.5f) + panAnim.value
                        var bestId: String? = null; var bestDist = 28f * density
                        for (m in markers) {
                            val d = hypot(tap.x - (center.x + (m.nx * half * z).toFloat()), tap.y - (center.y + (m.ny * half * z).toFloat()))
                            if (d <= bestDist) { bestDist = d; bestId = m.feature.id }
                        }
                        if (bestId != null) { LunariumHaptics.tickSoftTap(view); onSelectFeature(bestId) }
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        val bmp = moonBitmap
        if (bmp == null) {
            CircularProgressIndicator(color = LunariumColors.AccentGold, strokeWidth = 2.dp, modifier = Modifier.size(32.dp))
            return@Box
        }
        Canvas(Modifier.fillMaxSize()) {
            if (sidePx <= 0f) return@Canvas
            val z = zoomAnim.value; val p = panAnim.value; val half = sidePx * 0.5f
            val center = Offset(size.width * 0.5f + p.x, size.height * 0.5f + p.y)
            val diskSide = (sidePx * z).roundToInt().coerceAtLeast(1)
            drawImage(bmp, dstOffset = IntOffset((center.x - diskSide * 0.5f).roundToInt(), (center.y - diskSide * 0.5f).roundToInt()), dstSize = IntSize(diskSide, diskSide), filterQuality = FilterQuality.High)
            if (z >= 1.35f || selectedFeatureId != null) {
                val occupied = ArrayList<Rect>()
                for (m in orderedMarkers) {
                    val isSelected = m.feature.id == selectedFeatureId
                    if (!isSelected && (z < 1.35f || (z < 1.5f && !m.isPrimeTerminator))) continue
                    val pos = center + Offset((m.nx * half * z).toFloat(), (m.ny * half * z).toFloat())
                    if (pos.x < -24f * density || pos.x > size.width + 24f * density || pos.y < -24f * density || pos.y > size.height + 24f * density) continue
                    val pill = measureMarkerPill(textMeasurer, m.label, pos, density, isSelected)
                    val guard = pill.rect.inflate(4f * density)
                    if (!isSelected && occupied.any { it.overlaps(guard) }) continue
                    occupied.add(guard)
                    drawReticle(m, pos, z, density, isSelected)
                    drawMarkerPill(pill, density, isSelected)
                }
            }
            drawScaleBar(textMeasurer, sidePx * MoonLighting.DISK_RADIUS_RATIO.toFloat(), z, density, kmUnit)
        }
    }
}

private data class MarkerPill(val measured: TextLayoutResult, val rect: Rect, val padX: Float, val padY: Float)

private fun DrawScope.measureMarkerPill(measurer: TextMeasurer, label: String, pos: Offset, density: Float, selected: Boolean): MarkerPill {
    val measured = measurer.measure(label, TextStyle(color = if (selected) Color(0xFFFFF4D6) else Color(0xFFDCE6FA), fontSize = if (selected) 11.sp else 10.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium))
    val padX = 7f * density; val padY = 3f * density
    val boxW = measured.size.width + padX * 2f; val boxH = measured.size.height + padY * 2f
    val left = (pos.x - boxW * 0.5f).coerceIn(6f * density, (size.width - boxW - 6f * density).coerceAtLeast(6f * density))
    val top = (pos.y + 18f * density).coerceAtMost(size.height - boxH - 6f * density)
    return MarkerPill(measured, Rect(left, top, left + boxW, top + boxH), padX, padY)
}

private fun DrawScope.drawMarkerPill(pill: MarkerPill, density: Float, selected: Boolean) {
    val cr = CornerRadius(7f * density, 7f * density)
    drawRoundRect(color = if (selected) Color(0xDE101522) else Color(0xB3070B16), topLeft = pill.rect.topLeft, size = pill.rect.size, cornerRadius = cr)
    if (selected) drawRoundRect(color = LunariumColors.AccentGold.copy(alpha = 0.72f), topLeft = pill.rect.topLeft, size = pill.rect.size, cornerRadius = cr, style = Stroke(1.dp.toPx()))
    drawText(pill.measured, topLeft = Offset(pill.rect.left + pill.padX, pill.rect.top + pill.padY))
}

private fun DrawScope.drawReticle(marker: MoonMapMarker, pos: Offset, zoom: Float, density: Float, selected: Boolean) {
    val baseR = if (marker.feature.kind == LunarFeatureKind.CRATER) 6.5f else 9.5f
    val r = (baseR * sqrt(zoom) * density).coerceIn(7f * density, 22f * density)
    val color = if (selected) LunariumColors.AccentGold else Color(0xFFD6E2F8).copy(alpha = if (marker.isPrimeTerminator) 0.72f else 0.50f)
    val stroke = (if (selected) 1.6f else 0.9f) * density
    drawCircle(color = color, radius = r, center = pos, style = Stroke(stroke))
    if (selected) {
        val inner = r * 1.32f; val tick = 4f * density
        drawLine(color, Offset(pos.x - inner - tick, pos.y), Offset(pos.x - inner, pos.y), stroke)
        drawLine(color, Offset(pos.x + inner, pos.y), Offset(pos.x + inner + tick, pos.y), stroke)
        drawLine(color, Offset(pos.x, pos.y - inner - tick), Offset(pos.x, pos.y - inner), stroke)
        drawLine(color, Offset(pos.x, pos.y + inner), Offset(pos.x, pos.y + inner + tick), stroke)
    }
}

private fun DrawScope.drawScaleBar(measurer: TextMeasurer, diskDiameterPx: Float, zoom: Float, density: Float, kmUnit: String) {
    val pxPerKm = (diskDiameterPx * zoom) / MOON_DIAMETER_KM
    if (pxPerKm <= 0f) return
    val dpPerKm = pxPerKm / density
    val bestKm = SCALE_CANDIDATES_KM.firstOrNull { it * dpPerKm in 52f..112f } ?: SCALE_CANDIDATES_KM.minBy { abs(it * dpPerKm - 80f) }
    val barPx = bestKm * pxPerKm; val left = 16f * density; val bottom = size.height - 14f * density; val tickH = 6f * density
    val measured = measurer.measure("$bestKm $kmUnit", TextStyle(color = Color(0xFFEAF0FF), fontSize = 11.sp, fontWeight = FontWeight.Medium))
    val labelY = bottom - tickH - measured.size.height - 4f * density
    drawRoundRect(
        color = Color(0x9E060A14), topLeft = Offset(left - 6f * density, labelY - 3f * density),
        size = Size(max(barPx, measured.size.width.toFloat()) + 12f * density, measured.size.height + tickH + 11f * density),
        cornerRadius = CornerRadius(7f * density, 7f * density),
    )
    drawText(measured, topLeft = Offset(left, labelY))
    val barColor = Color(0xFFEAF0FF); val stroke = 1.6f * density
    drawLine(barColor, Offset(left, bottom), Offset(left + barPx, bottom), stroke)
    val subStroke = 1.15f * density
    for (i in 0..4) {
        val x = left + barPx * (i * 0.25f)
        val h = when (i) {
            0, 4 -> tickH
            2 -> tickH * 0.72f
            else -> tickH * 0.45f
        }
        val w = if (i == 0 || i == 4) stroke else subStroke
        drawLine(barColor, Offset(x, bottom - h), Offset(x, bottom), w)
    }
}
