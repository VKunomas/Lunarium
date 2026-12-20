package app.lunarium.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.data.JournalMood
import app.lunarium.data.LunarJournalEntry
import app.lunarium.data.LunarJournalStore
import app.lunarium.domain.astronomy.*
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.i18n.MyMoonK10Copy
import app.lunarium.ui.i18n.MyMoonK10gCopy
import app.lunarium.ui.i18n.myMoonK10cCopyFor
import app.lunarium.ui.theme.DarkLeatherTextPalette
import app.lunarium.ui.theme.LocalMyMoonTextPalette
import app.lunarium.ui.theme.LunariumColors
import app.lunarium.ui.theme.MyMoonLeatherCard
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Calm voice-aware Evening Echo reflection card, visible automatically from 19:00 local time.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MyMoonEveningEchoCard(
    lang: AppLanguage,
    gender: ProfileGender,
    strings: LunariumStrings,
    copy: MyMoonK10Copy,
    onSaved: (Int) -> Unit,
    modifier: Modifier = Modifier,
    forceVisibleForPreview: Boolean = false,
    guidanceVoice: GuidanceVoice = GuidanceVoice.WARM,
    activeCalibration: LunarCalibrationSnapshot? = null,
    @Suppress("UNUSED_PARAMETER") pureAstronomy: Boolean = false,
) {
    val hourNow = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val isEvening = remember(forceVisibleForPreview, hourNow) { forceVisibleForPreview || hourNow >= 19 }
    if (!isEvening) return

    val context = LocalContext.current
    val view = LocalView.current
    val k10cCopy = remember(lang) { myMoonK10cCopyFor(lang) }
    val tonightPhase = remember(strings) {
        val info = MoonCalculator.info(System.currentTimeMillis())
        strings.phases.getOrElse(info.nameIndex.coerceIn(0, strings.phases.lastIndex)) { "" }
    }
    val promptText = remember(guidanceVoice, gender, hourNow, activeCalibration, lang) {
        val prompt = LunarCalibrationMath.eveningEchoPrompt(
            voice = guidanceVoice,
            gender = gender,
            window = IntradayLunarWindow.forHour(hourNow),
            activeCalibration = activeCalibration,
        )
        MyMoonK10gCopy.eveningEchoPromptText(prompt, lang)
    }

    var selectedMatch by remember { mutableStateOf<EveningEchoMatch?>(null) }
    var isSaved by remember { mutableStateOf(false) }

    val textPalette = DarkLeatherTextPalette

    MyMoonLeatherCard(
        cornerRadius = 16.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = k10cCopy.eveningEchoTitle,
                    color = textPalette.sectionHeaderGold,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                if (tonightPhase.isNotBlank()) {
                    Text(tonightPhase, color = textPalette.muted, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            if (isSaved) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(LunariumColors.AccentGold.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                        .border(0.8.dp, LunariumColors.AccentGold.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Text("✓ ${k10cCopy.eveningEchoSavedToast}", color = LunariumColors.AccentGold, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            } else {
                Text(promptText, color = textPalette.primary, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, lineHeight = 19.sp)

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    EveningEchoMatch.entries.forEach { match ->
                        val active = selectedMatch == match
                        val label = k10cCopy.eveningEchoMatchLabels[match] ?: match.name
                        EchoChip(label = label, selected = active) {
                            LunariumHaptics.tickSoftTap(view)
                            selectedMatch = match
                        }
                    }
                }

                val chosenMatch = selectedMatch
                if (chosenMatch != null) {
                    Text(k10cCopy.eveningEchoMoodPrompt, color = textPalette.muted, fontSize = 12.5.sp)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        JournalMood.entries.forEach { mood ->
                            val moodLabel = copy.moodLabels[mood.name] ?: mood.name
                            EchoChip(label = moodLabel, selected = false) {
                                LunariumHaptics.tickSoftTap(view)
                                val now = System.currentTimeMillis()
                                val ymd = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(now))
                                val info = MoonCalculator.info(now)
                                val matchText = k10cCopy.eveningEchoMatchLabels[chosenMatch] ?: chosenMatch.name
                                val entry = LunarJournalEntry(
                                    id = "evening_echo_$ymd", ymd = ymd, epochMillis = now, phaseNameIndex = info.nameIndex,
                                    illumPercent = (info.illum * 100.0).roundToInt().coerceIn(0, 100),
                                    lunarDay = floor(info.age).toInt().coerceIn(0, 29) + 1, mood = mood,
                                    note = "${k10cCopy.eveningEchoTitle}: $matchText", updatedAtMillis = now,
                                )
                                val updated = LunarJournalStore.upsert(context, entry)
                                isSaved = true
                                onSaved(updated.size)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EchoChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val textPalette = LocalMyMoonTextPalette.current
    Surface(
        color = if (selected) textPalette.badgeBg else textPalette.insetSurface,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(0.9.dp, if (selected) LunariumColors.AccentGold.copy(alpha = 0.65f) else textPalette.innerBorder),
        modifier = Modifier
            .height(LUNARIUM_CONTROL_HEIGHT)
            .clip(RoundedCornerShape(999.dp))
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp),
        ) {
            Text(
                text = label,
                color = if (selected) textPalette.primary else textPalette.secondary,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
