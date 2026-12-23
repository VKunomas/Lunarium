package app.lunarium.ui.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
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
import app.lunarium.ui.i18n.LunarTarotPractitionerCopy
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.i18n.ModalHelpTopic
import app.lunarium.ui.moon.MoonDiskCanvas
import app.lunarium.ui.passport.LunarTarotCardExporter
import app.lunarium.ui.theme.DarkLeatherTextPalette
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
) = CompositionLocalProvider(LocalMyMoonTextPalette provides DarkLeatherTextPalette) {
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
    var encyclopediaArcanaIndex by remember { mutableStateOf<Int?>(null) }
    var mirrorEntries by remember { mutableStateOf(mirrorStore.loadAll()) }
    val initialDailyEntry = remember(dayYmd) { mirrorEntries.firstOrNull { it.isDaily && it.dayYmd == dayYmd } }
    var physicalDailyArcana by remember(dayYmd) { mutableStateOf(initialDailyEntry?.takeIf { it.isPhysicalDeck }?.cardIndices?.firstOrNull()) }
    var manualDailyTurned by remember(dayYmd) { mutableStateOf(initialDailyEntry?.turnedFlags?.firstOrNull()) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var pendingMirrorEntryId by remember { mutableStateOf<String?>(null) }
    var lastSavedEntryId by remember { mutableStateOf<String?>(null) }
    var toastMsg by remember { mutableStateOf<String?>(null) }
    val savedBannerText = remember(lang) { LunarTarotPractitionerCopy.savedToMirrorBanner(lang) }

    LaunchedEffect(toastMsg) { if (toastMsg != null) { delay(3200L); toastMsg = null } }
    val isSavedToday = remember(mirrorEntries, dayYmd) { mirrorEntries.any { it.isDaily && it.dayYmd == dayYmd } }
    val saveDailyEntry: (TarotRefractionResult, List<String>, Boolean, String) -> Unit = { ref, usedIds, isPhysical, note ->
        val entry = LunarTarotEngine.buildDailyMirrorEntry(ref, nowMillis, dayYmd, moonInfo, usedVariantIds = usedIds, voiceKey = ref.voice.key, isPhysicalDeck = isPhysical, note = note)
        mirrorEntries = mirrorStore.upsert(entry); lastSavedEntryId = entry.id; toastMsg = savedBannerText
    }
    val saveSpreadEntry: (TarotSpreadReading, List<String>, String) -> Unit = { reading, usedIds, note ->
        val entry = LunarTarotEngine.buildSpreadMirrorEntry(reading, usedVariantIds = usedIds, voiceKey = reading.voice.key, note = note)
        mirrorEntries = mirrorStore.upsert(entry); lastSavedEntryId = entry.id; toastMsg = savedBannerText
    }
    val openDailyInMirror: () -> Unit = {
        pendingMirrorEntryId = mirrorEntries.firstOrNull { it.isDaily && it.dayYmd == dayYmd }?.id ?: lastSavedEntryId
        selectedTab = TarotSanctuaryTab.MIRROR
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    MoonDiskCanvas(moonInfo.phase, moonInfo.illum, 38.dp, phaseLabel, interactive = false, animateIdle = false, renderSizePx = 192)
                    Column(Modifier.weight(1f)) {
                        Text(ui.sanctuaryTitle, color = palette.primary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, lineHeight = 21.sp, softWrap = true, maxLines = 2, overflow = TextOverflow.Clip)
                        Text("$phaseLabel · ${LunarTarotCopy.lunarDayLabel(lunarDay, lang)}", color = palette.muted, fontSize = 11.5.sp, lineHeight = 15.sp, softWrap = true, maxLines = 2, overflow = TextOverflow.Clip)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    LunariumGoldCircleButton(
                        onClick = { showSettingsSheet = true },
                        contentDescription = LunarTarotPractitionerCopy.settingsActionDesc(lang),
                        borderColor = LunariumNavTokens.GoldBorder,
                        fillColor = palette.insetSurface,
                    ) { TarotSlidersGlyph(LunariumNavTokens.GoldTint) }
                    LunariumModalActionPair(
                        topic = ModalHelpTopic.TAROT_SANCTUARY,
                        lang = lang,
                        onClose = onDismiss,
                        circleFillColor = palette.insetSurface,
                        circleBorderColor = LunariumNavTokens.GoldBorder,
                    )
                }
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
                        modifier = Modifier.weight(1f).heightIn(min = 38.dp).clip(RoundedCornerShape(10.dp))
                            .background(if (active) palette.badgeBg else Color.Transparent)
                            .then(if (active) Modifier.border(0.75.dp, LunariumColors.AccentGold.copy(alpha = 0.55f), RoundedCornerShape(10.dp)) else Modifier)
                            .clickable(role = Role.Tab) { LunariumHaptics.tickSoftTap(view); selectedTab = tab }
                            .padding(vertical = 7.dp, horizontal = 3.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(label, color = if (active) LunariumColors.AccentGold else palette.muted, fontSize = 11.5.sp, lineHeight = 14.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal, textAlign = TextAlign.Center, softWrap = true, maxLines = 2, overflow = TextOverflow.Clip)
                    }
                }
            }

            Surface(
                color = Color(0xC61D1511), shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, LunariumColors.AccentGold.copy(alpha = 0.50f)), modifier = Modifier.fillMaxWidth().weight(1f),
            ) {
                Box(Modifier.fillMaxSize()) {
                    when (selectedTab) {
                        TarotSanctuaryTab.DAILY -> LunarTarotDailyTab(
                            synthesis, moonInfo, lang, ui, readingStyle, turnedEnabled, guidanceVoice, gender, calibration, null, isSavedToday,
                            onChangeStyle = { st -> readingStyle = UserProfilePrefs.saveTarotReadingStyle(context, st).tarotReadingStyle },
                            onToggleTurned = { en -> turnedEnabled = UserProfilePrefs.saveTarotTurnedAspect(context, en).tarotTurnedAspect },
                            onClearInspected = {},
                            onDetachCalibration = { calibration = null },
                            onSaveToMirror = { ref, usedIds -> saveDailyEntry(ref, usedIds, physicalDailyArcana != null, "") },
                            onSharePng = { ref, underMoonText -> LunarTarotCardExporter.shareDaily(context, ref, moonInfo, lang, underMoonOverride = underMoonText) },
                            onSavePng = { ref, underMoonText -> if (LunarTarotCardExporter.saveDailyToGallery(context, ref, moonInfo, lang, underMoonOverride = underMoonText)) toastMsg = ui.exportedToast },
                            personSeed = personSeed, localEpochDay = localEpochDay, antiRepeatStore = antiRepeatStore,
                            hapticsEnabled = hapticsEnabled, reducedMotion = reducedMotion,
                            onOpenInMirror = openDailyInMirror,
                            hoistedPhysicalArcana = physicalDailyArcana,
                            onPhysicalArcanaChange = { physicalDailyArcana = it },
                            hoistedManualTurned = manualDailyTurned,
                            onManualTurnedChange = { manualDailyTurned = it },
                            onSaveDailyWithMeta = saveDailyEntry,
                        )
                        TarotSanctuaryTab.SPREADS -> LunarTarotSpreadsTab(
                            initialSpread, synthesis, dayYmd, moonInfo, lang, ui, readingStyle, turnedEnabled, guidanceVoice, gender, calibration, hapticsEnabled, reducedMotion,
                            personSeed = personSeed, localEpochDay = localEpochDay, antiRepeatStore = antiRepeatStore,
                            onDetachCalibration = { calibration = null },
                            onSaveSpread = { reading, usedIds -> saveSpreadEntry(reading, usedIds, "") },
                            onShareSpread = { reading, compactText -> LunarTarotCardExporter.shareSpread(context, reading, moonInfo, lang, synthesisOverride = compactText) },
                            onSavePng = { reading, compactText -> if (LunarTarotCardExporter.saveSpreadToGallery(context, reading, moonInfo, lang, synthesisOverride = compactText)) toastMsg = ui.exportedToast },
                            onOpenInMirror = { id -> pendingMirrorEntryId = id; selectedTab = TarotSanctuaryTab.MIRROR },
                            onSaveSpreadWithNote = saveSpreadEntry,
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
                            onOpenArcana = { idx -> encyclopediaArcanaIndex = idx },
                            onUpdateOutcome = { entryId, outcomeNote ->
                                mirrorEntries = mirrorStore.updateOutcome(entryId, outcomeNote)
                            },
                            onDismissOutcome = { entryId ->
                                mirrorEntries = mirrorStore.dismissOutcome(entryId)
                            },
                            onShareSpread = { reading, compactText -> LunarTarotCardExporter.shareSpread(context, reading, moonInfo, lang, synthesisOverride = compactText) },
                            onSaveSpreadPng = { reading, compactText -> if (LunarTarotCardExporter.saveSpreadToGallery(context, reading, moonInfo, lang, synthesisOverride = compactText)) toastMsg = ui.exportedToast },
                            requestedEntryId = pendingMirrorEntryId,
                            onConsumeRequestedEntry = { pendingMirrorEntryId = null },
                            onDeleteEntry = { id -> mirrorEntries = mirrorStore.delete(id) },
                        )
                        TarotSanctuaryTab.DECK -> LunarTarotDeckTab(lang, ui, mirrorEntries) { idx ->
                            encyclopediaArcanaIndex = idx
                        }
                    }

                    Box(
                        Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(22.dp)
                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xE01D1511))))
                    )

                    androidx.compose.animation.AnimatedVisibility(visible = toastMsg != null, modifier = Modifier.align(Alignment.TopCenter).padding(horizontal = 14.dp, vertical = 10.dp)) {
                        val canJumpToMirror = toastMsg == savedBannerText && lastSavedEntryId != null
                        Surface(
                            color = palette.elevatedCardSurface,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(0.95.dp, LunariumColors.AccentGold.copy(alpha = 0.72f)),
                            shadowElevation = 4.dp,
                            modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable(role = Role.Button) {
                                LunariumHaptics.tickSoftTap(view)
                                if (canJumpToMirror) {
                                    pendingMirrorEntryId = lastSavedEntryId
                                    selectedTab = TarotSanctuaryTab.MIRROR
                                }
                                toastMsg = null
                            },
                        ) {
                            Text(toastMsg.orEmpty(), color = LunariumColors.AccentGold, fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, softWrap = true, maxLines = 2, overflow = TextOverflow.Clip, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                        }
                    }
                }
            }
        }
    }

    if (showSettingsSheet) {
        LunarTarotSettingsSheet(
            lang = lang, ui = ui, readingStyle = readingStyle, turnedEnabled = turnedEnabled,
            onChangeStyle = { st -> readingStyle = UserProfilePrefs.saveTarotReadingStyle(context, st).tarotReadingStyle },
            onToggleTurned = { en -> turnedEnabled = UserProfilePrefs.saveTarotTurnedAspect(context, en).tarotTurnedAspect },
            onDismiss = { showSettingsSheet = false },
        )
    }
    encyclopediaArcanaIndex?.let { idx ->
        LunarTarotArcanaDetailSheet(idx, mirrorEntries, lang, ui, reducedMotion) { encyclopediaArcanaIndex = null }
    }
}

