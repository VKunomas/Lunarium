package app.lunarium.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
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
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunarTarotCopy
import app.lunarium.ui.i18n.TarotSanctuaryUiCopy
import app.lunarium.ui.i18n.slotFacetText
import app.lunarium.ui.i18n.spreadQuestionChipsWithKeys
import app.lunarium.ui.theme.LocalMyMoonTextPalette
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.delay

@Composable
internal fun LunarTarotSpreadsTab(
    initialSpread: TarotSpreadKind,
    synthesis: PersonalDailySynthesis,
    dayYmd: String,
    moonInfo: MoonInfo,
    lang: AppLanguage,
    ui: TarotSanctuaryUiCopy,
    readingStyle: TarotReadingStyle,
    turnedAspectEnabled: Boolean,
    voice: GuidanceVoice,
    gender: ProfileGender,
    activeCalibration: LunarCalibrationSnapshot?,
    hapticsEnabled: Boolean,
    reducedMotion: Boolean,
    onDetachCalibration: () -> Unit,
    onSaveSpread: (TarotSpreadReading, List<String>) -> Unit,
    onShareSpread: (TarotSpreadReading, String) -> Unit,
    onSavePng: (TarotSpreadReading, String) -> Unit,
    personSeed: Long = 0L, localEpochDay: Int = 0, antiRepeatStore: LunarTarotAntiRepeatStore? = null,
) {
    val view = LocalView.current
    val palette = LocalMyMoonTextPalette.current
    var selectedSpread by remember(initialSpread) { mutableStateOf(initialSpread) }
    var pickedIndices by remember(selectedSpread) { mutableStateOf<List<Int>>(emptyList()) }
    var shuffleSeq by remember { mutableLongStateOf(1L) }
    var drawSalt by remember(selectedSpread) { mutableLongStateOf(System.nanoTime()) }
    val drawEpochMillis = remember(selectedSpread, drawSalt) { System.currentTimeMillis() }
    val deckOrder = remember(selectedSpread, drawSalt) { LunarTarotEngine.shuffledDeckIndices(drawSalt) }
    var revealed by remember(selectedSpread, drawSalt) { mutableStateOf(false) }
    var focusedSlot by remember(selectedSpread, drawSalt) { mutableIntStateOf(0) }
    var savedId by remember(selectedSpread, drawSalt) { mutableStateOf<String?>(null) }
    var question by remember(selectedSpread) { mutableStateOf("") }

    val spreadMeta = remember(selectedSpread, lang) { LunarTarotCopy.spreadMeta(selectedSpread, lang) }
    val lunarWave = remember(moonInfo) { TarotDeckCatalog.lunarWaveFor(moonInfo.phase, moonInfo.nameIndex) }
    val slotKeys = remember(selectedSpread, lunarWave) { TarotDeckCatalog.slotKeysFor(selectedSpread, lunarWave) }
    val recentChipKeys = remember(antiRepeatStore, selectedSpread, localEpochDay) {
        antiRepeatStore?.recentChipKeys(localEpochDay).orEmpty()
    }
    val questionChips = remember(selectedSpread, localEpochDay, lunarWave, synthesis.biorhythm, activeCalibration?.stateTag, lang, personSeed, recentChipKeys) {
        spreadQuestionChipsWithKeys(
            selectedSpread, lunarWave, synthesis.biorhythm.physicalPercent, synthesis.biorhythm.emotionalPercent,
            synthesis.biorhythm.intellectualPercent, activeCalibration?.stateTag?.key, lang,
            personSeed = personSeed, localEpochDay = localEpochDay, recentChipKeys = recentChipKeys,
        )
    }

    val reading: TarotSpreadReading? = remember(pickedIndices, selectedSpread, dayYmd, moonInfo, turnedAspectEnabled, voice, readingStyle, activeCalibration, drawSalt, drawEpochMillis, question) {
        if (pickedIndices.size < selectedSpread.cardCount) null
        else LunarTarotEngine.createSpreadReading(
            spreadKind = selectedSpread, selectedArcanaIndices = pickedIndices, epochMillis = drawEpochMillis,
            dayYmd = dayYmd, moonInfo = moonInfo, turnedAspectEnabled = turnedAspectEnabled, voice = voice,
            readingStyle = readingStyle, activeCalibration = activeCalibration, seedSalt = drawSalt, question = question,
        )
    }

    LaunchedEffect(pickedIndices.size, selectedSpread) {
        if (pickedIndices.size == selectedSpread.cardCount && !revealed) {
            delay(if (reducedMotion) 0L else 180L)
            revealed = true
        }
    }

    var synthSlot by remember { mutableStateOf<SpreadSynthesisSlot?>(null) }
    var recordedReadingId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(reading?.id, revealed) {
        val current = reading ?: return@LaunchedEffect
        if (!revealed) return@LaunchedEffect
        if (synthSlot?.readingId == current.id) return@LaunchedEffect
        val kindKey = current.spreadKind.key
        val recent = antiRepeatStore?.recentSynthesisIds(kindKey).orEmpty()
        val seq = antiRepeatStore?.nextSpreadSequence(kindKey)?.toLong() ?: 0L
        synthSlot = SpreadSynthesisSlot(readingId = current.id, sequencePosition = seq, recentIds = recent)
    }
    val directedSynthesis = remember(reading, revealed, lang, personSeed, localEpochDay, synthSlot) {
        val current = reading ?: return@remember null
        if (!revealed) return@remember null
        val slot = synthSlot?.takeIf { it.readingId == current.id } ?: return@remember null
        LunarTarotCopy.spreadSynthesisDirected(
            reading = current,
            lang = lang,
            personSeed = personSeed,
            localEpochDay = localEpochDay,
            position = slot.sequencePosition,
            recentIds = slot.recentIds,
        )
    }
    LaunchedEffect(reading?.id, directedSynthesis?.usedVariantIds) {
        val current = reading ?: return@LaunchedEffect
        val directed = directedSynthesis ?: return@LaunchedEffect
        if (recordedReadingId != current.id && directed.usedVariantIds.isNotEmpty()) {
            recordedReadingId = current.id
            antiRepeatStore?.recordSynthesisIds(current.spreadKind.key, directed.usedVariantIds, localEpochDay)
        }
    }

    val previewCards = remember(pickedIndices, reading, slotKeys) {
        reading?.cards ?: pickedIndices.mapIndexed { idx, arcIdx ->
            val meta = TarotDeckCatalog.metaFor(arcIdx)
            TarotDrawnCard(slotIndex = idx, slotKey = slotKeys.getOrElse(idx) { "" }, arcanaIndex = meta.index, cardId = meta.cardId)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            TarotSpreadKind.entries.forEach { kind ->
                val meta = LunarTarotCopy.spreadMeta(kind, lang)
                TarotMattePill(
                    label = meta.title,
                    selected = kind == selectedSpread,
                    onClick = {
                        LunariumHaptics.tickSoftTap(view)
                        selectedSpread = kind
                        pickedIndices = emptyList()
                        shuffleSeq += 1L
                        drawSalt = System.nanoTime() + shuffleSeq
                        synthSlot = null
                    },
                )
            }
        }

        TarotMatteCard {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(spreadMeta.title, color = palette.primary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                TarotInfoBadge(spreadMeta.durationTag, accent = true)
            }
            Text(spreadMeta.subtitle, color = palette.muted, fontSize = 12.sp)
            Text(spreadMeta.promptLine, color = palette.secondary, fontSize = 12.5.sp, fontStyle = FontStyle.Italic)
            if (activeCalibration != null) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${ui.sectionCurrentState}: ${LunarTarotCopy.calibrationStateShortLabel(activeCalibration.stateTag, lang)}",
                        color = LunariumColors.AccentGold,
                        fontSize = 11.5.sp,
                    )
                    Text(
                        text = ui.detachCalibrationPill,
                        color = palette.muted,
                        fontSize = 11.sp,
                        modifier = Modifier.clip(RoundedCornerShape(999.dp))
                            .clickable(role = Role.Button) { LunariumHaptics.tickSoftTap(view); onDetachCalibration() }
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Box(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(11.dp))
                    .background(palette.insetSurface)
                    .border(0.75.dp, palette.innerBorder, RoundedCornerShape(11.dp))
                    .padding(horizontal = 11.dp, vertical = 9.dp),
            ) {
                if (question.isEmpty()) {
                    Text(ui.questionHint, color = palette.muted.copy(alpha = 0.72f), fontSize = 12.sp, fontStyle = FontStyle.Italic)
                }
                BasicTextField(
                    value = question,
                    onValueChange = { if (it.length <= LunarTarotEngine.MAX_QUESTION_LENGTH) question = it },
                    singleLine = true,
                    textStyle = TextStyle(color = palette.primary, fontSize = 12.5.sp),
                    cursorBrush = SolidColor(LunariumColors.AccentGold),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                questionChips.forEach { chip ->
                    TarotMattePill(label = chip.text, selected = question == chip.text) {
                        LunariumHaptics.tickSoftTap(view)
                        question = chip.text.take(LunarTarotEngine.MAX_QUESTION_LENGTH)
                        antiRepeatStore?.recordChipKeys(listOf(chip.key), localEpochDay)
                    }
                }
            }
        }

        if (pickedIndices.size < selectedSpread.cardCount) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("${ui.fanPromptPrefix} ${selectedSpread.cardCount}", color = LunariumColors.AccentGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text("${ui.fanSelectedLabel}: ${pickedIndices.size}/${selectedSpread.cardCount}", color = palette.secondary, fontSize = 12.sp)
                }
                TactileTarotFan(
                    selectedIndices = pickedIndices,
                    hapticsEnabled = hapticsEnabled,
                    reducedMotion = reducedMotion,
                    deckOrder = deckOrder,
                    onPickCard = { cardIdx ->
                        if (pickedIndices.size < selectedSpread.cardCount && cardIdx !in pickedIndices) {
                            pickedIndices = pickedIndices + cardIdx
                        }
                    },
                )
            }
        }

        TarotSpreadBoard(
            spreadKind = selectedSpread,
            cards = previewCards,
            slotKeys = slotKeys,
            revealed = revealed,
            focusedSlot = focusedSlot,
            lang = lang,
            reducedMotion = reducedMotion,
            onSelectSlot = { slot -> LunariumHaptics.tickSoftTap(view); focusedSlot = slot },
        )

        if (reading != null && !revealed) {
            TarotMattePill(label = ui.revealAllCta, selected = true, modifier = Modifier.fillMaxWidth(), onClick = { LunariumHaptics.tickSoftTap(view); revealed = true })
        }

        if (reading != null && revealed && directedSynthesis != null) {
            val compactExport = remember(reading, lang, directedSynthesis.usedVariantIds) {
                if (reading.spreadKind == TarotSpreadKind.SMALL_CROSS) {
                    LunarTarotCopy.compactCrossExportText(reading, lang, directedSynthesis.usedVariantIds, reading.question)
                } else {
                    LunarTarotCopy.compactSpreadExportText(reading, lang, directedSynthesis.usedVariantIds, reading.question)
                }
            }
            TarotMatteCard {
                Text(ui.spreadSynthesisTitle, color = LunariumColors.AccentGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text(directedSynthesis.text, color = palette.primary, fontSize = 13.5.sp, lineHeight = 19.sp)
            }

            val focusedCard = reading.cards.getOrElse(focusedSlot) { reading.cards.first() }
            val focusedCopy = remember(focusedCard.arcanaIndex, lang) { LunarTarotCopy.arcana(focusedCard.arcanaIndex, lang) }
            val focusedMeta = TarotDeckCatalog.metaFor(focusedCard.arcanaIndex)

            TarotMatteCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(LunarTarotCopy.slotLabel(focusedCard.slotKey, lang), color = LunariumColors.AccentGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    TarotInfoBadge(if (focusedCard.isTurned) ui.turnedBadge else ui.uprightBadge, accent = focusedCard.isTurned)
                }
                Text("${focusedMeta.romanNumeral} · ${focusedCopy.title}", color = palette.primary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text(focusedCopy.archetypeKeywords, color = palette.secondary, fontSize = 12.sp, fontStyle = FontStyle.Italic)
                HorizontalDivider(color = palette.divider)
                if (focusedCard.isTurned) {
                    Text(ui.turnedToggleTitle, color = LunariumColors.AccentGold, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                }
                Text(
                    text = slotFacetText(focusedCard.slotKey, focusedCopy, focusedCard.isTurned),
                    color = palette.primary,
                    fontSize = 13.sp,
                    lineHeight = 18.5.sp,
                )
                Text(focusedCopy.reflectionQuestion, color = palette.secondary, fontSize = 12.5.sp, fontStyle = FontStyle.Italic)
            }

            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val isSaved = savedId == reading.id
                    TarotMattePill(
                        label = if (isSaved) ui.savedToMirrorLabel else ui.saveToMirrorCta,
                        selected = isSaved,
                        modifier = Modifier.weight(1f),
                        onClick = { LunariumHaptics.tickSoftTap(view); savedId = reading.id; onSaveSpread(reading, directedSynthesis.usedVariantIds) },
                    )
                    TarotMattePill(
                        label = ui.drawAgainCta,
                        selected = false,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            LunariumHaptics.tickSoftTap(view)
                            pickedIndices = emptyList()
                            shuffleSeq += 1L
                            drawSalt = System.nanoTime() + shuffleSeq
                            revealed = false
                            focusedSlot = 0
                            synthSlot = null
                        },
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TarotMattePill(
                        label = ui.shareCardCta,
                        selected = false,
                        modifier = Modifier.weight(1f),
                        onClick = { LunariumHaptics.tickSoftTap(view); onShareSpread(reading, compactExport) },
                    )
                    TarotMattePill(
                        label = ui.saveImageCta,
                        selected = false,
                        modifier = Modifier.weight(1f),
                        onClick = { LunariumHaptics.tickSoftTap(view); onSavePng(reading, compactExport) },
                    )
                }
            }
        }
    }
}

private data class SpreadSynthesisSlot(
    val readingId: String,
    val sequencePosition: Long,
    val recentIds: Set<String>,
)
