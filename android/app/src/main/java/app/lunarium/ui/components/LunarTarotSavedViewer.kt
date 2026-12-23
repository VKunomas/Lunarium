package app.lunarium.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.data.LunarTarotMirrorStore
import app.lunarium.domain.astronomy.*
import app.lunarium.domain.copy.CopyDay
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunarTarotCopy
import app.lunarium.ui.i18n.LunarTarotPractitionerCopy
import app.lunarium.ui.i18n.TarotSanctuaryUiCopy
import app.lunarium.ui.i18n.formatCompactDateTime
import app.lunarium.ui.i18n.slotFacetText
import app.lunarium.ui.theme.LocalMyMoonTextPalette
import app.lunarium.ui.theme.LunariumColors

private val CalmDeleteBorder = Color(0x66D98C82)
private val CalmDeleteBg = Color(0x1CD98C82)
private val CalmDeleteText = Color(0xFFE6A49B)

@OptIn(ExperimentalLayoutApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun LunarTarotSavedViewer(
    entry: TarotMirrorEntry,
    lang: AppLanguage,
    ui: TarotSanctuaryUiCopy,
    voice: GuidanceVoice,
    reducedMotion: Boolean,
    personSeed: Long,
    localEpochDay: Int,
    focusOutcomeOnOpen: Boolean,
    onBack: () -> Unit,
    onOpenArcana: (Int) -> Unit,
    onUpdateResonance: (entryId: String, resonance: TarotResonanceTag, note: String) -> Unit,
    onUpdateOutcome: (entryId: String, outcomeNote: String) -> Unit,
    onShareSpread: (TarotSpreadReading, String) -> Unit,
    onSaveSpreadPng: (TarotSpreadReading, String) -> Unit,
    onDeleteEntry: ((String) -> Unit)? = null,
) {
    val view = LocalView.current
    val palette = LocalMyMoonTextPalette.current
    val outcomeRequester = remember { BringIntoViewRequester() }
    LaunchedEffect(entry.id, focusOutcomeOnOpen) { if (focusOutcomeOnOpen) outcomeRequester.bringIntoView() }
    var noteDraft by remember(entry.id, entry.note) { mutableStateOf(entry.note) }
    var confirmDelete by remember(entry.id) { mutableStateOf(false) }
    val reading = remember(entry, voice) { LunarTarotEngine.reconstructSpreadReading(entry, voice) }
    val slotKeys = remember(reading.spreadKind, reading.lunarWave) { TarotDeckCatalog.slotKeysFor(reading.spreadKind, reading.lunarWave) }
    var focusedSlot by remember(entry.id) { mutableIntStateOf(0) }
    val card = reading.cards.getOrElse(focusedSlot) { reading.cards.first() }
    val copy = remember(card.arcanaIndex, lang) { LunarTarotCopy.arcana(card.arcanaIndex, lang) }
    val meta = TarotDeckCatalog.metaFor(card.arcanaIndex)
    val openEncyclopediaLabel = if (lang == AppLanguage.RU) "Открыть в справочнике" else "Open in encyclopedia"
    val fallbackDirected = remember(reading, lang, entry.usedVariantIds, entry.dayYmd, personSeed, localEpochDay) {
        if (entry.usedVariantIds.isNotEmpty()) null
        else LunarTarotCopy.spreadSynthesisDirected(reading, lang, personSeed, CopyDay.civilEpochDay(entry.dayYmd) ?: localEpochDay, 0L, emptySet())
    }
    val effectiveVariantIds = if (entry.usedVariantIds.isNotEmpty()) entry.usedVariantIds else fallbackDirected?.usedVariantIds.orEmpty()
    val synthesisText = remember(reading, lang, entry.usedVariantIds, fallbackDirected) {
        if (entry.usedVariantIds.isNotEmpty()) LunarTarotCopy.spreadSynthesisReplay(reading, lang, reading.voice, entry.usedVariantIds)
        else fallbackDirected?.text.orEmpty()
    }
    val compactExportText = remember(reading, lang, effectiveVariantIds) {
        if (reading.spreadKind == TarotSpreadKind.SMALL_CROSS) LunarTarotCopy.compactCrossExportText(reading, lang, effectiveVariantIds, reading.question)
        else LunarTarotCopy.compactSpreadExportText(reading, lang, effectiveVariantIds, reading.question)
    }

    Column(
        modifier = Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState())
            .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 52.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(palette.insetSurface)
                    .border(0.85.dp, palette.innerBorder, RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button) { LunariumHaptics.tickSoftTap(view); onBack() }
                    .padding(horizontal = 11.dp, vertical = 9.dp),
            ) {
                LunariumVectorArrow(direction = LunariumArrowDirection.Left, color = palette.secondary, sizeDp = 12.dp, strokeWidthDp = 1.5.dp)
                Text(ui.tabMirror, color = palette.secondary, fontSize = 12.sp, softWrap = true, maxLines = 2, overflow = TextOverflow.Clip)
            }
            Text(
                "${formatCompactDateTime(entry.epochMillis, lang)} · ${LunarTarotCopy.lunarDayLabel(entry.lunarDay, lang)}",
                color = palette.muted, fontSize = 11.sp, textAlign = TextAlign.End, softWrap = true, maxLines = 2, overflow = TextOverflow.Clip,
                modifier = Modifier.weight(1f).padding(start = 8.dp),
            )
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val heading = if (entry.isDaily) ui.feedCardTitle else LunarTarotCopy.spreadMeta(entry.spreadKind, lang).title
            Text(heading, color = palette.primary, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Clip, modifier = Modifier.align(Alignment.CenterVertically))
            if (entry.isPhysicalDeck) Box(Modifier.align(Alignment.CenterVertically)) { TarotInfoBadge(LunarTarotPractitionerCopy.physicalDeckBadge(lang), accent = true) }
        }
        if (entry.question.isNotBlank()) {
            Text("«${entry.question}»", color = palette.secondary, fontSize = 13.sp, fontStyle = FontStyle.Italic, lineHeight = 18.sp)
        }

        if (entry.isDaily) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(color = palette.elevatedCardSurface, shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, LunariumColors.AccentGold.copy(alpha = 0.55f)), modifier = Modifier.width(132.dp).aspectRatio(2f / 3f)) {
                    LunarTarotArcanaArt(card.arcanaIndex, meta.romanNumeral, Modifier.fillMaxSize(), isTurned = card.isTurned, reducedMotion = reducedMotion)
                }
                Text("${meta.romanNumeral} · ${copy.title}", color = palette.primary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TarotInfoBadge(if (card.isTurned) ui.turnedBadge else ui.uprightBadge, accent = card.isTurned)
                    if (entry.isPhysicalDeck) TarotInfoBadge(LunarTarotPractitionerCopy.physicalDeckBadge(lang), accent = true)
                    TarotInfoBadge(LunarTarotCopy.elementLabel(meta.element, lang))
                }
            }
            TarotMatteCard {
                Text(copy.archetypeKeywords, color = palette.secondary, fontSize = 12.sp, fontStyle = FontStyle.Italic)
                HorizontalDivider(color = palette.divider)
                if (card.isTurned) {
                    Text(LunarTarotPractitionerCopy.reversedFocusTitle(lang), color = LunariumColors.AccentGold, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    Text(copy.turnedAspectHint, color = palette.primary, fontSize = 13.sp, lineHeight = 18.5.sp)
                    HorizontalDivider(color = palette.divider)
                    Text(ui.sectionResource, color = palette.muted, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                }
                Text(copy.directResource, color = palette.primary, fontSize = 13.sp, lineHeight = 18.5.sp)
                HorizontalDivider(color = palette.divider)
                Text(copy.reflectionQuestion, color = palette.secondary, fontSize = 12.5.sp, fontStyle = FontStyle.Italic, lineHeight = 18.sp)
                TarotMattePill(openEncyclopediaLabel, selected = false, modifier = Modifier.fillMaxWidth()) {
                    LunariumHaptics.tickSoftTap(view); onOpenArcana(card.arcanaIndex)
                }
            }
        } else {
            TarotSpreadBoard(
                reading.spreadKind, reading.cards, slotKeys, revealed = true, focusedSlot = focusedSlot,
                lang = lang, reducedMotion = reducedMotion,
                onSelectSlot = { slot -> LunariumHaptics.tickSoftTap(view); focusedSlot = slot },
            )
            TarotMatteCard {
                FlowRow(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Arrangement.spacedBy(4.dp)) {
                    Text(LunarTarotCopy.slotLabel(card.slotKey, lang), color = LunariumColors.AccentGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.align(Alignment.CenterVertically))
                    Box(Modifier.align(Alignment.CenterVertically)) {
                        TarotInfoBadge(if (card.isTurned) ui.turnedBadge else ui.uprightBadge, accent = card.isTurned)
                    }
                }
                Text("${meta.romanNumeral} · ${copy.title}", color = palette.primary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(copy.archetypeKeywords, color = palette.secondary, fontSize = 12.sp, fontStyle = FontStyle.Italic)
                HorizontalDivider(color = palette.divider)
                if (card.isTurned) Text(LunarTarotPractitionerCopy.reversedFocusTitle(lang), color = LunariumColors.AccentGold, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                Text(slotFacetText(card.slotKey, copy, card.isTurned), color = palette.primary, fontSize = 13.sp, lineHeight = 18.5.sp)
                TarotMattePill(openEncyclopediaLabel, selected = false, modifier = Modifier.fillMaxWidth()) {
                    LunariumHaptics.tickSoftTap(view); onOpenArcana(card.arcanaIndex)
                }
            }
            TarotMatteCard {
                Text(ui.spreadSynthesisTitle, color = LunariumColors.AccentGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text(synthesisText, color = palette.primary, fontSize = 13.5.sp, lineHeight = 19.sp)
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TarotMattePill(LunarTarotPractitionerCopy.shareShort(lang), selected = false, Modifier.weight(1f)) {
                LunariumHaptics.tickSoftTap(view); onShareSpread(reading, compactExportText)
            }
            TarotMattePill(LunarTarotPractitionerCopy.saveCardShort(lang), selected = false, Modifier.weight(1f)) {
                LunariumHaptics.tickSoftTap(view); onSaveSpreadPng(reading, compactExportText)
            }
        }

        TarotMatteCard {
            Text(ui.resonancePrompt, color = palette.muted, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TarotMattePill(LunarTarotPractitionerCopy.resonatedShort(lang), entry.resonance == TarotResonanceTag.RESONATED, Modifier.weight(1f)) {
                    LunariumHaptics.tickSoftTap(view); onUpdateResonance(entry.id, TarotResonanceTag.RESONATED, noteDraft.trim())
                }
                TarotMattePill(LunarTarotPractitionerCopy.shiftedShort(lang), entry.resonance == TarotResonanceTag.DIFFERENT, Modifier.weight(1f)) {
                    LunariumHaptics.tickSoftTap(view); onUpdateResonance(entry.id, TarotResonanceTag.DIFFERENT, noteDraft.trim())
                }
            }
            HorizontalDivider(color = palette.divider)
            Box(Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(10.dp)).background(palette.insetSurface).border(0.75.dp, palette.innerBorder, RoundedCornerShape(10.dp)).padding(horizontal = 10.dp, vertical = 8.dp)) {
                if (noteDraft.isEmpty()) Text(ui.resonanceNoteHint, color = palette.muted.copy(alpha = 0.72f), fontSize = 12.sp, fontStyle = FontStyle.Italic)
                BasicTextField(
                    value = noteDraft, onValueChange = { if (it.length <= LunarTarotMirrorStore.MAX_NOTE_LENGTH) noteDraft = it },
                    singleLine = false, maxLines = 4, textStyle = TextStyle(color = palette.primary, fontSize = 12.5.sp, lineHeight = 18.sp),
                    cursorBrush = SolidColor(LunariumColors.AccentGold), modifier = Modifier.fillMaxWidth(),
                )
            }
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Text("${noteDraft.length}/${LunarTarotMirrorStore.MAX_NOTE_LENGTH}", color = palette.muted, fontSize = 11.sp)
                if (noteDraft.trim() != entry.note.trim()) {
                    TarotMattePill(ui.resonanceSaveNote, selected = true) {
                        LunariumHaptics.tickSoftTap(view); onUpdateResonance(entry.id, entry.resonance, noteDraft.trim())
                    }
                }
            }
        }

        TarotMatteCard {
            TarotOutcomeSection(entry, lang, onUpdateOutcome, Modifier.bringIntoViewRequester(outcomeRequester), startEditing = focusOutcomeOnOpen)
        }

        if (onDeleteEntry != null) {
            if (!confirmDelete) {
                TarotMattePill(LunarTarotPractitionerCopy.deleteEntryAction(lang), selected = false, modifier = Modifier.fillMaxWidth()) {
                    LunariumHaptics.tickSoftTap(view); confirmDelete = true
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = CalmDeleteBg, shape = RoundedCornerShape(12.dp), border = BorderStroke(0.9.dp, CalmDeleteBorder),
                        modifier = Modifier.weight(1f).heightIn(min = 38.dp).clip(RoundedCornerShape(12.dp))
                            .clickable(role = Role.Button) { LunariumHaptics.tickSoftTap(view); onDeleteEntry(entry.id); onBack() },
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                            Text(LunarTarotPractitionerCopy.deleteEntryConfirm(lang), color = CalmDeleteText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, softWrap = true, maxLines = 2, overflow = TextOverflow.Clip)
                        }
                    }
                    TarotMattePill(LunarTarotPractitionerCopy.cancelAction(lang), selected = false, Modifier.weight(1f)) {
                        LunariumHaptics.tickSoftTap(view); confirmDelete = false
                    }
                }
            }
        }
    }
}