@Composable
private fun TarotSlidersGlyph(tint: Color) {
    Canvas(Modifier.size(16.dp)) {
        val sw = 1.5.dp.toPx(); val r = 2.1.dp.toPx()
        listOf(0.24f to 0.34f, 0.50f to 0.68f, 0.76f to 0.42f).forEach { (yf, xf) ->
            val y = size.height * yf; val kx = size.width * xf
            drawLine(tint, Offset(0f, y), Offset(size.width, y), strokeWidth = sw, cap = StrokeCap.Round)
            drawCircle(color = Color(0xFF281D16), radius = r, center = Offset(kx, y))
            drawCircle(color = tint, radius = r, center = Offset(kx, y), style = androidx.compose.ui.graphics.drawscope.Stroke(width = sw))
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
        modifier = modifier.heightIn(min = 36.dp).clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Text(label, color = if (selected) LunariumColors.AccentGold else palette.secondary, fontSize = 12.sp, lineHeight = 14.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, textAlign = TextAlign.Center, softWrap = true, maxLines = 2, overflow = TextOverflow.Clip)
        }
    }
}

@Composable
internal fun TarotInfoBadge(label: String, accent: Boolean = false) {
    val palette = LocalMyMoonTextPalette.current
    Text(
        text = label, color = if (accent) LunariumColors.AccentGold else palette.badgeText, fontSize = 11.sp, lineHeight = 14.sp,
        fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, softWrap = true, maxLines = 2, overflow = TextOverflow.Clip,
        modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(palette.badgeBg)
            .border(0.7.dp, if (accent) LunariumColors.AccentGold.copy(alpha = 0.45f) else palette.innerBorder, RoundedCornerShape(999.dp))
            .padding(horizontal = 9.dp, vertical = 3.dp),
    )
}
