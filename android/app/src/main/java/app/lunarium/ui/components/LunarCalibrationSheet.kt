package app.lunarium.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.data.CopyCoreStore
import app.lunarium.domain.astronomy.*
import app.lunarium.domain.copy.CopyDay
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.i18n.ModalHelpTopic
import app.lunarium.ui.i18n.MyMoonK10gCopy
import app.lunarium.ui.theme.LocalMyMoonTextPalette
import app.lunarium.ui.theme.LunariumColors
import java.util.Calendar
import java.util.TimeZone
import java.util.UUID
import kotlin.math.roundToInt

/**
 * Two-tier anytime Calibration Sheet: Tier 1 Quick Pulse (2 taps -> live result) & Tier 2 Deep Precision.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LunarCalibrationSheet(
    synthesis: PersonalDailySynthesis,
    dayYmd: String,
    lang: AppLanguage,
    guidanceVoice: GuidanceVoice,
    gender: ProfileGender,
    pureAstronomy: Boolean,
    strings: LunariumStrings,
    initialSnapshot: LunarCalibrationSnapshot? = null,
    onSaveSnapshot: (LunarCalibrationSnapshot) -> Unit,
    onResetSnapshot: () -> Unit,
    onLaunchBreathing: (BreathingModeId) -> Unit,
    onOpenTarotWithCalibration: (LunarCalibrationSnapshot) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val copyStore = remember(context) { CopyCoreStore(context) }

    fun saveWithCorrelation(snap: LunarCalibrationSnapshot) {
        copyStore.recordCalibrationCorrelation(
            today = CopyDay.localEpochDay(snap.epochMillis, TimeZone.getDefault()),
            bodyScore = sliderToScore5(snap.bodyEnergy),
            emotionScore = sliderToScore5(snap.emotionalGrounding),
            mindScore = sliderToScore5(snap.mentalClarity),
            physicalPct = synthesis.biorhythm.physicalPercent,
            emotionalPct = synthesis.biorhythm.emotionalPercent,
            intellectualPct = synthesis.biorhythm.intellectualPercent,
            phaseMatchPct = synthesis.resonanceScorePercent,
        )
        onSaveSnapshot(snap)
    }

    var stateTag by remember(initialSnapshot) { mutableStateOf(initialSnapshot?.stateTag) }
    var aimTag by remember(initialSnapshot) { mutableStateOf(initialSnapshot?.aimTag) }
    var deepExpanded by remember(initialSnapshot) { mutableStateOf(initialSnapshot?.isDeep == true) }
    var bodyEnergy by remember(initialSnapshot) { mutableIntStateOf(initialSnapshot?.bodyEnergy ?: 50) }
    var mentalClarity by remember(initialSnapshot) { mutableIntStateOf(initialSnapshot?.mentalClarity ?: 50) }
    var emotionalGrounding by remember(initialSnapshot) { mutableIntStateOf(initialSnapshot?.emotionalGrounding ?: 50) }
    var pressureTags by remember(initialSnapshot) { mutableStateOf(initialSnapshot?.pressureTags ?: emptyList()) }
    var needTag by remember(initialSnapshot) { mutableStateOf(initialSnapshot?.needTag) }
    var horizon by remember(initialSnapshot) { mutableStateOf(initialSnapshot?.horizon ?: CalibrationHorizon.REST_OF_DAY) }

    val draftSnapshot: LunarCalibrationSnapshot? = remember(
        stateTag, aimTag, deepExpanded, bodyEnergy, mentalClarity, emotionalGrounding, pressureTags, needTag, horizon, dayYmd, synthesis,
    ) {
        val st = stateTag ?: return@remember null
        val aim = aimTag ?: return@remember null
        val now = System.currentTimeMillis()
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        LunarCalibrationSnapshot(
            id = initialSnapshot?.id ?: UUID.randomUUID().toString(),
            epochMillis = now,
            dayYmd = dayYmd,
            lunarDay = synthesis.lunarDay,
            phaseIndex = synthesis.todayPhaseIndex,
            window = IntradayLunarWindow.forHour(hour),
            stateTag = st,
            aimTag = aim,
            isDeep = deepExpanded || pressureTags.isNotEmpty() || needTag != null,
            bodyEnergy = bodyEnergy,
            mentalClarity = mentalClarity,
            emotionalGrounding = emotionalGrounding,
            pressureTags = pressureTags,
            needTag = needTag,
            horizon = horizon,
        )
    }
    val guidanceModel = remember(draftSnapshot, synthesis, guidanceVoice, gender) {
        draftSnapshot?.let { LunarCalibrationMath.evaluate(it, synthesis, guidanceVoice, gender) }
    }

    val palette = LocalMyMoonTextPalette.current
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 20.dp)) {
        Surface(
            color = Color(0xC61D1511), shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, palette.outerCardBorder), modifier = Modifier.fillMaxSize(),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 14.dp, top = 16.dp, bottom = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(MyMoonK10gCopy.calibrationSheetTitle(lang), color = palette.primary, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, softWrap = true, overflow = TextOverflow.Clip)
                                Text("${MyMoonK10gCopy.quickPulseTitle(lang)} · ${MyMoonK10gCopy.quickPulseHint(lang)}", color = palette.muted, fontSize = 12.sp, maxLines = 2, softWrap = true, overflow = TextOverflow.Clip)
                            }
                            LunariumModalActionPair(topic = ModalHelpTopic.CALIBRATION, lang = lang, onClose = onDismiss, circleFillColor = palette.insetSurface)
                        }
                        HorizontalDivider(color = palette.divider)

                        Column(
                            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(MyMoonK10gCopy.statePrompt(lang), color = palette.primary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                CalibrationStateTag.entries.forEach { tag ->
                                    CalibrationPill(MyMoonK10gCopy.stateLabel(tag, lang), stateTag == tag) {
                                        LunariumHaptics.tickSoftTap(view); stateTag = tag
                                    }
                                }
                            }

                            Text(MyMoonK10gCopy.aimPrompt(lang), color = palette.primary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                CalibrationAimTag.entries.forEach { tag ->
                                    CalibrationPill(MyMoonK10gCopy.aimLabel(tag, lang), aimTag == tag) {
                                        LunariumHaptics.tickSoftTap(view); aimTag = tag
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                    .background(palette.insetSurface).border(0.7.dp, palette.innerBorder, RoundedCornerShape(12.dp))
                                    .clickable(role = Role.Button) { LunariumHaptics.tickSoftTap(view); deepExpanded = !deepExpanded }
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(MyMoonK10gCopy.deepToggleLabel(deepExpanded, lang), color = palette.secondary, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                                Text(if (deepExpanded) "▴" else "▾", color = palette.muted, fontSize = 12.sp)
                            }

                            AnimatedVisibility(visible = deepExpanded) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    val (bodyLbl, clarityLbl, groundLbl) = MyMoonK10gCopy.sliderLabels(lang)
                                    CalibrationSliderRow(bodyLbl, bodyEnergy) { bodyEnergy = it }
                                    CalibrationSliderRow(clarityLbl, mentalClarity) { mentalClarity = it }
                                    CalibrationSliderRow(groundLbl, emotionalGrounding) { emotionalGrounding = it }

                                    Text(MyMoonK10gCopy.pressurePrompt(lang), color = palette.primary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        CalibrationPressureTag.entries.forEach { tag ->
                                            val active = tag in pressureTags
                                            CalibrationPill(MyMoonK10gCopy.pressureLabel(tag, lang), active) {
                                                LunariumHaptics.tickSoftTap(view)
                                                pressureTags = when {
                                                    active -> pressureTags - tag
                                                    pressureTags.size < 2 -> pressureTags + tag
                                                    else -> pressureTags.drop(1) + tag
                                                }
                                            }
                                        }
                                    }

                                    Text(MyMoonK10gCopy.needPrompt(lang), color = palette.primary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        CalibrationNeedTag.entries.forEach { tag ->
                                            CalibrationPill(MyMoonK10gCopy.needLabel(tag, lang), needTag == tag) {
                                                LunariumHaptics.tickSoftTap(view); needTag = if (needTag == tag) null else tag
                                            }
                                        }
                                    }

                                    Text(MyMoonK10gCopy.horizonPrompt(lang), color = palette.primary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CalibrationHorizon.entries.forEach { h ->
                                            val active = horizon == h
                                            Box(
                                                modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                                                    .background(if (active) palette.badgeBg else palette.insetSurface)
                                                    .border(0.85.dp, if (active) LunariumColors.AccentGold.copy(alpha = 0.65f) else palette.innerBorder, RoundedCornerShape(12.dp))
                                                    .clickable(role = Role.RadioButton) { LunariumHaptics.tickLensDetent(view); horizon = h }
                                                    .padding(vertical = 9.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(MyMoonK10gCopy.horizonLabel(h, lang), color = if (active) palette.primary else palette.muted, fontSize = 12.5.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal)
                                            }
                                        }
                                    }
                                }
                            }

                            if (guidanceModel != null) {
                                LunarCalibrationResultCard(
                                    model = guidanceModel, lang = lang, pureAstronomy = pureAstronomy,
                                    onLaunchBreathing = { mode -> draftSnapshot?.let(::saveWithCorrelation); onLaunchBreathing(mode) },
                                    onOpenTarotWithCalibration = { snap -> saveWithCorrelation(snap); onOpenTarotWithCalibration(snap) },
                                )
                            }
                        }

                        HorizontalDivider(color = palette.divider)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (initialSnapshot != null) {
                                OutlinedButton(
                                    onClick = { LunariumHaptics.tickSoftTap(view); onResetSnapshot(); onDismiss() },
                                    shape = RoundedCornerShape(12.dp), border = BorderStroke(0.8.dp, palette.innerBorder),
                                    colors = ButtonDefaults.outlinedButtonColors(containerColor = palette.insetSurface, contentColor = palette.muted),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 9.dp),
                                    modifier = Modifier.weight(0.45f).heightIn(min = 42.dp),
                                ) { Text(MyMoonK10gCopy.resetButton(lang), fontSize = 13.sp, maxLines = 2, softWrap = true, overflow = TextOverflow.Clip, textAlign = TextAlign.Center) }
                            }
                            OutlinedButton(
                                onClick = {
                                    draftSnapshot?.let { snap ->
                                        LunariumHaptics.tickSoftTap(view); saveWithCorrelation(snap); onDismiss()
                                    }
                                },
                                enabled = draftSnapshot != null,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, if (draftSnapshot != null) LunariumColors.AccentGold.copy(alpha = 0.65f) else palette.innerBorder),
                                colors = ButtonDefaults.outlinedButtonColors(containerColor = LunariumColors.AccentGold.copy(alpha = 0.14f), contentColor = LunariumColors.AccentGold),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 42.dp),
                            ) { Text(MyMoonK10gCopy.applyButton(lang), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, softWrap = true, overflow = TextOverflow.Clip, textAlign = TextAlign.Center) }
                        }
            }
        }
    }
}

@Composable
private fun CalibrationPill(label: String, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalMyMoonTextPalette.current
    Surface(
        color = if (selected) palette.badgeBg else palette.insetSurface,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(0.85.dp, if (selected) LunariumColors.AccentGold.copy(alpha = 0.68f) else palette.innerBorder),
        modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable(role = Role.Button, onClick = onClick),
    ) {
        Text(label, color = if (selected) palette.primary else palette.secondary, fontSize = 12.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1, modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp))
    }
}

@Composable
private fun CalibrationSliderRow(label: String, value: Int, onValueChange: (Int) -> Unit) {
    val view = LocalView.current
    val palette = LocalMyMoonTextPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = palette.secondary, fontSize = 12.sp)
            Text("$value", color = palette.primary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { raw ->
                val next = raw.roundToInt().coerceIn(0, 100)
                if (next / 10 != value / 10) LunariumHaptics.tickLensDetent(view)
                onValueChange(next)
            },
            valueRange = 0f..100f,
            colors = SliderDefaults.colors(thumbColor = LunariumColors.AccentGold, activeTrackColor = LunariumColors.AccentGold.copy(alpha = 0.72f), inactiveTrackColor = palette.divider),
        )
    }
}

private fun sliderToScore5(value: Int): Int = when (value.coerceIn(0, 100)) {
    in 0..19 -> 1
    in 20..39 -> 2
    in 40..60 -> 3
    in 61..80 -> 4
    else -> 5
}
