package app.lunarium.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.*
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunarTarotCopy
import app.lunarium.ui.i18n.LunarTarotPractitionerCopy
import app.lunarium.ui.i18n.TarotSanctuaryUiCopy
import app.lunarium.ui.theme.LocalMyMoonTextPalette
import app.lunarium.ui.theme.LunariumColors

private enum class MirrorFilter { ALL, SPREADS, DAILY }

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LunarTarotMirrorTab(
    entries: List<TarotMirrorEntry>,
    moonInfo: MoonInfo,
    lang: AppLanguage,
    ui: TarotSanctuaryUiCopy,
    voice: GuidanceVoice,
    gender: ProfileGender,
    reducedMotion: Boolean = false,
    personSeed: Long = 0L,
    localEpochDay: Int = 0,
    onUpdateResonance: (entryId: String, resonance: TarotResonanceTag, note: String) -> Unit,
    onOpenArcana: (Int) -> Unit,
    onUpdateOutcome: (entryId: String, outcomeNote: String) -> Unit = { _, _ -> },
    onDismissOutcome: (entryId: String) -> Unit = {},
    onShareSpread: (TarotSpreadReading, String) -> Unit = { _, _ -> },
    onSaveSpreadPng: (TarotSpreadReading, String) -> Unit = { _, _ -> },
    requestedEntryId: String? = null,
    onConsumeRequestedEntry: () -> Unit = {},
    onDeleteEntry: ((String) -> Unit)? = null,
) {
    val view = LocalView.current
    val palette = LocalMyMoonTextPalette.current
    val nowMillis = remember(entries) { System.currentTimeMillis() }
    val analytics = remember(entries, moonInfo) { LunarTarotEngine.computeSynodicAnalytics(entries, moonInfo) }
    val retroCandidate = remember(entries, nowMillis) { TarotRetrospectivePolicy.selectPromptCandidate(entries, nowMillis) }
    var inspectedEntryId by remember { mutableStateOf<String?>(null) }
    var focusOutcomeInViewer by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf(MirrorFilter.ALL) }
    LaunchedEffect(requestedEntryId, entries) {
        if (requestedEntryId == null) return@LaunchedEffect
        val target = entries.firstOrNull { it.id == requestedEntryId }
        if (target != null) { inspectedEntryId = target.id; focusOutcomeInViewer = false; onConsumeRequestedEntry() }
        else if (entries.isNotEmpty()) onConsumeRequestedEntry()
    }
    val viewing = inspectedEntryId?.let { id -> entries.firstOrNull { it.id == id } }
    if (viewing != null) {
        LunarTarotSavedViewer(
            entry = viewing, lang = lang, ui = ui, voice = voice, reducedMotion = reducedMotion,
            personSeed = personSeed, localEpochDay = localEpochDay, focusOutcomeOnOpen = focusOutcomeInViewer,
            onBack = { inspectedEntryId = null; focusOutcomeInViewer = false },
            onOpenArcana = onOpenArcana, onUpdateResonance = onUpdateResonance,
            onUpdateOutcome = { id, note -> if (id == inspectedEntryId) focusOutcomeInViewer = false; onUpdateOutcome(id, note) },
            onShareSpread = onShareSpread, onSaveSpreadPng = onSaveSpreadPng, onDeleteEntry = onDeleteEntry,
        )
        return
    }
    val filteredEntries = remember(entries, filter) {
        when (filter) {
            MirrorFilter.ALL -> entries
            MirrorFilter.SPREADS -> entries.filter { !it.isDaily }
            MirrorFilter.DAILY -> entries.filter { it.isDaily }
        }
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 56.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (entries.isEmpty()) {
            item(key = "empty") {
                TarotMatteCard {
                    Text(ui.mirrorEmptyTitle, color = palette.primary, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
                    Text(ui.mirrorEmptyBody, color = palette.muted, fontSize = 13.sp, lineHeight = 18.5.sp)
                }
            }
            return@LazyColumn
        }
        if (retroCandidate != null) {
            item(key = "retro") {
                TarotRetrospectiveBannerCard(
                    retroCandidate, TarotRetrospectivePolicy.ageDays(retroCandidate, nowMillis), lang,
                    onOpenEntry = { focusOutcomeInViewer = true; inspectedEntryId = retroCandidate.id },
                    onDismiss = { onDismissOutcome(retroCandidate.id) },
                )
            }
        }
        item(key = "analytics") { SynodicAnalyticsCard(analytics, voice, lang, ui, onOpenArcana) }
        item(key = "filters") {
            FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp), Arrangement.spacedBy(6.dp)) {
                TarotMattePill(LunarTarotPractitionerCopy.filterAllLabel(entries.size, lang), filter == MirrorFilter.ALL) { LunariumHaptics.tickSoftTap(view); filter = MirrorFilter.ALL }
                TarotMattePill(LunarTarotPractitionerCopy.filterSpreadsLabel(lang), filter == MirrorFilter.SPREADS) { LunariumHaptics.tickSoftTap(view); filter = MirrorFilter.SPREADS }
                TarotMattePill(LunarTarotPractitionerCopy.filterDailyLabel(lang), filter == MirrorFilter.DAILY) { LunariumHaptics.tickSoftTap(view); filter = MirrorFilter.DAILY }
            }
        }
        items(filteredEntries, key = { it.id }) { entry ->
            MirrorHistoryEntryCard(entry, lang, ui) { focusOutcomeInViewer = false; inspectedEntryId = it.id }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SynodicAnalyticsCard(
    analytics: TarotSynodicAnalytics,
    voice: GuidanceVoice,
    lang: AppLanguage,
    ui: TarotSanctuaryUiCopy,
    onOpenArcana: (Int) -> Unit,
) {
    val view = LocalView.current
    val palette = LocalMyMoonTextPalette.current
    val maxElCount = (analytics.elementCounts.values.maxOrNull() ?: 1).coerceAtLeast(1)
    TarotMatteCard {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text(ui.mirrorCycleTitle, color = LunariumColors.AccentGold, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text("${analytics.resonatedCount} ✓ · ${analytics.differentCount} ≠", color = palette.secondary, fontSize = 11.5.sp)
        }
        Text(LunarTarotCopy.synodicInsight(analytics, voice, lang), color = palette.primary, fontSize = 13.sp, lineHeight = 18.5.sp)
        if (analytics.topArcana.isNotEmpty()) {
            Text(ui.mirrorRecurringLabel, color = palette.muted, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                analytics.topArcana.forEach { (idx, count) ->
                    val meta = TarotDeckCatalog.metaFor(idx); val copy = LunarTarotCopy.arcana(idx, lang)
                    Text(
                        "${meta.romanNumeral} ${copy.title} ×$count", color = palette.primary, fontSize = 11.5.sp,
                        modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(palette.badgeBg).border(0.7.dp, LunariumColors.AccentGold.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                            .clickable(role = Role.Button) { LunariumHaptics.tickSoftTap(view); onOpenArcana(idx) }.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }
        Text(ui.mirrorElementsLabel, color = palette.muted, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            TarotElement.entries.forEach { el ->
                val cnt = analytics.elementCounts[el] ?: 0
                val frac = (cnt.toFloat() / maxElCount.toFloat()).coerceIn(0f, 1f)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(LunarTarotCopy.elementLabel(el, lang), color = palette.secondary, fontSize = 11.5.sp, lineHeight = 14.sp, modifier = Modifier.widthIn(min = 76.dp, max = 104.dp), softWrap = true, maxLines = 2, overflow = TextOverflow.Clip)
                    Box(Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp)).background(palette.insetSurface)) {
                        if (frac > 0f) Box(Modifier.fillMaxWidth(frac).fillMaxHeight().background(LunariumColors.AccentGold.copy(alpha = 0.65f)))
                    }
                    Text("$cnt", color = palette.muted, fontSize = 11.sp, textAlign = TextAlign.End, modifier = Modifier.widthIn(min = 24.dp))
                }
            }
        }
        val totalSplit = (analytics.waxingCount + analytics.waningCount).coerceAtLeast(1)
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${ui.mirrorWaveLabel}:", color = palette.secondary, fontSize = 11.5.sp)
                LunariumVectorArrow(LunariumArrowDirection.Up, palette.secondary, sizeDp = 11.dp, strokeWidthDp = 1.4.dp)
                Text("${analytics.waxingCount} /", color = palette.secondary, fontSize = 11.5.sp)
                LunariumVectorArrow(LunariumArrowDirection.Down, palette.secondary, sizeDp = 11.dp, strokeWidthDp = 1.4.dp)
                Text("${analytics.waningCount}", color = palette.secondary, fontSize = 11.5.sp)
            }
            Text("${(analytics.waxingCount * 100 / totalSplit)}% / ${(analytics.waningCount * 100 / totalSplit)}%", color = palette.muted, fontSize = 11.sp)
        }
        if (analytics.stateTopArcana.isNotEmpty()) {
            Text(ui.mirrorStateLinkLabel, color = palette.muted, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                analytics.stateTopArcana.entries.take(3).forEach { (st, idx) ->
                    val meta = TarotDeckCatalog.metaFor(idx)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(palette.badgeBg).border(0.7.dp, palette.innerBorder, RoundedCornerShape(999.dp)).padding(horizontal = 9.dp, vertical = 3.dp)) {
                        Text(LunarTarotCopy.calibrationStateShortLabel(st, lang), color = palette.badgeText, fontSize = 11.sp, fontWeight = FontWeight.Medium, softWrap = true, maxLines = 2, overflow = TextOverflow.Clip)
                        LunariumVectorArrow(LunariumArrowDirection.Right, palette.badgeText, sizeDp = 10.dp, strokeWidthDp = 1.4.dp)
                        Text(meta.romanNumeral, color = palette.badgeText, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Clip)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MirrorHistoryEntryCard(entry: TarotMirrorEntry, lang: AppLanguage, ui: TarotSanctuaryUiCopy, onOpen: (TarotMirrorEntry) -> Unit) {
    val view = LocalView.current
    val palette = LocalMyMoonTextPalette.current
    val spreadTitle = remember(entry.isDaily, entry.spreadKind, lang) {
        if (entry.isDaily) ui.feedCardTitle else LunarTarotCopy.spreadMeta(entry.spreadKind, lang).title
    }
    val cardsLine = remember(entry.cardIndices, entry.turnedFlags, lang) {
        entry.cardIndices.mapIndexed { i, idx ->
            val mark = if (entry.turnedFlags.getOrElse(i) { false }) " ↓" else ""
            "${TarotDeckCatalog.metaFor(idx).romanNumeral} ${LunarTarotCopy.arcana(idx, lang).title}$mark"
        }.joinToString(" · ")
    }
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(palette.cardSurface).border(0.75.dp, palette.outerCardBorder, RoundedCornerShape(14.dp))
            .clickable(role = Role.Button) { LunariumHaptics.tickSoftTap(view); onOpen(entry) }.padding(13.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        MirrorEntryHeaderRow(spreadTitle, entry, lang)
        Text(cardsLine, color = palette.primary, fontSize = 14.sp, fontWeight = FontWeight.Medium, lineHeight = 19.sp)
        if (entry.question.isNotBlank()) Text("«${entry.question}»", color = palette.secondary, fontSize = 12.sp, fontStyle = FontStyle.Italic, lineHeight = 17.sp, maxLines = 2, overflow = TextOverflow.Clip)
        if (entry.note.isNotBlank()) Text(entry.note, color = palette.muted, fontSize = 12.sp, lineHeight = 16.5.sp, maxLines = 2, overflow = TextOverflow.Clip)
        if (entry.resonance != TarotResonanceTag.NONE || entry.outcomeNote.isNotBlank()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (entry.resonance == TarotResonanceTag.RESONATED) TarotInfoBadge(LunarTarotPractitionerCopy.resonatedShort(lang), accent = true)
                if (entry.resonance == TarotResonanceTag.DIFFERENT) TarotInfoBadge(LunarTarotPractitionerCopy.shiftedShort(lang))
                if (entry.outcomeNote.isNotBlank()) TarotInfoBadge(LunarTarotPractitionerCopy.outcomeSavedLabel(lang), accent = true)
            }
        }
    }
}
