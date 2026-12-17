package app.lunarium.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.lunarium.data.LunarTarotMirrorStore
import app.lunarium.data.UserProfilePrefs
import app.lunarium.domain.astronomy.*
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunarTarotCopy
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.moon.MoonDiskCanvas
import app.lunarium.ui.passport.LunarTarotCardExporter
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.floor

/**
 * Full-screen 4-tab Lunar Tarot Sanctuary dialog (`Daily · Spreads · Mirror · Deck`).
 */
@Composable
fun LunarTarotSanctuarySheet(
    synthesis: PersonalDailySynthesis,
    lang: AppLanguage,
    strings: LunariumStrings,
    onDismiss: () -> Unit,
    gender: ProfileGender = ProfileGender.UNSPECIFIED,
    guidanceVoice: GuidanceVoice = GuidanceVoice.WARM,
    activeCalibration: LunarCalibrationSnapshot? = null,
    initialTab: TarotSanctuaryTab = TarotSanctuaryTab.DAILY,
    initialSpread: TarotSpreadKind = TarotSpreadKind.MOMENT_PULSE,
    hapticsEnabled: Boolean = true,
    reducedMotion: Boolean = false,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val ui = remember(lang) { LunarTarotCopy.ui(lang) }
    val nowMillis = remember { System.currentTimeMillis() }
    val dayYmd = remember(nowMillis) { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMillis)) }
    val moonInfo = remember(nowMillis) { MoonCalculator.info(nowMillis) }
    val lunarDay = remember(moonInfo) { floor(moonInfo.age).toInt().coerceIn(0, 29) + 1 }
    val phaseLabel = strings.phases[moonInfo.nameIndex.coerceIn(0, strings.phases.lastIndex)]
    val mirrorStore = remember(context) { LunarTarotMirrorStore(context) }

    var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }
    var readingStyle by remember { mutableStateOf(UserProfilePrefs.loadTarotReadingStyle(context)) }
    var turnedEnabled by remember { mutableStateOf(UserProfilePrefs.loadTarotTurnedAspect(context)) }
    var calibration by remember(activeCalibration) { mutableStateOf(activeCalibration) }
    var inspectedArcanaIndex by remember { mutableStateOf<Int?>(null) }
    var mirrorEntries by remember { mutableStateOf(mirrorStore.loadAll()) }
    var toastMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(toastMsg) { if (toastMsg != null) { delay(2200L); toastMsg = null } }
    val isSavedToday = remember(mirrorEntries, dayYmd) { mirrorEntries.any { it.isDaily && it.dayYmd == dayYmd } }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            modifier = Modifier.fillMaxSize().background(Color(0xF2050812)).drawBehind {
                val c = Offset(size.width * 0.5f, size.height * 0.16f); val r = size.minDimension * 0.68f
                drawCircle(Brush.radialGradient(listOf(LunariumColors.AccentGold.copy(alpha = 0.10f), Color.Transparent), c, r), r, c)
            },
        ) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 14.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                        MoonDiskCanvas(moonInfo.phase, moonInfo.illum, 38.dp, phaseLabel, interactive = false, animateIdle = false, renderSizePx = 192)
                        Column(Modifier.weight(1f)) {
                            Text(ui.sanctuaryTitle, color = LunariumColors.Text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("$phaseLabel · ${if (lang == AppLanguage.RU) "$lunarDay-й лунный день" else "Lunar day $lunarDay"}", color = LunariumColors.Muted, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    LunariumCloseCircleButton(contentDescription = ui.closeContentDesc, onClick = onDismiss)
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).clip(RoundedCornerShape(14.dp))
                        .background(Color(0x4D0B1020)).border(0.8.dp, LunariumColors.Border, RoundedCornerShape(14.dp)).padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf(
                        TarotSanctuaryTab.DAILY to ui.tabDaily,
                        TarotSanctuaryTab.SPREADS to ui.tabSpreads,
                        TarotSanctuaryTab.MIRROR to ui.tabMirror,
                        TarotSanctuaryTab.DECK to ui.tabDeck,
                    ).forEach { (tab, label) ->
                        val active = selectedTab == tab
                        Box(
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                                .background(if (active) Color(0x52172038) else Color.Transparent)
                                .then(if (active) Modifier.border(0.75.dp, LunariumColors.AccentGold.copy(alpha = 0.55f), RoundedCornerShape(10.dp)) else Modifier)
                                .clickable(role = Role.Tab) { LunariumHaptics.tickSoftTap(view); selectedTab = tab }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(label, color = if (active) LunariumColors.AccentGold else LunariumColors.Muted, fontSize = 12.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                Surface(
                    color = Color(0xD90B1020), shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(0.95.dp, LunariumColors.Border), modifier = Modifier.fillMaxWidth().weight(1f),
                ) {
                    Box(Modifier.fillMaxSize()) {
                        when (selectedTab) {
                            TarotSanctuaryTab.DAILY -> LunarTarotDailyTab(
                                synthesis, moonInfo, lang, ui, readingStyle, turnedEnabled, guidanceVoice, gender, calibration, inspectedArcanaIndex, isSavedToday,
                                onChangeStyle = { st -> readingStyle = UserProfilePrefs.saveTarotReadingStyle(context, st).tarotReadingStyle },
                                onToggleTurned = { en -> turnedEnabled = UserProfilePrefs.saveTarotTurnedAspect(context, en).tarotTurnedAspect },
                                onClearInspected = { inspectedArcanaIndex = null },
                                onDetachCalibration = { calibration = null },
                                onSaveToMirror = { ref -> mirrorEntries = mirrorStore.upsert(LunarTarotEngine.buildDailyMirrorEntry(ref, nowMillis, dayYmd, moonInfo)); toastMsg = ui.savedToast },
                                onSharePng = { ref -> LunarTarotCardExporter.shareDaily(context, ref, moonInfo, lang) },
                                onSavePng = { ref -> if (LunarTarotCardExporter.saveDailyToGallery(context, ref, moonInfo, lang)) toastMsg = ui.exportedToast },
                            )
                            TarotSanctuaryTab.SPREADS -> LunarTarotSpreadsTab(
                                initialSpread, dayYmd, moonInfo, lang, ui, readingStyle, turnedEnabled, guidanceVoice, calibration, hapticsEnabled, reducedMotion,
                                onDetachCalibration = { calibration = null },
                                onSaveSpread = { reading -> mirrorEntries = mirrorStore.upsert(LunarTarotEngine.buildSpreadMirrorEntry(reading)); toastMsg = ui.savedToast },
                                onShareSpread = { reading -> LunarTarotCardExporter.shareSpread(context, reading, moonInfo, lang) },
                            )
                            TarotSanctuaryTab.MIRROR -> LunarTarotMirrorTab(
                                mirrorEntries, moonInfo, lang, ui,
                                onUpdateResonance = { id, res, note -> mirrorEntries = mirrorStore.updateResonance(id, res, note) },
                                onOpenArcana = { idx -> inspectedArcanaIndex = idx; selectedTab = TarotSanctuaryTab.DAILY },
                            )
                            TarotSanctuaryTab.DECK -> LunarTarotDeckTab(lang, ui) { idx ->
                                inspectedArcanaIndex = idx; selectedTab = TarotSanctuaryTab.DAILY
                            }
                        }

                        androidx.compose.animation.AnimatedVisibility(visible = toastMsg != null, modifier = Modifier.align(Alignment.BottomCenter).padding(14.dp)) {
                            Surface(color = Color(0xEB10172C), shape = RoundedCornerShape(999.dp), border = BorderStroke(0.9.dp, LunariumColors.AccentGold.copy(alpha = 0.65f))) {
                                Text(toastMsg.orEmpty(), color = LunariumColors.AccentGold, fontSize = 12.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun TarotMatteCard(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0x4D10162A))
            .border(0.75.dp, LunariumColors.Border, RoundedCornerShape(14.dp)).padding(13.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
        content = content,
    )
}

@Composable
internal fun TarotMattePill(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        color = if (selected) Color(0x5218213A) else Color(0x330E1424),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(0.85.dp, if (selected) LunariumColors.AccentGold.copy(alpha = 0.68f) else LunariumColors.Border),
        modifier = modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onClick),
    ) {
        Text(label, color = if (selected) LunariumColors.AccentGold else LunariumColors.AccentSilver, fontSize = 12.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp))
    }
}

@Composable
internal fun TarotInfoBadge(label: String, accent: Boolean = false) {
    Text(
        text = label,
        color = if (accent) LunariumColors.AccentGold else LunariumColors.AccentSilver,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(Color(0x3D12182D))
            .border(0.7.dp, if (accent) LunariumColors.AccentGold.copy(alpha = 0.45f) else LunariumColors.Border, RoundedCornerShape(999.dp))
            .padding(horizontal = 9.dp, vertical = 3.dp),
    )
}
