package app.lunarium.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.*
import app.lunarium.domain.astronomy.*
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.haptics.MoonScrubHapticTracker
import app.lunarium.ui.i18n.*
import app.lunarium.ui.moon.MoonDiskCanvas
import app.lunarium.ui.sky.SkyParallaxBridge
import app.lunarium.ui.sky.SputnikPassOverlay
import app.lunarium.ui.sky.isSystemReducedMotion
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun MoonTodayScreen(
    strings: LunariumStrings,
    selectedCity: OfflineCity? = null,
    onOpenCityPicker: () -> Unit = {},
    onScrubActiveChange: (Boolean) -> Unit = {},
    onOpenReminders: () -> Unit = {},
    onOpenSkyAtlas: ((Long) -> Unit)? = null,
    onOpenTelescope: ((Long) -> Unit)? = null,
    onOpenMoonDance: ((Long) -> Unit)? = null,
    onShownMillisChange: (Long) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val haptics = remember { MoonScrubHapticTracker() }
    val reducedMotion = remember(context) { isSystemReducedMotion(context) }
    val scope = rememberCoroutineScope()

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var offsetDays by remember { mutableDoubleStateOf(0.0) }
    var isDragging by remember { mutableStateOf(false) }
    var isReturning by remember { mutableStateOf(false) }
    var returnJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(Unit) { while (true) { delay(30_000L); nowMillis = System.currentTimeMillis() } }

    val shownMillis = nowMillis + (offsetDays * MoonEphemerisTables.MS_PER_DAY).roundToLong()
    val info = MoonCalculator.info(shownMillis)
    val subsolarLatDeg = remember(shownMillis / 60_000L) { LunarLibrationAndBinocularsMath.computeLibration(shownMillis).subsolarLatDeg }
    LaunchedEffect(shownMillis) { onShownMillisChange(shownMillis) }
    LaunchedEffect(offsetDays, isDragging) { if (isDragging) haptics.onStep(view, offsetDays, info.phase) }
    LaunchedEffect(offsetDays) { SkyParallaxBridge.scrubShift = (offsetDays * 0.06).toFloat().coerceIn(-3f, 3f) }
    DisposableEffect(Unit) { onDispose { SkyParallaxBridge.scrubShift = 0f; onScrubActiveChange(false) } }

    fun cancelReturn() { returnJob?.cancel(); returnJob = null; isReturning = false }

    fun startReturnAnimation() {
        cancelReturn()
        if (abs(offsetDays) < 1e-4) { offsetDays = 0.0; return }
        isReturning = true
        returnJob = scope.launch {
            try {
                delay(MoonLighting.SCRUB_HOLD_MS)
                if (reducedMotion) {
                    offsetDays = 0.0
                    LunariumHaptics.tickReturn(view)
                    return@launch
                }
                val fromDays = offsetDays
                val startMs = withFrameMillis { it }
                var lastSweepTickMs = 0L
                while (true) {
                    val elapsed = (withFrameMillis { it } - startMs).coerceAtLeast(0L)
                    val t = (elapsed.toDouble() / MoonLighting.SCRUB_RETURN_MS.toDouble()).coerceIn(0.0, 1.0)
                    offsetDays = fromDays * (1.0 - MoonLighting.cubicEaseInOut(t))
                    if (t in 0.06..0.92 && abs(offsetDays) > 0.15 && elapsed - lastSweepTickMs >= 135L) {
                        lastSweepTickMs = elapsed
                        LunariumHaptics.tickReturnSweep(view, t.toFloat())
                    }
                    if (t >= 1.0) break
                }
                offsetDays = 0.0
                LunariumHaptics.tickReturn(view)
            } finally {
                isReturning = false; returnJob = null
            }
        }
    }

    val onDragDelta: (Double) -> Unit = { d -> offsetDays = (offsetDays + d).coerceIn(-365.0, 365.0) }
    val onDragStart: () -> Unit = { cancelReturn(); isDragging = true; haptics.reset(offsetDays, info.phase); LunariumHaptics.tickMoonGrab(view) }
    val onDragEnd: () -> Unit = {
        isDragging = false
        if (abs(offsetDays) >= 0.05) LunariumHaptics.tickScrubRelease(view)
        startReturnAnimation()
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isLandscape = maxWidth > maxHeight && maxHeight < 520.dp
        val diskSize = if (isLandscape) min(226.dp, maxHeight * 0.67f).coerceAtLeast(158.dp) else minOf(maxWidth * 0.72f, maxHeight * 0.515f).coerceIn(178.dp, 282.dp)
        Box(Modifier.fillMaxSize()) {
            if (isLandscape) {
                Row(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    CosmosStage(info, subsolarLatDeg, diskSize, isDragging, reducedMotion, strings, onDragStart, onDragDelta, onDragEnd, onScrubActiveChange, Modifier.weight(1.1f).fillMaxHeight())
                    Column(Modifier.weight(0.9f).fillMaxHeight(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                        TimeScrubDial(nowMillis, shownMillis, info, offsetDays, isDragging, isReturning, strings, onDragStart, onDragDelta, onDragEnd, onScrubActiveChange)
                    }
                }
            } else {
                Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    CosmosStage(info, subsolarLatDeg, diskSize, isDragging, reducedMotion, strings, onDragStart, onDragDelta, onDragEnd, onScrubActiveChange, Modifier.weight(1f).fillMaxWidth())
                    Spacer(Modifier.height(4.dp))
                    TimeScrubDial(nowMillis, shownMillis, info, offsetDays, isDragging, isReturning, strings, onDragStart, onDragDelta, onDragEnd, onScrubActiveChange)
                    Spacer(Modifier.height(10.dp))
                }
            }
            SputnikPassOverlay(Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun CosmosStage(
    info: MoonInfo, subsolarLatDeg: Double, diskSize: Dp,
    isDragging: Boolean, reducedMotion: Boolean, strings: LunariumStrings,
    onDragStart: () -> Unit, onDragDeltaDays: (Double) -> Unit, onDragEnd: () -> Unit,
    onScrubActiveChange: (Boolean) -> Unit, modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val moonPxPerDay = with(density) { (diskSize / 4.2f).toPx().coerceAtLeast(24f) }
    var activeDrag by remember { mutableStateOf(false) }

    Box(modifier = modifier.clipToBounds(), contentAlignment = Alignment.Center) {
        MoonDiskCanvas(
            phase = info.phase, illum = info.illum, diskSize = diskSize,
            accessibilityLabel = "${strings.phases[info.nameIndex]}. ${strings.moonDiskCd}",
            isDragging = isDragging, interactive = false, subsolarLatDeg = subsolarLatDeg,
            modifier = Modifier.horizontalScrub(moonPxPerDay, { activeDrag }, { activeDrag = it }, onScrubActiveChange, onDragStart, onDragDeltaDays, onDragEnd),
        )
        ForegroundMoonMeteorOverlay(reducedMotion = reducedMotion, modifier = Modifier.matchParentSize())
    }
}

@Composable
private fun ForegroundMoonMeteorOverlay(reducedMotion: Boolean, modifier: Modifier = Modifier) {
    if (reducedMotion) return
    var progress by remember { mutableFloatStateOf(-1f) }
    var seed by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(45_000L + Random.nextLong(40_001L))
            seed = Random.nextInt(10_000)
            val startNs = withFrameNanos { it }
            val durNs = 620_000_000L
            while (true) {
                val p = ((withFrameNanos { it } - startNs).toFloat() / durNs).coerceIn(0f, 1f)
                progress = p
                if (p >= 1f) break
            }
            progress = -1f
        }
    }
    if (progress !in 0f..1f) return
    Canvas(modifier = modifier) {
        val rng = Random(seed * 4999L + 71L)
        val fromLeft = rng.nextBoolean()
        val angRad = (28f + rng.nextFloat() * 24f) * (PI.toFloat() / 180f)
        val dx = (if (fromLeft) 1f else -1f) * cos(angRad)
        val dy = sin(angRad)
        val span = minOf(size.width, size.height) * 0.92f
        val tailLen = minOf(size.width, size.height) * 0.18f
        val cx = size.width * (0.5f + (rng.nextFloat() - 0.5f) * 0.22f)
        val cy = size.height * (0.48f + (rng.nextFloat() - 0.5f) * 0.24f)
        val headD = (progress - 0.5f) * span
        val tailD = headD - tailLen
        val hx = cx + dx * headD; val hy = cy + dy * headD
        val tx = cx + dx * tailD; val ty = cy + dy * tailD
        val fade = sin(PI.toFloat() * progress).coerceIn(0f, 1f) * 0.86f
        val strokePx = 1.25.dp.toPx()
        drawLine(
            brush = Brush.linearGradient(
                0f to Color.Transparent,
                0.62f to Color(0xFFDCE6FF).copy(alpha = 0.42f * fade),
                1f to Color.White.copy(alpha = fade),
                start = Offset(tx, ty),
                end = Offset(hx, hy),
            ),
            start = Offset(tx, ty),
            end = Offset(hx, hy),
            strokeWidth = strokePx,
            cap = StrokeCap.Round,
        )
        val glowR = strokePx * 2.8f
        drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.9f * fade), Color.Transparent), Offset(hx, hy), glowR), glowR, Offset(hx, hy))
    }
}

