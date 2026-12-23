package app.lunarium.ui.screens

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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import app.lunarium.domain.astronomy.PerceptionMode
import app.lunarium.domain.astronomy.PersonalResonanceMath
import app.lunarium.ui.components.CalendarDaySkyMarker
import app.lunarium.ui.components.CalendarEventLegend
import app.lunarium.ui.components.CalendarHeroAstronomySummary
import app.lunarium.ui.components.CalendarNextPhasesMiniRow
import app.lunarium.ui.components.LunariumGoldIconCircleButton
import app.lunarium.ui.components.LunariumIcons
import app.lunarium.ui.components.QuarterDot
import app.lunarium.ui.components.buildMonthSkyMarkers
import app.lunarium.ui.components.calendarDayTintColor
import app.lunarium.ui.components.drawCalendarResonanceBar
import app.lunarium.ui.components.resolveCalendarSnapshotMillis
import app.lunarium.ui.components.resolveCalendarTimeZone
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.i18n.formatMonthYear
import app.lunarium.ui.moon.MiniMoonCanvas
import app.lunarium.ui.moon.MoonDiskCanvas
import app.lunarium.ui.sky.isSystemReducedMotion
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.TimeZone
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
    birthYmd: String? = null,
    perceptionMode: PerceptionMode = PerceptionMode.RHYTHM,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val reducedMotion = remember(context) { isSystemReducedMotion(context) }
    val effectiveTimeZone = remember(selectedCity?.timeZoneId) { resolveCalendarTimeZone(selectedCity?.timeZoneId) }
    val initCal = remember { Calendar.getInstance(effectiveTimeZone) }
    var viewYear by remember { mutableIntStateOf(initCal.get(Calendar.YEAR)) }
    var viewMonth by remember { mutableIntStateOf(initCal.get(Calendar.MONTH) + 1) }
    var selectedDay by remember { mutableIntStateOf(initCal.get(Calendar.DAY_OF_MONTH)) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var popDay by remember { mutableStateOf<Int?>(null) }
    val popProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) { while (true) { delay(30_000L); nowMillis = System.currentTimeMillis() } }

    val todayCal = remember(nowMillis, effectiveTimeZone) {
        Calendar.getInstance(effectiveTimeZone).apply { timeInMillis = nowMillis }
    }
    val todayYear = todayCal.get(Calendar.YEAR)
    val todayMonth = todayCal.get(Calendar.MONTH) + 1
    val todayDay = todayCal.get(Calendar.DAY_OF_MONTH)

    val grid = remember(viewYear, viewMonth, effectiveTimeZone, todayYear, todayMonth, todayDay) {
        LunarCalendarMath.buildMonthGrid(viewYear, viewMonth, todayMillis = nowMillis, timeZone = effectiveTimeZone)
    }
    val skyMarkers = remember(viewYear, viewMonth, strings.lang, effectiveTimeZone) {
        buildMonthSkyMarkers(viewYear, viewMonth, strings.lang, effectiveTimeZone)
    }
    val hasBirthDate = !birthYmd.isNullOrBlank()
    val waveDays = remember(viewYear, viewMonth, birthYmd, hasBirthDate) {
        if (hasBirthDate) PersonalResonanceMath.calendarWaveStrengths(birthYmd, viewYear, viewMonth) else emptyMap()
    }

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
        val c = Calendar.getInstance(effectiveTimeZone).apply { clear(); set(viewYear, viewMonth - 1, 1); add(Calendar.MONTH, delta) }
        viewYear = c.get(Calendar.YEAR)
        viewMonth = c.get(Calendar.MONTH) + 1
        selectedDay = if (viewYear == todayYear && viewMonth == todayMonth) todayDay else 1
    }

    val selectedCell = grid.days.firstOrNull { it.dayOfMonth == selectedDay } ?: grid.days.first()
    val snapshotMillis = resolveCalendarSnapshotMillis(selectedCell.isToday, selectedCell.noonMillis, nowMillis)
    val selectedSnapshot = remember(snapshotMillis, birthYmd, hasBirthDate) {
        if (hasBirthDate) PersonalResonanceMath.computeSnapshot(birthYmd, snapshotMillis) else null
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val viewportHeight = maxHeight
        Column(
            modifier = Modifier.fillMaxWidth().heightIn(min = viewportHeight).verticalScroll(rememberScrollState()).padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CalendarDayHero(
                selectedCell, skyMarkers[selectedCell.dayOfMonth], perceptionMode, strings, onPreviewOnMoon,
                alignmentPercent = selectedSnapshot?.alignmentPercent,
                alignmentFraction = selectedSnapshot?.alignmentFraction,
                timeZone = effectiveTimeZone,
            )
            GlassCard {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    LunariumGoldIconCircleButton(LunariumIcons.ChevronLeft, strings.prevMonthCd, { shiftMonth(-1) })
                    Text(formatMonthYear(viewYear, viewMonth, strings.lang), color = LunariumColors.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    LunariumGoldIconCircleButton(LunariumIcons.ChevronRight, strings.nextMonthCd, { shiftMonth(1) })
                }
                Spacer(Modifier.height(4.dp))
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
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    slots.chunked(7).forEach { week ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            week.forEach { cell ->
                                if (cell == null) Box(Modifier.weight(1f).height(39.dp))
                                else DayCellCard(
                                    cell = cell,
                                    isSelected = selectedCell.dayOfMonth == cell.dayOfMonth,
                                    marker = skyMarkers[cell.dayOfMonth],
                                    popProgress = if (popDay == cell.dayOfMonth) popProgress.value else 0f,
                                    waveStrength = waveDays[cell.dayOfMonth] ?: 0f,
                                    perceptionMode = perceptionMode,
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
                Spacer(Modifier.height(4.dp))
                CalendarEventLegend(strings.lang)
            }
        }
    }
}

@Composable
private fun CalendarDayHero(
    cell: CalendarDayCell,
    marker: CalendarDaySkyMarker?,
    perceptionMode: PerceptionMode,
    strings: LunariumStrings,
    onPreviewOnMoon: (Long) -> Unit,
    alignmentPercent: Int? = null,
    alignmentFraction: Float? = null,
    timeZone: TimeZone = TimeZone.getDefault(),
) {
    GlassCard(contentPadding = PaddingValues(start = 14.dp, top = 14.dp, end = 14.dp, bottom = 9.dp)) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.clip(CircleShape).clickable(role = Role.Button) { onPreviewOnMoon(cell.noonMillis) }) {
                    MoonDiskCanvas(
                        phase = cell.moonInfo.phase, illum = cell.moonInfo.illum, diskSize = 90.dp,
                        accessibilityLabel = strings.phases[cell.moonInfo.nameIndex], interactive = false, animateIdle = false,
                        perceptionMode = perceptionMode,
                    )
                }
                CalendarHeroAstronomySummary(
                    cell = cell, marker = marker, strings = strings, modifier = Modifier.weight(1f),
                    perceptionMode = perceptionMode, alignmentPercent = alignmentPercent, alignmentFraction = alignmentFraction,
                    timeZone = timeZone,
                )
            }
            CalendarNextPhasesMiniRow(cell.moonInfo.nextNewMillis, cell.moonInfo.nextFullMillis, strings, timeZone = timeZone)
        }
    }
}

