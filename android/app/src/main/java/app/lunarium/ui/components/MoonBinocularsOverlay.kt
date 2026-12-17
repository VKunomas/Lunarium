package app.lunarium.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.*
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.*
import app.lunarium.ui.sky.isSystemReducedMotion
import app.lunarium.ui.theme.LunariumColors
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
    vpW: Int, vpH: Int, xdpi: Float, ydpi: Float, densityDpi: Int, distanceKm: Double = MOON_DEFAULT_DISTANCE_KM,
): Float {
    val shortPx = min(vpW, vpH); if (shortPx <= 0) return TELESCOPE_BASE_OPTICAL_MAGNIFICATION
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

private data class ExploreListItem(val feature: LunarFeature, val isTerminator: Boolean)

private val HUD_GLASS_BG = Color(0x420E1220)
private val HUD_CHIP_BG = Color(0x3D0E1220)
private val HUD_CARD_BG = Color(0x4A0E1220)
private val HUD_HEADER_BG = Color(0x360E1220)
private val HUD_HAIRLINE = Color(0x24D4DAE6)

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
                lastNs = ns; twinkleSec += dt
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
                    feature = p.feature, nx = p.nx, ny = p.ny,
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
        Canvas(Modifier.fillMaxSize()) { drawTelescopeStarfield(panOffset, density, twinkleSec, reducedMotion) }
        MoonMapViewport(
            phase = info.phase, illum = info.illum, subsolarLatDeg = libration.subsolarLatDeg,
            markers = markers, selectedFeatureId = selectedId, resetSignal = resetSignal,
            onSelectFeature = { selectedId = it }, onZoomChange = { zoom = it },
            modifier = Modifier.fillMaxSize().onSizeChanged { if (it.width > 0 && it.height > 0) viewportSize = it },
            onScaleChange = { km, barDp -> scaleKm = km; scaleBarDp = barDp },
            onPanChange = { panOffset = it },
            onDismissSelection = {
                if (selectedId != null) selectedId = null else if (cratersExpanded) cratersExpanded = false
            },
        )
        TelescopeTopHeader(
            title = copy.mapTitle, subtitle = formatNaturalDay(shownMillis, lang),
            resetLabel = copy.reset, closeDescription = closeDesc,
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
            AnimatedVisibility(visible = selectedProj != null, enter = fadeIn(tween(180)) + expandVertically(tween(200), expandFrom = Alignment.Bottom), exit = fadeOut(tween(140)) + shrinkVertically(tween(180), shrinkTowards = Alignment.Bottom)) {
                lastProj?.let { proj ->
                    CraterDetailCard(proj, copy, closeDesc, onDismiss = { LunariumHaptics.tickSoftTap(view); selectedId = null }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp))
                }
            }
            AnimatedVisibility(visible = cratersExpanded, enter = fadeIn(tween(180)) + expandVertically(tween(200), expandFrom = Alignment.Bottom), exit = fadeOut(tween(150)) + shrinkVertically(tween(180), shrinkTowards = Alignment.Bottom)) {
                CraterChipStrip(listItems, listState, selectedId, copy, onSelect = { id -> LunariumHaptics.tickSoftTap(view); selectedId = id })
            }
            Row(
                modifier = Modifier.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TelescopeZoomScaleHud(zoom = zoom, baseMag = baseMag, scaleText = "$scaleKm ${copy.kmUnit}", barDp = scaleBarDp)
                Text(
                    text = cratersLabel,
                    color = if (cratersExpanded) LunariumColors.AccentGold else LunariumColors.Text,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    modifier = Modifier.height(34.dp).clip(CircleShape)
                        .background(if (cratersExpanded) LunariumColors.AccentGold.copy(alpha = 0.20f) else HUD_GLASS_BG)
                        .border(1.dp, if (cratersExpanded) LunariumColors.AccentGold.copy(alpha = 0.72f) else HUD_HAIRLINE, CircleShape)
                        .clickable(role = Role.Button) { LunariumHaptics.tickSoftTap(view); cratersExpanded = !cratersExpanded }
                        .wrapContentHeight(Alignment.CenterVertically).padding(horizontal = 13.dp),
                )
            }
        }
    }
}

