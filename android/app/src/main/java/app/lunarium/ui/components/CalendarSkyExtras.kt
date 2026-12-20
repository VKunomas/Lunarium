package app.lunarium.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.*
import app.lunarium.ui.i18n.*
import app.lunarium.ui.theme.LunariumColors
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

data class CalendarDaySkyMarker(
    val hasEclipse: Boolean = false,
    val hasBloodMoon: Boolean = false,
    val hasMeteorPeak: Boolean = false,
    val hasConjunction: Boolean = false,
    val hasBlueMoon: Boolean = false,
    val hasSupermoon: Boolean = false,
    val summaryLabel: String? = null,
) {
    val hasAnyDot: Boolean
        get() = hasEclipse || hasBloodMoon || hasMeteorPeak || hasConjunction || hasBlueMoon || hasSupermoon
}

fun calendarDayTintColor(marker: CalendarDaySkyMarker?): Color? = when {
    marker == null -> null
    marker.hasBloodMoon -> Color(0x3AD9533F)
    marker.hasSupermoon -> Color(0x2EF5C869)
    marker.hasBlueMoon -> Color(0x3069C3FF)
    marker.hasEclipse || marker.hasMeteorPeak || marker.hasConjunction -> Color(0x28D8C89E)
    else -> null
}

fun calendarHeroEventColor(marker: CalendarDaySkyMarker?): Color = when {
    marker?.hasBloodMoon == true -> Color(0xFFE05A47)
    marker?.hasSupermoon == true -> Color(0xFFF5C869)
    marker?.hasBlueMoon == true -> Color(0xFF69C3FF)
    marker?.hasAnyDot == true -> LunariumColors.AccentGold
    else -> LunariumColors.Muted
}

fun buildMonthSkyMarkers(
    year: Int,
    month1Based: Int,
    lang: AppLanguage,
    timeZone: TimeZone = TimeZone.getDefault(),
): Map<Int, CalendarDaySkyMarker> {
    val copy = astroCopyFor(lang)
    val startCal = Calendar.getInstance(timeZone).apply { clear(); set(year, month1Based - 1, 1, 0, 0, 0) }
    val startMs = startCal.timeInMillis
    startCal.add(Calendar.MONTH, 1)
    val endMs = startCal.timeInMillis

    val byDay = HashMap<Int, CalendarDaySkyMarker>()
    fun merge(day: Int, label: String, update: (CalendarDaySkyMarker) -> CalendarDaySkyMarker) {
        val cur = byDay[day] ?: CalendarDaySkyMarker()
        val combined = if (cur.summaryLabel == null) label else "${cur.summaryLabel} · $label"
        byDay[day] = update(cur).copy(summaryLabel = combined)
    }
    fun dayOf(ms: Long): Int = Calendar.getInstance(timeZone).apply { timeInMillis = ms }.get(Calendar.DAY_OF_MONTH)

    for (e in EclipseCalculator.eclipsesInMonth(year, month1Based, timeZone)) {
        val isLunar = e.body == EclipseBody.LUNAR
        merge(dayOf(e.epochMillis), copy.eclipseTitle(e.body, e.kind)) {
            it.copy(hasEclipse = true, hasBloodMoon = it.hasBloodMoon || isLunar)
        }
    }
    for (s in MeteorShowerCatalog.showersForYear(year, startMs, timeZone)) {
        if (s.peakMillis in startMs until endMs) {
            merge(dayOf(s.peakMillis), copy.showerName(s.shower.id)) { it.copy(hasMeteorPeak = true) }
        }
    }
    for (c in PlanetaryConjunctionMath.findConjunctions(startMs, endMs, maxSeparationDeg = 5.5)) {
        val sep = String.format(Locale.US, "%.1f°", c.separationDeg)
        merge(dayOf(c.epochMillis), "${copy.planetName(c.planet)} $sep") { it.copy(hasConjunction = true) }
    }
    LunarDistanceAndEvents.blueMoonInMonth(year, month1Based, timeZone)?.let { blue ->
        merge(blue.day, copy.blueMoonBadge) { it.copy(hasBlueMoon = true) }
    }
    for (q in MoonCalculator.quarterMarksForMonth(year, month1Based, timeZone)) {
        if (q.quarter == MoonQuarter.FULL &&
            LunarDistanceAndEvents.snapshot(q.epochMillis).distanceClass == MoonDistanceClass.SUPERMOON
        ) {
            merge(q.day, copy.supermoonBadge) { it.copy(hasSupermoon = true) }
        }
    }
    return byDay
}

@Composable
fun CalendarHeroAstronomySummary(
    cell: CalendarDayCell,
    marker: CalendarDaySkyMarker?,
    strings: LunariumStrings,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                formatNaturalDay(cell.noonMillis, strings.lang),
                color = LunariumColors.AccentGold, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false,
            )
            AnimatedContent(
                targetState = cell.quarter,
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                label = "heroQuarterLabel",
            ) { q ->
                if (q != null) {
                    Text(
                        "· ${strings.quarters[q.index]}",
                        color = LunariumColors.ScrubGold, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Text(strings.phases[cell.moonInfo.nameIndex], color = LunariumColors.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("${formatPercent(cell.moonInfo.illum)} · ${formatAgeDays(cell.moonInfo.age, strings)}", color = LunariumColors.Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        marker?.summaryLabel?.let { summary ->
            Text(summary, color = calendarHeroEventColor(marker), fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun CalendarNextPhasesMiniRow(
    nextNewMillis: Long,
    nextFullMillis: Long,
    strings: LunariumStrings,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0x0AFFFFFF))
            .border(0.75.dp, LunariumColors.Border, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CalendarPhaseStatCell(strings.nextNew, formatCompactDateTime(nextNewMillis, strings.lang), Modifier.weight(1f))
        CalendarPhaseStatCell(strings.nextFull, formatCompactDateTime(nextFullMillis, strings.lang), Modifier.weight(1f))
    }
}

@Composable
private fun CalendarPhaseStatCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(label, color = LunariumColors.Muted, fontSize = 9.5.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        Text(value, color = LunariumColors.Text, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalendarEventLegend(
    lang: AppLanguage,
) {
    val isRu = lang == AppLanguage.RU
    val items = listOf(
        CalendarDaySkyMarker(hasBloodMoon = true) to if (isRu) "Затмение" else "Eclipse",
        CalendarDaySkyMarker(hasSupermoon = true) to if (isRu) "Суперлуние" else "Supermoon",
        CalendarDaySkyMarker(hasBlueMoon = true) to if (isRu) "Голубая" else "Blue",
        CalendarDaySkyMarker(hasEclipse = true) to if (isRu) "Событие" else "Event",
    )
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        items.forEachIndexed { idx, (marker, label) ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (idx > 0) Text("·", color = LunariumColors.Muted, fontSize = 9.5.sp)
                val tint = calendarDayTintColor(marker) ?: Color.Transparent
                Box(Modifier.size(6.dp).clip(CircleShape).background(tint).border(0.75.dp, tint.copy(alpha = 0.72f), CircleShape))
                Text(label, color = LunariumColors.Muted, fontSize = 9.5.sp, maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
fun QuarterDot(quarter: MoonQuarter, sizeDp: Float, modifier: Modifier = Modifier) {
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
