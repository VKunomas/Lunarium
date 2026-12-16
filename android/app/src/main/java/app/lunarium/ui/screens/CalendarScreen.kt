package app.lunarium.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.CalendarDayCell
import app.lunarium.domain.astronomy.LunarCalendarMath
import app.lunarium.domain.astronomy.MoonQuarter
import app.lunarium.domain.astronomy.OfflineCity
import app.lunarium.ui.components.CalendarDaySkyMarker
import app.lunarium.ui.components.CalendarSkyStrip
import app.lunarium.ui.components.LunariumIcons
import app.lunarium.ui.components.MoonAstronomySheet
import app.lunarium.ui.components.MoonBinocularsOverlay
import app.lunarium.ui.components.buildMonthSkyMarkers
import app.lunarium.ui.components.calendarDayTintColor
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.i18n.formatAgeDays
import app.lunarium.ui.i18n.formatMonthYear
import app.lunarium.ui.i18n.formatNaturalDay
import app.lunarium.ui.i18n.formatPercent
import app.lunarium.ui.moon.MiniMoonCanvas
import app.lunarium.ui.moon.MoonDiskCanvas
import app.lunarium.ui.sky.isSystemReducedMotion
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.delay
import java.util.Calendar
import kotlin.random.Random

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalendarScreen(
    strings: LunariumStrings,
    selectedCity: OfflineCity? = null,
    onOpenCityPicker: () -> Unit = {},
    onPreviewOnMoon: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val reducedMotion = remember(context) { isSystemReducedMotion(context) }
    val initCal = remember { Calendar.getInstance() }
    val todayYear = initCal.get(Calendar.YEAR)
    val todayMonth = initCal.get(Calendar.MONTH) + 1
    val todayDay = initCal.get(Calendar.DAY_OF_MONTH)

    var viewYear by remember { mutableIntStateOf(todayYear) }
    var viewMonth by remember { mutableIntStateOf(todayMonth) }
    var selectedDay by remember { mutableIntStateOf(todayDay) }
    var showSkyEvents by remember { mutableStateOf(false) }
    var showTelescope by remember { mutableStateOf(false) }
    var popDay by remember { mutableStateOf<Int?>(null) }
    val popProgress = remember { Animatable(0f) }

    val grid = remember(viewYear, viewMonth) { LunarCalendarMath.buildMonthGrid(viewYear, viewMonth) }
    val skyMarkers = remember(viewYear, viewMonth, strings.lang) { buildMonthSkyMarkers(viewYear, viewMonth, strings.lang) }

    LaunchedEffect(viewYear, viewMonth, reducedMotion) {
        popDay = null; popProgress.snapTo(0f)
        if (reducedMotion || grid.days.isEmpty()) return@LaunchedEffect
        while (true) {
            delay(5000L + Random.nextLong(3000L))
            val pick = grid.days[Random.nextInt(grid.days.size)].dayOfMonth
            popDay = pick; popProgress.snapTo(0f)
            popProgress.animateTo(1f, animationSpec = tween(2000))
            popDay = null; popProgress.snapTo(0f)
        }
    }

    fun shiftMonth(delta: Int) {
        LunariumHaptics.tickSoftTap(view)
        val c = Calendar.getInstance().apply { clear(); set(viewYear, viewMonth - 1, 1); add(Calendar.MONTH, delta) }
        viewYear = c.get(Calendar.YEAR)
        viewMonth = c.get(Calendar.MONTH) + 1
        selectedDay = if (viewYear == todayYear && viewMonth == todayMonth) todayDay else 1
    }

    val selectedCell = grid.days.firstOrNull { it.dayOfMonth == selectedDay } ?: grid.days.first()

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val viewportHeight = maxHeight
        Column(
            modifier = Modifier.fillMaxWidth().heightIn(min = viewportHeight).verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            CalendarDayHero(selectedCell, strings, onPreviewOnMoon) { showTelescope = true }
            Spacer(Modifier.height(8.dp))
            CalendarSkyStrip(selectedCell.noonMillis, skyMarkers[selectedCell.dayOfMonth], selectedCity, strings.lang, onOpenCityPicker, onOpenSkyEvents = { showSkyEvents = true })
            Spacer(Modifier.height(8.dp))
            GlassCard {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    NavCircleBtn(LunariumIcons.ChevronLeft, strings.prevMonthCd) { shiftMonth(-1) }
                    Text(formatMonthYear(viewYear, viewMonth, strings.lang), color = LunariumColors.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    NavCircleBtn(LunariumIcons.ChevronRight, strings.nextMonthCd) { shiftMonth(1) }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    strings.weekdays.forEach { wd ->
                        Text(wd, color = LunariumColors.Muted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                    }
                }
                val slots: List<CalendarDayCell?> = buildList {
                    repeat(grid.leadingEmptyCount) { add(null) }
                    addAll(grid.days)
                    while (size % 7 != 0) add(null)
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    slots.chunked(7).forEach { week ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            week.forEach { cell ->
                                if (cell == null) Box(Modifier.weight(1f).height(46.dp))
                                else DayCellCard(
                                    cell = cell,
                                    isSelected = selectedCell.dayOfMonth == cell.dayOfMonth,
                                    marker = skyMarkers[cell.dayOfMonth],
                                    popProgress = if (popDay == cell.dayOfMonth) popProgress.value else 0f,
                                    onClick = {
                                        if (cell.quarter == MoonQuarter.FULL || cell.quarter == MoonQuarter.NEW) LunariumHaptics.accentMilestone(view)
                                        else LunariumHaptics.tickSoftTap(view)
                                        selectedDay = cell.dayOfMonth
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                CalendarEventLegend(strings.lang)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    MoonQuarter.entries.forEach { q ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            QuarterDot(q, sizeDp = 8.5f)
                            Text(strings.quarters[q.index], color = LunariumColors.Muted, fontSize = 10.sp)
                        }
                    }
                }
            }
        }
    }
    if (showSkyEvents) MoonAstronomySheet(selectedCell.noonMillis, selectedCity, strings.lang, onOpenCityPicker) { showSkyEvents = false }
    if (showTelescope) MoonBinocularsOverlay(shownMillis = selectedCell.noonMillis, lang = strings.lang, onDismiss = { showTelescope = false })
}

@Composable
private fun CalendarDayHero(cell: CalendarDayCell, strings: LunariumStrings, onPreviewOnMoon: (Long) -> Unit, onOpenTelescope: () -> Unit) {
    val view = LocalView.current
    GlassCard {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(modifier = Modifier.clip(CircleShape).clickable(role = Role.Button) { onPreviewOnMoon(cell.noonMillis) }) {
                MoonDiskCanvas(
                    phase = cell.moonInfo.phase, illum = cell.moonInfo.illum, diskSize = 96.dp,
                    accessibilityLabel = strings.phases[cell.moonInfo.nameIndex], interactive = false, animateIdle = false,
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(formatNaturalDay(cell.noonMillis, strings.lang), color = LunariumColors.AccentBlue, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Text(strings.phases[cell.moonInfo.nameIndex], color = LunariumColors.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Text("${formatPercent(cell.moonInfo.illum)} · ${formatAgeDays(cell.moonInfo.age, strings)}", color = LunariumColors.Muted, fontSize = 12.sp)
                Box(modifier = Modifier.height(16.dp), contentAlignment = Alignment.CenterStart) {
                    AnimatedContent(targetState = cell.quarter, transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) }, label = "heroQuarterLabel") { q ->
                        if (q != null) Text(strings.quarters[q.index], color = LunariumColors.ScrubGold, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        else Spacer(Modifier.height(16.dp))
                    }
                }
                Spacer(Modifier.height(2.dp))
                OutlinedButton(
                    onClick = { LunariumHaptics.tickSoftTap(view); onOpenTelescope() }, shape = CircleShape,
                    border = BorderStroke(1.dp, LunariumColors.AccentGold.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = LunariumColors.AccentGold.copy(alpha = 0.14f), contentColor = LunariumColors.AccentGold),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp), modifier = Modifier.height(30.dp),
                ) { Text(if (strings.lang == AppLanguage.RU) "Телескоп" else "Telescope", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}

@Composable
private fun NavCircleBtn(icon: ImageVector, cd: String, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(Color(0x0AFFFFFF)).border(1.dp, LunariumColors.Border, RoundedCornerShape(10.dp)),
    ) { Icon(icon, contentDescription = cd, tint = LunariumColors.Text, modifier = Modifier.size(16.dp)) }
}

@Composable
private fun DayCellCard(
    cell: CalendarDayCell,
    isSelected: Boolean,
    marker: CalendarDaySkyMarker?,
    popProgress: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val eventTint = calendarDayTintColor(marker)
    val baseBg = eventTint ?: if (cell.isToday) LunariumColors.Text.copy(alpha = 0.05f) else Color(0x08FFFFFF)
    val selectedBg = if (isSelected) Modifier.background(LunariumColors.AccentGold.copy(alpha = 0.14f)) else Modifier
    val todayBorder = if (cell.isToday) Modifier.border(0.85.dp, LunariumColors.Text.copy(alpha = 0.24f), RoundedCornerShape(9.dp)) else Modifier
    val numColor = when { isSelected -> LunariumColors.AccentGold; cell.isToday -> LunariumColors.Text; else -> LunariumColors.Muted }
    Box(
        modifier = modifier.height(46.dp).clip(RoundedCornerShape(9.dp)).background(baseBg).then(selectedBg).then(todayBorder).clickable(role = Role.Button, onClick = onClick).padding(2.dp),
    ) {
        Text(cell.dayOfMonth.toString(), color = numColor, fontSize = 10.sp, fontWeight = if (cell.isToday || isSelected || cell.quarter != null) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.align(Alignment.TopStart).padding(start = 2.dp))
        cell.quarter?.let { QuarterDot(it, sizeDp = 8.5f, modifier = Modifier.align(Alignment.TopEnd).padding(1.5.dp)) }
        Box(modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 1.dp), contentAlignment = Alignment.Center) {
            if (cell.quarter == MoonQuarter.FULL) {
                Canvas(Modifier.size(28.dp)) {
                    drawCircle(brush = Brush.radialGradient(listOf(Color(0x52F5E6B8), Color.Transparent)), radius = size.minDimension / 2f)
                }
            }
            if (isSelected) {
                Canvas(Modifier.size(26.dp)) {
                    drawCircle(color = LunariumColors.AccentGold.copy(alpha = 0.90f), radius = size.minDimension / 2f - 1.dp.toPx(), style = Stroke(1.3.dp.toPx()))
                }
            }
            MiniMoonCanvas(cell.moonInfo.phase, cell.moonInfo.illum, size = 22.dp, popProgress = popProgress)
        }
    }
}

@Composable
private fun CalendarEventLegend(lang: AppLanguage) {
    val isRu = lang == AppLanguage.RU
    val items = listOf(
        CalendarDaySkyMarker(hasBloodMoon = true) to if (isRu) "Затмение" else "Eclipse",
        CalendarDaySkyMarker(hasSupermoon = true) to if (isRu) "Суперлуние" else "Supermoon",
        CalendarDaySkyMarker(hasBlueMoon = true) to if (isRu) "Голубая" else "Blue",
        CalendarDaySkyMarker(hasEclipse = true) to if (isRu) "Событие" else "Event",
    )
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
        items.forEachIndexed { idx, (marker, label) ->
            if (idx > 0) Text("·", color = LunariumColors.Muted, fontSize = 9.5.sp)
            val tint = calendarDayTintColor(marker) ?: Color.Transparent
            Box(Modifier.size(6.dp).clip(CircleShape).background(tint).border(0.75.dp, tint.copy(alpha = 0.72f), CircleShape))
            Text(label, color = LunariumColors.Muted, fontSize = 9.5.sp, maxLines = 1, softWrap = false)
        }
    }
}

@Composable
private fun QuarterDot(quarter: MoonQuarter, sizeDp: Float, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(sizeDp.dp)) {
        val r = size.minDimension / 2f; val dark = Color(0xFF1D2438); val lit = Color(0xFFF6EED0); val rim = Color(0xFFB4C0DC); val stroke = 1.25f * density
        when (quarter) {
            MoonQuarter.NEW -> { drawCircle(dark, r); drawCircle(rim, r, style = Stroke(stroke)) }
            MoonQuarter.FIRST_QUARTER -> { drawCircle(dark, r); drawArc(lit, -90f, 180f, true, Offset.Zero, Size(r * 2f, r * 2f)); drawCircle(rim, r, style = Stroke(stroke)) }
            MoonQuarter.FULL -> { drawCircle(Color(0xFFF6EED0), r); drawCircle(Color(0xFFFFFDF4), r, style = Stroke(0.9f * density)) }
            MoonQuarter.LAST_QUARTER -> { drawCircle(dark, r); drawArc(lit, 90f, 180f, true, Offset.Zero, Size(r * 2f, r * 2f)); drawCircle(rim, r, style = Stroke(stroke)) }
        }
    }
}