@Composable
private fun TimeScrubDial(
    nowMillis: Long, shownMillis: Long, info: MoonInfo, offsetDays: Double,
    isDragging: Boolean, isReturning: Boolean, strings: LunariumStrings,
    onDragStart: () -> Unit, onDragDeltaDays: (Double) -> Unit, onDragEnd: () -> Unit, onScrubActiveChange: (Boolean) -> Unit,
) {
    var dialWidthPx by remember { mutableFloatStateOf(0f) }
    var activeDrag by remember { mutableStateOf(false) }
    val isActive = isDragging || isReturning || abs(offsetDays) >= 0.05
    val headerAlpha by animateFloatAsState(if (isActive) 0.96f else 0.72f, tween(200), label = "dialHeader")
    val hintAlpha by animateFloatAsState(if (isDragging || abs(offsetDays) > 0.05) 0f else 0.56f, tween(200), label = "dialHint")
    val hintText = if (strings.lang == AppLanguage.RU) "‹ Листайте время ›" else "‹ Glide through time ›"
    val shape = RoundedCornerShape(20.dp)
    val dialPxPerDay = (dialWidthPx / 3.5f).coerceAtLeast(48f)
    val textMeasurer = rememberTextMeasurer()
    val labelCal = remember { Calendar.getInstance() }

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        DockedDateHeader(shownMillis, info, offsetDays, isActive, headerAlpha, strings)
        Spacer(Modifier.height(5.dp))
        Box(
            modifier = Modifier.fillMaxWidth(0.86f).height(46.dp).clip(shape).background(LunariumColors.SurfaceGlass)
                .border(0.85.dp, LunariumColors.Border, shape)
                .onSizeChanged { dialWidthPx = it.width.toFloat() }
                .horizontalScrub(dialPxPerDay, { activeDrag }, { activeDrag = it }, onScrubActiveChange, onDragStart, onDragDeltaDays, onDragEnd),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val dayPx = (size.width / 3.5f).coerceAtLeast(20f)
                val subStepPx = dayPx * 0.25f
                val center = size.width * 0.5f
                val shiftPx = (-offsetDays * dayPx).toFloat()
                val pad = 10.dp.toPx(); val fadeW = 24.dp.toPx()
                val minIdx = floor((pad - center - shiftPx) / subStepPx).toInt()
                val maxIdx = floor((size.width - pad - center - shiftPx) / subStepPx).toInt() + 1
                val promptClearR = 66.dp.toPx(); val promptFadeW = 22.dp.toPx()
                val promptFadeStrength = (hintAlpha / 0.56f).coerceIn(0f, 1f)
                for (i in minIdx..maxIdx) {
                    val x = center + shiftPx + i * subStepPx
                    if (x < pad || x > size.width - pad) continue
                    val edgeFade = ((x - pad) / fadeW).coerceIn(0f, 1f) * ((size.width - pad - x) / fadeW).coerceIn(0f, 1f)
                    val isDay = i % 4 == 0
                    val h = if (isDay) 10.dp.toPx() else 5.dp.toPx()
                    val a = (if (isDay) 0.34f else 0.16f) * edgeFade
                    drawLine(LunariumColors.AccentSilver.copy(alpha = a), Offset(x, size.height - h), Offset(x, size.height - 2.dp.toPx()), 1.dp.toPx(), StrokeCap.Round)
                    if (isDay) {
                        val dayIdx = i / 4
                        labelCal.timeInMillis = nowMillis + (dayIdx * MoonEphemerisTables.MS_PER_DAY).roundToLong()
                        val dom = labelCal.get(Calendar.DAY_OF_MONTH)
                        val label = if (dom == 1) "$dom ${shortMonthLabel(labelCal.get(Calendar.MONTH), strings.lang)}" else "$dom"
                        val centerClear = 1f - promptFadeStrength * (1f - ((abs(x - center) - promptClearR) / promptFadeW).coerceIn(0f, 1f))
                        val labelAlpha = (if (isActive) 0.58f else 0.34f) * edgeFade * centerClear
                        if (labelAlpha > 0.02f) {
                            val layout = textMeasurer.measure(label, TextStyle(fontSize = 10.sp, fontWeight = if (dayIdx == 0) FontWeight.SemiBold else FontWeight.Normal))
                            val labelColor = if (dayIdx == 0) LunariumColors.ScrubGold.copy(alpha = (labelAlpha * 1.25f).coerceAtMost(0.85f)) else LunariumColors.AccentSilver.copy(alpha = labelAlpha)
                            drawText(layout, color = labelColor, topLeft = Offset(x - layout.size.width * 0.5f, 5.dp.toPx()))
                        }
                    }
                }
                val goldA = if (isActive) 0.94f else 0.72f
                drawLine(LunariumColors.ScrubGold.copy(alpha = goldA), Offset(center, size.height - 17.dp.toPx()), Offset(center, size.height - 2.dp.toPx()), 1.6.dp.toPx(), StrokeCap.Round)
            }
            Text(hintText, color = LunariumColors.AccentSilver.copy(alpha = hintAlpha), fontSize = 11.5.sp, maxLines = 1)
        }
    }
}

