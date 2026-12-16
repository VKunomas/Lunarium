package app.lunarium.ui.components

import android.view.WindowManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import app.lunarium.domain.astronomy.*
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.haptics.SuppressSkyAmbientHaptics
import app.lunarium.ui.i18n.*
import app.lunarium.ui.theme.LunariumColors
import java.util.Locale

private data class ExploreListItem(
    val feature: LunarFeature,
    val isTerminator: Boolean,
)

@Composable
fun MoonBinocularsOverlay(shownMillis: Long, strings: LunariumStrings, onDismiss: () -> Unit) =
    MoonBinocularsOverlay(shownMillis, strings.lang, onDismiss)

@Composable
fun MoonBinocularsOverlay(shownMillis: Long, lang: AppLanguage, onDismiss: () -> Unit) {
    val view = LocalView.current
    SuppressSkyAmbientHaptics()
    val copy = remember(lang) { exploreCopyFor(lang) }
    val info = remember(shownMillis / 60_000L) { MoonCalculator.info(shownMillis) }
    val libration = remember(shownMillis / 60_000L) { LunarLibrationAndBinocularsMath.computeLibration(shownMillis) }
    val projected = remember(shownMillis / 60_000L) { LunarLibrationAndBinocularsMath.projectCatalog(shownMillis) }
    val visibleToday = remember(shownMillis / 60_000L) { LunarLibrationAndBinocularsMath.visibleInBinoculars(shownMillis, limit = 10) }

    var selectedId by remember { mutableStateOf<String?>(null) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var resetSignal by remember { mutableIntStateOf(0) }
    val listState = rememberLazyListState()

    val visibleSet = remember(visibleToday) { visibleToday.associateBy { it.feature.id } }
    val listItems = remember(visibleToday) {
        visibleToday.map { ExploreListItem(it.feature, it.visibilityKind == BinocularVisibilityKind.TERMINATOR_SHADOW) }
    }
    val markers = remember(projected, visibleSet, copy) {
        projected.filter { p -> p.visibleZ > 0.05 && (p.solarAltDeg > 0.5 || visibleSet.containsKey(p.feature.id)) }
            .map { p ->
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

    LaunchedEffect(selectedId, listItems) {
        val idx = selectedId?.let { id -> listItems.indexOfFirst { it.feature.id == id } } ?: -1
        if (idx >= 0) listState.animateScrollToItem(idx)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        ConfigureFullscreenDialogWindow()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF05070D))
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(copy.mapTitle, color = LunariumColors.Text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${formatNaturalDay(shownMillis, lang)} · ${copy.visibleToday}", color = LunariumColors.AccentBlue, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = String.format(Locale.US, "%.1f×", zoom),
                        color = LunariumColors.AccentGold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(LunariumColors.AccentGold.copy(alpha = 0.14f))
                            .border(1.dp, LunariumColors.AccentGold.copy(alpha = 0.4f), CircleShape)
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                    if (zoom > 1.05f || selectedId != null) {
                        Text(
                            text = copy.reset,
                            color = LunariumColors.Text,
                            fontSize = 12.sp,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(LunariumColors.SurfaceGlass)
                                .border(1.dp, LunariumColors.Border, CircleShape)
                                .clickable(role = Role.Button) { LunariumHaptics.tickSoftTap(view); selectedId = null; resetSignal++ }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(LunariumColors.SurfaceGlass)
                            .border(1.dp, LunariumColors.Border, CircleShape)
                            .clickable(role = Role.Button, onClick = onDismiss),
                        contentAlignment = Alignment.Center,
                    ) { Text("✕", color = LunariumColors.Text, fontSize = 14.sp) }
                }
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
                modifier = Modifier.fillMaxWidth().weight(1f),
                kmUnit = copy.kmUnit,
            )

            Surface(
                color = Color(0xD90C1120),
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                border = BorderStroke(1.dp, LunariumColors.Border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(top = 10.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (selectedProj != null) {
                        val fc = copy.featureCopy(selectedProj.feature.id)
                        val isTerm = selectedProj.solarAltDeg in 1.0..18.0
                        val condText = if (isTerm) copy.terminatorShadows else copy.sunlitBasin
                        val badgeColor = if (isTerm) LunariumColors.AccentGold else LunariumColors.AccentBlue
                        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(fc.name, color = LunariumColors.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                Text("${copy.diameterText(selectedProj.feature.diameterKm)} · $condText", color = badgeColor, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                            }
                            Text(fc.hint, color = LunariumColors.Muted, fontSize = 12.sp, lineHeight = 16.sp)
                        }
                    }
                    if (listItems.isEmpty()) {
                        Text(copy.newMoonEmpty, color = LunariumColors.Muted, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
                    } else {
                        LazyRow(
                            state = listState,
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(listItems, key = { it.feature.id }) { item ->
                                val selected = item.feature.id == selectedId
                                val fc = copy.featureCopy(item.feature.id)
                                val badgeColor = if (item.isTerminator) LunariumColors.AccentGold else LunariumColors.AccentBlue
                                Column(
                                    modifier = Modifier
                                        .widthIn(min = 124.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) Color(0x2869C3FF) else LunariumColors.SurfaceGlass)
                                        .border(1.dp, if (selected) LunariumColors.AccentGold else LunariumColors.Border, RoundedCornerShape(12.dp))
                                        .clickable(role = Role.Button) { LunariumHaptics.tickSoftTap(view); selectedId = item.feature.id }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(fc.name, color = LunariumColors.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    Text("${if (item.isTerminator) copy.terminatorShadows else copy.sunlitBasin} · ${copy.diameterText(item.feature.diameterKm)}", color = badgeColor, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ConfigureFullscreenDialogWindow() {
    val view = LocalView.current
    val window = (view.parent as? DialogWindowProvider)?.window ?: return
    SideEffect {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT)
        window.setDimAmount(0f)
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }
    }
}
