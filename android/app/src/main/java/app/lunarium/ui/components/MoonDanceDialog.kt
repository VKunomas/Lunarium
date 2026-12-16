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

private enum class DanceLandmark { PERIGEE, FULL, APOGEE, NEW }

private fun landmarkTitle(landmark: DanceLandmark, isRu: Boolean): String = when (landmark) {
    DanceLandmark.PERIGEE -> if (isRu) "Перигей" else "Perigee"
    DanceLandmark.FULL -> if (isRu) "Полнолуние" else "Full Moon"
    DanceLandmark.APOGEE -> if (isRu) "Апогей" else "Apogee"
    DanceLandmark.NEW -> if (isRu) "Новолуние" else "New Moon"
}

private fun crossedFrame(idx: Int, prev: Int, next: Int): Boolean =
    if (next > prev) idx in (prev + 1)..next else idx > prev || idx <= next

private fun circularFrameDist(a: Int, b: Int, count: Int): Int {
    val d = abs(a - b)
    return min(d, count - d)
}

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

    val scaled = loopProgress * DANCE_FRAME_COUNT
    val frameIndex = scaled.toInt().coerceIn(0, DANCE_FRAME_COUNT - 1)
    val nextFrameIndex = (frameIndex + 1) % DANCE_FRAME_COUNT
    val subFrac = (scaled - frameIndex).coerceIn(0f, 1f)
    val blend = if (isPlaying && bitmaps.isNotEmpty() && loopProgress >= CROSSFADE_START) {
        val t = ((loopProgress - CROSSFADE_START) / (1f - CROSSFADE_START)).coerceIn(0f, 1f); t * t * (3f - 2f * t)
    } else 0f
    val frame = orderedFrames[frameIndex]; val nextFrame = orderedFrames[nextFrameIndex]; val frame0 = orderedFrames.first()
    val frameBmp = bitmaps.getOrNull(frameIndex) ?: anchorBitmap
    val startBmp = bitmaps.firstOrNull() ?: anchorBitmap
    val stepScale = frame.scaleFactor + (nextFrame.scaleFactor - frame.scaleFactor) * subFrac
    val stepLibLon = frame.librationLonDeg + (nextFrame.librationLonDeg - frame.librationLonDeg) * subFrac
    val stepLibLat = frame.librationLatDeg + (nextFrame.librationLatDeg - frame.librationLatDeg) * subFrac
    val stepIllum = frame.illum + (nextFrame.illum - frame.illum) * subFrac
    val stepPhase = LunariumOrreryMath.lerpPhase(frame.phase, nextFrame.phase, subFrac.toDouble())
    val curScale = (stepScale + (frame0.scaleFactor - stepScale) * blend).toFloat()
    val curLibLon = stepLibLon + (frame0.librationLonDeg - stepLibLon) * blend
    val curLibLat = stepLibLat + (frame0.librationLatDeg - stepLibLat) * blend
    val curIllum = stepIllum + (frame0.illum - stepIllum) * blend
    val curPhase = LunariumOrreryMath.lerpPhase(stepPhase, frame0.phase, blend.toDouble())
    val perigeePhase = remember(orderedFrames, perigeeIndex) { orderedFrames[perigeeIndex].phase }
    val scrubLandmark = when {
        isPlaying -> null
        circularFrameDist(frameIndex, perigeeIndex, DANCE_FRAME_COUNT) <= 1 -> DanceLandmark.PERIGEE
        circularFrameDist(frameIndex, fullIndex, DANCE_FRAME_COUNT) <= 1 -> DanceLandmark.FULL
        circularFrameDist(frameIndex, apogeeIndex, DANCE_FRAME_COUNT) <= 1 -> DanceLandmark.APOGEE
        circularFrameDist(frameIndex, newIndex, DANCE_FRAME_COUNT) <= 1 -> DanceLandmark.NEW
        else -> null
    }
    val shownLandmark = if (isPlaying) activeLandmark else scrubLandmark
    val shownLandmarkAlpha = if (isPlaying) whisperAlpha.value else if (scrubLandmark != null) 0.9f else 0f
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
                    GlassCloseCircleButton(
                        onClick = onDismiss,
                        contentDescription = if (copy.isRu) "Закрыть" else "Close",
                    )
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxWidth().weight(1f)) {
                val orreryHeight = (maxHeight * 0.45f)
                    .coerceIn(148.dp, 184.dp)
                    .coerceAtMost((maxHeight - 128.dp).coerceAtLeast(116.dp))
                val topTierHeight = (maxHeight - orreryHeight - 8.dp).coerceAtLeast(116.dp)
                val diskSize = min(maxWidth * 0.78f, topTierHeight * 0.84f)
                val moonBoxSize = diskSize * 1.14f

                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(modifier = Modifier.fillMaxWidth().height(topTierHeight), contentAlignment = Alignment.Center) {
                        Box(modifier = Modifier.size(moonBoxSize), contentAlignment = Alignment.Center) {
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
                    }
                    Spacer(Modifier.height(8.dp))
                    LunariumOrreryCard(
                        phase = curPhase,
                        perigeePhase = perigeePhase,
                        scaleFactor = curScale,
                        reducedMotion = reducedMotion,
                        isRu = copy.isRu,
                        activeLandmarkLabel = shownLandmark?.let { landmarkTitle(it, copy.isRu) },
                        landmarkAlpha = shownLandmarkAlpha,
                        modifier = Modifier.fillMaxWidth().height(orreryHeight),
                    )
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

@Composable
private fun DanceTelemetryCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(label, color = LunariumColors.Muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, color = LunariumColors.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
