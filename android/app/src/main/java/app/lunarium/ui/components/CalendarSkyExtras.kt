package app.lunarium.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.*
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.astroCopyFor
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
fun CalendarHeroActionRow(
    lang: AppLanguage,
    hasSkyEvent: Boolean,
    onOpenSky: () -> Unit,
    onOpenTelescope: () -> Unit,
    onOpenMoonDance: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val isRu = lang == AppLanguage.RU
    val skyCd = if (isRu) "Звёздное небо и события" else "Starry sky dome and events"
    val scopeCd = if (isRu) "Телескоп" else "Telescope"
    val danceCd = if (isRu) "Танец Луны" else "Moon Dance"

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ObservatoryCircleButton(
            contentDescription = skyCd,
            highlighted = hasSkyEvent,
            onClick = { LunariumHaptics.tickSoftTap(view); onOpenSky() },
        ) { tint ->
            BigDipperIcon(color = tint, modifier = Modifier.size(19.dp))
        }
        ObservatoryCircleButton(
            contentDescription = scopeCd,
            highlighted = false,
            onClick = { LunariumHaptics.tickSoftTap(view); onOpenTelescope() },
        ) { tint ->
            TelescopeIcon(color = tint, modifier = Modifier.size(18.dp))
        }
        ObservatoryCircleButton(
            contentDescription = danceCd,
            highlighted = false,
            onClick = { LunariumHaptics.tickSoftTap(view); onOpenMoonDance() },
        ) { tint ->
            MoonDanceOrbitalIcon(color = tint, modifier = Modifier.size(19.dp))
        }
    }
}

@Composable
private fun ObservatoryCircleButton(
    contentDescription: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    icon: @Composable (Color) -> Unit,
) {
    val bg = if (highlighted) LunariumColors.AccentGold.copy(alpha = 0.14f) else Color(0x4D101524)
    val border = if (highlighted) LunariumColors.AccentGold.copy(alpha = 0.56f) else Color(0x3CD2DAE8)
    val tint = if (highlighted) LunariumColors.AccentGold else LunariumColors.Text.copy(alpha = 0.90f)
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, border, CircleShape)
            .semantics { this.contentDescription = contentDescription }
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        icon(tint)
    }
}

@Composable
fun CalendarEventLegend(lang: AppLanguage) {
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
