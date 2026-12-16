package app.lunarium.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import app.lunarium.domain.astronomy.LunarLibrationAndBinocularsMath
import app.lunarium.domain.astronomy.MoonLighting
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.*
import app.lunarium.ui.moon.MoonTextureCache
import app.lunarium.ui.sky.isSystemReducedMotion
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.*
import kotlin.math.*

private const val DANCE_FRAME_COUNT = 60
private const val DANCE_TEX_PX = 256
private const val LOOP_DURATION_MS = 5500L

private fun formatSignedInt(value: Int, suffix: String): String = when {
    value > 0 -> "+$value$suffix"
    value < 0 -> "$value$suffix"
    else -> "0$suffix"
}

private fun crossedFrame(idx: Int, prev: Int, next: Int): Boolean =
    if (next > prev) idx in (prev + 1)..next else idx > prev || idx <= next

@Composable fun MoonDanceDialog(anchorEpochMillis: Long, strings: LunariumStrings, onDismiss: () -> Unit) = MoonDanceDialog(anchorEpochMillis, strings.lang, onDismiss)

private data class UpperDanceStar(val xFrac: Float, val yFrac: Float, val rDp: Float, val alpha: Float, val warm: Boolean)

private fun buildUpperDanceStars(count: Int = 54): List<UpperDanceStar> {
    var seed = 0x4D4F4F4EL
    fun nextFloat(): Float {
        seed = seed * 6364136223846793005L + 1442695040888963407L
        return ((seed ushr 40).toInt() and 0xFFFFFF) / 16777215f
    }
    return List(count) { idx ->
        UpperDanceStar(0.03f + nextFloat() * 0.94f, 0.02f + nextFloat() * 0.58f, 0.55f + nextFloat() * 0.85f, 0.16f + nextFloat() * 0.36f, idx % 4 == 0)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoonDanceDialog(anchorEpochMillis: Long, lang: AppLanguage, onDismiss: () -> Unit) {
    val context = LocalContext.current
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

    LaunchedEffect(isPlaying, bitmaps.size) {
        if (!isPlaying || bitmaps.isEmpty()) return@LaunchedEffect
        val frameCount = bitmaps.size
        var startNanos = 0L
        val loopDurationNs = LOOP_DURATION_MS * 1_000_000L
        val seedOffsetNs = (loopProgress.coerceIn(0f, 1f) * loopDurationNs).toLong()
        var prevFrame = (loopProgress * frameCount).toInt().coerceIn(0, frameCount - 1)
        while (isActive) {
            withFrameNanos { frameNanos ->
                if (startNanos == 0L) startNanos = frameNanos
                val elapsedNs = (frameNanos - startNanos).coerceAtLeast(0L) + seedOffsetNs
                val frac = (elapsedNs % loopDurationNs) / loopDurationNs.toFloat()
                loopProgress = frac
                val next = (frac * frameCount).toInt().coerceIn(0, frameCount - 1)
                if (next != prevFrame) {
                    if (crossedFrame(perigeeIndex, prevFrame, next)) LunariumHaptics.pulsePerigeeBreath(view)
                    if (crossedFrame(fullIndex, prevFrame, next)) LunariumHaptics.accentMilestone(view)
                    if (crossedFrame(apogeeIndex, prevFrame, next)) LunariumHaptics.tickLensDetent(view)
                    if (crossedFrame(newIndex, prevFrame, next)) LunariumHaptics.tickSoftTap(view)
                    prevFrame = next
                }
            }
        }
    }

    val scaled = loopProgress * DANCE_FRAME_COUNT
    val frameIndex = scaled.toInt().coerceIn(0, DANCE_FRAME_COUNT - 1)
    val nextFrameIndex = (frameIndex + 1) % DANCE_FRAME_COUNT
    val subFrac = (scaled - frameIndex).coerceIn(0f, 1f)
    val frame = orderedFrames[frameIndex]; val nextFrame = orderedFrames[nextFrameIndex]
    val frameBmp = bitmaps.getOrNull(frameIndex) ?: anchorBitmap
    val nextFrameBmp = bitmaps.getOrNull(nextFrameIndex) ?: anchorBitmap
    val curScale = (frame.scaleFactor + (nextFrame.scaleFactor - frame.scaleFactor) * subFrac).toFloat()
    val curLibLon = frame.librationLonDeg + (nextFrame.librationLonDeg - frame.librationLonDeg) * subFrac
    val curLibLat = frame.librationLatDeg + (nextFrame.librationLatDeg - frame.librationLatDeg) * subFrac
    val curIllum = frame.illum + (nextFrame.illum - frame.illum) * subFrac
    val curPhase = LunariumOrreryMath.lerpPhase(frame.phase, nextFrame.phase, subFrac.toDouble())
    val perigeePhase = remember(orderedFrames, perigeeIndex) { orderedFrames[perigeeIndex].phase }
    val shiftMaxPx = 6f * density

    val upperStars = remember { buildUpperDanceStars(54) }
    val cosmosBrush = remember {
        Brush.verticalGradient(
            0.0f to Color(0xFF05070D),
            0.40f to Color(0xFF05070D),
            0.66f to Color(0xFF080D1B),
            0.88f to Color(0xFF060912),
            1.0f to Color(0xFF05070D),
        )
    }

    Box(Modifier.fillMaxSize().background(cosmosBrush).pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } }) {
        Canvas(Modifier.fillMaxSize()) {
            val moonCx = size.width * 0.5f
            val moonCy = size.height * 0.30f
            val clearR = min(size.width, size.height) * 0.25f
            for (s in upperStars) {
                val pos = Offset(s.xFrac * size.width, s.yFrac * size.height)
                val dist = hypot(pos.x - moonCx, pos.y - moonCy)
                val rimFade = ((dist - clearR * 0.75f) / (clearR * 0.70f)).coerceIn(0.18f, 1f)
                val bottomFade = ((0.60f - s.yFrac) / 0.16f).coerceIn(0f, 1f)
                val c = if (s.warm) Color(0xFFFFE7C2) else Color(0xFFD8E4FF)
                drawCircle(c.copy(alpha = (s.alpha * rimFade * bottomFade).coerceIn(0f, 0.52f)), s.rDp.dp.toPx(), pos)
            }
        }
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) {
                    Text(copy.danceTitle, color = LunariumColors.Text, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(copy.danceSubtitle, color = LunariumColors.AccentSilver, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    LunariumGoldTextCircleButton(
                        label = "?",
                        contentDescription = if (copy.isRu) "Справка" else "Help",
                        onClick = { showHelp = !showHelp },
                        fontSizeSp = 15f,
                        borderColor = if (showHelp) LunariumColors.AccentGold else LunariumNavTokens.GoldBorder,
                        fillColor = if (showHelp) LunariumColors.AccentGold.copy(alpha = 0.16f) else LunariumNavTokens.DarkCircleFill,
                    )
                    LunariumGoldCloseButton(
                        onClick = onDismiss,
                        contentDescription = if (copy.isRu) "Закрыть" else "Close",
                    )
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxWidth().weight(1f)) {
                val orreryHeight = (maxHeight * 0.58f)
                    .coerceIn(216.dp, 292.dp)
                    .coerceAtMost((maxHeight - 132.dp).coerceAtLeast(140.dp))
                val topTierHeight = (maxHeight - orreryHeight - 4.dp).coerceAtLeast(116.dp)
                val diskSize = min((maxWidth - 36.dp) * 0.78f, topTierHeight * 0.84f)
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
                                drawImage(frameBmp, dstSize = dst, alpha = 1f - subFrac, filterQuality = FilterQuality.High)
                                if (subFrac > 0.001f) drawImage(nextFrameBmp, dstSize = dst, alpha = subFrac, blendMode = BlendMode.Plus, filterQuality = FilterQuality.High)
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    LunariumOrreryCard(
                        phase = curPhase,
                        perigeePhase = perigeePhase,
                        scaleFactor = curScale,
                        reducedMotion = reducedMotion,
                        isRu = copy.isRu,
                        modifier = Modifier.fillMaxWidth().height(orreryHeight),
                    )
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = showHelp, enter = fadeIn(tween(180)) + expandVertically(tween(200)), exit = fadeOut(tween(160)) + shrinkVertically(tween(180)),
                    modifier = Modifier.align(Alignment.TopCenter).padding(horizontal = 18.dp, vertical = 8.dp),
                ) {
                    Surface(color = Color(0xE0101219), shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, LunariumColors.AccentGold.copy(alpha = 0.45f)), modifier = Modifier.fillMaxWidth().clickable { showHelp = false }) {
                        Text(copy.danceExplainer, color = LunariumColors.Text, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.padding(12.dp))
                    }
                }
            }

            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Surface(
                    color = Color(0x34101524),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(0.5.dp, LunariumColors.AccentSilver.copy(alpha = 0.18f)),
                    modifier = Modifier.fillMaxWidth(0.94f).padding(bottom = 6.dp),
                ) {
                    Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        val libValue = "${formatSignedInt(curLibLon.roundToInt(), "°")} · ${formatSignedInt(curLibLat.roundToInt(), "°")}"
                        val scaleValue = formatSignedInt(((curScale - 1f) * 100f).roundToInt(), "%")
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            DanceTelemetryCell(formatNaturalDay(frame.epochMillis, lang), formatPercent(curIllum), Modifier.weight(1.0f, fill = false))
                            DanceTelemetryCell(copy.librationLabel, libValue, Modifier.weight(1.45f, fill = false))
                            DanceTelemetryCell(copy.sizeLabel, scaleValue, Modifier.weight(0.95f, fill = false))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            LunariumGoldCircleButton(
                                onClick = { isPlaying = !isPlaying },
                                contentDescription = if (isPlaying) copy.pauseLabel else copy.playLabel,
                                modifier = Modifier.size(22.dp),
                            ) {
                                Canvas(Modifier.size(9.dp)) {
                                    if (isPlaying) {
                                        val barW = size.width * 0.24f
                                        val barH = size.height * 0.74f
                                        val top = (size.height - barH) * 0.5f
                                        val gap = size.width * 0.22f
                                        val leftX = (size.width - barW * 2f - gap) * 0.5f
                                        drawRoundRect(LunariumNavTokens.GoldTint, Offset(leftX, top), Size(barW, barH), CornerRadius(barW * 0.35f))
                                        drawRoundRect(LunariumNavTokens.GoldTint, Offset(leftX + barW + gap, top), Size(barW, barH), CornerRadius(barW * 0.35f))
                                    } else {
                                        val path = Path().apply {
                                            moveTo(size.width * 0.24f, size.height * 0.14f)
                                            lineTo(size.width * 0.86f, size.height * 0.5f)
                                            lineTo(size.width * 0.24f, size.height * 0.86f)
                                            close()
                                        }
                                        drawPath(path, LunariumNavTokens.GoldTint)
                                    }
                                }
                            }
                            CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 20.dp) {
                                Slider(
                                    value = frameIndex.toFloat(),
                                    onValueChange = { v -> isPlaying = false; loopProgress = v.roundToInt().coerceIn(0, DANCE_FRAME_COUNT - 1) / DANCE_FRAME_COUNT.toFloat() },
                                    valueRange = 0f..(DANCE_FRAME_COUNT - 1).toFloat(),
                                    thumb = {
                                        Box(Modifier.size(7.dp).clip(CircleShape).background(Color.White))
                                    },
                                    track = { sliderState ->
                                        val span = (sliderState.valueRange.endInclusive - sliderState.valueRange.start).coerceAtLeast(1f)
                                        val frac = ((sliderState.value - sliderState.valueRange.start) / span).coerceIn(0f, 1f)
                                        Canvas(Modifier.fillMaxWidth().height(8.dp)) {
                                            val cy = size.height * 0.5f
                                            val stroke = 1.4.dp.toPx()
                                            drawLine(Color.White.copy(alpha = 0.22f), Offset(0f, cy), Offset(size.width, cy), stroke, StrokeCap.Round)
                                            drawLine(Color.White.copy(alpha = 0.90f), Offset(0f, cy), Offset(size.width * frac, cy), stroke, StrokeCap.Round)
                                        }
                                    },
                                    modifier = Modifier.weight(1f).height(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DanceTelemetryCell(label: String, value: String, modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = LunariumColors.Muted.copy(alpha = 0.84f), fontSize = 9.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        Text(value, color = LunariumColors.Text.copy(alpha = 0.80f), fontSize = 10.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
    }
}