@Composable
private fun TelescopeTopHeader(
    title: String, subtitle: String, resetLabel: String, closeDescription: String,
    showReset: Boolean, onReset: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            Column(
                modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(HUD_HEADER_BG)
                    .border(1.dp, Color(0x1ED4DAE6), RoundedCornerShape(16.dp)).padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(title, color = LunariumColors.Text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, color = LunariumColors.AccentSilver, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (showReset) {
                Text(
                    text = resetLabel, color = LunariumColors.Text, fontSize = 12.sp,
                    modifier = Modifier.clip(CircleShape).background(HUD_GLASS_BG)
                        .border(1.dp, HUD_HAIRLINE, CircleShape).clickable(role = Role.Button, onClick = onReset)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
            LunariumGoldCloseButton(onClick = onDismiss, contentDescription = closeDescription)
        }
    }
}

@Composable
private fun CraterDetailCard(
    proj: ProjectedLunarFeature, copy: LunariumExploreCopy, closeDescription: String,
    onDismiss: () -> Unit, modifier: Modifier = Modifier,
) {
    val fc = copy.featureCopy(proj.feature.id)
    val isTerm = proj.solarAltDeg in 1.0..18.0
    val condText = if (isTerm) copy.terminatorShadows else copy.sunlitBasin
    val badgeColor = if (isTerm) LunariumColors.AccentGold else LunariumColors.AccentSilver
    Column(
        modifier = modifier.clip(RoundedCornerShape(16.dp)).background(HUD_CARD_BG)
            .border(1.dp, Color(0x2CD4DAE6), RoundedCornerShape(16.dp)).padding(horizontal = 13.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(fc.name, color = LunariumColors.Text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Text("${copy.diameterText(proj.feature.diameterKm)} · $condText", color = badgeColor, fontSize = 10.5.sp, fontWeight = FontWeight.Medium)
            Box(
                modifier = Modifier.size(22.dp).clip(CircleShape).background(Color(0x28121728))
                    .border(1.dp, HUD_HAIRLINE, CircleShape).clickable(role = Role.Button, onClick = onDismiss)
                    .semantics { contentDescription = closeDescription },
                contentAlignment = Alignment.Center,
            ) { Text("✕", color = LunariumColors.AccentSilver, fontSize = 10.sp, fontWeight = FontWeight.Medium) }
        }
        Text(fc.hint, color = LunariumColors.Text.copy(alpha = 0.86f), fontSize = 12.sp, lineHeight = 16.sp)
    }
}

@Composable
private fun CraterChipStrip(
    listItems: List<ExploreListItem>, listState: LazyListState, selectedId: String?,
    copy: LunariumExploreCopy, onSelect: (String) -> Unit,
) {
    if (listItems.isEmpty()) {
        Text(
            text = copy.newMoonEmpty, color = LunariumColors.Muted, fontSize = 12.sp,
            modifier = Modifier.padding(horizontal = 16.dp).clip(RoundedCornerShape(12.dp)).background(HUD_CHIP_BG)
                .border(1.dp, HUD_HAIRLINE, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
        )
        return
    }
    LazyRow(state = listState, contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(listItems, key = { it.feature.id }) { item ->
            val selected = item.feature.id == selectedId
            val fc = copy.featureCopy(item.feature.id)
            val badgeColor = if (item.isTerminator) LunariumColors.AccentGold else LunariumColors.AccentSilver
            Column(
                modifier = Modifier.widthIn(min = 116.dp).clip(RoundedCornerShape(12.dp))
                    .background(if (selected) LunariumColors.AccentGold.copy(alpha = 0.20f) else HUD_CHIP_BG)
                    .border(1.dp, if (selected) LunariumColors.AccentGold.copy(alpha = 0.78f) else HUD_HAIRLINE, RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button) { onSelect(item.feature.id) }
                    .padding(horizontal = 11.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(fc.name, color = LunariumColors.Text, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                Text("${if (item.isTerminator) copy.terminatorShadows else copy.sunlitBasin} · ${copy.diameterText(item.feature.diameterKm)}", color = badgeColor, fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun TelescopeZoomScaleHud(zoom: Float, baseMag: Float, scaleText: String, barDp: Float, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.height(34.dp).width(206.dp).clip(CircleShape)
            .background(HUD_GLASS_BG).border(1.dp, HUD_HAIRLINE, CircleShape).padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = formatOpticalMagnification(zoom, baseMag), color = LunariumColors.AccentGold,
            style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
            textAlign = TextAlign.End, maxLines = 1, modifier = Modifier.width(44.dp),
        )
        Box(Modifier.width(1.dp).height(13.dp).background(HUD_HAIRLINE))
        Text(
            text = scaleText, color = LunariumColors.Text,
            style = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
            textAlign = TextAlign.End, maxLines = 1, modifier = Modifier.width(54.dp),
        )
        Box(modifier = Modifier.width(62.dp).height(10.dp), contentAlignment = Alignment.CenterStart) {
            Canvas(Modifier.width(barDp.coerceIn(20f, 62f).dp).height(7.dp)) {
                val stroke = 1.4.dp.toPx()
                val y = size.height - stroke * 0.5f
                val tick = size.height
                drawLine(LunariumColors.AccentSilver, Offset(0f, y), Offset(size.width, y), stroke, StrokeCap.Round)
                drawLine(LunariumColors.AccentSilver, Offset(0f, y - tick * 0.8f), Offset(0f, y), stroke, StrokeCap.Round)
                drawLine(LunariumColors.AccentSilver, Offset(size.width * 0.5f, y - tick * 0.45f), Offset(size.width * 0.5f, y), stroke * 0.8f, StrokeCap.Round)
                drawLine(LunariumColors.AccentSilver, Offset(size.width, y - tick * 0.8f), Offset(size.width, y), stroke, StrokeCap.Round)
            }
        }
    }
}
