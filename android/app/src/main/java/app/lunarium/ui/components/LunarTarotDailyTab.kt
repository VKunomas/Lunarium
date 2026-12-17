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
import androidx.compose.ui.graphics.Color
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
import app.lunarium.ui.i18n.TarotSanctuaryUiCopy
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
    onSaveToMirror: (TarotRefractionResult) -> Unit,
    onSharePng: (TarotRefractionResult) -> Unit,
    onSavePng: (TarotRefractionResult) -> Unit,
) {
    val view = LocalView.current
    val refraction = remember(synthesis, moonInfo, readingStyle, turnedAspectEnabled, voice, gender, activeCalibration, inspectedArcanaIndex) {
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
    val lead = remember(voice, gender, refraction.isTurned, lang) {
        LunarTarotCopy.voiceFramingLead(voice, gender, refraction.isTurned, lang)
    }
    val isInspectingOther = inspectedArcanaIndex != null && inspectedArcanaIndex != synthesis.arcanaIndex

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (isInspectingOther) {
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                    .background(Color(0x33161E34))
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

        // Reading Style + Turned Aspect controls
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TarotReadingStyle.entries.forEach { st ->
                val active = st == readingStyle
                TarotMattePill(
                    label = if (st == TarotReadingStyle.ARCHETYPAL) ui.styleArchetypal else ui.styleClassical,
                    selected = active,
                    modifier = Modifier.weight(1f),
                    onClick = { LunariumHaptics.tickSoftTap(view); onChangeStyle(st) },
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                .background(Color(0x3312182D))
                .border(0.75.dp, if (turnedAspectEnabled) LunariumColors.AccentGold.copy(alpha = 0.48f) else LunariumColors.Border, RoundedCornerShape(12.dp))
                .clickable(role = Role.Switch) { LunariumHaptics.tickSoftTap(view); onToggleTurned(!turnedAspectEnabled) }
                .padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(ui.turnedToggleTitle, color = LunariumColors.Text, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                Text(ui.turnedToggleSubtitle, color = LunariumColors.Muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(
                text = if (turnedAspectEnabled) "ON" else "OFF",
                color = if (turnedAspectEnabled) LunariumColors.AccentGold else LunariumColors.Muted,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }

        // Engraved Arcana Plate
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                color = Color(0xFF080B16),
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
            Text(arcana.title, color = LunariumColors.Text, fontSize = 22.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            Text(arcana.archetypeKeywords, color = LunariumColors.AccentSilver, fontSize = 13.sp, fontStyle = FontStyle.Italic, textAlign = TextAlign.Center)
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
                        color = LunariumColors.Muted,
                        fontSize = 11.sp,
                        modifier = Modifier.clip(RoundedCornerShape(999.dp))
                            .border(0.7.dp, LunariumColors.Border, RoundedCornerShape(999.dp))
                            .clickable(role = Role.Button) { LunariumHaptics.tickSoftTap(view); onDetachCalibration() }
                            .padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }
                Text(LunarTarotCopy.stateOverlay(activeCalibration, refraction.card, lang), color = LunariumColors.Text, fontSize = 13.sp, lineHeight = 18.5.sp)
            }
        }

        TarotMatteCard {
            Text(lead, color = LunariumColors.AccentSilver, fontSize = 12.sp, fontStyle = FontStyle.Italic)
            Text(ui.sectionResource, color = LunariumColors.AccentGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(if (refraction.isTurned) "${arcana.directResource} ${arcana.turnedAspectHint}" else arcana.directResource, color = LunariumColors.Text, fontSize = 13.5.sp, lineHeight = 19.sp)
            HorizontalDivider(color = LunariumColors.Border.copy(alpha = 0.55f))
            Text(ui.sectionShadow, color = LunariumColors.Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(arcana.shadowTrap, color = LunariumColors.AccentSilver, fontSize = 13.sp, lineHeight = 18.5.sp)
            if (readingStyle == TarotReadingStyle.CLASSICAL) {
                HorizontalDivider(color = LunariumColors.Border.copy(alpha = 0.55f))
                Text(ui.styleClassical, color = LunariumColors.AccentGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text(arcana.classicalSymbolism, color = LunariumColors.Text.copy(alpha = 0.90f), fontSize = 13.sp, lineHeight = 18.5.sp)
            }
            HorizontalDivider(color = LunariumColors.Border.copy(alpha = 0.55f))
            Text(ui.sectionQuestion, color = LunariumColors.AccentGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(arcana.reflectionQuestion, color = LunariumColors.Text, fontSize = 13.5.sp, fontStyle = FontStyle.Italic, lineHeight = 19.sp)
        }

        TarotMatteCard {
            Text(ui.sectionDomains, color = LunariumColors.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            TarotDomainRow(ui.domainRelationships, arcana.relationships)
            TarotDomainRow(ui.domainWork, arcana.workAndDecisions)
            TarotDomainRow(ui.domainInner, arcana.innerGuidance)
        }

        TarotMatteCard {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(ui.sectionUnderMoon, color = LunariumColors.AccentGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text("${refraction.lunarHarmonyScore}%", color = LunariumColors.AccentSilver, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
            Text(LunarTarotCopy.underTodaysMoon(refraction, lang), color = LunariumColors.Text, fontSize = 13.sp, lineHeight = 18.5.sp)
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TarotMattePill(
                label = if (isSavedToday && !isInspectingOther) ui.savedToMirrorLabel else ui.saveToMirrorCta,
                selected = isSavedToday && !isInspectingOther,
                modifier = Modifier.weight(1f),
                onClick = { LunariumHaptics.tickSoftTap(view); onSaveToMirror(refraction) },
            )
            TarotMattePill(
                label = ui.shareCardCta,
                selected = false,
                modifier = Modifier.weight(0.85f),
                onClick = { LunariumHaptics.tickSoftTap(view); onSharePng(refraction) },
            )
            TarotMattePill(
                label = ui.saveImageCta,
                selected = false,
                modifier = Modifier.weight(0.95f),
                onClick = { LunariumHaptics.tickSoftTap(view); onSavePng(refraction) },
            )
        }
    }
}

@Composable
private fun TarotDomainRow(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, color = LunariumColors.AccentSilver, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
        Text(body, color = LunariumColors.Text.copy(alpha = 0.90f), fontSize = 13.sp, lineHeight = 18.sp)
    }
}
