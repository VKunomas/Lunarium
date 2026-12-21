package app.lunarium.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import app.lunarium.data.UserProfilePrefs
import app.lunarium.domain.astronomy.BinocularVisibilityKind
import app.lunarium.domain.astronomy.LunarDistanceAndEvents
import app.lunarium.domain.astronomy.LunarFeaturesCatalog
import app.lunarium.domain.astronomy.LunarLibrationAndBinocularsMath
import app.lunarium.domain.astronomy.MoonCalculator
import app.lunarium.domain.astronomy.ProjectedLunarFeature
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.i18n.exploreCopyFor
import app.lunarium.ui.sky.isSystemReducedMotion
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.delay
import kotlin.math.atan
import kotlin.math.min
import kotlin.math.roundToInt

internal const val TELESCOPE_BASE_OPTICAL_MAGNIFICATION = 24f
private const val MOON_MEAN_DIAMETER_KM = 3474.8
private const val MOON_DEFAULT_DISTANCE_KM = 384_400.0
private const val VIEWING_DISTANCE_MM = 300.0
private const val MOON_DISC_VIEWPORT_RATIO = 0.965f

internal fun resolveShortSideDpi(vpW: Int, vpH: Int, xdpi: Float, ydpi: Float, densityDpi: Int): Float {
    val rawDpi = if (vpW <= vpH) xdpi else ydpi
    val fallback = if (densityDpi in 72..1200) densityDpi.toFloat() else 160f
    return if (rawDpi.isFinite() && rawDpi in 72f..1200f) rawDpi else fallback
}

internal fun computeBaseOpticalMagnification(
    vpW: Int,
    vpH: Int,
    xdpi: Float,
    ydpi: Float,
    densityDpi: Int,
    distanceKm: Double = MOON_DEFAULT_DISTANCE_KM,
): Float {
    val shortPx = min(vpW, vpH)
    if (shortPx <= 0) return TELESCOPE_BASE_OPTICAL_MAGNIFICATION
    val diskMm = MOON_DISC_VIEWPORT_RATIO * (shortPx / resolveShortSideDpi(vpW, vpH, xdpi, ydpi, densityDpi)) * 25.4f
    val safeDist = if (distanceKm.isFinite() && distanceKm > 10_000.0) distanceKm else MOON_DEFAULT_DISTANCE_KM
    val moonDeg = 2.0 * Math.toDegrees(atan((MOON_MEAN_DIAMETER_KM * 0.5) / safeDist))
    val apparentDeg = 2.0 * Math.toDegrees(atan((diskMm * 0.5) / VIEWING_DISTANCE_MM))
    return (apparentDeg / moonDeg).toFloat().coerceIn(12f, 60f)
}

internal fun opticalMagnification(zoom: Float, baseMag: Float = TELESCOPE_BASE_OPTICAL_MAGNIFICATION): Int {
    val safeZoom = if (zoom.isFinite()) zoom.coerceAtLeast(1f) else 1f
    val safeBase = if (baseMag.isFinite()) baseMag.coerceIn(12f, 60f) else TELESCOPE_BASE_OPTICAL_MAGNIFICATION
    return (safeZoom * safeBase).roundToInt()
}

internal fun formatOpticalMagnification(zoom: Float, baseMag: Float = TELESCOPE_BASE_OPTICAL_MAGNIFICATION): String =
    "${opticalMagnification(zoom, baseMag)}×"

@Composable
fun MoonBinocularsOverlay(shownMillis: Long, strings: LunariumStrings, initialFeatureId: String? = null, onDismiss: () -> Unit) =
    MoonBinocularsOverlay(shownMillis, strings.lang, initialFeatureId, onDismiss)

