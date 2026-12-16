package app.lunarium.ui.components

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import app.lunarium.domain.astronomy.LunarLibrationAndBinocularsMath
import app.lunarium.domain.astronomy.MoonLighting
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.haptics.SuppressSkyAmbientHaptics
import app.lunarium.ui.i18n.*
import app.lunarium.ui.moon.MoonTextureCache
import app.lunarium.ui.sky.isSystemReducedMotion
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.*
import java.util.Locale
import kotlin.math.*

private const val DANCE_FRAME_COUNT = 60
private const val DANCE_TEX_PX = 256
private const val LOOP_DURATION_MS = 5500L
private const val CROSSFADE_START = 0.88f
private const val DEG_TO_RAD = PI / 180.0

private enum class DanceLandmark { PERIGEE, FULL, APOGEE, NEW }

private fun landmarkTitle(landmark: DanceLandmark, isRu: Boolean): String = when (landmark) {
    DanceLandmark.PERIGEE -> if (isRu) "Перигей" else "Perigee"
    DanceLandmark.FULL -> if (isRu) "Полнолуние" else "Full Moon"
    DanceLandmark.APOGEE -> if (isRu) "Апогей" else "Apogee"
    DanceLandmark.NEW -> if (isRu) "Новолуние" else "New Moon"
}

private fun crossedFrame(idx: Int, prev: Int, next: Int): Boolean =
    if (next > prev) idx in (prev + 1)..next else idx > prev || idx <= next

@Composable fun MoonDanceDialog(anchorEpochMillis: Long, strings: LunariumStrings, onDismiss: () -> Unit) = MoonDanceDialog(anchorEpochMillis, strings.lang, onDismiss)

