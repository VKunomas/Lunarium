package app.lunarium.ui.components

import android.content.Context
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
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import app.lunarium.domain.astronomy.MoonLighting
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.*
import app.lunarium.ui.moon.MoonTextureCache
import app.lunarium.ui.sky.isSystemReducedMotion
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.*

private const val DANCE_FRAME_COUNT = 60
private const val DANCE_TEX_PX = 256
private const val LOOP_DURATION_MS = 8000L
private const val HALF_SPEED_DURATION_MS = 14000L

private fun formatSignedTenths(value: Double, suffix: String): String {
    val tenths = (value * 10.0).roundToInt()
    val sign = if (tenths < 0) "-" else "+"
    val absTenths = abs(tenths)
    return "$sign${absTenths / 10}.${absTenths % 10}$suffix"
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
    val prefs = remember(context) { context.getSharedPreferences("lunarium_prefs", Context.MODE_PRIVATE) }
    var seenTidalLockHint by remember { mutableStateOf(AmbientCuePrefs.isSeen(prefs, AmbientCueId.TIDAL_LOCK)) }
    val copy = remember(lang) { exploreCopyFor(lang) }
    val polish = remember(lang) { polishCopyFor(lang) }

    val orderedFrames = remember(anchorEpochMillis) { LunariumOrreryMath.periodicDanceFrames(anchorEpochMillis, frameCount = DANCE_FRAME_COUNT) }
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
    var isHalfSpeed by remember { mutableStateOf(false) }
    var showHelp by remember { mutableStateOf(false) }
    var loopProgress by remember(anchorEpochMillis) { mutableFloatStateOf(0f) }
    val loopDurationMs = if (isHalfSpeed) HALF_SPEED_DURATION_MS else LOOP_DURATION_MS

    LaunchedEffect(isPlaying, loopDurationMs, bitmaps.size) {
        if (!isPlaying || bitmaps.isEmpty()) return@LaunchedEffect
        var startNanos = 0L
        val loopDurationNs = loopDurationMs * 1_000_000L
        val seedOffsetNs = (loopProgress.coerceIn(0f, 1f) * loopDurationNs).toLong()
        while (isActive) {
            withFrameNanos { frameNanos ->
                if (startNanos == 0L) startNanos = frameNanos
                val elapsedNs = (frameNanos - startNanos).coerceAtLeast(0L) + seedOffsetNs
                loopProgress = (elapsedNs % loopDurationNs) / loopDurationNs.toFloat()
            }
        }
    }
    LaunchedEffect(isPlaying, orderedFrames) {
        if (!isPlaying) return@LaunchedEffect
        var prevFrame = (loopProgress * DANCE_FRAME_COUNT).toInt().coerceIn(0, DANCE_FRAME_COUNT - 1)
        snapshotFlow { (loopProgress * DANCE_FRAME_COUNT).toInt().coerceIn(0, DANCE_FRAME_COUNT - 1) }
            .distinctUntilChanged()
            .collect { next ->
                if (next != prevFrame) {
                    if (crossedFrame(perigeeIndex, prevFrame, next)) LunariumHaptics.pulsePerigeeBreath(view)
                    if (crossedFrame(fullIndex, prevFrame, next)) LunariumHaptics.accentMilestone(view)
                    if (crossedFrame(apogeeIndex, prevFrame, next)) LunariumHaptics.tickLensDetent(view)
                    if (crossedFrame(newIndex, prevFrame, next)) LunariumHaptics.tickSoftTap(view)
                    prevFrame = next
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
                val orreryHeight = (maxHeight * 0.60f)
                    .coerceIn(228.dp, 304.dp)
                    .coerceAtMost((maxHeight - 128.dp).coerceAtLeast(148.dp))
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
                        seenTidalLockHint = seenTidalLockHint,
                        onMarkTidalLockHintSeen = {
                            if (!seenTidalLockHint) {
                                seenTidalLockHint = true
                                AmbientCuePrefs.markSeen(prefs, AmbientCueId.TIDAL_LOCK)
                            }
                        },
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
                        val libValue = "${formatSignedTenths(curLibLon, "°")} · ${formatSignedTenths(curLibLat, "°")}"
                        val scaleValue = formatSignedTenths((curScale - 1f) * 100.0, "%")
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            DanceTelemetryCell(formatNaturalDay(frame.epochMillis, lang), formatPercent(curIllum), Modifier.weight(0.96f), Arrangement.Start)
                            DanceTelemetryCell(copy.librationLabel, libValue, Modifier.weight(1.52f), Arrangement.Center)
                            DanceTelemetryCell(copy.sizeLabel, scaleValue, Modifier.weight(0.92f), Arrangement.End)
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
                            DanceSpeedTogglePill(
                                label = if (isHalfSpeed) polish.danceSpeedHalf else polish.danceSpeed1x,
                                contentDescription = polish.danceSpeedCd,
                                active = isHalfSpeed,
                                onClick = { LunariumHaptics.tickSoftTap(view); isHalfSpeed = !isHalfSpeed },
                            )
                            CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 20.dp) {
                                Slider(
                                    value = frameIndex.toFloat(),
                                    onValueChange = { v -> isPlaying = false; loopProgress = v.roundToInt().coerceIn(0, DANCE_FRAME_COUNT - 1) / DANCE_FRAME_COUNT.toFloat() },
                                    valueRange = 0f..(DANCE_FRAME_COUNT - 1).toFloat(),
                                    thumb = {
                                        Box(Modifier.size(6.5.dp).clip(CircleShape).background(LunariumColors.AccentSilver.copy(alpha = 0.85f)).border(0.5.dp, Color.White.copy(alpha = 0.25f), CircleShape))
                                    },
                                    track = { sliderState ->
                                        val span = (sliderState.valueRange.endInclusive - sliderState.valueRange.start).coerceAtLeast(1f)
                                        val frac = ((sliderState.value - sliderState.valueRange.start) / span).coerceIn(0f, 1f)
                                        Canvas(Modifier.fillMaxWidth().height(8.dp)) {
                                            val cy = size.height * 0.5f; val stroke = 1.4.dp.toPx()
                                            drawLine(LunariumColors.AccentSilver.copy(alpha = 0.18f), Offset(0f, cy), Offset(size.width, cy), stroke, StrokeCap.Round)
                                            drawLine(LunariumColors.AccentSilver.copy(alpha = 0.52f), Offset(0f, cy), Offset(size.width * frac, cy), stroke, StrokeCap.Round)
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
private fun DanceSpeedTogglePill(label: String, contentDescription: String, active: Boolean, onClick: () -> Unit) {
    val tint = if (active) LunariumColors.AccentGold else LunariumColors.AccentSilver.copy(alpha = 0.88f)
    val bg = if (active) LunariumColors.AccentGold.copy(alpha = 0.14f) else LunariumNavTokens.DarkCircleFill
    val border = if (active) LunariumNavTokens.GoldBorderStrong else LunariumColors.AccentSilver.copy(alpha = 0.28f)
    Box(
        modifier = Modifier.height(22.dp).clip(RoundedCornerShape(11.dp)).background(bg).border(0.8.dp, border, RoundedCornerShape(11.dp))
            .clickable(role = Role.Button, onClick = onClick).semantics { this.contentDescription = contentDescription }.padding(horizontal = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = tint, style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"), maxLines = 1, softWrap = false)
    }
}

@Composable
private fun DanceTelemetryCell(label: String, value: String, modifier: Modifier = Modifier, horizontalArrangement: Arrangement.Horizontal = Arrangement.Start) {
    val labelStyle = TextStyle(fontSize = 9.sp, fontFeatureSettings = "tnum")
    val valueStyle = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum")
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = horizontalArrangement) {
        Text(label, color = LunariumColors.Muted.copy(alpha = 0.84f), style = labelStyle, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.width(4.dp))
        Text(value, color = LunariumColors.Text.copy(alpha = 0.80f), style = valueStyle, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
    }
}
