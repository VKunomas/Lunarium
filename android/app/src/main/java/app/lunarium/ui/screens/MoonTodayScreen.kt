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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.MoonCalculator
import app.lunarium.domain.astronomy.MoonEphemerisTables
import app.lunarium.domain.astronomy.MoonInfo
import app.lunarium.domain.astronomy.MoonLighting
import app.lunarium.ui.components.FullMoonShowcaseDialog
import app.lunarium.ui.components.LunariumIcons
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.haptics.MoonScrubHapticTracker
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.i18n.formatAgeDays
import app.lunarium.ui.i18n.formatCountdown
import app.lunarium.ui.i18n.formatDateTime
import app.lunarium.ui.i18n.formatEyebrowDate
import app.lunarium.ui.i18n.polishCopyFor
import app.lunarium.ui.moon.MoonDiskCanvas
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
    var showFullMoonShowcase by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { while (true) { delay(30_000L); nowMillis = System.currentTimeMillis() } }

    val shownMillis = nowMillis + (offsetDays * MoonEphemerisTables.MS_PER_DAY).roundToLong()
    val info = MoonCalculator.info(shownMillis)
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

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isLandscape = maxWidth > maxHeight && maxHeight < 520.dp
        if (isLandscape) {
            val diskSize = min(190.dp, maxHeight * 0.54f).coerceAtLeast(136.dp)
            Row(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                Column(Modifier.fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    MoonHeroWithHint(info, diskSize, strings, isDragging, isReturning, reducedMotion, onDragStart, onDragDelta, onDragEnd, onScrubActiveChange)
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                    DateEyebrowRow(shownMillis, isOffsetActive, strings, stepDay, resetToday)
                    Spacer(Modifier.height(6.dp))
                    PhaseAndStatsBlock(info, shownMillis, strings, centered = false) { LunariumHaptics.accentMilestone(view); showFullMoonShowcase = true }
                }
            }
        } else {
            val diskSize = minOf(maxWidth * 0.52f, maxHeight * 0.34f).coerceIn(152.dp, 218.dp)
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly,
            ) {
                DateEyebrowRow(shownMillis, isOffsetActive, strings, stepDay, resetToday)
                Spacer(Modifier.height(4.dp))
                MoonHeroWithHint(info, diskSize, strings, isDragging, isReturning, reducedMotion, onDragStart, onDragDelta, onDragEnd, onScrubActiveChange)
                Spacer(Modifier.height(6.dp))
                PhaseAndStatsBlock(info, shownMillis, strings, centered = true) { LunariumHaptics.accentMilestone(view); showFullMoonShowcase = true }
                Spacer(Modifier.height(4.dp))
            }
        }
    }

    if (showFullMoonShowcase) {
        FullMoonShowcaseDialog(shownMillis, info.nextFullMillis, strings, onOpenReminders) { showFullMoonShowcase = false }
    }
}

@Composable
private fun MoonHeroWithHint(
    info: MoonInfo, diskSize: Dp, strings: LunariumStrings, isDragging: Boolean, isReturning: Boolean,
    reducedMotion: Boolean, onDragStart: () -> Unit, onDragDeltaDays: (Double) -> Unit, onDragEnd: () -> Unit, onScrubActiveChange: (Boolean) -> Unit,
) {
    MoonDiskCanvas(
        phase = info.phase, illum = info.illum, diskSize = diskSize,
        accessibilityLabel = "${strings.phases[info.nameIndex]}. ${strings.moonDiskCd}",
        isDragging = isDragging, onDragStart = onDragStart, onDragDeltaDays = onDragDeltaDays, onDragEnd = onDragEnd, onScrubActiveChange = onScrubActiveChange,
    )
    Spacer(Modifier.height(6.dp))
    ShimmerSwipeHint(strings, isDragging, isReturning, reducedMotion)
}

@Composable
private fun DateEyebrowRow(shownMillis: Long, isOffsetActive: Boolean, strings: LunariumStrings, onStepDay: (Double) -> Unit, onResetToday: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
        StepDayButton(LunariumIcons.ChevronLeft, strings.prevDayCd) { onStepDay(-1.0) }
        Text(
            text = formatEyebrowDate(shownMillis, strings.lang).uppercase(),
            color = if (isOffsetActive) LunariumColors.ScrubGold else LunariumColors.AccentBlue,
            fontSize = 12.sp, fontWeight = FontWeight.Medium, letterSpacing = 1.sp, textAlign = TextAlign.Center,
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
private fun PhaseAndStatsBlock(info: MoonInfo, shownMillis: Long, strings: LunariumStrings, centered: Boolean, onOpenShowcase: () -> Unit) {
    Column(horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start, modifier = Modifier.fillMaxWidth()) {
        Text(strings.phases[info.nameIndex], color = LunariumColors.Text, fontSize = 24.sp, fontWeight = FontWeight.SemiBold, textAlign = if (centered) TextAlign.Center else TextAlign.Start)
        Spacer(Modifier.height(8.dp))
        Surface(color = LunariumColors.SurfaceGlass, shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, LunariumColors.Border), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCell(strings.illum, "${(info.illum * 100.0).roundToInt()}%", Modifier.weight(1f))
                    StatCell(strings.age, formatAgeDays(info.age, strings), Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCell(strings.nextNew, formatDateTime(info.nextNewMillis, strings.lang), Modifier.weight(1f))
                    StatCell(strings.nextFull, formatDateTime(info.nextFullMillis, strings.lang), Modifier.weight(1f))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(LunariumColors.CountdownBg)
                .border(1.dp, LunariumColors.CountdownBorder, RoundedCornerShape(12.dp))
                .clickable(role = Role.Button, onClick = onOpenShowcase).padding(horizontal = 14.dp, vertical = 8.dp),
        ) { Text("${formatCountdown(shownMillis, info.nextFullMillis, strings)} ›", color = LunariumColors.CountdownText, fontSize = 13.sp, fontWeight = FontWeight.Medium) }
    }
}

@Composable
private fun StatCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(label, color = LunariumColors.Muted, fontSize = 11.sp)
        Text(value, color = LunariumColors.Text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}
