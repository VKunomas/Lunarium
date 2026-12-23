package app.lunarium.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import app.lunarium.data.LunarTarotAntiRepeatStore
import app.lunarium.data.LunarTarotMirrorStore
import app.lunarium.domain.astronomy.*
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunarTarotCopy
import app.lunarium.ui.i18n.LunarTarotPractitionerCopy
import app.lunarium.ui.i18n.TarotSanctuaryUiCopy
import app.lunarium.ui.theme.LocalMyMoonTextPalette
import app.lunarium.ui.theme.LunariumColors

@OptIn(ExperimentalLayoutApi::class)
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
    onChangeStyle: (TarotReadingStyle) -> Unit = {},
    onToggleTurned: (Boolean) -> Unit = {},
    onClearInspected: () -> Unit,
    onDetachCalibration: () -> Unit,
    onSaveToMirror: (TarotRefractionResult, List<String>) -> Unit,
    onSharePng: (TarotRefractionResult, String) -> Unit,
    onSavePng: (TarotRefractionResult, String) -> Unit,
    personSeed: Long = 0L,
    localEpochDay: Int = 0,
    antiRepeatStore: LunarTarotAntiRepeatStore? = null,
    hapticsEnabled: Boolean = true,
    reducedMotion: Boolean = false,
    onOpenInMirror: (() -> Unit)? = null,
    hoistedPhysicalArcana: Int? = null,
    onPhysicalArcanaChange: ((Int?) -> Unit)? = null,
    hoistedManualTurned: Boolean? = null,
    onManualTurnedChange: ((Boolean?) -> Unit)? = null,
    onSaveDailyWithMeta: ((TarotRefractionResult, List<String>, Boolean, String) -> Unit)? = null,
) {
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val palette = LocalMyMoonTextPalette.current
    var localPhysicalArcana by remember(localEpochDay, inspectedArcanaIndex) { mutableStateOf<Int?>(null) }
    var localManualTurned by remember(localEpochDay, inspectedArcanaIndex, localPhysicalArcana) { mutableStateOf<Boolean?>(null) }
    val physicalDailyArcana = if (onPhysicalArcanaChange != null) hoistedPhysicalArcana else localPhysicalArcana
    val manualTurnedOverride = if (onManualTurnedChange != null) hoistedManualTurned else localManualTurned
    val setPhysicalArcana: (Int?) -> Unit = { v -> if (onPhysicalArcanaChange != null) onPhysicalArcanaChange(v) else localPhysicalArcana = v }
    val setManualTurned: (Boolean?) -> Unit = { v -> if (onManualTurnedChange != null) onManualTurnedChange(v) else localManualTurned = v }
    var showOwnCardPicker by remember { mutableStateOf(false) }
    var savedStateKey by remember(localEpochDay) { mutableStateOf<Pair<Int, Boolean>?>(null) }
    var noteDraft by remember(localEpochDay, inspectedArcanaIndex) { mutableStateOf("") }

    val refraction = remember(synthesis, moonInfo, readingStyle, turnedAspectEnabled, voice, activeCalibration, inspectedArcanaIndex, physicalDailyArcana, manualTurnedOverride) {
        LunarTarotEngine.computeDailyRefraction(
            synthesis, moonInfo, readingStyle, turnedAspectEnabled, voice, gender,
            activeCalibration, inspectedArcanaIndex ?: physicalDailyArcana, manualTurnedOverride,
        )
    }
    val arcana = remember(refraction.card.index, lang) { LunarTarotCopy.arcana(refraction.card.index, lang) }
    val recentDailyIds = remember(antiRepeatStore, localEpochDay, refraction.card.index) { antiRepeatStore?.recentDailyIds(localEpochDay).orEmpty() }
    val leadDirected = remember(voice, refraction.card.index, refraction.isTurned, lang, personSeed, localEpochDay, recentDailyIds) {
        LunarTarotCopy.voiceFramingLeadDirected(voice, refraction.card.index, refraction.isTurned, lang, personSeed, localEpochDay, 0L, recentDailyIds)
    }
    val underMoonDirected = remember(refraction, lang, personSeed, localEpochDay, recentDailyIds) {
        LunarTarotCopy.underTodaysMoonDirected(refraction, lang, personSeed, localEpochDay, 0L, recentDailyIds)
    }
    val stateOverlayDirected = remember(refraction, lang, personSeed, localEpochDay, recentDailyIds) {
        LunarTarotCopy.stateOverlayDirected(refraction, lang, personSeed, localEpochDay, 0L, recentDailyIds)
    }
    val usedDailyIds = remember(leadDirected, underMoonDirected, stateOverlayDirected) {
        (leadDirected.usedVariantIds + underMoonDirected.usedVariantIds + stateOverlayDirected.usedVariantIds).distinct()
    }
    LaunchedEffect(localEpochDay, refraction.card.index, antiRepeatStore) {
        if (usedDailyIds.isNotEmpty()) antiRepeatStore?.recordDailyIds(usedDailyIds, localEpochDay)
    }
    val isInspectingOther = inspectedArcanaIndex != null && inspectedArcanaIndex != synthesis.arcanaIndex
    val currentStateKey = refraction.card.index to refraction.isTurned
    val isEffectivelySaved = isSavedToday && (savedStateKey == currentStateKey || (savedStateKey == null && manualTurnedOverride == null && physicalDailyArcana == null))

    Column(
        modifier = Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 52.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (isInspectingOther) {
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(palette.insetSurface)
                    .border(0.8.dp, LunariumColors.AccentGold.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button) { LunariumHaptics.tickSoftTap(view); onClearInspected() }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("${ui.feedCardTitle} · ${TarotDeckCatalog.metaFor(synthesis.arcanaIndex).romanNumeral}", color = LunariumColors.AccentGold, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Clip, modifier = Modifier.weight(1f).padding(end = 8.dp))
                LunariumVectorArrow(direction = LunariumArrowDirection.Left, color = LunariumColors.AccentGold, sizeDp = 13.dp, strokeWidthDp = 1.7.dp)
            }
        }

        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.width(236.dp)) {
                Surface(
                    color = palette.elevatedCardSurface, shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, LunariumColors.AccentGold.copy(alpha = 0.55f)),
                    modifier = Modifier.align(Alignment.Center).width(192.dp).aspectRatio(2f / 3f),
                ) {
                    LunarTarotArcanaArt(refraction.card.index, refraction.card.romanNumeral, Modifier.fillMaxSize(), isTurned = refraction.isTurned, reducedMotion = reducedMotion)
                }
                TarotFlip180CircleButton(
                    isTurned = refraction.isTurned, lang = lang, reducedMotion = reducedMotion, cardTitle = arcana.title,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = 2.dp, bottom = 12.dp),
                ) {
                    if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    setManualTurned(!refraction.isTurned)
                }
            }
            Text("${refraction.card.romanNumeral} · ${arcana.title}", color = palette.primary, fontSize = 21.sp, lineHeight = 25.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, softWrap = true, overflow = TextOverflow.Clip)
            Text(arcana.archetypeKeywords, color = palette.secondary, fontSize = 13.sp, fontStyle = FontStyle.Italic, textAlign = TextAlign.Center, overflow = TextOverflow.Clip)
            FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), Arrangement.spacedBy(6.dp)) {
                TarotInfoBadge(if (refraction.isTurned) ui.turnedBadge else ui.uprightBadge, accent = refraction.isTurned)
                if (physicalDailyArcana != null) TarotInfoBadge(LunarTarotPractitionerCopy.ownDailyCardBadge(lang), accent = true)
                TarotInfoBadge(LunarTarotCopy.elementLabel(refraction.card.element, lang))
                TarotInfoBadge(arcana.planetaryLabel)
            }
            if (inspectedArcanaIndex == null) {
                if (physicalDailyArcana == null) {
                    DailyDeckChip(LunarTarotPractitionerCopy.dailyOwnDeckChip(lang), LunariumColors.AccentGold) { LunariumHaptics.tickSoftTap(view); showOwnCardPicker = true }
                } else {
                    FlowRow(Modifier.fillMaxWidth().padding(top = 2.dp), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), Arrangement.spacedBy(6.dp)) {
                        DailyDeckChip(LunarTarotPractitionerCopy.dailyPaperDeckChangeAction(lang), LunariumColors.AccentGold) { LunariumHaptics.tickSoftTap(view); showOwnCardPicker = true }
                        DailyDeckChip(LunarTarotPractitionerCopy.returnDailyCardShort(lang), palette.secondary) { LunariumHaptics.tickSoftTap(view); setPhysicalArcana(null); setManualTurned(null) }
                    }
                }
            }
        }

        if (activeCalibration != null) {
            TarotMatteCard {
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                    Text(ui.sectionCurrentState, color = LunariumColors.AccentGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Clip, modifier = Modifier.weight(1f))
                    Text(
                        ui.detachCalibrationPill, color = palette.muted, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Clip,
                        modifier = Modifier.clip(RoundedCornerShape(999.dp)).border(0.7.dp, palette.innerBorder, RoundedCornerShape(999.dp))
                            .clickable(role = Role.Button) { LunariumHaptics.tickSoftTap(view); onDetachCalibration() }.padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }
                Text(stateOverlayDirected.text, color = palette.primary, fontSize = 13.sp, lineHeight = 18.5.sp, overflow = TextOverflow.Clip)
            }
        }

        TarotMatteCard {
            Text(leadDirected.text, color = palette.secondary, fontSize = 12.sp, fontStyle = FontStyle.Italic, overflow = TextOverflow.Clip)
            val firstTitle = if (refraction.isTurned) LunarTarotPractitionerCopy.reversedFocusTitle(lang) else ui.sectionResource
            val firstBody = if (refraction.isTurned) arcana.turnedAspectHint else arcana.directResource
            val secondTitle = if (refraction.isTurned) LunarTarotPractitionerCopy.uprightMeaningTitle(lang) else ui.sectionShadow
            val secondBody = if (refraction.isTurned) arcana.directResource else arcana.shadowTrap
            Text(firstTitle, color = LunariumColors.AccentGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, overflow = TextOverflow.Clip)
            Text(firstBody, color = palette.primary, fontSize = 13.5.sp, lineHeight = 19.sp, overflow = TextOverflow.Clip)
            HorizontalDivider(color = palette.divider)
            Text(secondTitle, color = palette.muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, overflow = TextOverflow.Clip)
            Text(secondBody, color = palette.secondary, fontSize = 13.sp, lineHeight = 18.5.sp, overflow = TextOverflow.Clip)
            if (readingStyle != TarotReadingStyle.ARCHETYPAL) {
                HorizontalDivider(color = palette.divider)
                Text(if (readingStyle == TarotReadingStyle.CLASSICAL) ui.styleClassical else ui.styleMystic, color = LunariumColors.AccentGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, overflow = TextOverflow.Clip)
                Text(if (readingStyle == TarotReadingStyle.CLASSICAL) arcana.classicalSymbolism else mysticLensCue(refraction, arcana.planetaryLabel, lang), color = palette.primary.copy(alpha = 0.90f), fontSize = 13.sp, lineHeight = 18.5.sp, overflow = TextOverflow.Clip)
            }
            HorizontalDivider(color = palette.divider)
            Text(ui.sectionQuestion, color = LunariumColors.AccentGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, overflow = TextOverflow.Clip)
            Text(arcana.reflectionQuestion, color = palette.primary, fontSize = 13.5.sp, fontStyle = FontStyle.Italic, lineHeight = 19.sp, overflow = TextOverflow.Clip)
        }

        TarotMatteCard {
            Text(ui.sectionDomains, color = palette.primary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, overflow = TextOverflow.Clip)
            TarotDomainRow(ui.domainRelationships, arcana.relationships)
            TarotDomainRow(ui.domainWork, arcana.workAndDecisions)
            TarotDomainRow(ui.domainInner, arcana.innerGuidance)
        }

        TarotMatteCard {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Text(ui.sectionUnderMoon, color = LunariumColors.AccentGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, overflow = TextOverflow.Clip)
                Text("${refraction.lunarHarmonyScore}%", color = palette.secondary, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
            Text(underMoonDirected.text, color = palette.primary, fontSize = 13.sp, lineHeight = 18.5.sp, overflow = TextOverflow.Clip)
        }

        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!isInspectingOther && !isEffectivelySaved) {
                DailyQuickNoteField(noteDraft, lang) { noteDraft = it.take(LunarTarotMirrorStore.MAX_NOTE_LENGTH) }
            }
            if (!isInspectingOther) {
                DailyWrapPill(if (isEffectivelySaved) LunarTarotPractitionerCopy.openInMirrorAction(lang) else LunarTarotPractitionerCopy.saveToMirrorShort(lang), isEffectivelySaved, Modifier.fillMaxWidth()) {
                    LunariumHaptics.tickSoftTap(view)
                    if (isEffectivelySaved) onOpenInMirror?.invoke() ?: onSaveToMirror(refraction, usedDailyIds)
                    else {
                        val note = noteDraft.trim().take(LunarTarotMirrorStore.MAX_NOTE_LENGTH)
                        savedStateKey = currentStateKey
                        onSaveDailyWithMeta?.invoke(refraction, usedDailyIds, physicalDailyArcana != null, note) ?: onSaveToMirror(refraction, usedDailyIds)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DailyWrapPill(LunarTarotPractitionerCopy.shareShort(lang), false, Modifier.weight(1f)) { LunariumHaptics.tickSoftTap(view); onSharePng(refraction, underMoonDirected.text) }
                DailyWrapPill(LunarTarotPractitionerCopy.saveCardShort(lang), false, Modifier.weight(1f)) { LunariumHaptics.tickSoftTap(view); onSavePng(refraction, underMoonDirected.text) }
            }
        }
    }

    if (showOwnCardPicker) {
        ArcanaSlotPickerDialog(
            slotLabel = ui.feedCardTitle, currentArcana = physicalDailyArcana ?: refraction.card.index, lang = lang,
            onDismiss = { showOwnCardPicker = false },
            onPick = { chosen -> LunariumHaptics.tickSoftTap(view); setPhysicalArcana(chosen); setManualTurned(false); showOwnCardPicker = false },
        )
    }
}

