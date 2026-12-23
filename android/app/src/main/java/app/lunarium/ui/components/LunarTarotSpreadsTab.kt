package app.lunarium.ui.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.data.LunarTarotAntiRepeatStore
import app.lunarium.domain.astronomy.*
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.*
import app.lunarium.ui.theme.LocalMyMoonTextPalette
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LunarTarotSpreadsTab(
    initialSpread: TarotSpreadKind, synthesis: PersonalDailySynthesis, dayYmd: String, moonInfo: MoonInfo,
    lang: AppLanguage, ui: TarotSanctuaryUiCopy, readingStyle: TarotReadingStyle, turnedAspectEnabled: Boolean,
    voice: GuidanceVoice, gender: ProfileGender, activeCalibration: LunarCalibrationSnapshot?,
    hapticsEnabled: Boolean, reducedMotion: Boolean,
    onDetachCalibration: () -> Unit,
    onSaveSpread: (TarotSpreadReading, List<String>) -> Unit,
    onShareSpread: (TarotSpreadReading, String) -> Unit,
    onSavePng: (TarotSpreadReading, String) -> Unit,
    personSeed: Long = 0L, localEpochDay: Int = 0, antiRepeatStore: LunarTarotAntiRepeatStore? = null,
    onOpenInMirror: ((String) -> Unit)? = null,
    onSaveSpreadWithNote: ((TarotSpreadReading, List<String>, String) -> Unit)? = null,
) {
    val view = LocalView.current
    val palette = LocalMyMoonTextPalette.current
    var isPhysicalDeck by remember { mutableStateOf(false) }
    var selectedSpread by remember(initialSpread) { mutableStateOf(initialSpread) }
    var pickedIndices by remember(selectedSpread) { mutableStateOf<List<Int>>(emptyList()) }
    var manualCards by remember(selectedSpread) { mutableStateOf<Map<Int, Int>>(emptyMap()) }
    var manualTurned by remember(selectedSpread) { mutableStateOf<Map<Int, Boolean>>(emptyMap()) }
    var shuffleSeq by remember { mutableLongStateOf(1L) }
    var drawSalt by remember(selectedSpread) { mutableLongStateOf(System.nanoTime()) }
    val drawEpochMillis = remember(selectedSpread, drawSalt) { System.currentTimeMillis() }
    val deckOrder = remember(selectedSpread, drawSalt) { LunarTarotEngine.shuffledDeckIndices(drawSalt) }
    var reading by remember(selectedSpread, isPhysicalDeck, drawSalt) { mutableStateOf<TarotSpreadReading?>(null) }
    var revealed by remember(selectedSpread, isPhysicalDeck, drawSalt) { mutableStateOf(false) }
    var focusedSlot by remember(selectedSpread, isPhysicalDeck, drawSalt) { mutableIntStateOf(0) }
    var savedId by remember(selectedSpread, isPhysicalDeck, drawSalt) { mutableStateOf<String?>(null) }
    var question by remember(selectedSpread) { mutableStateOf("") }
    var synthSlot by remember(selectedSpread, isPhysicalDeck, drawSalt) { mutableStateOf<SpreadSynthesisSlot?>(null) }
    var recordedReadingId by remember { mutableStateOf<String?>(null) }

    val spreadMeta = remember(selectedSpread, lang) { LunarTarotCopy.spreadMeta(selectedSpread, lang) }
    val lunarWave = remember(moonInfo) { TarotDeckCatalog.lunarWaveFor(moonInfo.phase, moonInfo.nameIndex) }
    val slotKeys = remember(selectedSpread, lunarWave) { TarotDeckCatalog.slotKeysFor(selectedSpread, lunarWave) }
    val recentChipKeys = remember(antiRepeatStore, selectedSpread, localEpochDay, isPhysicalDeck) {
        if (isPhysicalDeck) emptySet() else antiRepeatStore?.recentChipKeys(localEpochDay).orEmpty()
    }
    val questionChips = remember(selectedSpread, localEpochDay, lunarWave, synthesis.biorhythm, activeCalibration?.stateTag, lang, personSeed, recentChipKeys) {
        spreadQuestionChipsWithKeys(
            selectedSpread, lunarWave, synthesis.biorhythm.physicalPercent, synthesis.biorhythm.emotionalPercent,
            synthesis.biorhythm.intellectualPercent, activeCalibration?.stateTag?.key, lang,
            personSeed = personSeed, localEpochDay = localEpochDay, recentChipKeys = recentChipKeys,
        )
    }

    LaunchedEffect(isPhysicalDeck, pickedIndices, selectedSpread, drawSalt) {
        if (!isPhysicalDeck && pickedIndices.size == selectedSpread.cardCount && reading == null) {
            reading = LunarTarotEngine.createSpreadReading(
                selectedSpread, pickedIndices, drawEpochMillis, dayYmd, moonInfo, turnedAspectEnabled,
                voice, readingStyle, activeCalibration, drawSalt, question, isPhysicalDeck = false,
            )
            delay(if (reducedMotion) 0L else 180L); revealed = true
        }
    }
    LaunchedEffect(question, readingStyle, voice, activeCalibration) {
        reading?.let { cur ->
            val cleanQ = question.trim().take(LunarTarotEngine.MAX_QUESTION_LENGTH)
            if (cur.question != cleanQ || cur.readingStyle != readingStyle || cur.voice != voice || cur.calibrationState != activeCalibration?.stateTag || cur.calibrationAim != activeCalibration?.aimTag) {
                reading = cur.copy(question = cleanQ, readingStyle = readingStyle, voice = voice, calibrationState = activeCalibration?.stateTag, calibrationAim = activeCalibration?.aimTag)
            }
        }
    }
    LaunchedEffect(reading?.id, revealed) {
        val current = reading ?: return@LaunchedEffect
        if (!revealed || synthSlot?.readingId == current.id) return@LaunchedEffect
        synthSlot = if (current.isPhysicalDeck) SpreadSynthesisSlot(current.id, 0L, emptySet())
        else SpreadSynthesisSlot(current.id, antiRepeatStore?.nextSpreadSequence(current.spreadKind.key)?.toLong() ?: 0L, antiRepeatStore?.recentSynthesisIds(current.spreadKind.key).orEmpty())
    }
    val directedSynthesis = remember(reading, revealed, lang, personSeed, localEpochDay, synthSlot) {
        val current = reading?.takeIf { revealed } ?: return@remember null
        val slot = synthSlot?.takeIf { it.readingId == current.id } ?: return@remember null
        LunarTarotCopy.spreadSynthesisDirected(current, lang, personSeed, localEpochDay, slot.sequencePosition, slot.recentIds)
    }
    LaunchedEffect(reading?.id, directedSynthesis?.usedVariantIds) {
        val current = reading ?: return@LaunchedEffect; val directed = directedSynthesis ?: return@LaunchedEffect
        if (!current.isPhysicalDeck && recordedReadingId != current.id && directed.usedVariantIds.isNotEmpty()) {
            recordedReadingId = current.id; antiRepeatStore?.recordSynthesisIds(current.spreadKind.key, directed.usedVariantIds, localEpochDay)
        }
    }

    fun resetSpread(nextKind: TarotSpreadKind = selectedSpread) {
        selectedSpread = nextKind; pickedIndices = emptyList()
        reading = null; revealed = false; focusedSlot = 0; savedId = null; synthSlot = null
        shuffleSeq += 1L; drawSalt = System.nanoTime() + shuffleSeq
    }

    Column(
        modifier = Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 52.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val currentReading = reading
        if (currentReading != null && revealed) {
            val usedIds = directedSynthesis?.usedVariantIds.orEmpty()
            LunarTarotSpreadReadingPanel(
                reading = currentReading, slotKeys = slotKeys, focusedSlot = focusedSlot,
                synthesisText = directedSynthesis?.text.orEmpty(), usedVariantIds = usedIds,
                isSaved = savedId == currentReading.id, lang = lang, ui = ui,
                hapticsEnabled = hapticsEnabled, reducedMotion = reducedMotion,
                onSelectSlot = { focusedSlot = it },
                onFlipCard = { slot -> reading?.let { reading = LunarTarotEngine.flipCardInSpread(it, slot); focusedSlot = slot; savedId = null } },
                onResetOrEdit = { if (isPhysicalDeck) { reading = null; revealed = false; synthSlot = null; savedId = null } else resetSpread() },
                onSave = { note ->
                    savedId = currentReading.id
                    if (onSaveSpreadWithNote != null) onSaveSpreadWithNote(currentReading, usedIds, note) else onSaveSpread(currentReading, usedIds)
                },
                onOpenInMirror = onOpenInMirror?.let { cb -> { cb(currentReading.id) } },
                onShare = { onShareSpread(currentReading, it) }, onSavePng = { onSavePng(currentReading, it) },
            )
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TarotMattePill(LunarTarotPractitionerCopy.deckDigitalLabel(lang), !isPhysicalDeck, Modifier.weight(1f)) {
                    if (isPhysicalDeck) { LunariumHaptics.tickSoftTap(view); isPhysicalDeck = false; resetSpread() }
                }
                TarotMattePill(LunarTarotPractitionerCopy.deckPhysicalLabel(lang), isPhysicalDeck, Modifier.weight(1f)) {
                    if (!isPhysicalDeck) { LunariumHaptics.tickSoftTap(view); isPhysicalDeck = true; reading = null; revealed = false; synthSlot = null }
                }
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                TarotSpreadKind.entries.forEach { kind ->
                    TarotMattePill(LunarTarotCopy.spreadMeta(kind, lang).title, kind == selectedSpread) { LunariumHaptics.tickSoftTap(view); resetSpread(kind) }
                }
            }
            TarotMatteCard {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Text(spreadMeta.title, color = palette.primary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (isPhysicalDeck) TarotInfoBadge(LunarTarotPractitionerCopy.physicalDeckBadge(lang), accent = false)
                        TarotInfoBadge(spreadMeta.durationTag, accent = true)
                    }
                }
                Text(spreadMeta.subtitle, color = palette.muted, fontSize = 12.sp)
                Text(spreadMeta.promptLine, color = palette.secondary, fontSize = 12.5.sp, fontStyle = FontStyle.Italic)
                activeCalibration?.let { cal ->
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text("${ui.sectionCurrentState}: ${LunarTarotCopy.calibrationStateShortLabel(cal.stateTag, lang)}", color = LunariumColors.AccentGold, fontSize = 11.5.sp, modifier = Modifier.weight(1f))
                        Text(ui.detachCalibrationPill, color = palette.muted, fontSize = 11.sp, modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable(role = Role.Button) { LunariumHaptics.tickSoftTap(view); onDetachCalibration() }.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(11.dp)).background(palette.insetSurface).border(0.75.dp, palette.innerBorder, RoundedCornerShape(11.dp)).padding(horizontal = 11.dp, vertical = 9.dp)) {
                    if (question.isEmpty()) Text(ui.questionHint, color = palette.muted.copy(alpha = 0.72f), fontSize = 12.sp, fontStyle = FontStyle.Italic, maxLines = 2)
                    BasicTextField(question, { if (it.length <= LunarTarotEngine.MAX_QUESTION_LENGTH) question = it }, maxLines = 3, textStyle = TextStyle(color = palette.primary, fontSize = 12.5.sp), cursorBrush = SolidColor(LunariumColors.AccentGold), modifier = Modifier.fillMaxWidth())
                }
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    questionChips.forEach { chip ->
                        TarotMattePill(chip.text, question == chip.text) {
                            LunariumHaptics.tickSoftTap(view); question = chip.text.take(LunarTarotEngine.MAX_QUESTION_LENGTH)
                            if (!isPhysicalDeck) antiRepeatStore?.recordChipKeys(listOf(chip.key), localEpochDay)
                        }
                    }
                }
            }
            if (isPhysicalDeck) {
                LunarTarotPhysicalDeckPicker(
                    slotKeys = slotKeys, selectedCards = manualCards, turnedFlags = manualTurned, lang = lang,
                    onAssignCard = { idx, arcIdx -> manualCards = manualCards + (idx to arcIdx) },
                    onToggleTurned = { idx, turned -> manualTurned = manualTurned + (idx to turned) },
                    onClear = { manualCards = emptyMap(); manualTurned = emptyMap() },
                    onBuildSpread = {
                        val indices = slotKeys.indices.mapNotNull { manualCards[it] }
                        if (indices.size == selectedSpread.cardCount) {
                            val nowMs = System.currentTimeMillis()
                            reading = LunarTarotEngine.createSpreadReading(
                                selectedSpread, indices, nowMs, dayYmd, moonInfo, false, voice, readingStyle,
                                activeCalibration, nowMs, question, slotKeys.indices.map { manualTurned[it] == true }, true,
                            )
                            revealed = true; focusedSlot = 0; synthSlot = null; savedId = null
                        }
                    },
                )
            } else {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Text("${ui.fanPromptPrefix} ${selectedSpread.cardCount}", color = LunariumColors.AccentGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text("${ui.fanSelectedLabel}: ${pickedIndices.size}/${selectedSpread.cardCount}", color = palette.secondary, fontSize = 12.sp)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    slotKeys.forEachIndexed { idx, slotKey ->
                        val filled = idx < pickedIndices.size
                        val slotTitle = remember(slotKey, lang) { LunarTarotCopy.slotLabel(slotKey, lang) }
                        Surface(
                            color = if (filled) palette.badgeBg else palette.insetSurface,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(0.75.dp, if (filled) LunariumColors.AccentGold.copy(alpha = 0.6f) else palette.innerBorder),
                        ) {
                            Text(if (filled) "${idx + 1} · $slotTitle ✓" else "${idx + 1} · $slotTitle", color = if (filled) LunariumColors.AccentGold else palette.muted, fontSize = 11.sp, fontWeight = if (filled) FontWeight.SemiBold else FontWeight.Normal, modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp))
                        }
                    }
                }
                if (pickedIndices.size < selectedSpread.cardCount) {
                    TactileTarotFan(pickedIndices, hapticsEnabled, reducedMotion, { cardIdx ->
                        if (pickedIndices.size < selectedSpread.cardCount && cardIdx !in pickedIndices) pickedIndices = pickedIndices + cardIdx
                    }, deckOrder = deckOrder)
                } else if (reading != null) {
                    TarotMattePill(ui.revealAllCta, true, Modifier.fillMaxWidth()) { LunariumHaptics.tickSoftTap(view); revealed = true }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

private data class SpreadSynthesisSlot(val readingId: String, val sequencePosition: Long, val recentIds: Set<String>)
