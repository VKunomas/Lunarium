package app.lunarium.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.CalendarDayCell
import app.lunarium.domain.astronomy.LunarCalendarMath
import app.lunarium.domain.astronomy.MoonQuarter
import app.lunarium.ui.components.LunariumIcons
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.i18n.formatAgeDays
import app.lunarium.ui.i18n.formatMonthYear
import app.lunarium.ui.i18n.formatPercent
import app.lunarium.ui.i18n.formatShortDate
import app.lunarium.ui.moon.MiniMoonCanvas
import app.lunarium.ui.sky.isSystemReducedMotion
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.delay
import java.util.Calendar
import kotlin.random.Random

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalendarScreen(strings: LunariumStrings, onPreviewOnMoon: (Long) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val reducedMotion = remember(context) { isSystemReducedMotion(context) }
    val initCal = remember { Calendar.getInstance() }
    val todayYear = initCal.get(Calendar.YEAR)
    val todayMonth = initCal.get(Calendar.MONTH) + 1

    var viewYear by remember { mutableIntStateOf(todayYear) }
    var viewMonth by remember { mutableIntStateOf(todayMonth) }
    var selectedDay by remember { mutableStateOf<Int?>(null) }
    var popDay by remember { mutableStateOf<Int?>(null) }
    val popProgress = remember { Animatable(0f) }

    val grid = remember(viewYear, viewMonth) { LunarCalendarMath.buildMonthGrid(viewYear, viewMonth) }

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
        val c = Calendar.getInstance().apply { clear(); set(viewYear, viewMonth - 1, 1); add(Calendar.MONTH, delta) }
        viewYear = c.get(Calendar.YEAR); viewMonth = c.get(Calendar.MONTH) + 1; selectedDay = null
    }

    val selectedCell = selectedDay?.let { d -> grid.days.firstOrNull { it.dayOfMonth == d } }

    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        CalendarHeader(
            title = strings.calendarTitle, monthLabel = formatMonthYear(viewYear, viewMonth, strings.lang),
            currentLabel = strings.currentMonth, prevCd = strings.prevMonthCd, nextCd = strings.nextMonthCd,
            onPrev = { shiftMonth(-1) }, onNext = { shiftMonth(1) },
            onCurrent = { viewYear = todayYear; viewMonth = todayMonth; selectedDay = null },
        )

        GlassCard {
            Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                strings.weekdays.forEach { wd ->
                    Text(wd, color = LunariumColors.Muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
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
                            if (cell == null) Box(Modifier.weight(1f).height(54.dp))
                            else DayCellCard(
                                cell = cell, isSelected = selectedDay == cell.dayOfMonth,
                                popProgress = if (popDay == cell.dayOfMonth) popProgress.value else 0f,
                                onClick = { selectedDay = if (selectedDay == cell.dayOfMonth) null else cell.dayOfMonth },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                MoonQuarter.entries.forEach { q ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        QuarterDot(q, sizeDp = 9)
                        Text(strings.quarters[q.index], color = LunariumColors.Muted, fontSize = 11.sp)
                    }
                }
            }
        }

        AnimatedVisibility(visible = selectedCell != null, enter = fadeIn(), exit = fadeOut()) {
            selectedCell?.let { cell -> DayDetailCard(cell, strings, onPreviewOnMoon) }
        }
    }
}

