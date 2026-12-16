package app.lunarium.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.LunarLibrationAndBinocularsMath
import app.lunarium.domain.astronomy.MoonCalculator
import app.lunarium.domain.astronomy.MoonEphemerisTables
import app.lunarium.domain.astronomy.MoonInfo
import app.lunarium.domain.astronomy.MoonLighting
import app.lunarium.domain.astronomy.OfflineCity
import app.lunarium.ui.components.LunariumIcons
import app.lunarium.ui.components.MoonAstronomySheet
import app.lunarium.ui.components.MoonBinocularsOverlay
import app.lunarium.ui.components.MoonDanceDialog
import app.lunarium.ui.components.MoonTodayExtras
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.haptics.MoonScrubHapticTracker
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.i18n.formatAgeDays
import app.lunarium.ui.i18n.formatNaturalDateTime
import app.lunarium.ui.i18n.formatNaturalEyebrowDate
import app.lunarium.ui.i18n.polishCopyFor
import app.lunarium.ui.moon.MoonDiskCanvas
import app.lunarium.ui.sky.SputnikPassOverlay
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
    val view = LocalView.current; val haptics = remember { MoonScrubHapticTracker() }
    val reducedMotion = remember(context) { isSystemReducedMotion(context) }
    val scope = rememberCoroutineScope()

    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var offsetDays by remember { mutableDoubleStateOf(0.0) }
    var isDragging by remember { mutableStateOf(false) }
    var isReturning by remember { mutableStateOf(false) }
    var returnJob by remember { mutableStateOf<Job?>(null) }
    var showSkyEvents by remember { mutableStateOf(false) }
    var showBinoculars by remember { mutableStateOf(false) }
    var showMoonDance by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { while (true) { delay(30_000L); nowMillis = System.currentTimeMillis() } }

    val shownMillis = nowMillis + (offsetDays * MoonEphemerisTables.MS_PER_DAY).roundToLong()
    val info = MoonCalculator.info(shownMillis)
    val subsolarLatDeg = remember(shownMillis / 60_000L) {
        LunarLibrationAndBinocularsMath.computeLibration(shownMillis).subsolarLatDeg
    }
    val isOffsetActive = abs(offsetDays) >= 0.05
    LaunchedEffect(offsetDays, isDragging) { if (isDragging) haptics.onStep(view, offsetDays, info.phase) }

    fun cancelReturn() { returnJob?.cancel(); returnJob = null; isReturning = false }

    fun startReturnAnimation() {
        cancelReturn()
        if (abs(offsetDays) < 1e-4) { offsetDays = 0.0; return }
        returnJob = scope.launch {
            isReturning = true
            delay(MoonLighting.SCRUB_HOLD_MS)
            if (reducedMotion) { offsetDays = 0.0; isReturning = false; return@launch }
            val fromDays = offsetDays
            val startMs = withFrameMillis { it }
            while (true) {
                val elapsed = (withFrameMillis { it } - startMs).coerceAtLeast(0L)
                val t = (elapsed.toDouble() / MoonLighting.SCRUB_RETURN_MS.toDouble()).coerceIn(0.0, 1.0)
                offsetDays = fromDays * (1.0 - MoonLighting.cubicEaseInOut(t))
                if (t >= 1.0) break
            }
            offsetDays = 0.0; isReturning = false; returnJob = null; LunariumHaptics.tickReturn(view)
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

    val density = LocalDensity.current
    var topBarPx by remember { mutableIntStateOf(0) }
    var bottomPanelsPx by remember { mutableIntStateOf(0) }
    var leftHeroPx by remember { mutableIntStateOf(0) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isLandscape = maxWidth > maxHeight && maxHeight < 520.dp
        val diskSize = if (isLandscape) min(190.dp, maxHeight * 0.56f).coerceAtLeast(136.dp) else minOf(maxWidth * 0.58f, maxHeight * 0.36f).coerceIn(136.dp, 224.dp)
        Box(Modifier.fillMaxSize()) {
            val moonPad = if (isLandscape) Modifier else Modifier.padding(top = with(density) { topBarPx.toDp() }, bottom = with(density) { bottomPanelsPx.toDp() })
            Box(
                Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 6.dp).then(moonPad),
                contentAlignment = if (isLandscape) Alignment.CenterStart else Alignment.Center,
            ) {
                Column(
                    modifier = if (isLandscape) Modifier.fillMaxHeight().onSizeChanged { leftHeroPx = it.width } else Modifier,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    MoonHeroWithHint(info, subsolarLatDeg, diskSize, strings, isDragging, isReturning, reducedMotion, onDragStart, onDragDelta, onDragEnd, onScrubActiveChange)
                }
            }
            SputnikPassOverlay(Modifier.fillMaxSize())
            if (isLandscape) {
                Row(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    Spacer(Modifier.width(with(density) { leftHeroPx.toDp() }))
                    Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
                        DateEyebrowRow(shownMillis, isOffsetActive, strings, stepDay, resetToday)
                        PhaseAndStatsBlock(info, strings, centered = false)
                        MoonTodayExtras(shownMillis, strings.lang, { showSkyEvents = true }, { showBinoculars = true }, { showMoonDance = true })
                    }
                }
            } else {
                Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.onSizeChanged { topBarPx = it.height }) { DateEyebrowRow(shownMillis, isOffsetActive, strings, stepDay, resetToday) }
                    Spacer(Modifier.weight(1f))
                    Column(Modifier.onSizeChanged { bottomPanelsPx = it.height }, horizontalAlignment = Alignment.CenterHorizontally) {
                        PhaseAndStatsBlock(info, strings, centered = true)
                        Spacer(Modifier.height(10.dp))
                        MoonTodayExtras(shownMillis, strings.lang, { showSkyEvents = true }, { showBinoculars = true }, { showMoonDance = true })
                    }
                }
            }
        }
    }

    if (showSkyEvents) MoonAstronomySheet(shownMillis, selectedCity, strings.lang, onOpenCityPicker) { showSkyEvents = false }
    if (showBinoculars) MoonBinocularsOverlay(shownMillis, strings.lang) { showBinoculars = false }
    if (showMoonDance) MoonDanceDialog(shownMillis, strings.lang) { showMoonDance = false }
}