@Composable
private fun DailyDeckChip(label: String, color: Color, onClick: () -> Unit) {
    val palette = LocalMyMoonTextPalette.current
    val shape = RoundedCornerShape(999.dp)
    Text(label, color = color, fontSize = 12.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, softWrap = true, overflow = TextOverflow.Clip, modifier = Modifier.clip(shape).background(palette.insetSurface).border(0.8.dp, palette.innerBorder, shape).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 14.dp, vertical = 7.dp))
}

@Composable
private fun DailyQuickNoteField(value: String, lang: AppLanguage, onValueChange: (String) -> Unit) {
    val palette = LocalMyMoonTextPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(LunarTarotPractitionerCopy.quickNoteTitle(lang), color = palette.secondary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, overflow = TextOverflow.Clip)
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(palette.insetSurface).border(0.8.dp, palette.innerBorder, RoundedCornerShape(12.dp)).padding(horizontal = 12.dp, vertical = 9.dp)) {
            if (value.isEmpty()) Text(LunarTarotPractitionerCopy.quickNotePlaceholder(lang), color = palette.muted, fontSize = 12.5.sp, overflow = TextOverflow.Clip)
            BasicTextField(value, onValueChange, maxLines = 2, textStyle = TextStyle(color = palette.primary, fontSize = 13.sp, lineHeight = 18.sp), cursorBrush = SolidColor(LunariumColors.AccentGold), modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun DailyWrapPill(label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val palette = LocalMyMoonTextPalette.current
    Surface(
        color = if (selected) palette.badgeBg else Color(0x9634251B), shape = RoundedCornerShape(12.dp),
        border = BorderStroke(0.85.dp, if (selected) LunariumColors.AccentGold.copy(alpha = 0.72f) else palette.innerBorder),
        modifier = modifier.heightIn(min = 38.dp).clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onClick),
    ) {
        Box(Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
            Text(label, color = if (selected) LunariumColors.AccentGold else palette.badgeText, fontSize = 12.sp, lineHeight = 15.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, textAlign = TextAlign.Center, maxLines = 2, softWrap = true, overflow = TextOverflow.Clip)
        }
    }
}

@Composable
private fun TarotDomainRow(title: String, body: String) {
    val palette = LocalMyMoonTextPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, color = palette.secondary, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, overflow = TextOverflow.Clip)
        Text(body, color = palette.primary.copy(alpha = 0.90f), fontSize = 13.sp, lineHeight = 18.sp, overflow = TextOverflow.Clip)
    }
}

private fun mysticLensCue(refraction: TarotRefractionResult, planetaryLabel: String, lang: AppLanguage): String {
    val wave = LunarTarotCopy.lunarWaveLabel(refraction.lunarWave, lang)
    return if (lang == AppLanguage.RU) {
        "$planetaryLabel · $wave (${refraction.resonancePercent}%): знак карты ${if (refraction.waveMatchesAffinity) "звучит в одном ритме с текущей фазой" else "добавляет встречный тон к течению фазы"}. Прислушайтесь к первому тихому отклику."
    } else {
        "$planetaryLabel · $wave (${refraction.resonancePercent}%): the card ${if (refraction.waveMatchesAffinity) "moves in rhythm with the current phase" else "brings a counter-tone to the current tide"}. Notice the first quiet impression."
    }
}
