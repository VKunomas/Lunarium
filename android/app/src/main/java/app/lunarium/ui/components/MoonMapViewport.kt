package app.lunarium.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import app.lunarium.domain.astronomy.*
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.moon.MoonTextureCache
import app.lunarium.ui.sky.currentStarfieldDayKey
import app.lunarium.ui.sky.dailyStarfieldSeed
import app.lunarium.ui.sky.isSystemReducedMotion
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.*
import kotlin.math.*
import kotlin.random.Random

data class MoonMapMarker(
    val feature: LunarFeature,
    val nx: Double,
    val ny: Double,
    val isPrimeTerminator: Boolean,
    val label: String,
)

internal data class TelescopeStar(
    val nx: Float, val ny: Float, val rDp: Float, val alpha: Float, val phase: Float, val speed: Float, val color: Color,
)

private const val MOON_DIAMETER_KM = 3474f
private val SCALE_CANDIDATES_KM = intArrayOf(1000, 500, 250, 200, 100, 50)
private val LUNAR_WHITE = Color(0xD0CCD4E2)
private val LUNAR_SILVER = Color(0xCCB8C4D8)
private val LUNAR_GOLD_TEXT = Color(0xFFEEDEB6)
private val TELESCOPE_STAR_TINTS = arrayOf(Color(0xFFFFFFFF), Color(0xFFD2E1FF), Color(0xFFC6D8FA), Color(0xFFFFEED2))

private class DailyTelescopeStars(val dayKey: Long, val stars: List<TelescopeStar>)
@Volatile private var cachedTelescopeStars: DailyTelescopeStars? = null

internal fun buildTelescopeStars(dayKey: Long): List<TelescopeStar> = Random(dailyStarfieldSeed(4409, dayKey)).let { rng ->
    List(136) { i ->
        val bright = i % 7 == 0
        TelescopeStar(
            nx = rng.nextFloat(), ny = rng.nextFloat(),
            rDp = if (bright) 1.0f + rng.nextFloat() * 0.55f else 0.38f + rng.nextFloat() * 0.52f,
            alpha = if (bright) 0.50f + rng.nextFloat() * 0.36f else 0.18f + rng.nextFloat() * 0.32f,
            phase = rng.nextFloat() * 6.283f, speed = 0.7f + rng.nextFloat() * 1.1f,
            color = TELESCOPE_STAR_TINTS[i % TELESCOPE_STAR_TINTS.size],
        )
    }
}

private fun resolveTelescopeStars(dayKey: Long = currentStarfieldDayKey()): List<TelescopeStar> {
    val current = cachedTelescopeStars
    if (current != null && current.dayKey == dayKey) return current.stars
    return buildTelescopeStars(dayKey).also { cachedTelescopeStars = DailyTelescopeStars(dayKey, it) }
}

private fun computeMoonScale(diskDiameterPx: Float, zoom: Float, density: Float): Pair<Int, Float> {
    if (diskDiameterPx <= 0f || density <= 0f) return 500 to 46f
    val dpPerKm = ((diskDiameterPx * zoom) / MOON_DIAMETER_KM) / density
    if (dpPerKm <= 0f) return 500 to 46f
    val bestKm = SCALE_CANDIDATES_KM.firstOrNull { it * dpPerKm in 32f..68f }
        ?: SCALE_CANDIDATES_KM.minBy { abs(it * dpPerKm - 46f) }
    return bestKm to (bestKm * dpPerKm).coerceIn(22f, 76f)
}

private fun clampMapPan(pan: Offset, zoom: Float, halfSide: Float): Offset {
    if (halfSide <= 0f || zoom <= 1.01f) return Offset.Zero
    val maxPan = halfSide * zoom * 0.98f * ((zoom - 1f) / 0.15f).coerceIn(0f, 1f)
    return Offset(pan.x.coerceIn(-maxPan, maxPan), pan.y.coerceIn(-maxPan, maxPan))
}