@Composable
private fun DayDetailCard(cell: CalendarDayCell, strings: LunariumStrings, onPreviewOnMoon: (Long) -> Unit) {
    val quarterSuffix = cell.quarter?.let { " — ${strings.quarters[it.index]}" }.orEmpty()
    val detail = "${formatShortDate(cell.noonMillis, strings.lang)}: ${strings.phases[cell.moonInfo.nameIndex]}, ${formatPercent(cell.moonInfo.illum)}$quarterSuffix"
    Surface(
        color = Color(0xD10C1020), shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, LunariumColors.AccentGold.copy(alpha = 0.38f)), modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(detail, color = LunariumColors.Text, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${strings.age}: ${formatAgeDays(cell.moonInfo.age, strings)}", color = LunariumColors.Muted, fontSize = 12.sp)
                OutlinedButton(
                    onClick = { onPreviewOnMoon(cell.noonMillis) }, shape = CircleShape,
                    border = BorderStroke(1.dp, LunariumColors.AccentGold.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = LunariumColors.AccentGold.copy(alpha = 0.14f), contentColor = LunariumColors.AccentGold),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp), modifier = Modifier.height(34.dp),
                ) { Text(strings.viewOnMoon, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}

@Composable
private fun CalendarHeader(
    title: String, monthLabel: String, currentLabel: String, prevCd: String, nextCd: String,
    onPrev: () -> Unit, onNext: () -> Unit, onCurrent: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, color = LunariumColors.Text, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
            OutlinedButton(
                onClick = onCurrent, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, LunariumColors.Border),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = Color(0x0AFFFFFF), contentColor = LunariumColors.Muted),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp), modifier = Modifier.height(36.dp),
            ) { Text(currentLabel, fontSize = 12.sp) }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            NavCircleBtn(LunariumIcons.ChevronLeft, prevCd, onPrev)
            Text(monthLabel, color = LunariumColors.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            NavCircleBtn(LunariumIcons.ChevronRight, nextCd, onNext)
        }
    }
}

@Composable
private fun NavCircleBtn(icon: ImageVector, cd: String, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(42.dp).clip(RoundedCornerShape(10.dp)).background(Color(0x0AFFFFFF)).border(1.dp, LunariumColors.Border, RoundedCornerShape(10.dp)),
    ) { Icon(icon, contentDescription = cd, tint = LunariumColors.Text, modifier = Modifier.size(18.dp)) }
}

@Composable
private fun DayCellCard(cell: CalendarDayCell, isSelected: Boolean, popProgress: Float, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val borderColor = when { isSelected -> LunariumColors.AccentGold.copy(alpha = 0.85f); cell.isToday -> LunariumColors.AccentBlue.copy(alpha = 0.7f); else -> Color.Transparent }
    val bgColor = when { isSelected -> LunariumColors.AccentGold.copy(alpha = 0.14f); cell.isToday -> LunariumColors.AccentBlue.copy(alpha = 0.09f); else -> Color(0x08FFFFFF) }
    val numColor = when { isSelected -> LunariumColors.AccentGold; cell.isToday -> LunariumColors.AccentBlue; else -> LunariumColors.Muted }
    Box(
        modifier = modifier.height(54.dp).clip(RoundedCornerShape(9.dp)).background(bgColor).border(1.dp, borderColor, RoundedCornerShape(9.dp)).clickable(role = Role.Button, onClick = onClick).padding(3.dp),
    ) {
        Text(cell.dayOfMonth.toString(), color = numColor, fontSize = 10.sp, fontWeight = if (cell.isToday || isSelected) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.align(Alignment.TopStart).padding(start = 2.dp))
        cell.quarter?.let { QuarterDot(it, sizeDp = 6, modifier = Modifier.align(Alignment.TopEnd).padding(2.dp)) }
        MiniMoonCanvas(cell.moonInfo.phase, cell.moonInfo.illum, size = 26.dp, popProgress = popProgress, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp))
    }
}

@Composable
private fun QuarterDot(quarter: MoonQuarter, sizeDp: Int, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(sizeDp.dp)) {
        val r = size.minDimension / 2f; val dark = Color(0xFF2B3248); val lit = Color(0xFFE9E3CF); val rim = Color(0xFF8A93AD)
        when (quarter) {
            MoonQuarter.NEW -> { drawCircle(dark, r); drawCircle(rim, r, style = Stroke(1f * density)) }
            MoonQuarter.FIRST_QUARTER -> { drawCircle(dark, r); drawArc(lit, -90f, 180f, true, Offset.Zero, Size(r * 2f, r * 2f)); drawCircle(rim, r, style = Stroke(1f * density)) }
            MoonQuarter.FULL -> drawCircle(Color(0xFFF1E9CC), r)
            MoonQuarter.LAST_QUARTER -> { drawCircle(dark, r); drawArc(lit, 90f, 180f, true, Offset.Zero, Size(r * 2f, r * 2f)); drawCircle(rim, r, style = Stroke(1f * density)) }
        }
    }
}