@Composable
private fun DockedDateHeader(
    shownMillis: Long, info: MoonInfo, offsetDays: Double, isActive: Boolean, alpha: Float, strings: LunariumStrings,
) {
    val phaseName = strings.phases[info.nameIndex]
    val text = if (!isActive) {
        buildAnnotatedString { append("${formatNaturalEyebrowDate(shownMillis, strings.lang)} · $phaseName") }
    } else {
        val rounded = offsetDays.roundToInt()
        val offsetTag = when {
            abs(offsetDays) < 0.35 -> strings.todayPill
            rounded > 0 -> "+$rounded ${if (strings.lang == AppLanguage.RU) strings.daysUnit else if (rounded == 1) "day" else "days"}"
            else -> "−${-rounded} ${if (strings.lang == AppLanguage.RU) strings.daysUnit else if (rounded == -1) "day" else "days"}"
        }
        buildAnnotatedString {
            append("${formatNaturalDayMonth(shownMillis, strings.lang)} · ")
            withStyle(SpanStyle(color = LunariumColors.ScrubGold.copy(alpha = alpha), fontWeight = FontWeight.SemiBold)) { append(offsetTag) }
            append(" · $phaseName")
        }
    }
    Text(
        text = text,
        color = LunariumColors.AccentSilver.copy(alpha = alpha),
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(horizontal = 16.dp),
    )
}

private fun shortMonthLabel(month0Based: Int, lang: AppLanguage): String {
    val months = if (lang == AppLanguage.RU) {
        arrayOf("янв", "фев", "мар", "апр", "май", "июн", "июл", "авг", "сен", "окт", "ноя", "дек")
    } else {
        arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    }
    return months[month0Based.coerceIn(0, 11)]
}

private fun Modifier.horizontalScrub(
    pxPerDay: Float, isActive: () -> Boolean, setActive: (Boolean) -> Unit,
    onScrubActiveChange: (Boolean) -> Unit, onDragStart: () -> Unit, onDragDeltaDays: (Double) -> Unit, onDragEnd: () -> Unit,
): Modifier = pointerInput(pxPerDay) {
    detectHorizontalDragGestures(
        onDragStart = { setActive(true); onScrubActiveChange(true); onDragStart() },
        onDragEnd = { if (isActive()) { setActive(false); onScrubActiveChange(false); onDragEnd() } },
        onDragCancel = { if (isActive()) { setActive(false); onScrubActiveChange(false); onDragEnd() } },
        onHorizontalDrag = { change, dragAmount -> change.consume(); onDragDeltaDays(MoonLighting.dragDeltaToDays(dragAmount, pxPerDay)) },
    )
}