private fun shouldShowMarkerAtZoom(m: MoonMapMarker, zoom: Float, isSelected: Boolean): Boolean {
    if (isSelected) return true
    if (zoom < 1.30f) return false
    if (m.feature.kind == LunarFeatureKind.MARE || m.isPrimeTerminator) return true
    if (zoom >= 3.8f) return true
    if (zoom >= 3.2f) return m.feature.diameterKm >= 35
    return zoom >= 2.0f && m.feature.diameterKm >= 80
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
    onScaleChange: (scaleKm: Int, barDp: Float) -> Unit = { _, _ -> },
    onPanChange: (Offset) -> Unit = {},
    onDismissSelection: () -> Unit = {},
    liveAtmosphereEnabled: Boolean = true,
    atmosphereTimeProvider: () -> Float = { 0f },
) {
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current.density
    val reducedMotion = remember(context) { isSystemReducedMotion(context) }
    val scope = rememberCoroutineScope()
    val textMeasurer = rememberTextMeasurer()

    val phaseKey = MoonLighting.quantizePhaseKey(phase, illum)
    val subsolarKey = (subsolarLatDeg * 10.0).roundToInt()
    val previewBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = phaseKey,
        key2 = subsolarKey,
    ) {
        value = withContext(Dispatchers.Default) {
            MoonTextureCache.renderMoonImageBitmap(context, 512, phase, illum, subsolarLatDeg, reliefStrength = 1.05f)
        }
    }
    val hiResBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = phaseKey,
        key2 = subsolarKey,
    ) {
        value = withContext(Dispatchers.Default) {
            MoonTextureCache.renderMoonImageBitmap(context, 3072, phase, illum, subsolarLatDeg, reliefStrength = 1.05f)
        }
    }
    val previewAlpha by animateFloatAsState(
        targetValue = if (previewBitmap != null || hiResBitmap != null) 1f else 0f,
        animationSpec = if (reducedMotion) snap() else tween(260, easing = FastOutSlowInEasing),
        label = "telescopePreviewAlpha",
    )
    val hiResAlpha by animateFloatAsState(
        targetValue = if (hiResBitmap != null) 1f else 0f,
        animationSpec = if (reducedMotion) snap() else tween(260, easing = FastOutSlowInEasing),
        label = "telescopeHiResAlpha",
    )

    var vpW by remember { mutableFloatStateOf(0f) }
    var vpH by remember { mutableFloatStateOf(0f) }
    val sidePx = min(vpW, vpH)
    val zoomAnim = remember { Animatable(1f) }
    val panAnim = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    var lastZoomStep by remember { mutableIntStateOf(1) }
    val orderedMarkers = remember(markers, selectedFeatureId) {
        markers.sortedWith(
            compareByDescending<MoonMapMarker> { it.feature.id == selectedFeatureId }
                .thenByDescending { it.isPrimeTerminator }
                .thenByDescending { it.feature.kind == LunarFeatureKind.MARE }
                .thenByDescending { it.feature.diameterKm },
        )
    }

    LaunchedEffect(zoomAnim.value, sidePx, density) {
        val z = zoomAnim.value; onZoomChange(z)
        val diskDiameterPx = sidePx * MoonLighting.DISK_RADIUS_RATIO.toFloat()
        val (km, barDp) = computeMoonScale(diskDiameterPx, z, density)
        onScaleChange(km, barDp)
        val step = z.toInt().coerceIn(1, 5)
        if (step != lastZoomStep) { lastZoomStep = step; LunariumHaptics.tickLensDetent(view) }
    }
    LaunchedEffect(panAnim.value) { onPanChange(panAnim.value) }
    LaunchedEffect(resetSignal) {
        if (resetSignal > 0) coroutineScope { launch { zoomAnim.animateTo(1f, tween(340)) }; launch { panAnim.animateTo(Offset.Zero, tween(340)) } }
    }
    LaunchedEffect(selectedFeatureId, sidePx, markers) {
        val target = selectedFeatureId?.let { id -> markers.firstOrNull { it.feature.id == id } } ?: return@LaunchedEffect
        if (sidePx <= 0f) return@LaunchedEffect
        val tz = if (target.feature.kind == LunarFeatureKind.CRATER) 4.2f else 2.5f
        val half = sidePx * 0.5f
        val diskHalf = half * MoonLighting.DISK_RADIUS_RATIO.toFloat()
        val tp = clampMapPan(Offset((-target.nx * diskHalf * tz).toFloat(), (-target.ny * diskHalf * tz).toFloat()), tz, half)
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
            .pointerInput(orderedMarkers, sidePx, vpW, vpH) {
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
                        val z = zoomAnim.value; val diskHalf = sidePx * 0.5f * MoonLighting.DISK_RADIUS_RATIO.toFloat()
                        val center = Offset(vpW * 0.5f, vpH * 0.5f) + panAnim.value
                        var bestId: String? = null; var bestDist = 28f * density
                        for (m in orderedMarkers) {
                            val d = hypot(tap.x - (center.x + (m.nx * diskHalf * z).toFloat()), tap.y - (center.y + (m.ny * diskHalf * z).toFloat()))
                            if (d <= bestDist) { bestDist = d; bestId = m.feature.id }
                        }
                        if (bestId != null) { LunariumHaptics.tickSoftTap(view); onSelectFeature(bestId) } else { onDismissSelection() }
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        val preview = previewBitmap
        val hiRes = hiResBitmap
        val shaderHandle = rememberTelescopeShaderHandle()
        val useFallbackSway = shaderHandle == null
        Canvas(
            Modifier.fillMaxSize().graphicsLayer {
                renderEffect = buildTelescopeRefractionEffect(
                    shaderHandle = shaderHandle,
                    timeSec = if (liveAtmosphereEnabled && !reducedMotion) atmosphereTimeProvider() else 0f,
                    zoom = zoomAnim.value,
                    widthPx = size.width,
                    heightPx = size.height,
                    density = density,
                    liveAtmosphereEnabled = liveAtmosphereEnabled,
                    reducedMotion = reducedMotion,
                )
            },
        ) {
            if (sidePx <= 0f) return@Canvas
            val z = zoomAnim.value; val p = panAnim.value
            val timeSec = if (liveAtmosphereEnabled && !reducedMotion) atmosphereTimeProvider() else 0f
            val seeing = if (useFallbackSway) {
                computeTelescopeSeeing(timeSec, z, liveAtmosphereEnabled, reducedMotion)
            } else TelescopeSeeingSample.NEUTRAL
            val diskHalf = sidePx * 0.5f * MoonLighting.DISK_RADIUS_RATIO.toFloat()
            val center = Offset(size.width * 0.5f + p.x, size.height * 0.5f + p.y)
            val diskSide = (sidePx * z).roundToInt().coerceAtLeast(1)
            val dstOffset = IntOffset((center.x - diskSide * 0.5f).roundToInt(), (center.y - diskSide * 0.5f).roundToInt())
            val dstSize = IntSize(diskSide, diskSide)
            withTransform({
                if (seeing.dxDp != 0f || seeing.dyDp != 0f) translate(seeing.dxDp * density, seeing.dyDp * density)
                if (seeing.scaleFactor != 1f) scale(seeing.scaleFactor, seeing.scaleFactor, pivot = center)
            }) {
                drawCircle(
                    Brush.radialGradient(listOf(LunariumColors.AccentSilver.copy(alpha = 0.10f), Color.Transparent), center, diskSide * 0.68f),
                    diskSide * 0.68f, center,
                )
                if (preview != null && previewAlpha > 0.005f && hiResAlpha < 0.995f) {
                    drawImage(preview, dstOffset = dstOffset, dstSize = dstSize, alpha = previewAlpha, filterQuality = FilterQuality.High)
                }
                if (hiRes != null && hiResAlpha > 0.005f) {
                    drawImage(hiRes, dstOffset = dstOffset, dstSize = dstSize, alpha = hiResAlpha, filterQuality = FilterQuality.High)
                }
                if (seeing.shimmerAlpha > 0.001f) {
                    drawMoonAtmosphericShimmer(center, diskHalf * z, timeSec, seeing.shimmerAlpha)
                }
            }
        }
        Canvas(Modifier.fillMaxSize()) {
            if (sidePx <= 0f) return@Canvas
            val z = zoomAnim.value; val p = panAnim.value
            if (z < 1.30f && selectedFeatureId == null) return@Canvas
            val diskHalf = sidePx * 0.5f * MoonLighting.DISK_RADIUS_RATIO.toFloat()
            val center = Offset(size.width * 0.5f + p.x, size.height * 0.5f + p.y)
            val occupied = ArrayList<Rect>()
            for (m in orderedMarkers) {
                val isSelected = m.feature.id == selectedFeatureId
                if (!shouldShowMarkerAtZoom(m, z, isSelected)) continue
                val pos = center + Offset((m.nx * diskHalf * z).toFloat(), (m.ny * diskHalf * z).toFloat())
                val margin = if (m.feature.kind == LunarFeatureKind.MARE) 96f * density else 24f * density
                if (pos.x < -margin || pos.x > size.width + margin || pos.y < -margin || pos.y > size.height + margin) continue
                if (m.feature.kind == LunarFeatureKind.MARE) {
                    drawMareLabel(textMeasurer, m.label, pos, density, isSelected, occupied)
                } else {
                    drawCraterCallout(textMeasurer, m, pos, density, isSelected, occupied)
                }
            }
        }
    }
}

