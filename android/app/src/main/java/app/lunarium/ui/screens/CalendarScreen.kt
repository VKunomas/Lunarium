package app.lunarium.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.CalendarDayCell
import app.lunarium.domain.astronomy.LunarCalendarMath
import app.lunarium.domain.astronomy.MoonQuarter
import app.lunarium.domain.astronomy.OfflineCity
import app.lunarium.ui.components.CalendarDaySkyMarker
import app.lunarium.ui.components.CalendarEventLegend
import app.lunarium.ui.components.CalendarHeroActionRow
import app.lunarium.ui.components.LunariumIcons
import app.lunarium.ui.components.MoonAstronomySheet
import app.lunarium.ui.components.MoonBinocularsOverlay
import app.lunarium.ui.components.MoonDanceDialog
import app.lunarium.ui.components.QuarterDot
import app.lunarium.ui.components.buildMonthSkyMarkers
import app.lunarium.ui.components.calendarDayTintColor
import app.lunarium.ui.components.calendarHeroEventColor
import app.lunarium.ui.haptics.LunariumHaptics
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

@Composable
fun CalendarScreen(
    strings: LunariumStrings,
    selectedCity: OfflineCity? = null,
    onOpenCityPicker: () -> Unit = {},
    onPreviewOnMoon: (Long) -> Unit,
    modifier: Modifier = Modifier,
    onOpenSkyAtlas: ((Long) -> Unit)? = null,
    onOpenTelescope: ((Long) -> Unit)? = null,
    onOpenMoonDance: ((Long) -> Unit)? = null,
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
    var showMoonDance by remember { mutableStateOf(false) }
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
            CalendarDayHero(
                selectedCell, skyMarkers[selectedCell.dayOfMonth], strings, onPreviewOnMoon,
                onOpenSky = { onOpenSkyAtlas?.invoke(selectedCell.noonMillis) ?: run { showSkyEvents = true } },
                onOpenTelescope = { onOpenTelescope?.invoke(selectedCell.noonMillis) ?: run { showTelescope = true } },
                onOpenMoonDance = { onOpenMoonDance?.invoke(selectedCell.noonMillis) ?: run { showMoonDance = true } },
            )
            Spacer(Modifier.height(10.dp))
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
            }
        }
    }
    if (showSkyEvents) MoonAstronomySheet(selectedCell.noonMillis, selectedCity, strings.lang, onOpenCityPicker) { showSkyEvents = false }
    if (showTelescope) MoonBinocularsOverlay(shownMillis = selectedCell.noonMillis, lang = strings.lang, onDismiss = { showTelescope = false })
    if (showMoonDance) MoonDanceDialog(anchorEpochMillis = selectedCell.noonMillis, lang = strings.lang, onDismiss = { showMoonDance = false })
}

@Composable
private fun CalendarDayHero(
    cell: CalendarDayCell, marker: CalendarDaySkyMarker?, strings: LunariumStrings,
    onPreviewOnMoon: (Long) -> Unit, onOpenSky: () -> Unit, onOpenTelescope: () -> Unit, onOpenMoonDance: () -> Unit,
) {
    GlassCard {
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.clip(CircleShape).clickable(role = Role.Button) { onPreviewOnMoon(cell.noonMillis) }) {
                MoonDiskCanvas(
                    phase = cell.moonInfo.phase, illum = cell.moonInfo.illum, diskSize = 104.dp,
                    accessibilityLabel = strings.phases[cell.moonInfo.nameIndex], interactive = false, animateIdle = false,
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(formatNaturalDay(cell.noonMillis, strings.lang), color = LunariumColors.AccentGold, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Text(strings.phases[cell.moonInfo.nameIndex], color = LunariumColors.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Text("${formatPercent(cell.moonInfo.illum)} · ${formatAgeDays(cell.moonInfo.age, strings)}", color = LunariumColors.Muted, fontSize = 12.sp)
                Box(Modifier.height(16.dp), contentAlignment = Alignment.CenterStart) {
                    AnimatedContent(targetState = cell.quarter, transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) }, label = "heroQuarterLabel") { q ->
                        if (q != null) Text(strings.quarters[q.index], color = LunariumColors.ScrubGold, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        else Spacer(Modifier.height(16.dp))
                    }
                }
                marker?.summaryLabel?.let { summary ->
                    Text(summary, color = calendarHeroEventColor(marker), fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.height(2.dp))
                CalendarHeroActionRow(strings.lang, marker?.hasAnyDot == true, onOpenSky, onOpenTelescope, onOpenMoonDance)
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
    val baseBg = eventTint ?: Color(0x08FFFFFF)
    val selectedFill = if (isSelected && !cell.isToday) Modifier.background(Color(0x16FFFFFF)) else Modifier
    val cellBorder = when {
        cell.isToday -> Modifier.border(1.dp, LunariumColors.Text.copy(alpha = 0.55f), RoundedCornerShape(9.dp))
        isSelected -> Modifier.border(0.8.dp, LunariumColors.Text.copy(alpha = 0.28f), RoundedCornerShape(9.dp))
        else -> Modifier
    }
    val numColor = if (cell.isToday || isSelected) LunariumColors.Text else LunariumColors.Muted
    Box(
        modifier = modifier.height(46.dp).clip(RoundedCornerShape(9.dp)).background(baseBg).then(selectedFill).then(cellBorder).clickable(role = Role.Button, onClick = onClick).padding(2.dp),
    ) {
        Text(cell.dayOfMonth.toString(), color = numColor, fontSize = 10.sp, fontWeight = if (cell.isToday || isSelected || cell.quarter != null) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.align(Alignment.TopStart).padding(start = 2.dp))
        cell.quarter?.let { QuarterDot(it, sizeDp = 8.5f, modifier = Modifier.align(Alignment.TopEnd).padding(1.5.dp)) }
        Box(modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 1.dp), contentAlignment = Alignment.Center) {
            if (cell.quarter == MoonQuarter.FULL) {
                Canvas(Modifier.size(28.dp)) {
                    drawCircle(brush = Brush.radialGradient(listOf(Color(0x52F5E6B8), Color.Transparent)), radius = size.minDimension / 2f)
                }
            }
            MiniMoonCanvas(cell.moonInfo.phase, cell.moonInfo.illum, size = 22.dp, popProgress = popProgress)
        }
    }
}
