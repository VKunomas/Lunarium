package app.lunarium.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.*
import app.lunarium.domain.copy.CopyDay
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunarTarotCopy
import app.lunarium.ui.i18n.TarotSanctuaryUiCopy
import app.lunarium.ui.i18n.formatCompactDateTime
import app.lunarium.ui.i18n.slotFacetText
import app.lunarium.ui.theme.LocalMyMoonTextPalette
import app.lunarium.ui.theme.LunariumColors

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
    onShareSpread: (TarotSpreadReading, String) -> Unit = { _, _ -> },
    onSaveSpreadPng: (TarotSpreadReading, String) -> Unit = { _, _ -> },
) {
    val palette = LocalMyMoonTextPalette.current
    val analytics = remember(entries, moonInfo) { LunarTarotEngine.computeSynodicAnalytics(entries, moonInfo) }
    var inspectedSpread by remember { mutableStateOf<TarotMirrorEntry?>(null) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val viewing = inspectedSpread
        if (viewing != null) {
            SavedSpreadViewer(
                viewing, lang, ui, voice, reducedMotion,
                personSeed = personSeed, localEpochDay = localEpochDay,
                onBack = { inspectedSpread = null },
                onOpenArcana = onOpenArcana,
                onShareSpread = onShareSpread,
                onSaveSpreadPng = onSaveSpreadPng,
            )
            return@Column
        }
        if (entries.isEmpty()) {
            TarotMatteCard {
                Text(ui.mirrorEmptyTitle, color = palette.primary, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
                Text(ui.mirrorEmptyBody, color = palette.muted, fontSize = 13.sp, lineHeight = 18.5.sp)
            }
            return@Column
        }
        SynodicAnalyticsCard(analytics, voice, lang, ui, onOpenArcana)
        entries.forEach { entry ->
            MirrorHistoryEntryCard(entry, lang, ui, onUpdateResonance, onOpenArcana) { inspectedSpread = it }
        }
    }
}

@Composable
private fun SavedSpreadViewer(
    entry: TarotMirrorEntry,
    lang: AppLanguage,
    ui: TarotSanctuaryUiCopy,
    voice: GuidanceVoice,
    reducedMotion: Boolean,
    personSeed: Long,
    localEpochDay: Int,
    onBack: () -> Unit,
    onOpenArcana: (Int) -> Unit,
    onShareSpread: (TarotSpreadReading, String) -> Unit,
    onSaveSpreadPng: (TarotSpreadReading, String) -> Unit,
) {
    val view = LocalView.current
    val palette = LocalMyMoonTextPalette.current
    val reading = remember(entry, voice) { LunarTarotEngine.reconstructSpreadReading(entry, voice) }
    val slotKeys = remember(reading.spreadKind, reading.lunarWave) { TarotDeckCatalog.slotKeysFor(reading.spreadKind, reading.lunarWave) }
    var focusedSlot by remember(entry.id) { mutableIntStateOf(0) }
    val card = reading.cards.getOrElse(focusedSlot) { reading.cards.first() }
    val copy = remember(card.arcanaIndex, lang) { LunarTarotCopy.arcana(card.arcanaIndex, lang) }
    val meta = TarotDeckCatalog.metaFor(card.arcanaIndex)
    val fallbackDirected = remember(reading, lang, entry.usedVariantIds, entry.dayYmd, personSeed, localEpochDay) {
        if (entry.usedVariantIds.isNotEmpty()) null
        else {
            val entryDay = CopyDay.civilEpochDay(entry.dayYmd) ?: localEpochDay
            LunarTarotCopy.spreadSynthesisDirected(
                reading = reading,
                lang = lang,
                personSeed = personSeed,
                localEpochDay = entryDay,
                position = 0L,
                recentIds = emptySet(),
            )
        }
    }
    val effectiveVariantIds = if (entry.usedVariantIds.isNotEmpty()) entry.usedVariantIds else fallbackDirected?.usedVariantIds.orEmpty()
    val synthesisText = remember(reading, lang, entry.usedVariantIds, fallbackDirected) {
        if (entry.usedVariantIds.isNotEmpty()) {
            LunarTarotCopy.spreadSynthesisReplay(
                reading = reading,
                lang = lang,
                voice = reading.voice,
                usedVariantIds = entry.usedVariantIds,
            )
        } else {
            fallbackDirected?.text.orEmpty()
        }
    }
    val compactExportText = remember(reading, lang, effectiveVariantIds) {
        if (reading.spreadKind == TarotSpreadKind.SMALL_CROSS) {
            LunarTarotCopy.compactCrossExportText(reading, lang, effectiveVariantIds, reading.question)
        } else {
            LunarTarotCopy.compactSpreadExportText(reading, lang, effectiveVariantIds, reading.question)
        }
    }

    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(palette.insetSurface)
                .border(0.85.dp, palette.innerBorder, RoundedCornerShape(12.dp))
                .clickable(role = Role.Button) { LunariumHaptics.tickSoftTap(view); onBack() }
                .padding(horizontal = 11.dp, vertical = 9.dp),
        ) {
            LunariumVectorArrow(direction = LunariumArrowDirection.Left, color = palette.secondary, sizeDp = 12.dp, strokeWidthDp = 1.5.dp)
            Text(ui.tabMirror, color = palette.secondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(
            "${formatCompactDateTime(entry.epochMillis, lang)} · ${LunarTarotCopy.lunarDayLabel(entry.lunarDay, lang)}",
            color = palette.muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
    Text(LunarTarotCopy.spreadMeta(entry.spreadKind, lang).title, color = palette.primary, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
    if (entry.question.isNotBlank()) {
        Text("«${entry.question}»", color = palette.secondary, fontSize = 13.sp, fontStyle = FontStyle.Italic, lineHeight = 18.sp)
    }
    TarotSpreadBoard(
        reading.spreadKind, reading.cards, slotKeys, revealed = true, focusedSlot = focusedSlot,
        lang = lang, reducedMotion = reducedMotion,
        onSelectSlot = { slot -> LunariumHaptics.tickSoftTap(view); focusedSlot = slot },
    )
    TarotMatteCard {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text(LunarTarotCopy.slotLabel(card.slotKey, lang), color = LunariumColors.AccentGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            TarotInfoBadge(if (card.isTurned) ui.turnedBadge else ui.uprightBadge, accent = card.isTurned)
        }
        Text("${meta.romanNumeral} · ${copy.title}", color = palette.primary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Text(copy.archetypeKeywords, color = palette.secondary, fontSize = 12.sp, fontStyle = FontStyle.Italic)
        HorizontalDivider(color = palette.divider)
        if (card.isTurned) Text(ui.turnedToggleTitle, color = LunariumColors.AccentGold, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
        Text(slotFacetText(card.slotKey, copy, card.isTurned), color = palette.primary, fontSize = 13.sp, lineHeight = 18.5.sp)
        TarotMattePill(ui.openInDailyHint, selected = false, modifier = Modifier.fillMaxWidth()) {
            LunariumHaptics.tickSoftTap(view); onOpenArcana(card.arcanaIndex)
        }
    }
    TarotMatteCard {
        Text(ui.spreadSynthesisTitle, color = LunariumColors.AccentGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Text(synthesisText, color = palette.primary, fontSize = 13.5.sp, lineHeight = 19.sp)
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TarotMattePill(
            label = ui.shareCardCta,
            selected = false,
            modifier = Modifier.weight(1f),
            onClick = { LunariumHaptics.tickSoftTap(view); onShareSpread(reading, compactExportText) },
        )
        TarotMattePill(
            label = ui.saveImageCta,
            selected = false,
            modifier = Modifier.weight(1f),
            onClick = { LunariumHaptics.tickSoftTap(view); onSaveSpreadPng(reading, compactExportText) },
        )
    }
    if (entry.note.isNotBlank()) {
        TarotMatteCard { Text(entry.note, color = palette.secondary, fontSize = 13.sp, fontStyle = FontStyle.Italic, lineHeight = 18.5.sp) }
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
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(ui.mirrorCycleTitle, color = LunariumColors.AccentGold, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text("${analytics.resonatedCount} ✓ · ${analytics.differentCount} ≠", color = palette.secondary, fontSize = 11.5.sp)
        }

        Text(LunarTarotCopy.synodicInsight(analytics, voice, lang), color = palette.primary, fontSize = 13.sp, lineHeight = 18.5.sp)

        if (analytics.topArcana.isNotEmpty()) {
            Text(ui.mirrorRecurringLabel, color = palette.muted, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                analytics.topArcana.forEach { (idx, count) ->
                    val meta = TarotDeckCatalog.metaFor(idx)
                    val copy = LunarTarotCopy.arcana(idx, lang)
                    Text(
                        text = "${meta.romanNumeral} ${copy.title} ×$count",
                        color = palette.primary,
                        fontSize = 11.5.sp,
                        modifier = Modifier.clip(RoundedCornerShape(999.dp))
                            .background(palette.badgeBg)
                            .border(0.7.dp, LunariumColors.AccentGold.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                            .clickable(role = Role.Button) { LunariumHaptics.tickSoftTap(view); onOpenArcana(idx) }
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }

        Text(ui.mirrorElementsLabel, color = palette.muted, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            TarotElement.entries.forEach { el ->
                val cnt = analytics.elementCounts[el] ?: 0
                val frac = (cnt.toFloat() / maxElCount.toFloat()).coerceIn(0f, 1f)
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(LunarTarotCopy.elementLabel(el, lang), color = palette.secondary, fontSize = 11.5.sp, modifier = Modifier.width(64.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Box(modifier = Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp)).background(palette.insetSurface)) {
                        if (frac > 0f) {
                            Box(modifier = Modifier.fillMaxWidth(frac).fillMaxHeight().background(LunariumColors.AccentGold.copy(alpha = 0.65f)))
                        }
                    }
                    Text("$cnt", color = palette.muted, fontSize = 11.sp, modifier = Modifier.width(20.dp))
                }
            }
        }

        val totalSplit = (analytics.waxingCount + analytics.waningCount).coerceAtLeast(1)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${ui.mirrorWaveLabel}:", color = palette.secondary, fontSize = 11.5.sp)
                LunariumVectorArrow(direction = LunariumArrowDirection.Up, color = palette.secondary, sizeDp = 11.dp, strokeWidthDp = 1.4.dp)
                Text("${analytics.waxingCount} /", color = palette.secondary, fontSize = 11.5.sp)
                LunariumVectorArrow(direction = LunariumArrowDirection.Down, color = palette.secondary, sizeDp = 11.dp, strokeWidthDp = 1.4.dp)
                Text("${analytics.waningCount}", color = palette.secondary, fontSize = 11.5.sp)
            }
            Text("${(analytics.waxingCount * 100 / totalSplit)}% / ${(analytics.waningCount * 100 / totalSplit)}%", color = palette.muted, fontSize = 11.sp)
        }

        if (analytics.stateTopArcana.isNotEmpty()) {
            Text(ui.mirrorStateLinkLabel, color = palette.muted, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                analytics.stateTopArcana.entries.take(3).forEach { (st, idx) ->
                    val meta = TarotDeckCatalog.metaFor(idx)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(palette.badgeBg)
                            .border(0.7.dp, palette.innerBorder, RoundedCornerShape(999.dp))
                            .padding(horizontal = 9.dp, vertical = 3.dp),
                    ) {
                        Text(LunarTarotCopy.calibrationStateShortLabel(st, lang), color = palette.badgeText, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                        LunariumVectorArrow(direction = LunariumArrowDirection.Right, color = palette.badgeText, sizeDp = 10.dp, strokeWidthDp = 1.4.dp)
                        Text(meta.romanNumeral, color = palette.badgeText, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun MirrorHistoryEntryCard(
    entry: TarotMirrorEntry,
    lang: AppLanguage,
    ui: TarotSanctuaryUiCopy,
    onUpdateResonance: (String, TarotResonanceTag, String) -> Unit,
    onOpenArcana: (Int) -> Unit,
    onOpenSpread: (TarotMirrorEntry) -> Unit,
) {
    val view = LocalView.current
    val palette = LocalMyMoonTextPalette.current
    var noteDraft by remember(entry.id, entry.note) { mutableStateOf(entry.note) }
    val spreadTitle = remember(entry.isDaily, entry.spreadKind, lang) {
        if (entry.isDaily) ui.feedCardTitle else LunarTarotCopy.spreadMeta(entry.spreadKind, lang).title
    }
    val cardsLine = remember(entry.cardIndices, entry.turnedFlags, lang) {
        entry.cardIndices.mapIndexed { i, idx ->
            val meta = TarotDeckCatalog.metaFor(idx)
            val copy = LunarTarotCopy.arcana(idx, lang)
            val turnedMark = if (entry.turnedFlags.getOrElse(i) { false }) " ↻" else ""
            "${meta.romanNumeral} ${copy.title}$turnedMark"
        }.joinToString(" · ")
    }

    TarotMatteCard {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(spreadTitle, color = LunariumColors.AccentGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(
                "${formatCompactDateTime(entry.epochMillis, lang)} · ${LunarTarotCopy.lunarDayLabel(entry.lunarDay, lang)}",
                color = palette.muted,
                fontSize = 11.sp,
            )
        }
        Text(
            text = cardsLine,
            color = palette.primary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.clickable(enabled = entry.cardIndices.isNotEmpty(), role = Role.Button) {
                LunariumHaptics.tickSoftTap(view)
                if (entry.isDaily) entry.cardIndices.firstOrNull()?.let(onOpenArcana)
                else onOpenSpread(entry)
            },
        )
        if (entry.question.isNotBlank()) {
            Text("«${entry.question}»", color = palette.secondary, fontSize = 12.sp, fontStyle = FontStyle.Italic, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        HorizontalDivider(color = palette.divider)
        Text(ui.resonancePrompt, color = palette.muted, fontSize = 11.5.sp)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TarotMattePill(ui.resonanceYes, entry.resonance == TarotResonanceTag.RESONATED, Modifier.weight(1f)) {
                LunariumHaptics.tickSoftTap(view); onUpdateResonance(entry.id, TarotResonanceTag.RESONATED, noteDraft)
            }
            TarotMattePill(ui.resonanceDifferent, entry.resonance == TarotResonanceTag.DIFFERENT, Modifier.weight(1f)) {
                LunariumHaptics.tickSoftTap(view); onUpdateResonance(entry.id, TarotResonanceTag.DIFFERENT, noteDraft)
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(palette.insetSurface).border(0.7.dp, palette.innerBorder, RoundedCornerShape(10.dp)).padding(horizontal = 10.dp, vertical = 8.dp)) {
                if (noteDraft.isEmpty()) Text(ui.resonanceNoteHint, color = palette.muted.copy(alpha = 0.72f), fontSize = 12.sp, fontStyle = FontStyle.Italic)
                BasicTextField(
                    value = noteDraft, onValueChange = { if (it.length <= 120) noteDraft = it }, singleLine = true,
                    textStyle = TextStyle(color = palette.primary, fontSize = 12.5.sp),
                    cursorBrush = SolidColor(LunariumColors.AccentGold), modifier = Modifier.fillMaxWidth(),
                )
            }
            if (noteDraft != entry.note) {
                TarotMattePill(ui.resonanceSaveNote, selected = true) {
                    LunariumHaptics.tickSoftTap(view); onUpdateResonance(entry.id, entry.resonance, noteDraft.trim())
                }
            }
        }
    }
}
