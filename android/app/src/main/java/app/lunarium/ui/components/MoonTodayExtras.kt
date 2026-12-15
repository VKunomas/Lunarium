package app.lunarium.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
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
import app.lunarium.domain.astronomy.LunarDistanceAndEvents
import app.lunarium.domain.astronomy.MoonDistanceClass
import app.lunarium.domain.astronomy.OfflineCity
import app.lunarium.domain.astronomy.RiseSetSunMoonMath
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.astroCopyFor
import app.lunarium.ui.i18n.formatKm
import app.lunarium.ui.i18n.formatLocalTime
import app.lunarium.ui.theme.LunariumColors
import java.util.Locale
import java.util.TimeZone

@Composable
fun MoonTodayExtras(
    shownMillis: Long,
    selectedCity: OfflineCity?,
    lang: AppLanguage,
    onOpenCityPicker: () -> Unit,
    onOpenSkyEvents: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val copy = remember(lang) { astroCopyFor(lang) }
    val isRu = lang == AppLanguage.RU
    val snap = remember(shownMillis / 3_600_000L) { LunarDistanceAndEvents.snapshot(shownMillis) }
    val isBlueMoon = remember(shownMillis / 86_400_000L) { LunarDistanceAndEvents.isCalendarBlueMoon(shownMillis) }
    val badge = when {
        isBlueMoon -> copy.blueMoonBadge
        snap.distanceClass != MoonDistanceClass.NORMAL -> copy.distanceClassBadge(snap.distanceClass)
        else -> null
    }
    val cityTz = remember(selectedCity) { selectedCity?.let { TimeZone.getTimeZone(it.timeZoneId) } }
    val schedule = remember(shownMillis / 3_600_000L, selectedCity) {
        if (selectedCity != null && cityTz != null) {
            RiseSetSunMoonMath.computeDaySchedule(selectedCity.latDeg, selectedCity.lonDeg, shownMillis, cityTz)
        } else null
    }

    Surface(
        color = LunariumColors.SurfaceGlass,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, LunariumColors.Border),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = "${copy.distanceLabel}: ${formatKm(snap.distanceKm, copy)} · ${String.format(Locale.US, "%.1f", snap.angularDiameterArcmin)}${copy.arcminUnit}",
                    color = LunariumColors.Muted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (badge != null) {
                    Text(
                        text = badge,
                        color = LunariumColors.AccentGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(LunariumColors.AccentGold.copy(alpha = 0.14f))
                            .border(1.dp, LunariumColors.AccentGold.copy(alpha = 0.45f), CircleShape)
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                if (selectedCity != null && cityTz != null && schedule != null) {
                    val rise = formatLocalTime(schedule.moonriseMillis, cityTz)
                    val set = formatLocalTime(schedule.moonsetMillis, cityTz)
                    Text(
                        text = "${selectedCity.displayName(isRu)}: ↑$rise ↓$set",
                        color = LunariumColors.Text,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button, onClick = onOpenCityPicker).padding(vertical = 2.dp),
                    )
                } else {
                    Text(
                        text = "${copy.pickCityLabel} ›",
                        color = LunariumColors.AccentBlue,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button, onClick = onOpenCityPicker).padding(vertical = 2.dp),
                    )
                }
                Text(
                    text = "${copy.skyEventsButton} ›",
                    color = LunariumColors.CountdownText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(LunariumColors.CountdownBg)
                        .border(1.dp, LunariumColors.CountdownBorder, RoundedCornerShape(10.dp))
                        .clickable(role = Role.Button, onClick = onOpenSkyEvents)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
    }
}