@Composable
fun MoonDanceDialog(anchorEpochMillis: Long, lang: AppLanguage, onDismiss: () -> Unit) {
    val context = LocalContext.current
    SuppressSkyAmbientHaptics()
    BackHandler(onBack = onDismiss)
    val view = LocalView.current
    val density = LocalDensity.current.density
    val reducedMotion = remember(context) { isSystemReducedMotion(context) }
    val copy = remember(lang) { exploreCopyFor(lang) }

    val frames = remember(anchorEpochMillis) { LunarLibrationAndBinocularsMath.generateMoonDanceFrames(anchorEpochMillis, frameCount = DANCE_FRAME_COUNT) }
    val brightShift = remember(frames) { frames.indices.maxByOrNull { frames[it].illum } ?: 0 }
    val orderedFrames = remember(frames, brightShift) { List(frames.size) { idx -> frames[(brightShift + idx) % frames.size] } }
    val perigeeIndex = remember(orderedFrames) { orderedFrames.indices.maxByOrNull { orderedFrames[it].scaleFactor } ?: 0 }
    val fullIndex = remember(orderedFrames) { orderedFrames.indices.maxByOrNull { orderedFrames[it].illum } ?: 0 }
    val apogeeIndex = remember(orderedFrames) { orderedFrames.indices.minByOrNull { orderedFrames[it].scaleFactor } ?: 0 }
    val newIndex = remember(orderedFrames) { orderedFrames.indices.minByOrNull { orderedFrames[it].illum } ?: 0 }

    val anchorBitmap = remember(orderedFrames) {
        val f0 = orderedFrames.first()
        MoonTextureCache.renderMoonImageBitmap(context, DANCE_TEX_PX, f0.phase, f0.illum, subsolarLatDeg = 0.0)
    }
    val renderedFrames by produceState<List<ImageBitmap>?>(null, orderedFrames) {
        value = withContext(Dispatchers.Default) {
            val work = IntArray(DANCE_TEX_PX * DANCE_TEX_PX)
            orderedFrames.map { f -> MoonTextureCache.renderMoonImageBitmap(context, DANCE_TEX_PX, f.phase, f.illum, subsolarLatDeg = 0.0, outPixels = work) }
        }
    }

    val bitmaps = renderedFrames.orEmpty()
    var isPlaying by remember(reducedMotion) { mutableStateOf(!reducedMotion) }
    var showHelp by remember { mutableStateOf(false) }
    var loopProgress by remember(anchorEpochMillis) { mutableFloatStateOf(0f) }
    var activeLandmark by remember { mutableStateOf<DanceLandmark?>(null) }
    var landmarkSeq by remember { mutableIntStateOf(0) }
    val whisperAlpha = remember { Animatable(0f) }

    LaunchedEffect(landmarkSeq) {
        if (landmarkSeq <= 0) return@LaunchedEffect
        whisperAlpha.snapTo(1f); delay(520L); whisperAlpha.animateTo(0f, tween(520))
    }

    LaunchedEffect(isPlaying, bitmaps.size) {
        if (!isPlaying || bitmaps.isEmpty()) return@LaunchedEffect
        val frameCount = bitmaps.size
        val startMs = SystemClock.uptimeMillis()
        val seedOffsetMs = (loopProgress.coerceIn(0f, 1f) * LOOP_DURATION_MS).toLong()
        var prevFrame = (loopProgress * frameCount).toInt().coerceIn(0, frameCount - 1)
        while (isActive) {
            withFrameNanos {
                val elapsedMs = (SystemClock.uptimeMillis() - startMs).coerceAtLeast(0L) + seedOffsetMs
                val frac = (elapsedMs % LOOP_DURATION_MS) / LOOP_DURATION_MS.toFloat()
                loopProgress = frac
                val next = (frac * frameCount).toInt().coerceIn(0, frameCount - 1)
                if (next != prevFrame) {
                    var triggered: DanceLandmark? = null
                    if (crossedFrame(perigeeIndex, prevFrame, next)) { LunariumHaptics.pulsePerigeeBreath(view); triggered = DanceLandmark.PERIGEE }
                    if (crossedFrame(fullIndex, prevFrame, next)) { LunariumHaptics.accentMilestone(view); triggered = triggered ?: DanceLandmark.FULL }
                    if (crossedFrame(apogeeIndex, prevFrame, next)) { LunariumHaptics.tickLensDetent(view); triggered = triggered ?: DanceLandmark.APOGEE }
                    if (crossedFrame(newIndex, prevFrame, next)) { LunariumHaptics.tickSoftTap(view); triggered = triggered ?: DanceLandmark.NEW }
                    if (triggered != null) { activeLandmark = triggered; landmarkSeq++ }
                    prevFrame = next
                }
            }
        }
    }

    val frameIndex = (loopProgress * DANCE_FRAME_COUNT).toInt().coerceIn(0, DANCE_FRAME_COUNT - 1)
    val blend = if (isPlaying && bitmaps.isNotEmpty() && loopProgress >= CROSSFADE_START) {
        val t = ((loopProgress - CROSSFADE_START) / (1f - CROSSFADE_START)).coerceIn(0f, 1f); t * t * (3f - 2f * t)
    } else 0f
    val frame = orderedFrames[frameIndex]; val frame0 = orderedFrames.first()
    val frameBmp = bitmaps.getOrNull(frameIndex) ?: anchorBitmap
    val startBmp = bitmaps.firstOrNull() ?: anchorBitmap
    val curScale = (frame.scaleFactor + (frame0.scaleFactor - frame.scaleFactor) * blend).toFloat()
    val curLibLon = frame.librationLonDeg + (frame0.librationLonDeg - frame.librationLonDeg) * blend
    val curLibLat = frame.librationLatDeg + (frame0.librationLatDeg - frame.librationLatDeg) * blend
    val curAxis = frame.axisAngleDeg + (frame0.axisAngleDeg - frame.axisAngleDeg) * blend
    val curIllum = frame.illum + (frame0.illum - frame.illum) * blend
    val shiftMaxPx = 6f * density

    Box(Modifier.fillMaxSize().background(Color(0xFF05070D)).pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } }) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(modifier = Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) {
                    Text(copy.danceTitle, color = LunariumColors.Text, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(copy.danceSubtitle, color = LunariumColors.AccentSilver, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(34.dp).clip(CircleShape)
                            .background(if (showHelp) LunariumColors.AccentGold.copy(alpha = 0.16f) else LunariumColors.SurfaceGlass)
                            .border(1.dp, if (showHelp) LunariumColors.AccentGold else LunariumColors.AccentSilver.copy(alpha = 0.55f), CircleShape)
                            .clickable(role = Role.Button) { LunariumHaptics.tickSoftTap(view); showHelp = !showHelp },
                        contentAlignment = Alignment.Center,
                    ) { Text("?", color = if (showHelp) LunariumColors.AccentGold else LunariumColors.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
                    Box(
                        modifier = Modifier.size(34.dp).clip(CircleShape).background(LunariumColors.SurfaceGlass)
                            .border(1.dp, LunariumColors.Border, CircleShape).clickable(role = Role.Button, onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) { Text("✕", color = LunariumColors.Text, fontSize = 14.sp) }
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxWidth().weight(1f)) {
                val diskSize = min(maxWidth, maxHeight) * 0.68f
                val moonBoxSize = diskSize * 1.14f
                val topPad = ((maxHeight - moonBoxSize) * 0.20f).coerceAtLeast(0.dp)
                Box(modifier = Modifier.align(Alignment.TopCenter).padding(top = topPad).size(moonBoxSize), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val refRadius = (diskSize.toPx() * 0.5f) * MoonLighting.DISK_RADIUS_RATIO.toFloat()
                        drawCircle(LunariumColors.AccentSilver.copy(alpha = 0.28f), refRadius, style = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))))
                    }
                    Canvas(
                        modifier = Modifier.size(diskSize).graphicsLayer {
                            compositingStrategy = CompositingStrategy.Offscreen; scaleX = curScale; scaleY = curScale
                            translationX = ((curLibLon / 8.0) * shiftMaxPx).toFloat(); translationY = ((-curLibLat / 8.0) * shiftMaxPx).toFloat()
                        },
                    ) {
                        val dst = IntSize(size.width.roundToInt(), size.height.roundToInt())
                        drawImage(frameBmp, dstSize = dst, alpha = 1f - blend, filterQuality = FilterQuality.High)
                        if (blend > 0.001f) drawImage(startBmp, dstSize = dst, alpha = blend, blendMode = BlendMode.Plus, filterQuality = FilterQuality.High)
                    }
                }

                Row(modifier = Modifier.align(Alignment.BottomStart).padding(start = 6.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Canvas(Modifier.size(84.dp)) { draw3DLibrationGlobe(curLibLon, curLibLat, curAxis, curScale) }
                    val lm = activeLandmark
                    if (lm != null && whisperAlpha.value > 0.01f) {
                        Text(
                            text = landmarkTitle(lm, copy.isRu), color = LunariumColors.AccentGold, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.graphicsLayer { alpha = whisperAlpha.value }.clip(CircleShape).background(Color(0xCC11131B))
                                .border(1.dp, LunariumColors.AccentGold.copy(alpha = 0.55f), CircleShape).padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = showHelp, enter = fadeIn(tween(180)) + expandVertically(tween(200)), exit = fadeOut(tween(160)) + shrinkVertically(tween(180)),
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 8.dp),
                ) {
                    Surface(color = Color(0xE0101219), shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, LunariumColors.AccentGold.copy(alpha = 0.45f)), modifier = Modifier.fillMaxWidth().clickable { showHelp = false }) {
                        Text(copy.danceExplainer, color = LunariumColors.Text, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.padding(12.dp))
                    }
                }
            }

            Surface(color = Color(0x6B121318), shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, LunariumColors.Border), modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DanceTelemetryCell(formatNaturalDay(frame.epochMillis, lang), formatPercent(curIllum), Modifier.weight(1f))
                        DanceTelemetryCell(copy.librationLabel, String.format(Locale.US, "l %+.1f° · b %+.1f°", curLibLon, curLibLat), Modifier.weight(1.45f))
                        DanceTelemetryCell(copy.sizeLabel, String.format(Locale.US, "%+.1f%%", (curScale - 1f) * 100f), Modifier.weight(0.75f))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = if (isPlaying) copy.pauseLabel else copy.playLabel, color = LunariumColors.AccentGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clip(CircleShape).background(LunariumColors.AccentGold.copy(alpha = 0.14f))
                                .border(1.dp, LunariumColors.AccentGold.copy(alpha = 0.45f), CircleShape)
                                .clickable(role = Role.Button) { LunariumHaptics.tickSoftTap(view); isPlaying = !isPlaying }
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                        )
                        Slider(
                            value = frameIndex.toFloat(),
                            onValueChange = { v -> isPlaying = false; loopProgress = v.roundToInt().coerceIn(0, DANCE_FRAME_COUNT - 1) / DANCE_FRAME_COUNT.toFloat() },
                            valueRange = 0f..(DANCE_FRAME_COUNT - 1).toFloat(),
                            colors = SliderDefaults.colors(thumbColor = LunariumColors.AccentGold, activeTrackColor = LunariumColors.AccentGold, inactiveTrackColor = LunariumColors.Border),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.draw3DLibrationGlobe(libLonDeg: Double, libLatDeg: Double, axisDeg: Double, scaleFactor: Float) {
    val r = size.minDimension * 0.37f
    val rotLon = libLonDeg * 2.5 * DEG_TO_RAD; val rotLat = libLatDeg * 2.5 * DEG_TO_RAD; val tilt = (axisDeg * 0.35) * DEG_TO_RAD
    val cosLon = cos(rotLon); val sinLon = sin(rotLon); val cosLat = cos(rotLat); val sinLat = sin(rotLat); val cosTilt = cos(tilt); val sinTilt = sin(tilt)

    fun proj(latDeg: Double, lonDeg: Double): Triple<Float, Float, Float> {
        val la = latDeg * DEG_TO_RAD; val lo = lonDeg * DEG_TO_RAD
        val x0 = cos(la) * sin(lo); val y0 = sin(la); val z0 = cos(la) * cos(lo)
        val x1 = x0 * cosLon + z0 * sinLon; val z1 = -x0 * sinLon + z0 * cosLon
        val y2 = y0 * cosLat - z1 * sinLat; val z2 = y0 * sinLat + z1 * cosLat
        val x3 = x1 * cosTilt + y2 * sinTilt; val y3 = -x1 * sinTilt + y2 * cosTilt
        return Triple(center.x + (x3 * r).toFloat(), center.y - (y3 * r).toFloat(), z2.toFloat())
    }

    val breathR = (r * (1.13f + (scaleFactor - 1f) * 1.4f)).coerceIn(r * 1.04f, size.minDimension * 0.48f)
    drawCircle(LunariumColors.AccentSilver.copy(alpha = 0.22f), r * 1.13f, style = Stroke(0.8.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f))))
    drawCircle(LunariumColors.AccentGold.copy(alpha = 0.48f), breathR, style = Stroke(1.1.dp.toPx()))
    drawCircle(Brush.radialGradient(listOf(Color(0x8027314A), Color(0xCC0A0D15)), Offset(center.x - r * 0.3f, center.y - r * 0.3f), r * 1.35f), r)
    drawCircle(LunariumColors.AccentSilver.copy(alpha = 0.45f), r, style = Stroke(1.dp.toPx()))

    fun drawCurve(pts: List<Triple<Float, Float, Float>>, isMain: Boolean) {
        val frontColor = LunariumColors.AccentSilver.copy(alpha = if (isMain) 0.48f else 0.28f)
        val backColor = LunariumColors.AccentSilver.copy(alpha = if (isMain) 0.14f else 0.08f)
        val w = (if (isMain) 1.0f else 0.7f).dp.toPx()
        for (i in 0 until pts.size - 1) {
            val a = pts[i]; val b = pts[i + 1]
            drawLine(if (a.third + b.third >= 0f) frontColor else backColor, Offset(a.first, a.second), Offset(b.first, b.second), w)
        }
    }

    for (lon in intArrayOf(-60, -30, 0, 30, 60)) drawCurve((-90..90 step 10).map { lat -> proj(lat.toDouble(), lon.toDouble()) }, lon == 0)
    for (lat in intArrayOf(-60, -30, 0, 30, 60)) drawCurve((-180..180 step 12).map { lon -> proj(lat.toDouble(), lon.toDouble()) }, lat == 0)

    val np = proj(90.0, 0.0); val sp = proj(-90.0, 0.0)
    val axDx = (np.first - sp.first) * 0.14f; val axDy = (np.second - sp.second) * 0.14f
    drawLine(LunariumColors.AccentSilver.copy(alpha = 0.42f), Offset(sp.first - axDx, sp.second - axDy), Offset(np.first + axDx, np.second + axDy), 0.9.dp.toPx())

    val dot = proj(0.0, 0.0); val dotPt = Offset(dot.first, dot.second)
    drawCircle(Brush.radialGradient(listOf(LunariumColors.AccentGold.copy(alpha = 0.78f), Color.Transparent), dotPt, 10.dp.toPx()), 10.dp.toPx(), dotPt)
    drawCircle(Color(0xFFFFF5DC), 2.8.dp.toPx(), dotPt)
}

@Composable
private fun DanceTelemetryCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(label, color = LunariumColors.Muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, color = LunariumColors.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