@Composable
private fun DayCellCard(
    cell: CalendarDayCell,
    isSelected: Boolean,
    marker: CalendarDaySkyMarker?,
    popProgress: Float,
    waveStrength: Float,
    perceptionMode: PerceptionMode,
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
    val isScience = perceptionMode == PerceptionMode.SCIENCE
    val isMystic = perceptionMode == PerceptionMode.MYSTIC
    Box(
        modifier = modifier.height(39.dp).clip(RoundedCornerShape(9.dp)).background(baseBg).then(selectedFill).then(cellBorder).clickable(role = Role.Button, onClick = onClick).padding(2.dp),
    ) {
        Text(cell.dayOfMonth.toString(), color = numColor, fontSize = 10.sp, fontWeight = if (cell.isToday || isSelected || cell.quarter != null) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.align(Alignment.TopStart).padding(start = 2.dp))
        cell.quarter?.let { QuarterDot(it, sizeDp = 8.5f, modifier = Modifier.align(Alignment.TopEnd).padding(1.5.dp)) }
        Box(modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 3.5.dp), contentAlignment = Alignment.Center) {
            if (cell.quarter == MoonQuarter.FULL) {
                Canvas(Modifier.size(28.dp)) {
                    drawCircle(brush = Brush.radialGradient(listOf(Color(0x52F5E6B8), Color.Transparent)), radius = size.minDimension / 2f)
                }
            }
            if (isMystic && waveStrength >= 0.72f) {
                Canvas(Modifier.size(30.dp)) {
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color(0xFFD9953B).copy(alpha = 0.30f), Color(0xFFF6D580).copy(alpha = 0.14f), Color.Transparent)),
                        radius = size.minDimension / 2f,
                    )
                }
            }
            MiniMoonCanvas(cell.moonInfo.phase, cell.moonInfo.illum, size = 19.dp, popProgress = popProgress)
        }
        Canvas(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(3.5.dp)) {
            if (waveStrength > 0.04f) {
                val barW = size.width * (0.28f + 0.72f * waveStrength).coerceIn(0f, 1f)
                val barH = (if (isMystic) 3.dp else 2.5.dp).toPx()
                drawCalendarResonanceBar((size.width - barW) * 0.5f, size.height - barH, barW, barH, isMystic, waveStrength, compact = true)
            } else if (isScience && cell.quarter != null) {
                val w = 12.dp.toPx().coerceAtMost(size.width * 0.6f)
                val h = 1.4.dp.toPx()
                drawRoundRect(Color(0xFFB8D4F8).copy(alpha = 0.56f), Offset((size.width - w) * 0.5f, size.height - h), Size(w, h), CornerRadius(h * 0.5f))
            }
        }
    }
}
