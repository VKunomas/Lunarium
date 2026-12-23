package app.lunarium.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.data.CopyCoreStore
import app.lunarium.data.CopyInstallSalt
import app.lunarium.data.JournalMood
import app.lunarium.data.UserProfilePrefs
import app.lunarium.domain.astronomy.*
import app.lunarium.domain.copy.*
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.MyMoonK10Copy
import app.lunarium.ui.i18n.MyMoonK10cVerdictCopy
import app.lunarium.ui.i18n.myMoonK10cCopyFor
import app.lunarium.ui.moon.MoonDiskCanvas
import app.lunarium.ui.theme.LocalMyMoonTextPalette
import app.lunarium.ui.theme.LunariumColors
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Journal entry editor card with live textured MoonDiskCanvas, reflection prompt,
 * optional verdict quote chip, mood pills, and note input.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JournalEditorCard(
    copy: MyMoonK10Copy,
    locale: Locale,
    liveMoon: MoonInfo,
    isEditingExisting: Boolean,
    selectedMood: JournalMood,
    note: String,
    onMoodChange: (JournalMood) -> Unit,
    onNoteChange: (String) -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onCancel: () -> Unit,
    lang: AppLanguage = AppLanguage.RU,
    activeLens: VerdictFocusLens = VerdictFocusLens.GENERAL,
    gender: ProfileGender = ProfileGender.UNSPECIFIED,
    verdictQuote: String? = null,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val k10cCopy = remember(lang) { myMoonK10cCopyFor(lang) }
    val copyStore = remember(context) { CopyCoreStore(context) }
    val nowMillis = remember { System.currentTimeMillis() }
    val localEpochDay = remember(nowMillis) { CopyDay.localEpochDay(nowMillis, TimeZone.getDefault()) }
    val liveLunarDay = remember(liveMoon.age) { floor(liveMoon.age).toInt().coerceIn(0, 29) + 1 }
    val liveIllumPct = remember(liveMoon.illum) { (liveMoon.illum * 100.0).roundToInt().coerceIn(0, 100) }
    val liveDayLabel = remember(copy.passportLunarDayTemplate, liveLunarDay, locale) {
        String.format(locale, copy.passportLunarDayTemplate, liveLunarDay)
    }
    val promptSelection = remember(context, lang, liveMoon.nameIndex, liveLunarDay, localEpochDay, activeLens) {
        val profile = UserProfilePrefs.load(context)
        val birthDay = CopyDay.civilEpochDay(profile.birthYmd)
        val personSeed = CopySeed.personSeed(birthDay, CopyInstallSalt.get(context))
        val birthNoon = profile.birthYmd?.let { LunarCalendarMath.parseAndValidateBirthDate(it, isRussianFormat = false) }
        val synthesis = birthNoon?.let { PersonalTarotMath.computeDailySynthesis(it, nowMillis) }
        val isScience = profile.perceptionMode == PerceptionMode.SCIENCE
        val learning = copyStore.loadLearningProfile()
        val copyCtx = DailyPersonalContextBuilder.build(
            personSeed = personSeed,
            birthEpochDay = birthDay,
            localEpochDay = localEpochDay,
            phaseIndex = liveMoon.nameIndex,
            lunarDay = liveLunarDay,
            illumination = liveMoon.illum,
            daysToReturn = null,
            biorhythmSnapshot = synthesis?.biorhythm,
            windowKey = IntradayLunarWindow.forHour(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)).key,
            perceptionModeKey = if (isScience) DailyPersonalContext.SCIENCE_MODE_KEY else profile.perceptionMode.name,
            voiceKey = profile.guidanceVoice.key,
            calibrationStateKey = null,
            dailyArcanaIndex = if (isScience) null else synthesis?.arcanaIndex,
            learning = learning,
        )
        MyMoonK10cVerdictCopy.selectJournalPrompt(
            context = copyCtx,
            lang = lang,
            recentIds = copyStore.recentIds(CopySurface.JOURNAL, localEpochDay),
            avoidForms = copyStore.avoidForms(CopySurface.JOURNAL, localEpochDay),
            learning = learning,
        )
    }
    LaunchedEffect(promptSelection.id, localEpochDay) {
        copyStore.recordExposure(
            CopySurface.JOURNAL,
            promptSelection.id,
            promptSelection.form,
            promptSelection.axis,
            promptSelection.tone,
            localEpochDay,
        )
    }
    val reflectionPrompt = promptSelection.text
    val trimmedQuote = remember(verdictQuote) { verdictQuote?.trim().orEmpty() }
    val palette = LocalMyMoonTextPalette.current

    Surface(
        color = palette.cardSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, LunariumColors.AccentGold.copy(alpha = 0.38f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isEditingExisting) copy.journalEditTitle else copy.journalAddButton,
                    color = LunariumColors.AccentGold,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = liveDayLabel,
                            color = palette.secondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                        )
                        Text(
                            text = "$liveIllumPct%",
                            color = LunariumColors.AccentGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            style = TextStyle(fontFeatureSettings = "tnum"),
                        )
                    }
                    MoonDiskCanvas(
                        phase = liveMoon.phase,
                        illum = liveMoon.illum,
                        diskSize = 44.dp,
                        renderSizePx = 192,
                        interactive = false,
                        animateIdle = false,
                        accessibilityLabel = "$liveDayLabel · $liveIllumPct%",
                    )
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                JournalMood.entries.forEach { mood ->
                    val selected = mood == selectedMood
                    Surface(
                        color = if (selected) LunariumColors.AccentGold.copy(alpha = 0.20f) else palette.insetSurface,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, if (selected) LunariumColors.AccentGold else palette.innerBorder),
                        modifier = Modifier.clip(RoundedCornerShape(999.dp)).clickable(role = Role.RadioButton) { onMoodChange(mood) },
                    ) {
                        Text(
                            text = copy.moodLabels[mood.name] ?: mood.name,
                            color = if (selected) LunariumColors.AccentGold else palette.secondary,
                            fontSize = 11.5.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }
            Surface(
                color = palette.insetSurface,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(0.75.dp, palette.innerBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = k10cCopy.journalPromptLabel,
                        color = LunariumColors.AccentGold.copy(alpha = 0.85f),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.4.sp,
                    )
                    Text(
                        text = reflectionPrompt,
                        color = palette.secondary,
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp,
                    )
                }
            }
            if (trimmedQuote.isNotEmpty()) {
                Surface(
                    color = LunariumColors.AccentGold.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, LunariumColors.AccentGold.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(role = Role.Button) {
                            LunariumHaptics.tickSoftTap(view)
                            val updated = when {
                                note.isBlank() -> trimmedQuote
                                note.contains(trimmedQuote) -> note
                                else -> "${note.trimEnd()}\n$trimmedQuote"
                            }
                            onNoteChange(updated)
                        },
                ) {
                    Text(
                        text = k10cCopy.journalUseVerdictQuoteChip,
                        color = LunariumColors.AccentGold,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                    )
                }
            }
            OutlinedTextField(
                value = note,
                onValueChange = onNoteChange,
                placeholder = { Text(copy.journalNotePlaceholder, color = palette.muted, fontSize = 13.sp) },
                minLines = 3,
                maxLines = 5,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LunariumColors.AccentGold,
                    unfocusedBorderColor = palette.innerBorder,
                    focusedTextColor = palette.primary,
                    unfocusedTextColor = palette.primary,
                    cursorColor = LunariumColors.AccentGold,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                if (isEditingExisting) TextButton(onClick = onDelete) { Text(copy.journalDeleteButton, color = Color(0xFFE58D8D), fontSize = 12.5.sp) } else Spacer(Modifier.width(1.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onCancel) { Text(copy.journalCancelButton, color = palette.muted, fontSize = 12.5.sp) }
                    OutlinedButton(
                        onClick = {
                            if (note.isNotBlank()) copyStore.recordWeakPositive(localEpochDay, CopySurface.JOURNAL)
                            onSave()
                        },
                        border = BorderStroke(1.dp, LunariumColors.AccentGold),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = LunariumColors.AccentGold),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    ) { Text(copy.journalSaveButton, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold) }
                }
            }
        }
    }
}
