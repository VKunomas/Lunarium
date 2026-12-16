package app.lunarium.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import app.lunarium.domain.astronomy.LunarLibrationAndBinocularsMath
import app.lunarium.domain.astronomy.MoonCalculator
import app.lunarium.domain.astronomy.MoonEphemerisTables
import app.lunarium.domain.astronomy.MoonInfo
import app.lunarium.domain.astronomy.MoonLighting
import app.lunarium.domain.astronomy.OfflineCity
import app.lunarium.ui.components.LunariumIcons
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.haptics.MoonScrubHapticTracker
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.i18n.formatAgeDays
import app.lunarium.ui.i18n.formatCompactDateTime
import app.lunarium.ui.i18n.formatNaturalEyebrowDate
import app.lunarium.ui.moon.MoonDiskCanvas
import app.lunarium.ui.sky.NasaEarthOrb
import app.lunarium.ui.sky.SkyParallaxBridge
import app.lunarium.ui.sky.SputnikPassOverlay
import app.lunarium.ui.sky.computeEarthOrbitPose
import app.lunarium.ui.sky.isSystemReducedMotion
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@Composable
fun MoonTodayScreen(
    strings: LunariumStrings,
    selectedCity: OfflineCity? = null,
    onOpenCityPicker: () -> Unit = {},
    onScrubActiveChange: (Boolean) -> Unit = {},
    onOpenReminders: () -> Unit = {},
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
    var earthIdleSec by remember { mutableFloatStateOf(0f) }
    var returnJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(Unit) { while (true) { delay(30_000L); nowMillis = System.currentTimeMillis() } }
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                val dt = if (lastNs == 0L) 0f else ((ns - lastNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNs = ns
                earthIdleSec += dt
            }
        }
    }

    val shownMillis = nowMillis + (offsetDays * MoonEphemerisTables.MS_PER_DAY).roundToLong()
    val info = MoonCalculator.info(shownMillis)
    val subsolarLatDeg = remember(shownMillis / 60_000L) { LunarLibrationAndBinocularsMath.computeLibration(shownMillis).subsolarLatDeg }
    val isOffsetActive = abs(offsetDays) >= 0.05
    LaunchedEffect(offsetDays, isDragging) { if (isDragging) haptics.onStep(view, offsetDays, info.phase) }
    LaunchedEffect(offsetDays) { SkyParallaxBridge.scrubShift = (offsetDays * 0.28).toFloat().coerceIn(-6f, 6f) }
    DisposableEffect(Unit) { onDispose { SkyParallaxBridge.scrubShift = 0f } }

    fun cancelReturn() { returnJob?.cancel(); returnJob = null }

    fun startReturnAnimation() {
        cancelReturn()
        if (abs(offsetDays) < 1e-4) { offsetDays = 0.0; return }
        returnJob = scope.launch {
            delay(MoonLighting.SCRUB_HOLD_MS)
            if (reducedMotion) { offsetDays = 0.0; return@launch }
            val fromDays = offsetDays; val startMs = withFrameMillis { it }
            while (true) {
                val elapsed = (withFrameMillis { it } - startMs).coerceAtLeast(0L)
                val t = (elapsed.toDouble() / MoonLighting.SCRUB_RETURN_MS.toDouble()).coerceIn(0.0, 1.0)
                offsetDays = fromDays * (1.0 - MoonLighting.cubicEaseInOut(t))
                if (t >= 1.0) break
            }
            offsetDays = 0.0; returnJob = null; LunariumHaptics.tickReturn(view)
        }
    }

    val stepDay: (Double) -> Unit = { d ->
        cancelReturn(); isDragging = false; nowMillis = System.currentTimeMillis()
        offsetDays = (offsetDays + d).coerceIn(-365.0, 365.0); LunariumHaptics.tickSoftTap(view)
    }
    val resetToday: () -> Unit = {
        cancelReturn(); isDragging = false; nowMillis = System.currentTimeMillis(); offsetDays = 0.0; LunariumHaptics.tickReturn(view)
    }
    val onDragDelta: (Double) -> Unit = { d -> offsetDays = (offsetDays + d).coerceIn(-365.0, 365.0) }
    val onDragStart: () -> Unit = { cancelReturn(); isDragging = true; haptics.reset(offsetDays, info.phase); LunariumHaptics.tickMoonGrab(view) }
    val onDragEnd: () -> Unit = { isDragging = false; startReturnAnimation() }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isLandscape = maxWidth > maxHeight && maxHeight < 520.dp
        val diskSize = if (isLandscape) min(190.dp, maxHeight * 0.58f).coerceAtLeast(136.dp) else minOf(maxWidth * 0.56f, maxHeight * 0.42f).coerceIn(148.dp, 232.dp)
        Box(Modifier.fillMaxSize()) {
            if (isLandscape) {
                Row(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    CosmosStage(info, subsolarLatDeg, diskSize, offsetDays, earthIdleSec, isDragging, true, strings, onDragStart, onDragDelta, onDragEnd, onScrubActiveChange, Modifier.weight(1.05f).fillMaxHeight())
                    Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
                        DateEyebrowRow(shownMillis, isOffsetActive, strings, stepDay, resetToday)
                        PhaseAndStatsBlock(info, strings, centered = false)
                    }
                }
            } else {
                Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    DateEyebrowRow(shownMillis, isOffsetActive, strings, stepDay, resetToday)
                    CosmosStage(info, subsolarLatDeg, diskSize, offsetDays, earthIdleSec, isDragging, false, strings, onDragStart, onDragDelta, onDragEnd, onScrubActiveChange, Modifier.weight(1f).fillMaxWidth())
                    PhaseAndStatsBlock(info, strings, centered = true)
                }
            }
            SputnikPassOverlay(Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun CosmosStage(
    info: MoonInfo, subsolarLatDeg: Double, diskSize: Dp, offsetDays: Double, earthIdleSec: Float, isDragging: Boolean,
    isLandscape: Boolean, strings: LunariumStrings, onDragStart: () -> Unit, onDragDeltaDays: (Double) -> Unit,
    onDragEnd: () -> Unit, onScrubActiveChange: (Boolean) -> Unit, modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val pxPerDay = with(density) { MoonLighting.PX_PER_DAY_DP.dp.toPx() }
    var activeDrag by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier.pointerInput(pxPerDay) {
            detectHorizontalDragGestures(
                onDragStart = { activeDrag = true; onScrubActiveChange(true); onDragStart() },
                onDragEnd = { if (activeDrag) { activeDrag = false; onScrubActiveChange(false); onDragEnd() } },
                onDragCancel = { if (activeDrag) { activeDrag = false; onScrubActiveChange(false); onDragEnd() } },
                onHorizontalDrag = { change, dragAmount ->
                    change.consume()
                    onDragDeltaDays(MoonLighting.dragDeltaToDays(dragAmount, pxPerDay))
                },
            )
        },
        contentAlignment = Alignment.Center,
    ) {
        val pose = computeEarthOrbitPose(offsetDays, info.phase, earthIdleSec)
        val moonTxDp = (-offsetDays * 4.5).coerceIn(-18.0, 18.0).dp
        val earthOx = (maxWidth * pose.offsetXFrac).coerceIn(-maxWidth * 0.41f, maxWidth * 0.41f)
        val earthOy = (maxHeight * pose.offsetYFrac).coerceIn(-maxHeight * 0.39f, maxHeight * 0.39f)
        val earthBaseDp = if (isLandscape) 44.dp else 50.dp

        NasaEarthOrb(
            moonPhase = info.phase, spinLonDeg = pose.spinLonDeg, orbSize = earthBaseDp * pose.scale,
            modifier = Modifier.zIndex(if (pose.inFront) 1f else -1f).offset(x = earthOx, y = earthOy),
        )
        MoonDiskCanvas(
            phase = info.phase, illum = info.illum, diskSize = diskSize,
            accessibilityLabel = "${strings.phases[info.nameIndex]}. ${strings.moonDiskCd}",
            isDragging = isDragging, interactive = false, subsolarLatDeg = subsolarLatDeg,
            modifier = Modifier.zIndex(0f).offset(x = moonTxDp),
        )
    }
}

