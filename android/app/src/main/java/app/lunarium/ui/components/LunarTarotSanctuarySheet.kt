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
import app.lunarium.data.CopyCoreStore
import app.lunarium.data.CopyInstallSalt
import app.lunarium.data.LunarTarotAntiRepeatStore
import app.lunarium.data.LunarTarotMirrorStore
import app.lunarium.data.UserProfilePrefs
import app.lunarium.domain.astronomy.*
import app.lunarium.domain.copy.CopyDay
import app.lunarium.domain.copy.CopySeed
import app.lunarium.domain.copy.TarotResonanceEvent
import app.lunarium.domain.copy.ToneRegister
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunarTarotCopy
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.i18n.ModalHelpTopic
import app.lunarium.ui.moon.MoonDiskCanvas
import app.lunarium.ui.passport.LunarTarotCardExporter
import app.lunarium.ui.theme.LocalMyMoonTextPalette
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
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
    perceptionMode: PerceptionMode = PerceptionMode.RHYTHM,
    birthYmd: String? = null,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val palette = LocalMyMoonTextPalette.current
    val ui = remember(lang) { LunarTarotCopy.ui(lang) }
    val nowMillis = remember { System.currentTimeMillis() }
    val dayYmd = remember(nowMillis) { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowMillis)) }
    val moonInfo = remember(nowMillis) { MoonCalculator.info(nowMillis) }
    val lunarDay = remember(moonInfo) { floor(moonInfo.age).toInt().coerceIn(0, 29) + 1 }
    val phaseLabel = strings.phases[moonInfo.nameIndex.coerceIn(0, strings.phases.lastIndex)]
    val mirrorStore = remember(context) { LunarTarotMirrorStore(context) }
    val antiRepeatStore = remember(context) { LunarTarotAntiRepeatStore(context) }
    val copyStore = remember(context) { CopyCoreStore(context) }
    val localEpochDay = remember(nowMillis) { CopyDay.localEpochDay(nowMillis, TimeZone.getDefault()) }
    val effectiveBirthYmd = remember(birthYmd, context) {
        birthYmd?.takeIf { it.isNotBlank() } ?: UserProfilePrefs.load(context).birthYmd
    }
    val personSeed = remember(effectiveBirthYmd, context) {
        CopySeed.personSeed(CopyDay.civilEpochDay(effectiveBirthYmd), CopyInstallSalt.get(context))
    }

    var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }
    var readingStyle by remember(perceptionMode) {
        mutableStateOf(UserProfilePrefs.loadEffectiveTarotStyle(context, perceptionMode))
    }
    var turnedEnabled by remember { mutableStateOf(UserProfilePrefs.loadTarotTurnedAspect(context)) }
    var calibration by remember(activeCalibration) { mutableStateOf(activeCalibration) }
    var inspectedArcanaIndex by remember { mutableStateOf<Int?>(null) }
    var mirrorEntries by remember { mutableStateOf(mirrorStore.loadAll()) }
    var toastMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(toastMsg) { if (toastMsg != null) { delay(2200L); toastMsg = null } }
    val isSavedToday = remember(mirrorEntries, dayYmd) { mirrorEntries.any { it.isDaily && it.dayYmd == dayYmd } }

    LunariumDimmerDialog(onDismiss = onDismiss, scrimAlpha = 0.94f) { requestDismiss ->
        Box(
            modifier = Modifier.fillMaxSize().drawBehind {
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
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        MoonDiskCanvas(moonInfo.phase, moonInfo.illum, 38.dp, phaseLabel, interactive = false, animateIdle = false, renderSizePx = 192)
                        Column(Modifier.weight(1f)) {
                            Text(ui.sanctuaryTitle, color = palette.primary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("$phaseLabel · ${LunarTarotCopy.lunarDayLabel(lunarDay, lang)}", color = palette.muted, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    LunariumModalActionPair(topic = ModalHelpTopic.TAROT_SANCTUARY, lang = lang, onClose = requestDismiss)
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).clip(RoundedCornerShape(14.dp))
                        .background(palette.insetSurface).border(0.8.dp, palette.outerCardBorder, RoundedCornerShape(14.dp)).padding(4.dp),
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
                                .background(if (active) palette.badgeBg else Color.Transparent)
                                .then(if (active) Modifier.border(0.75.dp, LunariumColors.AccentGold.copy(alpha = 0.55f), RoundedCornerShape(10.dp)) else Modifier)
                                .clickable(role = Role.Tab) { LunariumHaptics.tickSoftTap(view); selectedTab = tab }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(label, color = if (active) LunariumColors.AccentGold else palette.muted, fontSize = 12.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                Surface(
                    color = palette.elevatedCardSurface, shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(0.95.dp, palette.outerHeroBorder), modifier = Modifier.fillMaxWidth().weight(1f),
                ) {
                    Box(Modifier.fillMaxSize()) {
                        when (selectedTab) {
                            TarotSanctuaryTab.DAILY -> LunarTarotDailyTab(
                                synthesis, moonInfo, lang, ui, readingStyle, turnedEnabled, guidanceVoice, gender, calibration, inspectedArcanaIndex, isSavedToday,
                                onChangeStyle = { st -> readingStyle = UserProfilePrefs.saveTarotReadingStyle(context, st).tarotReadingStyle },
                                onToggleTurned = { en -> turnedEnabled = UserProfilePrefs.saveTarotTurnedAspect(context, en).tarotTurnedAspect },
                                onClearInspected = { inspectedArcanaIndex = null },
                                onDetachCalibration = { calibration = null },
                                onSaveToMirror = { ref, usedIds ->
                                    mirrorEntries = mirrorStore.upsert(
                                        LunarTarotEngine.buildDailyMirrorEntry(
                                            ref, nowMillis, dayYmd, moonInfo,
                                            usedVariantIds = usedIds,
                                            voiceKey = ref.voice.key,
                                        ),
                                    )
                                    toastMsg = ui.savedToast
                                },
                                onSharePng = { ref, underMoonText -> LunarTarotCardExporter.shareDaily(context, ref, moonInfo, lang, underMoonOverride = underMoonText) },
                                onSavePng = { ref, underMoonText -> if (LunarTarotCardExporter.saveDailyToGallery(context, ref, moonInfo, lang, underMoonOverride = underMoonText)) toastMsg = ui.exportedToast },
                                personSeed = personSeed, localEpochDay = localEpochDay, antiRepeatStore = antiRepeatStore,
                            )
                            TarotSanctuaryTab.SPREADS -> LunarTarotSpreadsTab(
                                initialSpread, synthesis, dayYmd, moonInfo, lang, ui, readingStyle, turnedEnabled, guidanceVoice, gender, calibration, hapticsEnabled, reducedMotion,
                                personSeed = personSeed, localEpochDay = localEpochDay, antiRepeatStore = antiRepeatStore,
                                onDetachCalibration = { calibration = null },
                                onSaveSpread = { reading, usedIds ->
                                    mirrorEntries = mirrorStore.upsert(
                                        LunarTarotEngine.buildSpreadMirrorEntry(
                                            reading,
                                            usedVariantIds = usedIds,
                                            voiceKey = reading.voice.key,
                                        ),
                                    )
                                    toastMsg = ui.savedToast
                                },
                                onShareSpread = { reading, compactText -> LunarTarotCardExporter.shareSpread(context, reading, moonInfo, lang, synthesisOverride = compactText) },
                                onSavePng = { reading, compactText -> if (LunarTarotCardExporter.saveSpreadToGallery(context, reading, moonInfo, lang, synthesisOverride = compactText)) toastMsg = ui.exportedToast },
                            )
                            TarotSanctuaryTab.MIRROR -> LunarTarotMirrorTab(
                                mirrorEntries, moonInfo, lang, ui, guidanceVoice, gender, reducedMotion,
                                personSeed = personSeed, localEpochDay = localEpochDay,
                                onUpdateResonance = { id, res, note ->
                                    mirrorEntries = mirrorStore.updateResonance(id, res, note)
                                    val updated = mirrorEntries.firstOrNull { it.id == id }
                                    if (updated != null && (res == TarotResonanceTag.RESONATED || res == TarotResonanceTag.DIFFERENT)) {
                                        val entryDay = CopyDay.civilEpochDay(updated.dayYmd) ?: localEpochDay
                                        val event = TarotResonanceEvent(
                                            entryId = updated.id,
                                            localEpochDay = entryDay,
                                            spreadKindKey = updated.spreadKind.key,
                                            arcanaIndices = updated.cardIndices,
                                            readingStyleKey = updated.readingStyle.key,
                                            voiceKey = updated.voiceKey,
                                            calibrationStateKey = updated.calibrationState?.key,
                                            resonanceKey = res.key,
                                            usedVariantIds = updated.usedVariantIds,
                                        )
                                        val tone = ToneRegister.entries.firstOrNull { it.name.equals(updated.voiceKey, ignoreCase = true) }
                                        copyStore.recordTarotResonance(localEpochDay, event, axis = null, form = null, tone = tone)
                                    }
                                },
                                onOpenArcana = { idx -> inspectedArcanaIndex = idx; selectedTab = TarotSanctuaryTab.DAILY },
                                onShareSpread = { reading, compactText -> LunarTarotCardExporter.shareSpread(context, reading, moonInfo, lang, synthesisOverride = compactText) },
                                onSaveSpreadPng = { reading, compactText -> if (LunarTarotCardExporter.saveSpreadToGallery(context, reading, moonInfo, lang, synthesisOverride = compactText)) toastMsg = ui.exportedToast },
                            )
                            TarotSanctuaryTab.DECK -> LunarTarotDeckTab(lang, ui) { idx ->
                                inspectedArcanaIndex = idx; selectedTab = TarotSanctuaryTab.DAILY
                            }
                        }

                        androidx.compose.animation.AnimatedVisibility(visible = toastMsg != null, modifier = Modifier.align(Alignment.BottomCenter).padding(14.dp)) {
                            Surface(color = palette.elevatedCardSurface, shape = RoundedCornerShape(999.dp), border = BorderStroke(0.9.dp, LunariumColors.AccentGold.copy(alpha = 0.65f))) {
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
    val palette = LocalMyMoonTextPalette.current
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(palette.cardSurface)
            .border(0.75.dp, palette.outerCardBorder, RoundedCornerShape(14.dp)).padding(13.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
        content = content,
    )
}

@Composable
internal fun TarotMattePill(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val palette = LocalMyMoonTextPalette.current
    Surface(
        color = if (selected) palette.badgeBg else palette.insetSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(0.85.dp, if (selected) LunariumColors.AccentGold.copy(alpha = 0.68f) else palette.innerBorder),
        modifier = modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onClick),
    ) {
        Text(label, color = if (selected) LunariumColors.AccentGold else palette.secondary, fontSize = 12.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp))
    }
}

@Composable
internal fun TarotInfoBadge(label: String, accent: Boolean = false) {
    val palette = LocalMyMoonTextPalette.current
    Text(
        text = label,
        color = if (accent) LunariumColors.AccentGold else palette.badgeText,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(palette.badgeBg)
            .border(0.7.dp, if (accent) LunariumColors.AccentGold.copy(alpha = 0.45f) else palette.innerBorder, RoundedCornerShape(999.dp))
            .padding(horizontal = 9.dp, vertical = 3.dp),
    )
}
