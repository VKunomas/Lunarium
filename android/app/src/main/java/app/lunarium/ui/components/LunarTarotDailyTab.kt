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
import androidx.compose.runtime.LaunchedEffect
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
import app.lunarium.data.LunarTarotAntiRepeatStore
import app.lunarium.domain.astronomy.*
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunarTarotCopy
import app.lunarium.ui.i18n.TarotSanctuaryUiCopy
import app.lunarium.ui.theme.LocalMyMoonTextPalette
import app.lunarium.ui.theme.LunariumColors

@Composable
internal fun LunarTarotDailyTab(
    synthesis: PersonalDailySynthesis,
    moonInfo: MoonInfo,
    lang: AppLanguage,
    ui: TarotSanctuaryUiCopy,
    readingStyle: TarotReadingStyle,
    turnedAspectEnabled: Boolean,
    voice: GuidanceVoice,
    gender: ProfileGender,
    activeCalibration: LunarCalibrationSnapshot?,
    inspectedArcanaIndex: Int?,
    isSavedToday: Boolean,
    onChangeStyle: (TarotReadingStyle) -> Unit,
    onToggleTurned: (Boolean) -> Unit,
    onClearInspected: () -> Unit,
    onDetachCalibration: () -> Unit,
    onSaveToMirror: (TarotRefractionResult, List<String>) -> Unit,
    onSharePng: (TarotRefractionResult, String) -> Unit,
    onSavePng: (TarotRefractionResult, String) -> Unit,
    personSeed: Long = 0L,
    localEpochDay: Int = 0,
    antiRepeatStore: LunarTarotAntiRepeatStore? = null,
) {
    val view = LocalView.current
    val palette = LocalMyMoonTextPalette.current
    val refraction = remember(synthesis, moonInfo, readingStyle, turnedAspectEnabled, voice, activeCalibration, inspectedArcanaIndex) {
        LunarTarotEngine.computeDailyRefraction(
            synthesis = synthesis,
            moonInfo = moonInfo,
            readingStyle = readingStyle,
            turnedAspectEnabled = turnedAspectEnabled,
            voice = voice,
            gender = gender,
            activeCalibration = activeCalibration,
            overrideArcanaIndex = inspectedArcanaIndex,
        )
    }
    val arcana = remember(refraction.card.index, lang) { LunarTarotCopy.arcana(refraction.card.index, lang) }
    val recentDailyIds = remember(antiRepeatStore, localEpochDay, refraction.card.index) {
        antiRepeatStore?.recentDailyIds(localEpochDay).orEmpty()
    }
    val leadDirected = remember(voice, refraction.card.index, refraction.isTurned, lang, personSeed, localEpochDay, recentDailyIds) {
        LunarTarotCopy.voiceFramingLeadDirected(
            voice = voice,
            arcanaIndex = refraction.card.index,
            isTurned = refraction.isTurned,
            lang = lang,
            personSeed = personSeed,
            localEpochDay = localEpochDay,
            position = 0L,
            recentIds = recentDailyIds,
        )
    }
    val underMoonDirected = remember(refraction, lang, personSeed, localEpochDay, recentDailyIds) {
        LunarTarotCopy.underTodaysMoonDirected(
            refraction = refraction,
            lang = lang,
            personSeed = personSeed,
            localEpochDay = localEpochDay,
            position = 0L,
            recentIds = recentDailyIds,
        )
    }
    val stateOverlayDirected = remember(refraction, lang, personSeed, localEpochDay, recentDailyIds) {
        LunarTarotCopy.stateOverlayDirected(
            refraction = refraction,
            lang = lang,
            personSeed = personSeed,
            localEpochDay = localEpochDay,
            position = 0L,
            recentIds = recentDailyIds,
        )
    }
    val usedDailyIds = remember(leadDirected, underMoonDirected, stateOverlayDirected) {
        (leadDirected.usedVariantIds + underMoonDirected.usedVariantIds + stateOverlayDirected.usedVariantIds).distinct()
    }
    LaunchedEffect(localEpochDay, refraction.card.index, antiRepeatStore) {
        if (usedDailyIds.isNotEmpty()) {
            antiRepeatStore?.recordDailyIds(usedDailyIds, localEpochDay)
        }
    }
    val isInspectingOther = inspectedArcanaIndex != null && inspectedArcanaIndex != synthesis.arcanaIndex

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (isInspectingOther) {
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                    .background(palette.insetSurface)
                    .border(0.8.dp, LunariumColors.AccentGold.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button) { LunariumHaptics.tickSoftTap(view); onClearInspected() }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("${ui.feedCardTitle} · ${TarotDeckCatalog.metaFor(synthesis.arcanaIndex).romanNumeral}", color = LunariumColors.AccentGold, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                Text("↩", color = LunariumColors.AccentGold, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        // Reading Style (3-step optic) + Turned Aspect controls
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TarotReadingStyle.entries.forEach { st ->
                val active = st == readingStyle
                val label = when (st) {
                    TarotReadingStyle.ARCHETYPAL -> ui.styleArchetypal
                    TarotReadingStyle.CLASSICAL -> ui.styleClassical
                    TarotReadingStyle.MYSTIC -> ui.styleMystic
                }
                TarotMattePill(
                    label = label,
                    selected = active,
                    modifier = Modifier.weight(1f),
                    onClick = { LunariumHaptics.tickSoftTap(view); onChangeStyle(st) },
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                .background(palette.insetSurface)
                .border(0.75.dp, if (turnedAspectEnabled) LunariumColors.AccentGold.copy(alpha = 0.48f) else palette.innerBorder, RoundedCornerShape(12.dp))
                .clickable(role = Role.Switch) { LunariumHaptics.tickSoftTap(view); onToggleTurned(!turnedAspectEnabled) }
                .padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(ui.turnedToggleTitle, color = palette.primary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                Text(ui.turnedToggleSubtitle, color = palette.muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(
                text = if (lang == AppLanguage.RU) {
                    if (turnedAspectEnabled) "ВКЛ" else "ВЫКЛ"
                } else {
                    if (turnedAspectEnabled) "ON" else "OFF"
                },
                color = if (turnedAspectEnabled) LunariumColors.AccentGold else palette.muted,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }

        // Engraved Arcana Plate
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                color = palette.elevatedCardSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, LunariumColors.AccentGold.copy(alpha = 0.55f)),
                modifier = Modifier.width(168.dp).height(248.dp),
            ) {
                LunarTarotArcanaArt(
                    arcanaIndex = refraction.card.index,
                    romanNumeral = refraction.card.romanNumeral,
                    isTurned = refraction.isTurned,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Text(arcana.title, color = palette.primary, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            Text(arcana.archetypeKeywords, color = palette.secondary, fontSize = 13.sp, fontStyle = FontStyle.Italic, textAlign = TextAlign.Center)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TarotInfoBadge(if (refraction.isTurned) ui.turnedBadge else ui.uprightBadge, accent = refraction.isTurned)
                TarotInfoBadge(LunarTarotCopy.elementLabel(refraction.card.element, lang))
                TarotInfoBadge(arcana.planetaryLabel)
            }
        }

        if (activeCalibration != null) {
            TarotMatteCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(ui.sectionCurrentState, color = LunariumColors.AccentGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = ui.detachCalibrationPill,
                        color = palette.muted,
                        fontSize = 11.sp,
                        modifier = Modifier.clip(RoundedCornerShape(999.dp))
                            .border(0.7.dp, palette.innerBorder, RoundedCornerShape(999.dp))
                            .clickable(role = Role.Button) { LunariumHaptics.tickSoftTap(view); onDetachCalibration() }
                            .padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }
                Text(stateOverlayDirected.text, color = palette.primary, fontSize = 13.sp, lineHeight = 18.5.sp)
            }
        }

        TarotMatteCard {
            Text(leadDirected.text, color = palette.secondary, fontSize = 12.sp, fontStyle = FontStyle.Italic)
            Text(
                text = if (refraction.isTurned) ui.turnedToggleTitle else ui.sectionResource,
                color = LunariumColors.AccentGold,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = if (refraction.isTurned) arcana.turnedAspectHint else arcana.directResource,
                color = palette.primary,
                fontSize = 13.5.sp,
                lineHeight = 19.sp,
            )
            HorizontalDivider(color = palette.divider)
            Text(ui.sectionShadow, color = palette.muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(arcana.shadowTrap, color = palette.secondary, fontSize = 13.sp, lineHeight = 18.5.sp)
            HorizontalDivider(color = palette.divider)
            val opticTitle = when (readingStyle) {
                TarotReadingStyle.ARCHETYPAL -> ui.styleArchetypal
                TarotReadingStyle.CLASSICAL -> ui.styleClassical
                TarotReadingStyle.MYSTIC -> ui.styleMystic
            }
            val opticBody = when (readingStyle) {
                TarotReadingStyle.ARCHETYPAL -> arcana.innerGuidance
                TarotReadingStyle.CLASSICAL -> arcana.classicalSymbolism
                TarotReadingStyle.MYSTIC -> mysticLensCue(refraction, arcana.planetaryLabel, lang)
            }
            Text(opticTitle, color = LunariumColors.AccentGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(opticBody, color = palette.primary.copy(alpha = 0.90f), fontSize = 13.sp, lineHeight = 18.5.sp)
            HorizontalDivider(color = palette.divider)
            Text(ui.sectionQuestion, color = LunariumColors.AccentGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(arcana.reflectionQuestion, color = palette.primary, fontSize = 13.5.sp, fontStyle = FontStyle.Italic, lineHeight = 19.sp)
        }

        TarotMatteCard {
            Text(ui.sectionDomains, color = palette.primary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            TarotDomainRow(ui.domainRelationships, arcana.relationships)
            TarotDomainRow(ui.domainWork, arcana.workAndDecisions)
            TarotDomainRow(ui.domainInner, arcana.innerGuidance)
        }

        TarotMatteCard {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(ui.sectionUnderMoon, color = LunariumColors.AccentGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text("${refraction.lunarHarmonyScore}%", color = palette.secondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
            Text(underMoonDirected.text, color = palette.primary, fontSize = 13.sp, lineHeight = 18.5.sp)
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!isInspectingOther) {
                TarotMattePill(
                    label = if (isSavedToday) ui.savedToMirrorLabel else ui.saveToMirrorCta,
                    selected = isSavedToday,
                    modifier = Modifier.weight(1f),
                    onClick = { LunariumHaptics.tickSoftTap(view); onSaveToMirror(refraction, usedDailyIds) },
                )
            }
            TarotMattePill(
                label = ui.shareCardCta,
                selected = false,
                modifier = Modifier.weight(if (isInspectingOther) 1f else 0.85f),
                onClick = { LunariumHaptics.tickSoftTap(view); onSharePng(refraction, underMoonDirected.text) },
            )
            TarotMattePill(
                label = ui.saveImageCta,
                selected = false,
                modifier = Modifier.weight(if (isInspectingOther) 1f else 0.95f),
                onClick = { LunariumHaptics.tickSoftTap(view); onSavePng(refraction, underMoonDirected.text) },
            )
        }
    }
}

@Composable
private fun TarotDomainRow(title: String, body: String) {
    val palette = LocalMyMoonTextPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, color = palette.secondary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
        Text(body, color = palette.primary.copy(alpha = 0.90f), fontSize = 13.sp, lineHeight = 18.sp)
    }
}

private fun mysticLensCue(refraction: TarotRefractionResult, planetaryLabel: String, lang: AppLanguage): String {
    val wave = LunarTarotCopy.lunarWaveLabel(refraction.lunarWave, lang)
    return if (lang == AppLanguage.RU) {
        val tone = if (refraction.waveMatchesAffinity) "звучит в одном ритме с текущей фазой" else "добавляет встречный тон к течению фазы"
        "$planetaryLabel · $wave (${refraction.resonancePercent}%): знак карты $tone. Прислушайтесь к первому тихому отклику."
    } else {
        val tone = if (refraction.waveMatchesAffinity) "moves in rhythm with the current phase" else "brings a counter-tone to the current tide"
        "$planetaryLabel · $wave (${refraction.resonancePercent}%): the card $tone. Notice the first quiet impression."
    }
}