internal fun DrawScope.drawTelescopeStarfield(
    pan: Offset, density: Float, timeSec: Float, reducedMotion: Boolean,
    liveAtmosphereEnabled: Boolean = true, zoom: Float = 1f,
) {
    drawRect(Color(0xFF03050C))
    val shiftX = pan.x * 0.05f; val shiftY = pan.y * 0.05f
    resolveTelescopeStars().forEachIndexed { idx, s ->
        val isBright = s.rDp >= STAR_BRIGHT_RADIUS_THRESHOLD_DP
        val sc = computeStarScintillation(timeSec, s.phase, idx, zoom, liveAtmosphereEnabled, reducedMotion, isBright, s.nx, s.ny)
        val x = ((s.nx * size.width + shiftX) % size.width + size.width) % size.width + sc.dxDp * density
        val y = ((s.ny * size.height + shiftY) % size.height + size.height) % size.height + sc.dyDp * density
        val a = (s.alpha * sc.alphaFactor).coerceIn(0.06f, 0.98f)
        val r = s.rDp * density
        val pos = Offset(x, y)
        if (isBright) {
            val chroma = sc.chromaticShift; val absC = abs(chroma)
            val haloTint = when {
                chroma > 0f -> lerp(s.color, if (chroma > 0.45f) Color(0xFFFF9668) else Color(0xFFFFB276), (chroma * 0.94f).coerceAtMost(0.95f))
                chroma < 0f -> lerp(s.color, if (chroma < -0.45f) Color(0xFF6AD0FF) else Color(0xFF8EDBFF), (-chroma * 0.94f).coerceAtMost(0.95f))
                else -> s.color
            }
            drawCircle(haloTint.copy(alpha = (a * (0.25f + 0.21f * absC)).coerceAtMost(0.85f)), r * 3.15f * sc.haloBreath, pos)
            if (absC > 0.15f && liveAtmosphereEnabled && !reducedMotion) {
                val disp = r * (0.64f + 0.42f * absC); val fringeA = (a * 0.42f * absC).coerceAtMost(0.72f)
                drawCircle(Color(0xFF6AD0FF).copy(alpha = fringeA), r * 0.96f, pos + Offset(0f, -disp))
                drawCircle(Color(0xFFFF9668).copy(alpha = fringeA), r * 0.96f, pos + Offset(0f, disp))
            }
        }
        drawCircle(s.color.copy(alpha = a), r, pos)
    }
}

