package app.lunarium.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.data.LunarTarotMirrorStore
import app.lunarium.domain.astronomy.TarotMirrorEntry
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunarTarotCopy
import app.lunarium.ui.i18n.LunarTarotPractitionerCopy
import app.lunarium.ui.i18n.formatCompactDateTime
import app.lunarium.ui.theme.LocalMyMoonTextPalette
import app.lunarium.ui.theme.LunariumColors

/**
 * Quiet offline 14-day retrospective invitation card (zero red badges, zero urgency styling).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TarotRetrospectiveBannerCard(
    candidate: TarotMirrorEntry,
    ageDays: Int,
    lang: AppLanguage,
    onOpenEntry: () -> Unit,
    onDismiss: () -> Unit,
) {
    val view = LocalView.current
    val palette = LocalMyMoonTextPalette.current
    val spreadTitle = remember(candidate.spreadKind, lang) { LunarTarotCopy.spreadMeta(candidate.spreadKind, lang).title }
    val dateLine = "${formatCompactDateTime(candidate.epochMillis, lang)} · ${LunarTarotCopy.lunarDayLabel(candidate.lunarDay, lang)}"

    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(palette.insetSurface)
            .border(0.85.dp, LunariumColors.AccentGold.copy(alpha = 0.34f), RoundedCornerShape(14.dp)).padding(13.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(4.dp)) {
            Text(
                LunarTarotPractitionerCopy.retrospectiveBannerTitle(lang),
                color = LunariumColors.AccentGold, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold,
                lineHeight = 16.sp, maxLines = 2, overflow = TextOverflow.Clip,
            )
            Text(dateLine, color = palette.muted, fontSize = 11.sp, lineHeight = 15.sp, maxLines = 2, overflow = TextOverflow.Clip)
        }
        Text(
            LunarTarotPractitionerCopy.retrospectiveBannerBody(spreadTitle, ageDays, lang),
            color = palette.primary, fontSize = 13.sp, lineHeight = 18.5.sp,
        )
        if (candidate.question.isNotBlank()) {
            Text(
                "«${candidate.question}»", color = palette.secondary, fontSize = 12.sp,
                fontStyle = FontStyle.Italic, lineHeight = 17.sp, maxLines = 2, overflow = TextOverflow.Clip,
            )
        }
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            TarotMattePill(LunarTarotPractitionerCopy.retrospectiveOpenAction(lang), selected = true, Modifier.weight(1f)) {
                LunariumHaptics.tickSoftTap(view); onOpenEntry()
            }
            TarotMattePill(LunarTarotPractitionerCopy.retrospectiveDismissAction(lang), selected = false, Modifier.weight(1f)) {
                LunariumHaptics.tickSoftTap(view); onDismiss()
            }
        }
    }
}

/**
 * Editable "Как развернулось на самом деле" / "How it actually unfolded" retrospective section.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TarotOutcomeSection(
    entry: TarotMirrorEntry,
    lang: AppLanguage,
    onUpdateOutcome: (entryId: String, outcomeNote: String) -> Unit,
    modifier: Modifier = Modifier,
    startEditing: Boolean = false,
) {
    val view = LocalView.current
    val palette = LocalMyMoonTextPalette.current
    var isEditing by remember(entry.id, entry.outcomeNote) {
        mutableStateOf(entry.outcomeNote.isBlank())
    }
    LaunchedEffect(entry.id, startEditing) {
        if (startEditing) isEditing = true
    }
    var outcomeDraft by remember(entry.id, entry.outcomeNote) { mutableStateOf(entry.outcomeNote) }
    val trimmedDraft = outcomeDraft.trim()
    val hasChanged = trimmedDraft != entry.outcomeNote.trim()

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(4.dp)) {
            Text(
                LunarTarotPractitionerCopy.outcomeFieldTitle(lang),
                color = LunariumColors.AccentGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                lineHeight = 16.sp, maxLines = 2, overflow = TextOverflow.Clip, modifier = Modifier.align(Alignment.CenterVertically),
            )
            if (entry.outcomeNote.isNotBlank() && !isEditing) {
                Box(Modifier.align(Alignment.CenterVertically)) {
                    TarotInfoBadge(LunarTarotPractitionerCopy.outcomeSavedLabel(lang), accent = true)
                }
            }
        }

        if (entry.outcomeNote.isNotBlank() && !isEditing) {
            entry.outcomeEpochMillis?.let { ts ->
                Text(formatCompactDateTime(ts, lang), color = palette.muted, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Clip)
            }
            Text(entry.outcomeNote, color = palette.primary, fontSize = 13.sp, lineHeight = 18.5.sp)
            TarotMattePill(LunarTarotPractitionerCopy.outcomeEditAction(lang), selected = false) {
                LunariumHaptics.tickSoftTap(view); outcomeDraft = entry.outcomeNote; isEditing = true
            }
        } else {
            Box(
                Modifier.fillMaxWidth().heightIn(min = 58.dp).clip(RoundedCornerShape(10.dp))
                    .background(palette.insetSurface).border(0.75.dp, palette.innerBorder, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
                if (outcomeDraft.isEmpty()) {
                    Text(
                        LunarTarotPractitionerCopy.outcomePlaceholder(lang),
                        color = palette.muted.copy(alpha = 0.72f), fontSize = 12.sp, fontStyle = FontStyle.Italic, lineHeight = 17.sp,
                    )
                }
                BasicTextField(
                    value = outcomeDraft,
                    onValueChange = { if (it.length <= LunarTarotMirrorStore.MAX_OUTCOME_NOTE_LENGTH) outcomeDraft = it },
                    singleLine = false, maxLines = 4,
                    textStyle = TextStyle(color = palette.primary, fontSize = 12.5.sp, lineHeight = 18.sp),
                    cursorBrush = SolidColor(LunariumColors.AccentGold), modifier = Modifier.fillMaxWidth(),
                )
            }
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Text("${outcomeDraft.length}/${LunarTarotMirrorStore.MAX_OUTCOME_NOTE_LENGTH}", color = palette.muted, fontSize = 11.sp)
                if (hasChanged) {
                    TarotMattePill(LunarTarotPractitionerCopy.outcomeSaveAction(lang), selected = true) {
                        LunariumHaptics.tickSoftTap(view); onUpdateOutcome(entry.id, trimmedDraft); isEditing = false
                    }
                }
            }
        }
    }
}

/**
 * Wraps the spread title, optional physical-deck badge, and timestamp with clean D-13 FlowRow wrapping.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MirrorEntryHeaderRow(spreadTitle: String, entry: TarotMirrorEntry, lang: AppLanguage) {
    val palette = LocalMyMoonTextPalette.current
    val dateLine = "${formatCompactDateTime(entry.epochMillis, lang)} · ${LunarTarotCopy.lunarDayLabel(entry.lunarDay, lang)}"
    FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Arrangement.spacedBy(4.dp)) {
        Text(
            spreadTitle, color = LunariumColors.AccentGold, fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold, lineHeight = 16.sp, maxLines = 2, overflow = TextOverflow.Clip,
            modifier = Modifier.align(Alignment.CenterVertically),
        )
        if (entry.isPhysicalDeck) {
            Box(Modifier.align(Alignment.CenterVertically)) {
                TarotInfoBadge(LunarTarotPractitionerCopy.physicalDeckBadge(lang), accent = true)
            }
        }
        Text(dateLine, color = palette.muted, fontSize = 11.sp, lineHeight = 15.sp, maxLines = 2, overflow = TextOverflow.Clip, modifier = Modifier.align(Alignment.CenterVertically))
    }
}