@Composable
fun MoonBinocularsOverlay(
    shownMillis: Long,
    lang: AppLanguage,
    initialFeatureId: String? = null,
    onDismiss: () -> Unit,
) {
    val view = LocalView.current
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val displayMetrics = context.resources.displayMetrics
    val reducedMotion = remember(context) { isSystemReducedMotion(context) }
    BackHandler(onBack = onDismiss)

    var twinkleSec by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withFrameNanos { ns ->
                val dt = if (lastNs == 0L) 0.016f else min(0.05f, (ns - lastNs) / 1_000_000_000f)
                lastNs = ns
                twinkleSec += dt
            }
        }
    }

    val copy = remember(lang) { exploreCopyFor(lang) }
    val info = remember(shownMillis / 60_000L) { MoonCalculator.info(shownMillis) }
    val libration = remember(shownMillis / 60_000L) { LunarLibrationAndBinocularsMath.computeLibration(shownMillis) }
    val distanceKm = remember(shownMillis / 60_000L) { LunarDistanceAndEvents.distanceKm(shownMillis) }
    val projected = remember(shownMillis / 60_000L) { LunarLibrationAndBinocularsMath.projectCatalogForStaticTexture(shownMillis) }
    val visibleToday = remember(shownMillis / 60_000L) {
        LunarLibrationAndBinocularsMath.visibleInBinoculars(shownMillis, features = LunarFeaturesCatalog.ALL, limit = 14)
    }

    var selectedId by remember(initialFeatureId) { mutableStateOf(initialFeatureId) }
    var cratersExpanded by remember { mutableStateOf(false) }
    var atmosphereStabilized by remember(reducedMotion) { mutableStateOf(reducedMotion) }
    var deepZoomArmed by rememberSaveable { mutableStateOf(true) }
    var deepZoomIdleHintShown by rememberSaveable { mutableStateOf(false) }
    var stabilizerAccentMode by rememberSaveable { mutableStateOf(OnboardingAccentMode.NONE) }
    var pendingAccentMode by remember { mutableStateOf(OnboardingAccentMode.NONE) }
    var atmosphereToastSeq by remember { mutableIntStateOf(0) }
    var showAtmosphereToast by remember { mutableStateOf(false) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var viewportSize by remember { mutableStateOf(IntSize(displayMetrics.widthPixels, displayMetrics.heightPixels)) }
    val baseMag = remember(viewportSize, distanceKm, displayMetrics.xdpi, displayMetrics.ydpi, displayMetrics.densityDpi) {
        computeBaseOpticalMagnification(viewportSize.width, viewportSize.height, displayMetrics.xdpi, displayMetrics.ydpi, displayMetrics.densityDpi, distanceKm)
    }
    var scaleKm by remember { mutableIntStateOf(500) }
    var scaleBarDp by remember { mutableFloatStateOf(46f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var resetSignal by remember { mutableIntStateOf(0) }
    val listState = rememberLazyListState()

    val visibleSet = remember(visibleToday) { visibleToday.associateBy { it.feature.id } }
    val listItems = remember(visibleToday) {
        visibleToday.map { ExploreListItem(it.feature, it.visibilityKind == BinocularVisibilityKind.TERMINATOR_SHADOW) }
    }
    val markers = remember(projected, visibleSet, selectedId, copy) {
        projected.filter { p ->
            p.visibleZ > 0.05 && (p.solarAltDeg > 0.5 || visibleSet.containsKey(p.feature.id) || p.feature.id == selectedId)
        }.map { p ->
            MoonMapMarker(
                feature = p.feature,
                nx = p.nx,
                ny = p.ny,
                isPrimeTerminator = visibleSet[p.feature.id]?.visibilityKind == BinocularVisibilityKind.TERMINATOR_SHADOW,
                label = copy.featureCopy(p.feature.id).name,
            )
        }
    }
    val selectedProj = remember(selectedId, projected) { selectedId?.let { id -> projected.firstOrNull { it.feature.id == id } } }
    var lastProj by remember { mutableStateOf<ProjectedLunarFeature?>(null) }
    if (selectedProj != null) lastProj = selectedProj

    LaunchedEffect(selectedId, cratersExpanded, listItems) {
        if (!cratersExpanded) return@LaunchedEffect
        val idx = selectedId?.let { id -> listItems.indexOfFirst { it.feature.id == id } } ?: -1
        if (idx >= 0) listState.animateScrollToItem(idx)
    }
    LaunchedEffect(atmosphereToastSeq) {
        if (atmosphereToastSeq == 0) return@LaunchedEffect
        showAtmosphereToast = true
        delay(TELESCOPE_ATMOSPHERE_TOAST_MS)
        showAtmosphereToast = false
    }
    LaunchedEffect(zoom, reducedMotion, atmosphereStabilized) {
        if (zoom < TELESCOPE_DEEP_ZOOM_REARM) deepZoomIdleHintShown = false
        if (reducedMotion || atmosphereStabilized) {
            if (!deepZoomArmed && zoom < TELESCOPE_DEEP_ZOOM_REARM) deepZoomArmed = true
            if (atmosphereStabilized) deepZoomIdleHintShown = true
            return@LaunchedEffect
        }
        val (triggered, nextArmed) = evaluateDeepZoomCrossing(zoom, deepZoomArmed)
        deepZoomArmed = nextArmed
        if (triggered) {
            val (count, tapped) = UserProfilePrefs.recordTelescopeDeepZoomEntry(context)
            val candidate = evaluateTelescopeStabilizerAccent(count, tapped)
            if (candidate != OnboardingAccentMode.NONE) pendingAccentMode = candidate
        }
    }
    val inDeepZoom = zoom > TELESCOPE_DEEP_ZOOM_TRIGGER
    LaunchedEffect(pendingAccentMode, inDeepZoom, atmosphereStabilized, reducedMotion) {
        if (pendingAccentMode == OnboardingAccentMode.NONE) return@LaunchedEffect
        if (!inDeepZoom || atmosphereStabilized || reducedMotion) {
            pendingAccentMode = OnboardingAccentMode.NONE
            return@LaunchedEffect
        }
        delay(TELESCOPE_STABILIZER_ZOOM_LEAD_DELAY_MS)
        if (zoom > TELESCOPE_DEEP_ZOOM_TRIGGER && !atmosphereStabilized && !reducedMotion) {
            stabilizerAccentMode = pendingAccentMode
        }
        pendingAccentMode = OnboardingAccentMode.NONE
    }
    LaunchedEffect(inDeepZoom, atmosphereStabilized, reducedMotion, deepZoomIdleHintShown) {
        if (!shouldTriggerIdleStabilizerHint(zoom, atmosphereStabilized, reducedMotion, stabilizerAccentMode, deepZoomIdleHintShown)) return@LaunchedEffect
        delay(TELESCOPE_STABILIZER_IDLE_HINT_DELAY_MS)
        if (shouldTriggerIdleStabilizerHint(zoom, atmosphereStabilized, reducedMotion, stabilizerAccentMode, deepZoomIdleHintShown)) {
            stabilizerAccentMode = OnboardingAccentMode.FULL_HINT
            deepZoomIdleHintShown = true
        }
    }
    LaunchedEffect(stabilizerAccentMode) {
        if (stabilizerAccentMode == OnboardingAccentMode.NONE) return@LaunchedEffect
        deepZoomIdleHintShown = true
        val timeoutMs = if (stabilizerAccentMode == OnboardingAccentMode.FULL_HINT) {
            TELESCOPE_STABILIZER_HINT_AUTO_HIDE_MS
        } else {
            TELESCOPE_STABILIZER_QUIET_GLOW_MS
        }
        delay(timeoutMs)
        stabilizerAccentMode = OnboardingAccentMode.NONE
    }

    val rimTarget = resolveTelescopeCometRimTarget(stabilizerAccentMode, showAtmosphereToast)
    val closeDesc = if (lang == AppLanguage.RU) "Закрыть" else "Close"
    val cratersLabel = if (lang == AppLanguage.RU) "Кратеры" else "Craters"
    val blockerInteraction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier.fillMaxSize().background(LunariumColors.Bg)
            .clickable(interactionSource = blockerInteraction, indication = null) {}
            .pointerInput(Unit) {
                awaitPointerEventScope { while (true) { awaitPointerEvent().changes.forEach { it.consume() } } }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawTelescopeStarfield(panOffset, density, twinkleSec, reducedMotion, !atmosphereStabilized && !reducedMotion, zoom)
        }
        MoonMapViewport(
            phase = info.phase,
            illum = info.illum,
            subsolarLatDeg = libration.subsolarLatDeg,
            markers = markers,
            selectedFeatureId = selectedId,
            resetSignal = resetSignal,
            onSelectFeature = { selectedId = it },
            onZoomChange = { zoom = it },
            modifier = Modifier.fillMaxSize().onSizeChanged { if (it.width > 0 && it.height > 0) viewportSize = it },
            onScaleChange = { km, barDp -> scaleKm = km; scaleBarDp = barDp },
            onPanChange = { panOffset = it },
            onDismissSelection = {
                if (selectedId != null) selectedId = null else if (cratersExpanded) cratersExpanded = false
            },
            liveAtmosphereEnabled = !atmosphereStabilized && !reducedMotion,
            atmosphereTimeProvider = { twinkleSec },
        )
        TelescopeTopHeader(
            title = copy.mapTitle,
            resetLabel = copy.reset,
            lang = lang,
            showReset = zoom > 1.05f || selectedId != null,
            onReset = { LunariumHaptics.tickSoftTap(view); selectedId = null; resetSignal++ },
            onDismiss = onDismiss,
            modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .padding(horizontal = 16.dp, vertical = 10.dp),
        )
        Column(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                .padding(bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AnimatedVisibility(
                visible = selectedProj != null,
                enter = fadeIn(tween(180)) + expandVertically(tween(200), expandFrom = Alignment.Bottom),
                exit = fadeOut(tween(140)) + shrinkVertically(tween(180), shrinkTowards = Alignment.Bottom),
            ) {
                lastProj?.let { proj ->
                    CraterDetailCard(
                        proj = proj,
                        copy = copy,
                        closeDescription = closeDesc,
                        onDismiss = { LunariumHaptics.tickSoftTap(view); selectedId = null },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    )
                }
            }
            AnimatedVisibility(
                visible = cratersExpanded,
                enter = fadeIn(tween(180)) + expandVertically(tween(200), expandFrom = Alignment.Bottom),
                exit = fadeOut(tween(150)) + shrinkVertically(tween(180), shrinkTowards = Alignment.Bottom),
            ) {
                CraterChipStrip(listItems, listState, selectedId, copy, onSelect = { id -> LunariumHaptics.tickSoftTap(view); selectedId = id })
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(TELESCOPE_STATUS_SLOT_HEIGHT),
                contentAlignment = Alignment.Center,
            ) {
                TelescopeStabilizerHintPill(
                    visible = stabilizerAccentMode == OnboardingAccentMode.FULL_HINT && !showAtmosphereToast,
                    showCometRim = rimTarget.onHintPill,
                    reducedMotion = reducedMotion,
                    lang = lang,
                    onDismiss = { stabilizerAccentMode = OnboardingAccentMode.NONE },
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                TelescopeAtmosphereToast(
                    visible = showAtmosphereToast,
                    stabilized = atmosphereStabilized,
                    lang = lang,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
            Row(
                modifier = Modifier.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TelescopeZoomScaleHud(
                    zoom = zoom,
                    baseMag = baseMag,
                    scaleText = "$scaleKm ${copy.kmUnit}",
                    barDp = scaleBarDp,
                    modifier = Modifier.weight(1f, fill = false).widthIn(max = 194.dp),
                )
                TelescopeCratersButton(
                    label = cratersLabel,
                    expanded = cratersExpanded,
                    onClick = { LunariumHaptics.tickSoftTap(view); cratersExpanded = !cratersExpanded },
                )
                TelescopeStabilizerButtonWithRim(
                    stabilized = atmosphereStabilized,
                    lang = lang,
                    showCometRim = rimTarget.onButton,
                    reducedMotion = reducedMotion,
                    repeatComet = false,
                    lapMs = TELESCOPE_BUTTON_COMET_LAP_MS,
                    laps = TELESCOPE_BUTTON_COMET_LAPS,
                    startDelayMs = if (stabilizerAccentMode == OnboardingAccentMode.FULL_HINT) TELESCOPE_BUTTON_HANDOFF_DELAY_MS else 0L,
                    onClick = {
                        LunariumHaptics.tickSoftTap(view)
                        pendingAccentMode = OnboardingAccentMode.NONE
                        stabilizerAccentMode = OnboardingAccentMode.NONE
                        UserProfilePrefs.markTelescopeStabilizerTapped(context)
                        atmosphereStabilized = !atmosphereStabilized
                        atmosphereToastSeq++
                    },
                )
            }
        }
    }
}
