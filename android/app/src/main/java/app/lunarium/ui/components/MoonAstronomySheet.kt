package app.lunarium.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import app.lunarium.domain.astronomy.*
import app.lunarium.ui.haptics.SuppressSkyAmbientHaptics
import app.lunarium.ui.i18n.*
import app.lunarium.ui.theme.LunariumColors
import java.util.Locale
import java.util.TimeZone

@Composable
fun MoonAstronomySheet(
    anchorMillis: Long,
    selectedCity: OfflineCity?,
    lang: AppLanguage,
    onOpenCityPicker: () -> Unit,
    onDismiss: () -> Unit,
) {
    val copy = remember(lang) { astroCopyFor(lang) }
    SuppressSkyAmbientHaptics()
    val isRu = lang == AppLanguage.RU
    val cityTz = remember(selectedCity) { selectedCity?.let { TimeZone.getTimeZone(it.timeZoneId) } ?: TimeZone.getDefault() }

    val schedule = remember(anchorMillis, selectedCity) {
        selectedCity?.let { RiseSetSunMoonMath.computeDaySchedule(it.latDeg, it.lonDeg, anchorMillis, cityTz) }
    }
    val eclipses = remember(anchorMillis) { EclipseCalculator.upcomingEclipses(anchorMillis, 540).take(4) }
    val showers = remember(anchorMillis) { MeteorShowerCatalog.upcomingShowers(anchorMillis, 180).take(4) }
    val conjunctions = remember(anchorMillis) { PlanetaryConjunctionMath.upcomingConjunctions(anchorMillis, 90).take(5) }
    val specialMoons = remember(anchorMillis) {
        SkyRadarMath.upcomingEvents(anchorMillis, 180).filter {
            it.kind == SkyEventKind.SUPERMOON || it.kind == SkyEventKind.MICROMOON || it.kind == SkyEventKind.BLUE_MOON
        }.take(4)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = LunariumColors.SurfaceElevated,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, LunariumColors.Border),
            modifier = Modifier.fillMaxWidth().heightIn(max = 580.dp),
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(copy.skyEventsTitle, color = LunariumColors.Text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    TextButton(onClick = onDismiss) { Text(copy.closeLabel, color = LunariumColors.AccentBlue, fontSize = 13.sp) }
                }
                Column(
                    modifier = Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SheetSectionHeader(copy.sunMoonSection)
                    if (selectedCity == null || schedule == null) {
                        Box(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                .background(Color(0x0DFFFFFF)).border(1.dp, LunariumColors.Border, RoundedCornerShape(12.dp))
                                .clickable { onDismiss(); onOpenCityPicker() }.padding(12.dp),
                        ) {
                            Text("${copy.pickCityForTimes} ›", color = LunariumColors.AccentGold, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    } else {
                        Text(
                            "${selectedCity.displayName(isRu)} · ${formatNaturalDayMonth(anchorMillis, lang, cityTz)}",
                            color = LunariumColors.AccentBlue, fontSize = 12.sp, fontWeight = FontWeight.Medium,
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MiniTimeCell(copy.sunriseLabel, formatLocalTime(schedule.sunriseMillis, cityTz), Modifier.weight(1f))
                            MiniTimeCell(copy.sunsetLabel, formatLocalTime(schedule.sunsetMillis, cityTz), Modifier.weight(1f))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MiniTimeCell(copy.moonriseLabel, formatLocalTime(schedule.moonriseMillis, cityTz), Modifier.weight(1f))
                            MiniTimeCell(copy.moonsetLabel, formatLocalTime(schedule.moonsetMillis, cityTz), Modifier.weight(1f))
                        }
                        val ghM = formatWindow(schedule.morningGoldenHour, cityTz)
                        val ghE = formatWindow(schedule.eveningGoldenHour, cityTz)
                        val bhM = formatWindow(schedule.morningBlueHour, cityTz)
                        val bhE = formatWindow(schedule.eveningBlueHour, cityTz)
                        Text("${copy.goldenHourLabel}: ${copy.morningShort} $ghM · ${copy.eveningShort} $ghE", color = LunariumColors.ScrubGold, fontSize = 12.sp)
                        Text("${copy.blueHourLabel}: ${copy.morningShort} $bhM · ${copy.eveningShort} $bhE", color = LunariumColors.AccentBlue, fontSize = 12.sp)
                    }

                    HorizontalDivider(color = LunariumColors.Border)
                    SheetSectionHeader(copy.eclipsesSection)
                    if (eclipses.isEmpty()) Text(copy.noneInWindow, color = LunariumColors.Muted, fontSize = 12.sp)
                    else eclipses.forEach { ev ->
                        SheetEventRow(
                            dateText = formatNaturalDayMonth(ev.epochMillis, lang),
                            title = copy.eclipseTitle(ev.body, ev.kind),
                            accent = LunariumColors.AccentGold,
                        )
                    }

                    HorizontalDivider(color = LunariumColors.Border)
                    SheetSectionHeader(copy.showersSection)
                    if (showers.isEmpty()) Text(copy.noneInWindow, color = LunariumColors.Muted, fontSize = 12.sp)
                    else showers.forEach { s ->
                        SheetEventRow(
                            dateText = formatNaturalDayMonth(s.peakMillis, lang),
                            title = "${copy.showerName(s.shower.id)} · ${copy.zhrPrefix} ${s.shower.zhr} (${copy.moonlightLabel(s.moonlightQuality)})",
                            accent = LunariumColors.AccentBlue,
                        )
                    }

                    HorizontalDivider(color = LunariumColors.Border)
                    SheetSectionHeader(copy.conjunctionsSection)
                    if (conjunctions.isEmpty()) Text(copy.noneInWindow, color = LunariumColors.Muted, fontSize = 12.sp)
                    else conjunctions.forEach { c ->
                        val sep = String.format(Locale.US, "%.1f°", c.separationDeg)
                        SheetEventRow(
                            dateText = formatNaturalDayMonth(c.epochMillis, lang),
                            title = "${copy.planetName(c.planet)} ($sep) · ${copy.directionHint(c.directionHint)}",
                            accent = LunariumColors.Text,
                        )
                    }

                    HorizontalDivider(color = LunariumColors.Border)
                    SheetSectionHeader(copy.supermoonsSection)
                    if (specialMoons.isEmpty()) Text(copy.noneInWindow, color = LunariumColors.Muted, fontSize = 12.sp)
                    else specialMoons.forEach { sm ->
                        val label = when (sm.kind) {
                            SkyEventKind.BLUE_MOON -> copy.blueMoonBadge
                            SkyEventKind.SUPERMOON -> copy.supermoonBadge
                            else -> copy.micromoonBadge
                        }
                        SheetEventRow(
                            dateText = formatNaturalDayMonth(sm.epochMillis, lang),
                            title = "$label · ${formatKm(sm.valueNumber, copy)}",
                            accent = LunariumColors.AccentGold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetSectionHeader(title: String) {
    Text(title, color = LunariumColors.Muted, fontSize = 11.sp, letterSpacing = 0.8.sp, fontWeight = FontWeight.Medium)
}

@Composable
private fun MiniTimeCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(10.dp)).background(Color(0x0AFFFFFF)).padding(horizontal = 10.dp, vertical = 7.dp)) {
        Text(label, color = LunariumColors.Muted, fontSize = 10.sp)
        Text(value, color = LunariumColors.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SheetEventRow(dateText: String, title: String, accent: Color) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(dateText, color = accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(74.dp))
        Text(title, color = LunariumColors.Text, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.weight(1f))
    }
}

private fun formatWindow(w: TimeWindow?, tz: TimeZone): String =
    if (w == null) "—" else "${formatLocalTime(w.startMillis, tz)}–${formatLocalTime(w.endMillis, tz)}"