private fun DrawScope.drawMareLabel(measurer: TextMeasurer, label: String, pos: Offset, density: Float, selected: Boolean, occupied: MutableList<Rect>) {
    val atlasText = label.uppercase()
    val shadow = Shadow(Color(0xEB05070D), Offset(0f, 1.2f * density), 4f * density)
    val style = TextStyle(
        color = if (selected) LUNAR_GOLD_TEXT else LUNAR_SILVER.copy(alpha = 0.72f),
        fontSize = if (selected) 10.5.sp else 9.5.sp,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        letterSpacing = 1.35.sp,
        shadow = if (selected) null else shadow,
    )
    val measured = measurer.measure(atlasText, style)
    val padX = 8f * density; val padY = 3.5f * density
    val w = measured.size.width + padX * 2f; val h = measured.size.height + padY * 2f
    val left = pos.x - w * 0.5f
    val top = pos.y - h * 0.5f
    val rect = Rect(left, top, left + w, top + h)
    if (!selected && occupied.any { it.overlaps(rect.inflate(4f * density)) }) return
    occupied.add(rect.inflate(4f * density))
    if (selected) {
        val cr = CornerRadius(8f * density, 8f * density)
        drawRoundRect(Color(0x72121728), rect.topLeft, rect.size, cr)
        drawRoundRect(LunariumColors.AccentGold.copy(alpha = 0.72f), rect.topLeft, rect.size, cr, style = Stroke(1.dp.toPx()))
    }
    drawText(measured, topLeft = Offset(left + padX, top + padY))
}

