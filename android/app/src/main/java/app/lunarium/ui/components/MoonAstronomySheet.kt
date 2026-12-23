package app.lunarium.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.*
import app.lunarium.domain.copy.RussianMorphology
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.*
import app.lunarium.ui.sky.*
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.*
import java.util.*
import kotlin.math.*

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
    var viewAltDeg by remember { mutableDoubleStateOf(SkyDomeMath.horizonAnchoredAltDeg(fovDeg)) }
    var canvasAspectRatio by remember { mutableDoubleStateOf(SkyDomeMath.DEFAULT_COMPASS_ASPECT_RATIO) }
    var resetJob by remember { mutableStateOf<Job?>(null) }
    var altResetJob by remember { mutableStateOf<Job?>(null) }
    var showConstellationLines by remember { mutableStateOf(false) }
    val compassAvailable = remember(context) { isSkyCompassAvailable(context) }
    var compassEnabled by remember(compassAvailable) { mutableStateOf(compassAvailable) }
    var wasCompassEnabled by remember { mutableStateOf(false) }
    var pendingCompassFov by remember { mutableStateOf<Double?>(null) }
    var zoomResetState by remember { mutableStateOf(CompassZoomResetState()) }
    var eventsExpanded by remember { mutableStateOf(false) }

    val compassHeading = rememberSkyCompassHeading(enabled = compassEnabled && compassAvailable, latDeg = lat, lonDeg = lon)
    val currentCompassHeading by rememberUpdatedState(compassHeading)
    LaunchedEffect(compassEnabled) {
        if (compassEnabled) {
            resetJob?.cancel(); altResetJob?.cancel(); wasCompassEnabled = true
            val clampedFov = SkyDomeMath.clampCompassFov(fovDeg)
            pendingCompassFov = if (abs(clampedFov - fovDeg) > 0.05) clampedFov else null
            var lastNs = 0L
            while (true) withFrameNanos { ns ->
                val dt = if (lastNs == 0L) 0.016 else ((ns - lastNs) / 1_000_000_000.0).coerceIn(0.0, 0.033)
                lastNs = ns; val k = 1.0 - exp(-dt * 8.5)
                pendingCompassFov?.let { tgt ->
                    val dFov = tgt - fovDeg
                    if (abs(dFov) > 0.05) fovDeg += dFov * k else { fovDeg = tgt; pendingCompassFov = null }
                }
                currentCompassHeading?.let { h ->
                    val (nextReset, triggerReset) = shouldAutoResetCompassZoom(zoomResetState, true, fovDeg, h.rawAltDeg, ns / 1_000_000L)
                    zoomResetState = nextReset
                    if (triggerReset && resetJob?.isActive != true) {
                        pendingCompassFov = null
                        val startFov = fovDeg; val dFov = SkyDomeMath.DEFAULT_ATLAS_FOV_DEG - startFov
                        resetJob = scope.launch {
                            Animatable(0f).animateTo(1f, tween(COMPASS_ZOOM_RESET_ANIM_MS, easing = FastOutSlowInEasing)) {
                                fovDeg = SkyDomeMath.clampCompassFov(startFov + dFov * value)
                            }
                            resetJob = null
                        }
                    }
                    val dAz = SkyDomeMath.shortestAngleDeltaDeg(viewAzDeg, h.azDeg)
                    if (abs(dAz) > 0.005) viewAzDeg = LunarDistanceAndEvents.normalizeDeg(viewAzDeg + dAz * k)
                    val dAlt = SkyDomeMath.compassTargetAltDeg(h.altDeg, fovDeg, canvasAspectRatio) - viewAltDeg
                    if (abs(dAlt) > 0.005) viewAltDeg += dAlt * k
                }
            }
        } else if (wasCompassEnabled) {
            wasCompassEnabled = false; pendingCompassFov = null; zoomResetState = CompassZoomResetState(); altResetJob?.cancel()
            val startAlt = viewAltDeg; val targetAlt = SkyDomeMath.horizonAnchoredAltDeg(fovDeg)
            if (abs(targetAlt - startAlt) > 0.1) altResetJob = scope.launch {
                Animatable(0f).animateTo(1f, tween(380, easing = FastOutSlowInEasing)) { viewAltDeg = startAlt + (targetAlt - startAlt) * value }
                altResetJob = null
            } else viewAltDeg = targetAlt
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
    Box(Modifier.fillMaxSize().background(if (blueSpaceBackdrop) Color(0xFF030612) else Color(0xFF000000))
        .clickable(interactionSource = blockerInteraction, indication = null) {}
        .pointerInput(Unit) { awaitPointerEventScope { while (true) { awaitPointerEvent().changes.forEach { it.consume() } } } }) {
        SkyAtlasFullScreenCanvas(
            frame = skyFrame, lang = lang, showConstellationLines = showConstellationLines,
            blueSpaceBackdrop = blueSpaceBackdrop, compassActive = compassEnabled,
            onPanZoom = { dAz, _, zoom ->
                resetJob?.cancel()
                if (abs(zoom - 1f) > 0.002f) {
                    pendingCompassFov = null
                    zoomResetState = CompassZoomResetState(null, armed = true)
                    fovDeg = if (compassEnabled) SkyDomeMath.clampCompassFov(fovDeg / zoom.toDouble())
                    else SkyDomeMath.clampAtlasFov(fovDeg / zoom.toDouble())
                    if (!compassEnabled && altResetJob == null) viewAltDeg = SkyDomeMath.horizonAnchoredAltDeg(fovDeg)
                } else if (abs(dAz) > 0.0) {
                    if (compassEnabled) compassEnabled = false
                    viewAzDeg = LunarDistanceAndEvents.normalizeDeg(viewAzDeg + dAz)
                }
            },
            onDoubleTapReset = {
                LunariumHaptics.tickSoftTap(view)
                resetJob?.cancel()
                altResetJob?.cancel()
                compassEnabled = false
                val startAz = viewAzDeg; val dAz = ((defaultPose.azDeg - startAz + 540.0) % 360.0) - 180.0
                val startFov = fovDeg; val dFov = SkyDomeMath.DEFAULT_ATLAS_FOV_DEG - startFov
                val startAlt = viewAltDeg; val targetAlt = SkyDomeMath.horizonAnchoredAltDeg(SkyDomeMath.DEFAULT_ATLAS_FOV_DEG)
                resetJob = scope.launch {
                    Animatable(0f).animateTo(1f, tween(420, easing = FastOutSlowInEasing)) {
                        viewAzDeg = LunarDistanceAndEvents.normalizeDeg(startAz + dAz * value)
                        fovDeg = SkyDomeMath.clampAtlasFov(startFov + dFov * value)
                        viewAltDeg = startAlt + (targetAlt - startAlt) * value
                    }
                }
            },
            modifier = Modifier.fillMaxSize().onSizeChanged { if (it.width > 0 && it.height > 0) canvasAspectRatio = it.height.toDouble() / it.width.toDouble() },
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
                            Text(selectedCity.displayName(isRu), color = LunariumColors.Text, fontSize = 12.5.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(coordsText, color = LunariumColors.AccentSilver, fontSize = 11.5.sp, lineHeight = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    } else {
                        Text(coordsText, color = LunariumColors.Text, fontSize = 12.5.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            AtlasTogglePill(showConstellationLines, copy.skyConstellationsLabel, { LunariumHaptics.tickSoftTap(view); showConstellationLines = !showConstellationLines }) { fg ->
                BigDipperIcon(color = fg, modifier = Modifier.size(13.dp))
            }
            LunariumModalActionPair(topic = ModalHelpTopic.STAR_DOME, lang = lang, onClose = onDismiss)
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
                            active = compassEnabled, label = copy.skyCompassLabel, hero = true,
                            onClick = { LunariumHaptics.tickSoftTap(view); resetJob?.cancel(); compassEnabled = !compassEnabled },
                            icon = { fg -> SkyCompassNeedleIcon(color = fg, modifier = Modifier.size(14.dp)) },
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.height(LunariumNavTokens.CircleDiameter).clip(CircleShape).background(LunariumColors.SurfaceGlass).border(1.dp, LunariumColors.Border, CircleShape)
                            .clickable(role = Role.Button) { LunariumHaptics.tickSoftTap(view); eventsExpanded = true }.padding(horizontal = 12.dp),
                    ) {
                        if (hasNearbyEvent) Box(Modifier.size(6.dp).clip(CircleShape).background(LunariumColors.ScrubGold))
                        Text(if (isRu) "События неба ▲" else "Sky events ▲", color = LunariumColors.Text.copy(alpha = 0.78f), fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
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
    val drawerMaxHeight = (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * 0.5f).dp.coerceIn(330.dp, 560.dp)
    Column(
        modifier = Modifier.fillMaxWidth().heightIn(max = drawerMaxHeight).clip(RoundedCornerShape(20.dp))
            .background(Color(0xDE0B0E18)).border(1.dp, LunariumColors.Border, RoundedCornerShape(20.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onCollapse), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(if (isRu) "События неба ▼" else "Sky events ▼", color = LunariumColors.Text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(formatMoonReadout(moon, isRu), color = if (moon.isAboveHorizon) LunariumColors.AccentGold else LunariumColors.AccentSilver, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        }
        Column(modifier = Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SheetSectionHeader(copy.sunMoonSection)
            if (selectedCity == null || schedule == null) {
                Row(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0x0DFFFFFF)).border(1.dp, LunariumColors.Border, RoundedCornerShape(12.dp)).clickable(onClick = onPickCity).padding(11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(copy.pickCityForTimes, color = LunariumColors.AccentGold, fontSize = 12.sp, modifier = Modifier.weight(1f).padding(end = 8.dp))
                    LunariumVectorArrow(direction = LunariumArrowDirection.Right, color = LunariumColors.AccentGold, sizeDp = 13.dp, strokeWidthDp = 1.5.dp)
                }
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { MiniTimeCell(copy.sunriseLabel, formatLocalTime(schedule.sunriseMillis, cityTz), Modifier.weight(1f)); MiniTimeCell(copy.sunsetLabel, formatLocalTime(schedule.sunsetMillis, cityTz), Modifier.weight(1f)) }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { MiniTimeCell(copy.moonriseLabel, formatLocalTime(schedule.moonriseMillis, cityTz), Modifier.weight(1f)); MiniTimeCell(copy.moonsetLabel, formatLocalTime(schedule.moonsetMillis, cityTz), Modifier.weight(1f)) }
                Text("${copy.goldenHourLabel}: ${copy.morningShort} ${formatWindow(schedule.morningGoldenHour, cityTz)} · ${copy.eveningShort} ${formatWindow(schedule.eveningGoldenHour, cityTz)}", color = LunariumColors.ScrubGold, fontSize = 11.5.sp)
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
                val sep = if (isRu) "${RussianMorphology.formatDecimalRu(c.separationDeg, 1)}°" else String.format(Locale.US, "%.1f°", c.separationDeg)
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
private fun AtlasTogglePill(active: Boolean, label: String, onClick: () -> Unit, hero: Boolean = false, icon: @Composable (Color) -> Unit) {
    val border = if (active) LunariumColors.AccentGold.copy(if (hero) 0.92f else 0.82f) else if (hero) LunariumColors.AccentGold.copy(0.55f) else LunariumColors.Border
    val bg = when { hero && active -> LunariumColors.AccentGold.copy(0.28f); hero -> Color(0xD916120B); active -> LunariumColors.AccentGold.copy(0.24f); else -> LunariumColors.SurfaceGlass }
    val fg = when { hero && active -> Color(0xFFFFE299); hero -> LunariumColors.Text; active -> LunariumColors.AccentGold; else -> LunariumColors.Muted }
    val glow = if (hero && active) Modifier.shadow(10.dp, CircleShape, ambientColor = LunariumColors.AccentGold.copy(0.5f), spotColor = LunariumColors.AccentGold.copy(0.6f)) else Modifier
    Row(
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (hero) 6.dp else 5.dp),
        modifier = glow.height(LunariumNavTokens.CircleDiameter).clip(CircleShape).background(bg).border(if (hero && active) 1.4.dp else if (hero || active) 1.1.dp else 1.dp, border, CircleShape)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = if (hero) 16.dp else 11.dp),
    ) {
        icon(if (hero && !active) LunariumColors.AccentGold else fg)
        Text(label, color = fg, fontSize = if (hero) 12.5.sp else 11.5.sp, fontWeight = if (hero || active) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1, softWrap = false)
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
        return if (abs(a - a.roundToInt()) < 0.05) "${a.roundToInt()}°" else "${if (isRu) RussianMorphology.formatDecimalRu(a, 1) else String.format(Locale.US, "%.1f", a)}°"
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
