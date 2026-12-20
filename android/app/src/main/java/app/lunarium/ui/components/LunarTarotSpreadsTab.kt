package app.lunarium.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.*
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunarTarotCopy
import app.lunarium.ui.i18n.TarotSanctuaryUiCopy
import app.lunarium.ui.theme.LocalMyMoonTextPalette
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.delay

@Composable
internal fun LunarTarotSpreadsTab(
    initialSpread: TarotSpreadKind,
    dayYmd: String,
    moonInfo: MoonInfo,
    lang: AppLanguage,
    ui: TarotSanctuaryUiCopy,
    readingStyle: TarotReadingStyle,
    turnedAspectEnabled: Boolean,
    voice: GuidanceVoice,
    activeCalibration: LunarCalibrationSnapshot?,
    hapticsEnabled: Boolean,
    reducedMotion: Boolean,
    onDetachCalibration: () -> Unit,
    onSaveSpread: (TarotSpreadReading) -> Unit,
    onShareSpread: (TarotSpreadReading) -> Unit,
) {
    val view = LocalView.current
    val palette = LocalMyMoonTextPalette.current
    var selectedSpread by remember(initialSpread) { mutableStateOf(initialSpread) }
    var pickedIndices by remember(selectedSpread) { mutableStateOf<List<Int>>(emptyList()) }
    var drawSalt by remember(selectedSpread) { mutableLongStateOf(System.currentTimeMillis()) }
    var revealed by remember(selectedSpread, drawSalt) { mutableStateOf(false) }
    var focusedSlot by remember(selectedSpread, drawSalt) { mutableIntStateOf(0) }
    var savedId by remember(selectedSpread, drawSalt) { mutableStateOf<String?>(null) }

    val spreadMeta = remember(selectedSpread, lang) { LunarTarotCopy.spreadMeta(selectedSpread, lang) }
    val lunarWave = remember(moonInfo) { TarotDeckCatalog.lunarWaveFor(moonInfo.phase, moonInfo.nameIndex) }
    val slotKeys = remember(selectedSpread, lunarWave) { TarotDeckCatalog.slotKeysFor(selectedSpread, lunarWave) }

    val reading: TarotSpreadReading? = remember(pickedIndices, selectedSpread, dayYmd, moonInfo, turnedAspectEnabled, voice, readingStyle, activeCalibration, drawSalt) {
        if (pickedIndices.size < selectedSpread.cardCount) null
        else LunarTarotEngine.createSpreadReading(
            spreadKind = selectedSpread,
            selectedArcanaIndices = pickedIndices,
            epochMillis = drawSalt,
            dayYmd = dayYmd,
            moonInfo = moonInfo,
            turnedAspectEnabled = turnedAspectEnabled,
            voice = voice,
            readingStyle = readingStyle,
            activeCalibration = activeCalibration,
            seedSalt = drawSalt,
        )
    }

    LaunchedEffect(pickedIndices.size, selectedSpread) {
        if (pickedIndices.size == selectedSpread.cardCount && !revealed) {
            delay(if (reducedMotion) 0L else 180L)
            revealed = true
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
                        drawSalt = System.currentTimeMillis()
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

        if (reading != null && revealed) {
            TarotMatteCard {
                Text(ui.spreadSynthesisTitle, color = LunariumColors.AccentGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text(LunarTarotCopy.spreadSynthesis(reading, lang), color = palette.primary, fontSize = 13.5.sp, lineHeight = 19.sp)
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
                Text(
                    text = if (focusedCard.isTurned) "${focusedCopy.directResource} ${focusedCopy.turnedAspectHint}" else focusedCopy.directResource,
                    color = palette.primary,
                    fontSize = 13.sp,
                    lineHeight = 18.5.sp,
                )
                Text(focusedCopy.reflectionQuestion, color = palette.secondary, fontSize = 12.5.sp, fontStyle = FontStyle.Italic)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TarotMattePill(
                    label = ui.drawAgainCta,
                    selected = false,
                    modifier = Modifier.weight(0.9f),
                    onClick = {
                        LunariumHaptics.tickSoftTap(view)
                        pickedIndices = emptyList()
                        drawSalt = System.currentTimeMillis()
                        revealed = false
                        focusedSlot = 0
                    },
                )
                val isSaved = savedId == reading.id
                TarotMattePill(
                    label = if (isSaved) ui.savedToMirrorLabel else ui.saveToMirrorCta,
                    selected = isSaved,
                    modifier = Modifier.weight(1.1f),
                    onClick = { LunariumHaptics.tickSoftTap(view); savedId = reading.id; onSaveSpread(reading) },
                )
                TarotMattePill(
                    label = ui.shareCardCta,
                    selected = false,
                    modifier = Modifier.weight(0.85f),
                    onClick = { LunariumHaptics.tickSoftTap(view); onShareSpread(reading) },
                )
            }
        }
    }
}