private fun DrawScope.drawCraterCallout(measurer: TextMeasurer, marker: MoonMapMarker, pos: Offset, density: Float, selected: Boolean, occupied: MutableList<Rect>) {
    val measured = measurer.measure(marker.label, TextStyle(color = if (selected) LUNAR_GOLD_TEXT else LUNAR_WHITE, fontSize = if (selected) 10.5.sp else 9.5.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium))
    val padX = 6f * density; val padY = 2.5f * density
    val boxW = measured.size.width + padX * 2f; val boxH = measured.size.height + padY * 2f
    val sx0 = if (marker.nx >= 0.0) 1f else -1f
    val sy0 = if (marker.ny >= 0.0) 1f else -1f
    val dirs = arrayOf(Offset(sx0, sy0), Offset(sx0, -sy0), Offset(-sx0, sy0), Offset(-sx0, -sy0))
    var chosenRect: Rect? = null; var chosenTip = Offset.Zero; var chosenElbow = Offset.Zero; var chosenU = Offset.Zero
    for (d in dirs) {
        val u = Offset(d.x * 0.76f, d.y * 0.65f)
        val tip = pos + u * (4f * density); val elbow = tip + u * (15.5f * density)
        val left = if (d.x > 0f) elbow.x else elbow.x - boxW
        val rect = Rect(left, elbow.y - boxH * 0.5f, left + boxW, elbow.y + boxH * 0.5f)
        if (rect.left >= 6f * density && rect.right <= size.width - 6f * density && rect.top >= 6f * density && rect.bottom <= size.height - 6f * density && !occupied.any { it.overlaps(rect.inflate(3f * density)) }) {
            chosenRect = rect; chosenTip = tip; chosenElbow = elbow; chosenU = u; break
        }
    }
    if (chosenRect == null) {
        if (!selected) return
        val u = Offset(sx0 * 0.76f, sy0 * 0.65f); chosenTip = pos + u * (4f * density); chosenElbow = chosenTip + u * (15.5f * density); chosenU = u
        val left = (if (sx0 > 0f) chosenElbow.x else chosenElbow.x - boxW).coerceIn(6f * density, (size.width - boxW - 6f * density).coerceAtLeast(6f * density))
        val top = (chosenElbow.y - boxH * 0.5f).coerceIn(6f * density, (size.height - boxH - 6f * density).coerceAtLeast(6f * density))
        chosenRect = Rect(left, top, left + boxW, top + boxH)
    }
    occupied.add(chosenRect.inflate(3f * density))
    drawCircle(Color(0xBF05070D), (if (selected) 3.7f else 2.9f) * density, pos)
    drawCircle(if (selected) LunariumColors.AccentGold else LUNAR_SILVER, (if (selected) 2.8f else 2.1f) * density, pos)
    val lineColor = if (selected) LunariumColors.AccentGold else LUNAR_SILVER.copy(alpha = 0.78f)
    val stroke = (if (selected) 1.25f else 0.95f) * density
    drawLine(lineColor, chosenTip, chosenElbow, stroke)
    val perp = Offset(-chosenU.y, chosenU.x)
    drawLine(lineColor, chosenTip, chosenTip + chosenU * (4.2f * density) + perp * (2.3f * density), stroke)
    drawLine(lineColor, chosenTip, chosenTip + chosenU * (4.2f * density) - perp * (2.3f * density), stroke)
    val cr = CornerRadius(6f * density, 6f * density)
    drawRoundRect(Color(0x72121728), chosenRect.topLeft, chosenRect.size, cr)
    drawRoundRect(if (selected) LunariumColors.AccentGold.copy(alpha = 0.72f) else TELESCOPE_HAIRLINE_BORDER, chosenRect.topLeft, chosenRect.size, cr, style = Stroke((if (selected) 0.9f else 0.65f) * density))
    drawText(measured, topLeft = Offset(chosenRect.left + padX, chosenRect.top + padY))
}
