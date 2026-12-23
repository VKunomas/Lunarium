package app.lunarium.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import app.lunarium.domain.astronomy.TarotDeckCatalog
import app.lunarium.domain.astronomy.TarotMirrorEntry
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunarTarotCopy
import app.lunarium.ui.i18n.LunarTarotPractitionerCopy
import app.lunarium.ui.i18n.TarotSanctuaryUiCopy
import app.lunarium.ui.theme.LocalMyMoonTextPalette
import app.lunarium.ui.theme.LunariumColors

private data class ArcanaMirrorFootprint(val total: Int, val upright: Int, val reversed: Int, val lastYmd: String?)

/**
 * Timeless Major Arcana encyclopedia modal with true 2:3 portrait art, upright + reversed
 * meanings, always-visible RWS symbolism, life domains, and offline personal Mirror footprint.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LunarTarotArcanaDetailSheet(
    arcanaIndex: Int,
    mirrorEntries: List<TarotMirrorEntry>,
    lang: AppLanguage,
    ui: TarotSanctuaryUiCopy,
    reducedMotion: Boolean = false,
    onDismiss: () -> Unit,
) {
    val view = LocalView.current
    val palette = LocalMyMoonTextPalette.current
    val idx = arcanaIndex.mod(TarotDeckCatalog.MAJOR_ARCANA_COUNT)
    val meta = remember(idx) { TarotDeckCatalog.metaFor(idx) }
    val profile = remember(idx, lang) { LunarTarotCopy.arcana(idx, lang) }
    val footprint = remember(mirrorEntries, idx) { computeArcanaFootprint(mirrorEntries, idx) }

    LunariumDimmerDialog(onDismiss = onDismiss, scrimAlpha = 0.72f) { requestDismiss ->
        Surface(
            color = palette.elevatedCardSurface,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, LunariumColors.AccentGold.copy(alpha = 0.34f)),
            modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp).systemBarsPadding().imePadding().padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 48.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(palette.badgeBg)
                            .border(0.75.dp, LunariumColors.AccentGold.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                            .clickable(role = Role.Button) { LunariumHaptics.tickSoftTap(view); requestDismiss() }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    ) {
                        LunariumVectorArrow(
                            direction = LunariumArrowDirection.Left,
                            color = LunariumColors.AccentGold,
                            sizeDp = 13.dp,
                            strokeWidthDp = 1.7.dp,
                        )
                        Text(
                            text = LunarTarotPractitionerCopy.backToDeckAction(lang).removePrefix("← "),
                            color = LunariumColors.AccentGold, fontSize = 12.5.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium,
                            softWrap = true, maxLines = 2, overflow = TextOverflow.Clip,
                        )
                    }
                    LunariumGoldCloseButton(
                        onClick = requestDismiss,
                        contentDescription = ui.closeContentDesc,
                        fillColor = palette.insetSurface,
                        borderColor = LunariumNavTokens.GoldBorder,
                    )
                }

                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = palette.elevatedCardSurface, shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, LunariumColors.AccentGold.copy(alpha = 0.55f)),
                        modifier = Modifier.width(192.dp).aspectRatio(2f / 3f),
                    ) {
                        LunarTarotArcanaArt(idx, meta.romanNumeral, Modifier.fillMaxSize(), compact = false, reducedMotion = reducedMotion)
                    }
                    Text("${meta.romanNumeral} · ${profile.title}", color = palette.primary, fontSize = 20.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, softWrap = true, overflow = TextOverflow.Clip)
                    Text(profile.archetypeKeywords, color = palette.secondary, fontSize = 13.sp, lineHeight = 17.sp, fontStyle = FontStyle.Italic, textAlign = TextAlign.Center, softWrap = true, overflow = TextOverflow.Clip)
                    FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), Arrangement.spacedBy(6.dp)) {
                        TarotInfoBadge(LunarTarotCopy.elementLabel(meta.element, lang))
                        TarotInfoBadge(profile.planetaryLabel)
                        TarotInfoBadge(LunarTarotCopy.lunarWaveLabel(meta.lunarAffinity, lang), accent = true)
                    }
                }

                TarotMatteCard {
                    DetailSectionBlock(LunarTarotPractitionerCopy.uprightMeaningTitle(lang), profile.directResource, accent = true)
                    HorizontalDivider(color = palette.divider)
                    DetailSectionBlock(LunarTarotPractitionerCopy.reversedFocusTitle(lang), profile.turnedAspectHint, accent = true)
                    HorizontalDivider(color = palette.divider)
                    DetailSectionBlock(ui.sectionShadow, profile.shadowTrap, accent = false)
                    HorizontalDivider(color = palette.divider)
                    DetailSectionBlock(LunarTarotPractitionerCopy.symbolismRwsTitle(lang), profile.classicalSymbolism, accent = true)
                    HorizontalDivider(color = palette.divider)
                    Text(ui.sectionQuestion, color = LunariumColors.AccentGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, overflow = TextOverflow.Clip)
                    Text(profile.reflectionQuestion, color = palette.primary, fontSize = 13.5.sp, lineHeight = 19.sp, fontStyle = FontStyle.Italic, softWrap = true, overflow = TextOverflow.Clip)
                }

                TarotMatteCard {
                    Text(ui.sectionDomains, color = palette.primary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, overflow = TextOverflow.Clip)
                    DetailDomainRow(ui.domainRelationships, profile.relationships)
                    DetailDomainRow(ui.domainWork, profile.workAndDecisions)
                    DetailDomainRow(ui.domainInner, profile.innerGuidance)
                }

                TarotMatteCard {
                    Text(LunarTarotPractitionerCopy.mirrorFootprintTitle(lang), color = LunariumColors.AccentGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, overflow = TextOverflow.Clip)
                    val footprintText = if (footprint.total > 0) {
                        LunarTarotPractitionerCopy.mirrorFootprintSummary(footprint.total, footprint.upright, footprint.reversed, footprint.lastYmd, lang)
                    } else LunarTarotPractitionerCopy.mirrorFootprintEmpty(lang)
                    Text(footprintText, color = if (footprint.total > 0) palette.primary else palette.muted, fontSize = 13.sp, lineHeight = 18.5.sp, softWrap = true, overflow = TextOverflow.Clip)
                }
            }
        }
    }
}

@Composable
private fun DetailSectionBlock(title: String, body: String, accent: Boolean) {
    val palette = LocalMyMoonTextPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(title, color = if (accent) LunariumColors.AccentGold else palette.muted, fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold, softWrap = true, overflow = TextOverflow.Clip)
        Text(body, color = if (accent) palette.primary else palette.secondary, fontSize = 13.sp, lineHeight = 18.5.sp, softWrap = true, overflow = TextOverflow.Clip)
    }
}

@Composable
private fun DetailDomainRow(title: String, body: String) {
    val palette = LocalMyMoonTextPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, color = palette.secondary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, overflow = TextOverflow.Clip)
        Text(body, color = palette.primary.copy(alpha = 0.90f), fontSize = 13.sp, lineHeight = 18.sp, softWrap = true, overflow = TextOverflow.Clip)
    }
}

private fun computeArcanaFootprint(entries: List<TarotMirrorEntry>, targetIdx: Int): ArcanaMirrorFootprint {
    var total = 0
    var upright = 0
    var reversed = 0
    var lastEpoch = Long.MIN_VALUE
    var lastYmd: String? = null
    entries.forEach { entry ->
        entry.cardIndices.forEachIndexed { pos, rawIdx ->
            if (rawIdx.mod(TarotDeckCatalog.MAJOR_ARCANA_COUNT) == targetIdx) {
                total++
                if (entry.turnedFlags.getOrNull(pos) == true) reversed++ else upright++
                if (entry.epochMillis >= lastEpoch) {
                    lastEpoch = entry.epochMillis
                    lastYmd = entry.dayYmd
                }
            }
        }
    }
    return ArcanaMirrorFootprint(total, upright, reversed, lastYmd)
}
