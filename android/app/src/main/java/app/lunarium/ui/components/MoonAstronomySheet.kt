package app.lunarium.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.*
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.*
import app.lunarium.ui.sky.SkyCompassNeedleIcon
import app.lunarium.ui.sky.SkyOrientationHud
import app.lunarium.ui.sky.isSkyCompassAvailable
import app.lunarium.ui.sky.rememberSkyCompassHeading
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun MoonAstronomySheet(
    anchorMillis: Long,
    selectedCity: OfflineCity?,
    lang: AppLanguage,
    onOpenCityPicker: () -> Unit,
    blueSpaceBackdrop: Boolean = false,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val copy = remember(lang) { astroCopyFor(lang) }
    val isRu = lang == AppLanguage.RU
    val cityTz = remember(selectedCity) { selectedCity?.let { TimeZone.getTimeZone(it.timeZoneId) } ?: TimeZone.getDefault() }
    val lat = selectedCity?.latDeg ?: SkyDomeMath.DEFAULT_SKY_LAT_DEG
    val lon = selectedCity?.lonDeg ?: SkyDomeMath.DEFAULT_SKY_LON_DEG

    val defaultPose = remember(anchorMillis, lat, lon) {
        val mh = SkyDomeMath.moonHorizontal(anchorMillis, lat, lon)
        SkyDomeMath.defaultSkyView(mh.azDeg, mh.altDeg)
    }
    var viewAzDeg by remember(defaultPose) { mutableDoubleStateOf(defaultPose.azDeg) }
    var fovDeg by remember { mutableDoubleStateOf(SkyDomeMath.DEFAULT_ATLAS_FOV_DEG) }
    val viewAltDeg = SkyDomeMath.horizonAnchoredAltDeg(fovDeg)
    var resetJob by remember { mutableStateOf<Job?>(null) }
    var showConstellationLines by remember { mutableStateOf(false) }
    var compassEnabled by remember { mutableStateOf(false) }
    val compassAvailable = remember(context) { isSkyCompassAvailable(context) }
    var eventsExpanded by remember { mutableStateOf(false) }

    val compassHeading = rememberSkyCompassHeading(enabled = compassEnabled && compassAvailable, latDeg = lat, lonDeg = lon)
    LaunchedEffect(compassEnabled, compassHeading) {
        if (compassEnabled && compassHeading != null) {
            resetJob?.cancel()
            viewAzDeg = compassHeading.azDeg
        }
    }

    BackHandler { if (eventsExpanded) eventsExpanded = false else onDismiss() }

    val skyFrame = remember(anchorMillis, lat, lon, viewAzDeg, viewAltDeg, fovDeg, selectedCity) {
        SkyDomeMath.projectSkyAtlas(anchorMillis, lat, lon, viewAzDeg, viewAltDeg, fovDeg, selectedCity == null)
    }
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
    val hasNearbyEvent = remember(anchorMillis, eclipses, showers, conjunctions, specialMoons) {
        val win = 14L * 86_400_000L
        eclipses.any { it.epochMillis - anchorMillis in 0..win * 3 } || showers.any { it.peakMillis - anchorMillis in 0..win } ||
            conjunctions.any { it.epochMillis - anchorMillis in 0..win } || specialMoons.any { it.epochMillis - anchorMillis in 0..win }
    }

    val blockerInteraction = remember { MutableInteractionSource() }
    Box(
        Modifier.fillMaxSize().background(if (blueSpaceBackdrop) Color(0xFF030612) else Color(0xFF000000))
            .clickable(interactionSource = blockerInteraction, indication = null) {}
            .pointerInput(Unit) {
                awaitPointerEventScope { while (true) { awaitPointerEvent().changes.forEach { it.consume() } } }
            },
    ) {
        SkyAtlasFullScreenCanvas(
            frame = skyFrame, lang = lang, showConstellationLines = showConstellationLines,
            blueSpaceBackdrop = blueSpaceBackdrop,
            onPanZoom = { dAz, _, zoom ->
                resetJob?.cancel()
                if (compassEnabled) compassEnabled = false
                viewAzDeg = LunarDistanceAndEvents.normalizeDeg(viewAzDeg + dAz)
                if (abs(zoom - 1f) > 0.002f) {
                    fovDeg = SkyDomeMath.clampAtlasFov(fovDeg / zoom.toDouble())
                }
            },
            onDoubleTapReset = {
                LunariumHaptics.tickSoftTap(view)
                resetJob?.cancel()
                compassEnabled = false
                val startAz = viewAzDeg; val dAz = ((defaultPose.azDeg - startAz + 540.0) % 360.0) - 180.0
                val startFov = fovDeg; val dFov = SkyDomeMath.DEFAULT_ATLAS_FOV_DEG - startFov
                resetJob = scope.launch {
                    Animatable(0f).animateTo(1f, tween(420, easing = FastOutSlowInEasing)) {
                        viewAzDeg = LunarDistanceAndEvents.normalizeDeg(startAz + dAz * value)
                        fovDeg = SkyDomeMath.clampAtlasFov(startFov + dFov * value)
                    }
                }
            },
            modifier = Modifier.fillMaxSize(),
        )

        Row(
            modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)).padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val coordsText = formatAtlasLatLon(lat, lon, isRu)
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                Row(
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.clip(RoundedCornerShape(18.dp)).background(LunariumColors.SurfaceGlass).border(1.dp, LunariumColors.Border, RoundedCornerShape(18.dp))
                        .clickable(role = Role.Button) { onOpenCityPicker() }.padding(horizontal = 10.dp, vertical = 7.dp),
                ) {
                    LocationPinIcon(color = LunariumColors.AccentGold, modifier = Modifier.size(14.dp))
                    if (selectedCity != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(selectedCity.displayName(isRu), color = LunariumColors.Text, fontSize = 12.5.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold)
                            Text(coordsText, color = LunariumColors.AccentSilver, fontSize = 11.5.sp, lineHeight = 13.sp, fontWeight = FontWeight.Medium)
                        }
                    } else {
                        Text(coordsText, color = LunariumColors.Text, fontSize = 12.5.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            AtlasTogglePill(showConstellationLines, copy.skyConstellationsLabel, { LunariumHaptics.tickSoftTap(view); showConstellationLines = !showConstellationLines }) { fg ->
                BigDipperIcon(color = fg, modifier = Modifier.size(13.dp))
            }
            LunariumGoldCloseButton(onClick = onDismiss, contentDescription = copy.closeLabel)
        }

        Column(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                .padding(horizontal = 14.dp).padding(bottom = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SkyOrientationHud(viewAzDeg = skyFrame.viewAzDeg, viewAltDeg = skyFrame.viewAltDeg, isRu = isRu)
            AnimatedVisibility(
                visible = eventsExpanded,
                enter = fadeIn(tween(220)) + expandVertically(expandFrom = Alignment.Bottom),
                exit = fadeOut(tween(180)) + shrinkVertically(shrinkTowards = Alignment.Bottom),
            ) {
                SkyEventsDrawerContent(
                    copy = copy, lang = lang, cityTz = cityTz, selectedCity = selectedCity, schedule = schedule,
                    moon = skyFrame.moon, eclipses = eclipses, showers = showers, conjunctions = conjunctions,
                    specialMoons = specialMoons,
                    onCollapse = { LunariumHaptics.tickSoftTap(view); eventsExpanded = false },
                    onPickCity = { onOpenCityPicker() },
                )
            }
            if (!eventsExpanded) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (compassAvailable) {
                        AtlasTogglePill(
                            active = compassEnabled,
                            label = copy.skyCompassLabel,
                            onClick = { LunariumHaptics.tickSoftTap(view); resetJob?.cancel(); compassEnabled = !compassEnabled },
                            icon = { fg -> SkyCompassNeedleIcon(color = fg, modifier = Modifier.size(13.dp)) },
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.clip(CircleShape).background(LunariumColors.SurfaceGlass).border(1.dp, LunariumColors.Border, CircleShape)
                            .clickable(role = Role.Button) { LunariumHaptics.tickSoftTap(view); eventsExpanded = true }.padding(horizontal = 16.dp, vertical = 9.dp),
                    ) {
                        if (hasNearbyEvent) Box(Modifier.size(6.dp).clip(CircleShape).background(LunariumColors.ScrubGold))
                        Text(if (isRu) "События неба ▲" else "Sky events ▲", color = LunariumColors.Text, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Composable private fun SkyEventsDrawerContent(
    copy: LunariumAstroCopy, lang: AppLanguage, cityTz: TimeZone, selectedCity: OfflineCity?,
    schedule: SunMoonDaySchedule?, moon: SkyAtlasMoon, eclipses: List<EclipseEvent>,
    showers: List<MeteorShowerOccurrence>, conjunctions: List<PlanetConjunctionEvent>,
    specialMoons: List<SkyEvent>, onCollapse: () -> Unit, onPickCity: () -> Unit,
) {
    val isRu = lang == AppLanguage.RU
    Column(
        modifier = Modifier.fillMaxWidth().heightIn(max = 330.dp).clip(RoundedCornerShape(20.dp))
            .background(Color(0xDE0B0E18)).border(1.dp, LunariumColors.Border, RoundedCornerShape(20.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onCollapse), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(if (isRu) "События неба ▼" else "Sky events ▼", color = LunariumColors.Text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(formatMoonReadout(moon, isRu), color = if (moon.isAboveHorizon) LunariumColors.AccentGold else LunariumColors.AccentSilver, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
        Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SheetSectionHeader(copy.sunMoonSection)
            if (selectedCity == null || schedule == null) {
                Box(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0x0DFFFFFF))
                        .border(1.dp, LunariumColors.Border, RoundedCornerShape(12.dp)).clickable(onClick = onPickCity).padding(11.dp),
                ) { Text("${copy.pickCityForTimes} ›", color = LunariumColors.AccentGold, fontSize = 12.sp) }
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniTimeCell(copy.sunriseLabel, formatLocalTime(schedule.sunriseMillis, cityTz), Modifier.weight(1f))
                    MiniTimeCell(copy.sunsetLabel, formatLocalTime(schedule.sunsetMillis, cityTz), Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniTimeCell(copy.moonriseLabel, formatLocalTime(schedule.moonriseMillis, cityTz), Modifier.weight(1f))
                    MiniTimeCell(copy.moonsetLabel, formatLocalTime(schedule.moonsetMillis, cityTz), Modifier.weight(1f))
                }
                val ghM = formatWindow(schedule.morningGoldenHour, cityTz); val ghE = formatWindow(schedule.eveningGoldenHour, cityTz)
                Text("${copy.goldenHourLabel}: ${copy.morningShort} $ghM · ${copy.eveningShort} $ghE", color = LunariumColors.ScrubGold, fontSize = 11.5.sp)
            }
            HorizontalDivider(color = LunariumColors.Border)
            SheetSectionHeader(copy.eclipsesSection)
            if (eclipses.isEmpty()) Text(copy.noneInWindow, color = LunariumColors.Muted, fontSize = 11.5.sp)
            else eclipses.forEach { SheetEventRow(formatNaturalDayMonth(it.epochMillis, lang), copy.eclipseTitle(it.body, it.kind), LunariumColors.AccentGold) }
            HorizontalDivider(color = LunariumColors.Border)
            SheetSectionHeader(copy.showersSection)
            if (showers.isEmpty()) Text(copy.noneInWindow, color = LunariumColors.Muted, fontSize = 11.5.sp)
            else showers.forEach { s ->
                SheetEventRow(formatNaturalDayMonth(s.peakMillis, lang), "${copy.showerName(s.shower.id)} · ${copy.zhrPrefix} ${s.shower.zhr} (${copy.moonlightLabel(s.moonlightQuality)})", LunariumColors.AccentSilver)
            }
            HorizontalDivider(color = LunariumColors.Border)
            SheetSectionHeader(copy.conjunctionsSection)
            if (conjunctions.isEmpty()) Text(copy.noneInWindow, color = LunariumColors.Muted, fontSize = 11.5.sp)
            else conjunctions.forEach { c ->
                val sep = String.format(Locale.US, "%.1f°", c.separationDeg)
                SheetEventRow(formatNaturalDayMonth(c.epochMillis, lang), "${copy.planetName(c.planet)} ($sep) · ${copy.directionHint(c.directionHint)}", LunariumColors.Text)
            }
            if (specialMoons.isNotEmpty()) {
                HorizontalDivider(color = LunariumColors.Border)
                SheetSectionHeader(copy.supermoonsSection)
                specialMoons.forEach { sm ->
                    val label = when (sm.kind) { SkyEventKind.BLUE_MOON -> copy.blueMoonBadge; SkyEventKind.SUPERMOON -> copy.supermoonBadge; else -> copy.micromoonBadge }
                    SheetEventRow(formatNaturalDayMonth(sm.epochMillis, lang), "$label · ${formatKm(sm.valueNumber, copy)}", LunariumColors.AccentGold)
                }
            }
        }
    }
}

@Composable
private fun AtlasTogglePill(active: Boolean, label: String, onClick: () -> Unit, icon: @Composable (Color) -> Unit) {
    val border = if (active) LunariumColors.AccentGold.copy(alpha = 0.82f) else LunariumColors.Border
    val bg = if (active) LunariumColors.AccentGold.copy(alpha = 0.24f) else LunariumColors.SurfaceGlass
    val fg = if (active) LunariumColors.AccentGold else LunariumColors.Muted
    Row(
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier.clip(CircleShape).background(bg).border(if (active) 1.2.dp else 1.dp, border, CircleShape)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 10.dp, vertical = 7.dp),
    ) {
        icon(fg)
        Text(label, color = fg, fontSize = 11.5.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1, softWrap = false)
    }
}

private fun formatMoonReadout(moon: SkyAtlasMoon, isRu: Boolean): String {
    val alt = moon.altDeg.roundToInt(); val az = ((moon.azDeg % 360.0) + 360.0) % 360.0
    val dirs = if (isRu) arrayOf("С", "СВ", "В", "ЮВ", "Ю", "ЮЗ", "З", "СЗ") else arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
    val dir = dirs[((az + 22.5) / 45.0).toInt() % 8]
    return if (isRu) "Луна $alt° · $dir" else "Moon $alt° · $dir"
}

@Composable private fun SheetSectionHeader(title: String) =
    Text(title, color = LunariumColors.AccentSilver, fontSize = 10.5.sp, letterSpacing = 0.8.sp, fontWeight = FontWeight.Medium)

@Composable private fun MiniTimeCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.clip(RoundedCornerShape(10.dp)).background(Color(0x0DFFFFFF)).padding(horizontal = 10.dp, vertical = 7.dp)) {
        Text(label, color = LunariumColors.Muted, fontSize = 10.sp)
        Text(value, color = LunariumColors.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable private fun SheetEventRow(dateText: String, title: String, accent: Color) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(dateText, color = accent, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(70.dp))
        Text(title, color = LunariumColors.Text, fontSize = 11.5.sp, lineHeight = 16.sp, modifier = Modifier.weight(1f))
    }
}

private fun formatWindow(w: TimeWindow?, tz: TimeZone): String =
    if (w == null) "—" else "${formatLocalTime(w.startMillis, tz)}–${formatLocalTime(w.endMillis, tz)}"

private fun formatAtlasLatLon(latDeg: Double, lonDeg: Double, isRu: Boolean): String {
    fun fmtDeg(v: Double): String {
        val a = abs(v)
        return if (abs(a - a.roundToInt()) < 0.05) "${a.roundToInt()}°" else "${String.format(Locale.US, "%.1f", a)}°"
    }
    val latDir = if (latDeg >= 0) (if (isRu) "с.ш." else "N") else (if (isRu) "ю.ш." else "S")
    val lonDir = if (lonDeg >= 0) (if (isRu) "в.д." else "E") else (if (isRu) "з.д." else "W")
    return "${fmtDeg(latDeg)} $latDir, ${fmtDeg(lonDeg)} $lonDir"
}

@Composable
private fun LocationPinIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height; val cx = w * 0.5f; val cy = h * 0.37f; val r = w * 0.33f
        val pinPath = Path().apply {
            fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd
            moveTo(cx + r * 0.866f, cy + r * 0.5f)
            quadraticTo(cx + r * 0.56f, h * 0.68f, cx, h * 0.94f)
            quadraticTo(cx - r * 0.56f, h * 0.68f, cx - r * 0.866f, cy + r * 0.5f)
            arcTo(Rect(cx - r, cy - r, cx + r, cy + r), 150f, 240f, false)
            close()
            addOval(Rect(cx - r * 0.42f, cy - r * 0.42f, cx + r * 0.42f, cy + r * 0.42f))
        }
        drawCircle(Color(0xFF0A0D16), radius = r * 0.42f, center = Offset(cx, cy))
        drawPath(pinPath, color)
    }
}
