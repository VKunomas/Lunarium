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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.lunarium.domain.astronomy.*
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.i18n.MyMoonK10gCopy
import app.lunarium.ui.theme.LunariumColors
import java.util.Calendar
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
    val view = LocalView.current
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

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(modifier = Modifier.fillMaxSize().background(Color(0xE8050814))) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp)) {
                Surface(
                    color = LunariumColors.SurfaceElevated, shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, LunariumColors.Border), modifier = Modifier.fillMaxSize(),
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 14.dp, top = 16.dp, bottom = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(MyMoonK10gCopy.calibrationSheetTitle(lang), color = LunariumColors.Text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${MyMoonK10gCopy.quickPulseTitle(lang)} · ${MyMoonK10gCopy.quickPulseHint(lang)}", color = LunariumColors.Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            LunariumCloseCircleButton(contentDescription = strings.close, onClick = onDismiss)
                        }
                        HorizontalDivider(color = LunariumColors.Border)

                        Column(
                            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(MyMoonK10gCopy.statePrompt(lang), color = LunariumColors.Text, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                CalibrationStateTag.entries.forEach { tag ->
                                    CalibrationPill(MyMoonK10gCopy.stateLabel(tag, lang), stateTag == tag) {
                                        LunariumHaptics.tickSoftTap(view); stateTag = tag
                                    }
                                }
                            }

                            Text(MyMoonK10gCopy.aimPrompt(lang), color = LunariumColors.Text, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                                CalibrationAimTag.entries.forEach { tag ->
                                    CalibrationPill(MyMoonK10gCopy.aimLabel(tag, lang), aimTag == tag) {
                                        LunariumHaptics.tickSoftTap(view); aimTag = tag
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                    .background(Color(0x3D12182D)).border(0.7.dp, LunariumColors.Border, RoundedCornerShape(12.dp))
                                    .clickable(role = Role.Button) { LunariumHaptics.tickSoftTap(view); deepExpanded = !deepExpanded }
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(MyMoonK10gCopy.deepToggleLabel(deepExpanded, lang), color = LunariumColors.AccentSilver, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                                Text(if (deepExpanded) "▴" else "▾", color = LunariumColors.Muted, fontSize = 12.sp)
                            }

                            AnimatedVisibility(visible = deepExpanded) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    val (bodyLbl, clarityLbl, groundLbl) = MyMoonK10gCopy.sliderLabels(lang)
                                    CalibrationSliderRow(bodyLbl, bodyEnergy) { bodyEnergy = it }
                                    CalibrationSliderRow(clarityLbl, mentalClarity) { mentalClarity = it }
                                    CalibrationSliderRow(groundLbl, emotionalGrounding) { emotionalGrounding = it }

                                    Text(MyMoonK10gCopy.pressurePrompt(lang), color = LunariumColors.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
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

                                    Text(MyMoonK10gCopy.needPrompt(lang), color = LunariumColors.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        CalibrationNeedTag.entries.forEach { tag ->
                                            CalibrationPill(MyMoonK10gCopy.needLabel(tag, lang), needTag == tag) {
                                                LunariumHaptics.tickSoftTap(view); needTag = if (needTag == tag) null else tag
                                            }
                                        }
                                    }

                                    Text(MyMoonK10gCopy.horizonPrompt(lang), color = LunariumColors.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        CalibrationHorizon.entries.forEach { h ->
                                            val active = horizon == h
                                            Box(
                                                modifier = Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                                                    .background(if (active) Color(0x52161C30) else Color(0x300F1422))
                                                    .border(0.85.dp, if (active) LunariumColors.AccentGold.copy(alpha = 0.65f) else LunariumColors.Border, RoundedCornerShape(12.dp))
                                                    .clickable(role = Role.RadioButton) { LunariumHaptics.tickLensDetent(view); horizon = h }
                                                    .padding(vertical = 9.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Text(MyMoonK10gCopy.horizonLabel(h, lang), color = if (active) LunariumColors.Text else LunariumColors.Muted, fontSize = 12.5.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal)
                                            }
                                        }
                                    }
                                }
                            }

                            if (guidanceModel != null) {
                                LunarCalibrationResultCard(
                                    model = guidanceModel, lang = lang, pureAstronomy = pureAstronomy,
                                    onLaunchBreathing = { mode -> draftSnapshot?.let(onSaveSnapshot); onLaunchBreathing(mode) },
                                    onOpenTarotWithCalibration = { snap -> onSaveSnapshot(snap); onOpenTarotWithCalibration(snap) },
                                )
                            }
                        }

                        HorizontalDivider(color = LunariumColors.Border)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            if (initialSnapshot != null) {
                                OutlinedButton(
                                    onClick = { LunariumHaptics.tickSoftTap(view); onResetSnapshot(); onDismiss() },
                                    shape = RoundedCornerShape(12.dp), border = BorderStroke(0.8.dp, LunariumColors.Border),
                                    colors = ButtonDefaults.outlinedButtonColors(containerColor = LunariumColors.SurfaceGlass, contentColor = LunariumColors.Muted),
                                    modifier = Modifier.weight(0.42f),
                                ) { Text(MyMoonK10gCopy.resetButton(lang), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            }
                            OutlinedButton(
                                onClick = {
                                    draftSnapshot?.let { snap ->
                                        LunariumHaptics.tickSoftTap(view); onSaveSnapshot(snap); onDismiss()
                                    }
                                },
                                enabled = draftSnapshot != null,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, if (draftSnapshot != null) LunariumColors.AccentGold.copy(alpha = 0.65f) else LunariumColors.Border),
                                colors = ButtonDefaults.outlinedButtonColors(containerColor = LunariumColors.AccentGold.copy(alpha = 0.14f), contentColor = LunariumColors.AccentGold),
                                modifier = Modifier.weight(1f),
                            ) { Text(MyMoonK10gCopy.applyButton(lang), fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalibrationPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        color = if (selected) Color(0x56161D32) else Color(0x300F1422),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(0.85.dp, if (selected) LunariumColors.AccentGold.copy(alpha = 0.68f) else LunariumColors.Border),
        modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable(role = Role.Button, onClick = onClick),
    ) {
        Text(label, color = if (selected) LunariumColors.Text else LunariumColors.AccentSilver, fontSize = 12.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1, modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp))
    }
}

@Composable
private fun CalibrationSliderRow(label: String, value: Int, onValueChange: (Int) -> Unit) {
    val view = LocalView.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = LunariumColors.AccentSilver, fontSize = 12.sp)
            Text("$value", color = LunariumColors.Text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { raw ->
                val next = raw.roundToInt().coerceIn(0, 100)
                if (next / 10 != value / 10) LunariumHaptics.tickLensDetent(view)
                onValueChange(next)
            },
            valueRange = 0f..100f,
            colors = SliderDefaults.colors(thumbColor = LunariumColors.AccentGold, activeTrackColor = LunariumColors.AccentGold.copy(alpha = 0.72f), inactiveTrackColor = LunariumColors.Border),
        )
    }
}