@Composable
private fun DateEyebrowRow(shownMillis: Long, isOffsetActive: Boolean, strings: LunariumStrings, onStepDay: (Double) -> Unit, onResetToday: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
        StepDayButton(LunariumIcons.ChevronLeft, strings.prevDayCd) { onStepDay(-1.0) }
        Text(
            text = formatNaturalEyebrowDate(shownMillis, strings.lang),
            color = LunariumColors.AccentSilver,
            fontSize = 13.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.4.sp, textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f, fill = false).clip(RoundedCornerShape(8.dp))
                .clickable(enabled = isOffsetActive, onClick = onResetToday).padding(horizontal = 12.dp, vertical = 4.dp),
        )
        StepDayButton(LunariumIcons.ChevronRight, strings.nextDayCd) { onStepDay(1.0) }
    }
}

@Composable
private fun StepDayButton(icon: ImageVector, cd: String, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(40.dp).clip(CircleShape).background(LunariumColors.SurfaceGlass).border(1.dp, LunariumColors.Border, CircleShape),
    ) { Icon(icon, contentDescription = cd, tint = LunariumColors.Text, modifier = Modifier.size(18.dp)) }
}

@Composable
private fun PhaseAndStatsBlock(info: MoonInfo, strings: LunariumStrings, centered: Boolean) {
    Column(horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start, modifier = Modifier.fillMaxWidth()) {
        Text(strings.phases[info.nameIndex], color = LunariumColors.Text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, textAlign = if (centered) TextAlign.Center else TextAlign.Start)
        Spacer(Modifier.height(6.dp))
        Surface(color = LunariumColors.SurfaceGlass, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, LunariumColors.Border), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCell(strings.illum, "${(info.illum * 100.0).roundToInt()}%", Modifier.weight(1f))
                    StatCell(strings.age, formatAgeDays(info.age, strings), Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCell(strings.nextNew, formatCompactDateTime(info.nextNewMillis, strings.lang), Modifier.weight(1f))
                    StatCell(strings.nextFull, formatCompactDateTime(info.nextFullMillis, strings.lang), Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun StatCell(label: String, value: String, modifier: Modifier = Modifier) = Column(modifier = modifier) {
    Text(label, color = LunariumColors.Muted, fontSize = 10.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
    Text(value, color = LunariumColors.Text, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
}
