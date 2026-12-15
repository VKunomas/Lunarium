package app.lunarium.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.*
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.astroCopyFor
import app.lunarium.ui.i18n.formatKm
import app.lunarium.ui.i18n.formatLocalTime
import app.lunarium.ui.theme.LunariumColors
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

data class CalendarDaySkyMarker(
    val hasEclipse: Boolean = false,
    val hasMeteorPeak: Boolean = false,
    val hasConjunction: Boolean = false,
    val hasBlueMoon: Boolean = false,
    val summaryLabel: String? = null,
) {
    val hasAnyDot: Boolean get() = hasEclipse || hasMeteorPeak || hasConjunction || hasBlueMoon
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
        merge(dayOf(e.epochMillis), copy.eclipseTitle(e.body, e.kind)) { it.copy(hasEclipse = true) }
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
    return byDay
}

@Composable
fun CalendarSkyStrip(
    dayMillis: Long,
    marker: CalendarDaySkyMarker?,
    selectedCity: OfflineCity?,
    lang: AppLanguage,
    onOpenCityPicker: () -> Unit,
    onOpenSkyEvents: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val copy = remember(lang) { astroCopyFor(lang) }
    val isRu = lang == AppLanguage.RU
    val snap = remember(dayMillis) { LunarDistanceAndEvents.snapshot(dayMillis) }
    val cityTz = remember(selectedCity) { selectedCity?.let { TimeZone.getTimeZone(it.timeZoneId) } }
    val schedule = remember(dayMillis, selectedCity) {
        if (selectedCity != null && cityTz != null) {
            RiseSetSunMoonMath.computeDaySchedule(selectedCity.latDeg, selectedCity.lonDeg, dayMillis, cityTz)
        } else null
    }
    val distBadge = copy.distanceClassBadge(snap.distanceClass)

    Surface(
        color = LunariumColors.SurfaceGlass,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, LunariumColors.Border),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                val distText = buildString {
                    append("${copy.distanceLabel}: ${formatKm(snap.distanceKm, copy)}")
                    if (distBadge != null) append(" · $distBadge")
                }
                Text(distText, color = if (distBadge != null) LunariumColors.AccentGold else LunariumColors.Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Text(
                    text = "${copy.skyEventsButton} ›",
                    color = LunariumColors.AccentGold,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button, onClick = onOpenSkyEvents).padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
            if (marker?.summaryLabel != null) {
                Text(marker.summaryLabel, color = LunariumColors.AccentBlue, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
            if (selectedCity != null && cityTz != null && schedule != null) {
                Text(
                    text = "${selectedCity.displayName(isRu)}: ↑${formatLocalTime(schedule.moonriseMillis, cityTz)} ↓${formatLocalTime(schedule.moonsetMillis, cityTz)}",
                    color = LunariumColors.Text,
                    fontSize = 12.sp,
                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable(role = Role.Button, onClick = onOpenCityPicker),
                )
            } else {
                Text(
                    text = "${copy.pickCityLabel} ›",
                    color = LunariumColors.AccentBlue,
                    fontSize = 12.sp,
                    modifier = Modifier.clip(RoundedCornerShape(6.dp)).clickable(role = Role.Button, onClick = onOpenCityPicker),
                )
            }
        }
    }
}
