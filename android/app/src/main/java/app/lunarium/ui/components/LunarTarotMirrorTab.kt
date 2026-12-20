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
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunarTarotCopy
import app.lunarium.ui.i18n.TarotSanctuaryUiCopy
import app.lunarium.ui.i18n.formatCompactDateTime
import app.lunarium.ui.theme.LocalMyMoonTextPalette
import app.lunarium.ui.theme.LunariumColors

@Composable
internal fun LunarTarotMirrorTab(
    entries: List<TarotMirrorEntry>,
    moonInfo: MoonInfo,
    lang: AppLanguage,
    ui: TarotSanctuaryUiCopy,
    onUpdateResonance: (entryId: String, resonance: TarotResonanceTag, note: String) -> Unit,
    onOpenArcana: (Int) -> Unit,
) {
    val palette = LocalMyMoonTextPalette.current
    val analytics = remember(entries, moonInfo) { LunarTarotEngine.computeSynodicAnalytics(entries, moonInfo) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (entries.isEmpty()) {
            TarotMatteCard {
                Text(ui.mirrorEmptyTitle, color = palette.primary, fontSize = 15.5.sp, fontWeight = FontWeight.SemiBold)
                Text(ui.mirrorEmptyBody, color = palette.muted, fontSize = 13.sp, lineHeight = 18.5.sp)
            }
            return@Column
        }

        SynodicAnalyticsCard(analytics = analytics, lang = lang, ui = ui, onOpenArcana = onOpenArcana)

        entries.forEach { entry ->
            MirrorHistoryEntryCard(
                entry = entry,
                lang = lang,
                ui = ui,
                onUpdateResonance = onUpdateResonance,
                onOpenArcana = onOpenArcana,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SynodicAnalyticsCard(
    analytics: TarotSynodicAnalytics,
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

        Text(LunarTarotCopy.synodicInsight(analytics, lang), color = palette.primary, fontSize = 13.sp, lineHeight = 18.5.sp)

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
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("${ui.mirrorWaveLabel}: ↑ ${analytics.waxingCount} / ↓ ${analytics.waningCount}", color = palette.secondary, fontSize = 11.5.sp)
            Text("${(analytics.waxingCount * 100 / totalSplit)}% / ${(analytics.waningCount * 100 / totalSplit)}%", color = palette.muted, fontSize = 11.sp)
        }

        if (analytics.stateTopArcana.isNotEmpty()) {
            Text(ui.mirrorStateLinkLabel, color = palette.muted, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                analytics.stateTopArcana.entries.take(3).forEach { (st, idx) ->
                    val meta = TarotDeckCatalog.metaFor(idx)
                    TarotInfoBadge("${LunarTarotCopy.calibrationStateShortLabel(st, lang)} → ${meta.romanNumeral}")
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
                "${formatCompactDateTime(entry.epochMillis, lang)} · ${entry.lunarDay}",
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
                entry.cardIndices.firstOrNull()?.let(onOpenArcana)
            },
        )
        HorizontalDivider(color = palette.divider)
        Text(ui.resonancePrompt, color = palette.muted, fontSize = 11.5.sp)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TarotMattePill(
                label = ui.resonanceYes,
                selected = entry.resonance == TarotResonanceTag.RESONATED,
                modifier = Modifier.weight(1f),
                onClick = { LunariumHaptics.tickSoftTap(view); onUpdateResonance(entry.id, TarotResonanceTag.RESONATED, noteDraft) },
            )
            TarotMattePill(
                label = ui.resonanceDifferent,
                selected = entry.resonance == TarotResonanceTag.DIFFERENT,
                modifier = Modifier.weight(1f),
                onClick = { LunariumHaptics.tickSoftTap(view); onUpdateResonance(entry.id, TarotResonanceTag.DIFFERENT, noteDraft) },
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                    .background(palette.insetSurface)
                    .border(0.7.dp, palette.innerBorder, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
                if (noteDraft.isEmpty()) {
                    Text(ui.resonanceNoteHint, color = palette.muted.copy(alpha = 0.72f), fontSize = 12.sp, fontStyle = FontStyle.Italic)
                }
                BasicTextField(
                    value = noteDraft,
                    onValueChange = { if (it.length <= 120) noteDraft = it },
                    singleLine = true,
                    textStyle = TextStyle(color = palette.primary, fontSize = 12.5.sp),
                    cursorBrush = SolidColor(LunariumColors.AccentGold),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (noteDraft != entry.note) {
                TarotMattePill(
                    label = ui.resonanceSaveNote,
                    selected = true,
                    onClick = { LunariumHaptics.tickSoftTap(view); onUpdateResonance(entry.id, entry.resonance, noteDraft.trim()) },
                )
            }
        }
    }
}