@Composable
private fun MoonHeroWithHint(
    info: MoonInfo, subsolarLatDeg: Double, diskSize: Dp, strings: LunariumStrings, isDragging: Boolean, isReturning: Boolean,
    reducedMotion: Boolean, onDragStart: () -> Unit, onDragDeltaDays: (Double) -> Unit, onDragEnd: () -> Unit, onScrubActiveChange: (Boolean) -> Unit,
) {
    MoonDiskCanvas(
        phase = info.phase, illum = info.illum, diskSize = diskSize,
        accessibilityLabel = "${strings.phases[info.nameIndex]}. ${strings.moonDiskCd}",
        isDragging = isDragging, onDragStart = onDragStart, onDragDeltaDays = onDragDeltaDays, onDragEnd = onDragEnd,
        onScrubActiveChange = onScrubActiveChange, subsolarLatDeg = subsolarLatDeg,
    )
    Spacer(Modifier.height(6.dp))
    ShimmerSwipeHint(strings, isDragging, isReturning, reducedMotion)
}

@Composable
private fun DateEyebrowRow(shownMillis: Long, isOffsetActive: Boolean, strings: LunariumStrings, onStepDay: (Double) -> Unit, onResetToday: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
        StepDayButton(LunariumIcons.ChevronLeft, strings.prevDayCd) { onStepDay(-1.0) }
        Text(
            text = formatNaturalEyebrowDate(shownMillis, strings.lang),
            color = if (isOffsetActive) LunariumColors.ScrubGold else LunariumColors.AccentBlue,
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
private fun ShimmerSwipeHint(strings: LunariumStrings, isDragging: Boolean, isReturning: Boolean, reducedMotion: Boolean) {
    if (isDragging || isReturning) {
        Text(if (isDragging) strings.swipeDragging else strings.swipeReturning, color = LunariumColors.ScrubGold, fontSize = 12.sp, textAlign = TextAlign.Center)
        return
    }
    val polish = remember(strings.lang) { polishCopyFor(strings.lang) }
    if (reducedMotion) {
        Text("${polish.swipePrefix}${polish.swipeLeftWord}${polish.swipeMiddle}${polish.swipeRightWord}", color = LunariumColors.Muted, fontSize = 12.sp, textAlign = TextAlign.Center)
        return
    }
    var leftW by remember { mutableFloatStateOf(48f) }
    var rightW by remember { mutableFloatStateOf(48f) }
    val transition = rememberInfiniteTransition(label = "hint_shimmer")
    val shift by transition.animateFloat(
        initialValue = -0.35f, targetValue = 1.35f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart), label = "shimmer_shift",
    )
    val lx = (1f - shift) * leftW
    val rx = shift * rightW
    val colors = listOf(LunariumColors.Muted, LunariumColors.ScrubGold, LunariumColors.Text, LunariumColors.Muted)
    val leftBrush = Brush.linearGradient(colors, Offset(lx - 0.35f * leftW, 0f), Offset(lx + 0.35f * leftW, 0f))
    val rightBrush = Brush.linearGradient(colors, Offset(rx - 0.35f * rightW, 0f), Offset(rx + 0.35f * rightW, 0f))
    Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        Text(polish.swipePrefix, color = LunariumColors.Muted, fontSize = 12.sp)
        Text(polish.swipeLeftWord, style = TextStyle(brush = leftBrush, fontSize = 12.sp, fontWeight = FontWeight.Medium), modifier = Modifier.onSizeChanged { leftW = it.width.toFloat().coerceAtLeast(24f) })
        Text(polish.swipeMiddle, color = LunariumColors.Muted, fontSize = 12.sp)
        Text(polish.swipeRightWord, style = TextStyle(brush = rightBrush, fontSize = 12.sp, fontWeight = FontWeight.Medium), modifier = Modifier.onSizeChanged { rightW = it.width.toFloat().coerceAtLeast(24f) })
    }
}

@Composable
private fun PhaseAndStatsBlock(info: MoonInfo, strings: LunariumStrings, centered: Boolean) {
    Column(horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start, modifier = Modifier.fillMaxWidth()) {
        Text(strings.phases[info.nameIndex], color = LunariumColors.Text, fontSize = 23.sp, fontWeight = FontWeight.SemiBold, textAlign = if (centered) TextAlign.Center else TextAlign.Start)
        Spacer(Modifier.height(8.dp))
        Surface(color = LunariumColors.SurfaceGlass, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, LunariumColors.Border), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCell(strings.illum, "${(info.illum * 100.0).roundToInt()}%", Modifier.weight(1f))
                    StatCell(strings.age, formatAgeDays(info.age, strings), Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCell(strings.nextNew, formatNaturalDateTime(info.nextNewMillis, strings.lang), Modifier.weight(1f))
                    StatCell(strings.nextFull, formatNaturalDateTime(info.nextFullMillis, strings.lang), Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun StatCell(label: String, value: String, modifier: Modifier = Modifier) = Column(modifier = modifier) {
    Text(label, color = LunariumColors.Muted, fontSize = 11.sp)
    Text(value, color = LunariumColors.Text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
}
