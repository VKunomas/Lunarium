package app.lunarium.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.TarotDeckCatalog
import app.lunarium.domain.astronomy.TarotSpreadKind
import app.lunarium.domain.astronomy.TarotSpreadReading
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunarTarotCopy
import app.lunarium.ui.i18n.LunarTarotPractitionerCopy
import app.lunarium.ui.i18n.TarotSanctuaryUiCopy
import app.lunarium.ui.i18n.slotFacetText
import app.lunarium.ui.theme.LocalMyMoonTextPalette
import app.lunarium.ui.theme.LunariumColors

private const val MAX_QUICK_NOTE_LENGTH = 160

/**
 * Step 2 reading view for Lunar Tarot Spreads: compact summary bar, framed altar table,
 * Focused Slot Card FIRST, Synthesis SECOND, optional save-time note, and 2x2 CTAs.
 */
@Composable
internal fun LunarTarotSpreadReadingPanel(
    reading: TarotSpreadReading,
    slotKeys: List<String>,
    focusedSlot: Int,
    synthesisText: String,
    usedVariantIds: List<String>,
    isSaved: Boolean,
    lang: AppLanguage,
    ui: TarotSanctuaryUiCopy,
    hapticsEnabled: Boolean,
    reducedMotion: Boolean,
    onSelectSlot: (Int) -> Unit,
    onFlipCard: (Int) -> Unit,
    onResetOrEdit: () -> Unit,
    onSave: (String) -> Unit,
    onOpenInMirror: (() -> Unit)?,
    onShare: (String) -> Unit,
    onSavePng: (String) -> Unit,
) {
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val palette = LocalMyMoonTextPalette.current
    val spreadMeta = remember(reading.spreadKind, lang) { LunarTarotCopy.spreadMeta(reading.spreadKind, lang) }
    var noteText by remember(reading.id) { mutableStateOf("") }
    val compactExport = remember(reading, lang, usedVariantIds) {
        if (reading.spreadKind == TarotSpreadKind.SMALL_CROSS) {
            LunarTarotCopy.compactCrossExportText(reading, lang, usedVariantIds, reading.question)
        } else {
            LunarTarotCopy.compactSpreadExportText(reading, lang, usedVariantIds, reading.question)
        }
    }
    val secondaryActionLabel = if (reading.isPhysicalDeck) {
        LunarTarotPractitionerCopy.editPhysicalCardsAction(lang)
    } else {
        LunarTarotPractitionerCopy.redrawAction(lang)
    }

    val focusedCard = reading.cards.getOrElse(focusedSlot) { reading.cards.first() }
    val focusedCopy = remember(focusedCard.arcanaIndex, lang) { LunarTarotCopy.arcana(focusedCard.arcanaIndex, lang) }
    val focusedMeta = TarotDeckCatalog.metaFor(focusedCard.arcanaIndex)

    // Frameless compact Step 2 header
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.clickable(role = Role.Button) {
                    LunariumHaptics.tickSoftTap(view); onResetOrEdit()
                }.padding(vertical = 4.dp),
            ) {
                LunariumVectorArrow(LunariumArrowDirection.Left, LunariumColors.AccentGold, sizeDp = 13.dp, strokeWidthDp = 1.7.dp)
                Text(
                    text = if (reading.isPhysicalDeck) secondaryActionLabel else if (lang == AppLanguage.RU) "К раскладам" else "Spreads",
                    color = LunariumColors.AccentGold, fontSize = 12.5.sp, lineHeight = 15.sp, fontWeight = FontWeight.Medium,
                    maxLines = 2, overflow = TextOverflow.Clip,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(spreadMeta.title, color = palette.muted, fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Clip)
                if (reading.isPhysicalDeck) TarotInfoBadge(LunarTarotPractitionerCopy.physicalDeckBadge(lang))
            }
        }
        if (reading.question.isNotBlank()) {
            val quoted = if (lang == AppLanguage.RU) "«${reading.question}»" else "\"${reading.question}\""
            Text(quoted, color = palette.secondary, fontSize = 12.sp, lineHeight = 16.sp, fontStyle = FontStyle.Italic, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
    }

    if (reading.spreadKind == TarotSpreadKind.MOMENT_PULSE) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(Modifier.width(236.dp)) {
                Surface(
                    color = palette.elevatedCardSurface, shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, LunariumColors.AccentGold.copy(alpha = 0.58f)),
                    modifier = Modifier.align(Alignment.Center).width(192.dp).aspectRatio(2f / 3f),
                ) {
                    LunarTarotArcanaArt(focusedCard.arcanaIndex, focusedMeta.romanNumeral, Modifier.fillMaxSize(), isTurned = focusedCard.isTurned, compact = false, reducedMotion = reducedMotion)
                }
                TarotFlip180CircleButton(
                    isTurned = focusedCard.isTurned, lang = lang, reducedMotion = reducedMotion, cardTitle = focusedCopy.title,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = 2.dp, bottom = 12.dp),
                ) {
                    if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onFlipCard(focusedCard.slotIndex)
                }
            }
        }
    } else {
        TarotSpreadBoard(
            spreadKind = reading.spreadKind, cards = reading.cards, slotKeys = slotKeys,
            revealed = true, focusedSlot = focusedSlot, lang = lang, reducedMotion = reducedMotion,
            hapticsEnabled = hapticsEnabled, onSelectSlot = { slot -> LunariumHaptics.tickSoftTap(view); onSelectSlot(slot) },
            onFlipCard = onFlipCard,
        )
    }

    // FIXED READING ORDER: Focused Slot Card FIRST
    TarotMatteCard {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text(
                text = "${focusedCard.slotIndex + 1} · ${LunarTarotCopy.slotLabel(focusedCard.slotKey, lang)}",
                color = LunariumColors.AccentGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f).padding(end = 8.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                TarotInfoBadge(if (focusedCard.isTurned) ui.turnedBadge else ui.uprightBadge, accent = focusedCard.isTurned)
                if (reading.spreadKind != TarotSpreadKind.MOMENT_PULSE) {
                    TarotFlip180CircleButton(isTurned = focusedCard.isTurned, lang = lang, reducedMotion = reducedMotion, cardTitle = focusedCopy.title) {
                        if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onFlipCard(focusedCard.slotIndex)
                    }
                }
            }
        }
        Text("${focusedMeta.romanNumeral} · ${focusedCopy.title}", color = palette.primary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Text(focusedCopy.archetypeKeywords, color = palette.secondary, fontSize = 12.sp, fontStyle = FontStyle.Italic)
        HorizontalDivider(color = palette.divider)
        if (focusedCard.isTurned) {
            Text(LunarTarotPractitionerCopy.reversedFocusTitle(lang), color = LunariumColors.AccentGold, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
        }
        Text(slotFacetText(focusedCard.slotKey, focusedCopy, focusedCard.isTurned), color = palette.primary, fontSize = 13.sp, lineHeight = 18.5.sp)
        Text(focusedCopy.reflectionQuestion, color = palette.secondary, fontSize = 12.5.sp, fontStyle = FontStyle.Italic)
    }

    // Synthesis SECOND
    TarotMatteCard {
        Text(ui.spreadSynthesisTitle, color = LunariumColors.AccentGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Text(synthesisText, color = palette.primary, fontSize = 13.5.sp, lineHeight = 19.sp)
    }

    // Optional inline note right above Save CTA when not yet saved
    if (!isSaved) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(LunarTarotPractitionerCopy.quickNoteTitle(lang), color = palette.secondary, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
            Box(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(11.dp))
                    .background(palette.insetSurface).border(0.75.dp, palette.innerBorder, RoundedCornerShape(11.dp))
                    .padding(horizontal = 11.dp, vertical = 9.dp),
            ) {
                if (noteText.isEmpty()) {
                    Text(LunarTarotPractitionerCopy.quickNotePlaceholder(lang), color = palette.muted.copy(alpha = 0.72f), fontSize = 12.sp, fontStyle = FontStyle.Italic, maxLines = 2)
                }
                BasicTextField(
                    value = noteText, onValueChange = { if (it.length <= MAX_QUICK_NOTE_LENGTH) noteText = it },
                    singleLine = false, maxLines = 3, textStyle = TextStyle(color = palette.primary, fontSize = 12.5.sp),
                    cursorBrush = SolidColor(LunariumColors.AccentGold), modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    // Disambiguated 2x2 CTAs
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TarotMattePill(
                label = if (isSaved) LunarTarotPractitionerCopy.openInMirrorAction(lang) else LunarTarotPractitionerCopy.saveToMirrorShort(lang),
                selected = isSaved, modifier = Modifier.weight(1f),
            ) {
                LunariumHaptics.tickSoftTap(view)
                if (isSaved && onOpenInMirror != null) onOpenInMirror()
                else onSave(noteText.trim().take(MAX_QUICK_NOTE_LENGTH))
            }
            TarotMattePill(secondaryActionLabel, selected = false, Modifier.weight(1f)) {
                LunariumHaptics.tickSoftTap(view); onResetOrEdit()
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TarotMattePill(LunarTarotPractitionerCopy.shareShort(lang), selected = false, Modifier.weight(1f)) {
                LunariumHaptics.tickSoftTap(view); onShare(compactExport)
            }
            TarotMattePill(LunarTarotPractitionerCopy.saveCardShort(lang), selected = false, Modifier.weight(1f)) {
                LunariumHaptics.tickSoftTap(view); onSavePng(compactExport)
            }
        }
    }
}
