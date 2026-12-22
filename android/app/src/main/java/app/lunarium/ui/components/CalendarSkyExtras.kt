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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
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
    val showerPrefix = if (lang == AppLanguage.RU) "Метеорный поток" else "Meteor shower"
    for (s in MeteorShowerCatalog.showersForYear(year, startMs, timeZone)) {
        if (s.peakMillis in startMs until endMs) {
            merge(dayOf(s.peakMillis), "$showerPrefix · ${copy.showerName(s.shower.id)}") { it.copy(hasMeteorPeak = true) }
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

fun calendarPhaseMatchLabel(
    perceptionMode: PerceptionMode,
    alignmentPercent: Int,
    lang: AppLanguage,
): String {
    val pct = alignmentPercent.coerceIn(0, 100)
    val isRu = lang == AppLanguage.RU
    return when (perceptionMode) {
        PerceptionMode.SCIENCE -> if (isRu) "Совпадение фаз · $pct%" else "Phase match · $pct%"
        PerceptionMode.RHYTHM -> if (isRu) "Лунный резонанс · $pct%" else "Lunar resonance · $pct%"
        PerceptionMode.MYSTIC -> if (isRu) "Созвучие с вашей Луной · $pct%" else "Lunar alignment · $pct%"
    }
}

fun calendarHeroMoonAgeLabel(ageDays: Double, strings: LunariumStrings): String =
    "${strings.age} · ${formatAgeDays(ageDays, strings)}"

@Composable
fun CalendarHeroAstronomySummary(
    cell: CalendarDayCell,
    marker: CalendarDaySkyMarker?,
    strings: LunariumStrings,
    modifier: Modifier = Modifier,
    perceptionMode: PerceptionMode = PerceptionMode.RHYTHM,
    alignmentPercent: Int? = null,
    alignmentFraction: Float? = null,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                formatNaturalDay(cell.noonMillis, strings.lang),
                color = LunariumColors.AccentGold, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false,
            )
            AnimatedContent(
                targetState = cell.quarter,
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                label = "heroQuarterLabel",
            ) { q ->
                if (q != null) {
                    Text(
                        "· ${strings.quarters[q.index]}",
                        color = LunariumColors.ScrubGold, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Text(strings.phases[cell.moonInfo.nameIndex], color = LunariumColors.Text, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(calendarHeroMoonAgeLabel(cell.moonInfo.age, strings), color = LunariumColors.Muted, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        CalendarHeroPhaseMatchSlot(perceptionMode, alignmentPercent, alignmentFraction, strings.lang)
        marker?.summaryLabel?.let { summary ->
            Text(
                summary,
                color = calendarHeroEventColor(marker),
                fontSize = 11.sp,
                lineHeight = 13.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

internal fun resolveCalendarSnapshotMillis(isToday: Boolean, noonMillis: Long, nowMillis: Long): Long =
    if (isToday) nowMillis else noonMillis

fun computeCalendarHeroBarFillFraction(rawFraction: Float, trackWidthPx: Float, minFillPx: Float): Float {
    if (!rawFraction.isFinite() || rawFraction <= 0f || !trackWidthPx.isFinite() || trackWidthPx <= 0f) return 0f
    val minFrac = if (minFillPx.isFinite() && minFillPx > 0f) (minFillPx / trackWidthPx).coerceIn(0f, 1f) else 0f
    return maxOf(rawFraction.coerceIn(0f, 1f), minFrac)
}

@Composable
private fun CalendarHeroPhaseMatchSlot(
    perceptionMode: PerceptionMode,
    alignmentPercent: Int?,
    alignmentFraction: Float?,
    lang: AppLanguage,
) {
    Box(modifier = Modifier.fillMaxWidth().heightIn(min = 26.dp), contentAlignment = Alignment.CenterStart) {
        if (alignmentPercent != null && alignmentFraction != null) {
            val isMystic = perceptionMode == PerceptionMode.MYSTIC
            val stops = if (isMystic) listOf(Color(0xFFC88B38), Color(0xFFE7C678), Color(0xFFF7E4AE))
            else listOf(Color(0xFFB98A3E), Color(0xFFDFC178), Color(0xFFF4E2B0))
            Column(modifier = Modifier.fillMaxWidth().padding(top = 1.dp, bottom = 2.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = calendarPhaseMatchLabel(perceptionMode, alignmentPercent, lang),
                    color = LunariumColors.Muted, fontSize = 11.sp, lineHeight = 12.5.sp,
                    fontWeight = FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Canvas(modifier = Modifier.fillMaxWidth().height(3.8.dp)) {
                    val cr = CornerRadius(size.height * 0.5f)
                    drawRoundRect(color = Color(0x16FFFFFF), size = Size(size.width, size.height), cornerRadius = cr)
                    val fillW = size.width * computeCalendarHeroBarFillFraction(alignmentFraction, size.width, 10.dp.toPx())
                    if (fillW > 0.5f) {
                        val glowPad = (if (isMystic) 1.5.dp else 1.2.dp).toPx()
                        val glowH = size.height + glowPad * 2f
                        drawRoundRect(Color(0xFFF2CF70).copy(alpha = if (isMystic) 0.24f else 0.17f), Offset(-glowPad * 0.4f, -glowPad), Size(fillW + glowPad * 0.8f, glowH), CornerRadius(glowH * 0.5f))
                        drawRoundRect(Brush.horizontalGradient(0f to stops[0], 0.56f to stops[1], 1f to stops[2], startX = 0f, endX = fillW), size = Size(fillW, size.height), cornerRadius = cr)
                        val capR = size.height * 0.5f
                        val tip = Offset((fillW - capR).coerceIn(0f, (size.width - capR).coerceAtLeast(0f)), capR)
                        val haloR = (if (isMystic) 5.0.dp else 4.5.dp).toPx()
                        val haloBrush = Brush.radialGradient(
                            0f to Color(0xFFFFF7D8).copy(alpha = if (isMystic) 0.72f else 0.62f),
                            0.45f to Color(0xFFFFE496).copy(alpha = if (isMystic) 0.28f else 0.22f),
                            1f to Color.Transparent, center = tip, radius = haloR,
                        )
                        drawCircle(brush = haloBrush, radius = haloR, center = tip)
                        drawCircle(color = Color(0xFFFFF7DF), radius = 2.0.dp.toPx(), center = tip)
                    }
                }
            }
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
            .clip(RoundedCornerShape(9.dp))
            .background(Color(0x0AFFFFFF))
            .border(0.75.dp, LunariumColors.Border, RoundedCornerShape(9.dp))
            .padding(horizontal = 10.dp, vertical = 4.5.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CalendarPhaseStatCell(strings.nextNew, formatCompactDateTime(nextNewMillis, strings.lang), Modifier.weight(1f))
        CalendarPhaseStatCell(strings.nextFull, formatCompactDateTime(nextFullMillis, strings.lang), Modifier.weight(1f))
    }
}

@Composable
private fun CalendarPhaseStatCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(label, color = LunariumColors.Muted, fontSize = 9.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        Text(value, color = LunariumColors.Text, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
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
