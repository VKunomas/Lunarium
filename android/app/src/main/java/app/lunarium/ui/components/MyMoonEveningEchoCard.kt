package app.lunarium.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.data.CopyCoreStore
import app.lunarium.data.JournalMood
import app.lunarium.data.LunarJournalEntry
import app.lunarium.data.LunarJournalStore
import app.lunarium.domain.astronomy.*
import app.lunarium.domain.copy.CopyDay
import app.lunarium.domain.copy.CopySurface
import app.lunarium.domain.copy.DailyPersonalContext
import app.lunarium.domain.copy.FeedbackDetail
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.i18n.MyMoonK10Copy
import app.lunarium.ui.i18n.MyMoonK10gCopy
import app.lunarium.ui.i18n.myMoonK10cCopyFor
import app.lunarium.ui.theme.DarkLeatherTextPalette
import app.lunarium.ui.theme.MyMoonLeatherCard
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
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
    dailyContext: DailyPersonalContext? = null,
    copyCoreStore: CopyCoreStore? = null,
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
    val promptSelection = remember(dailyContext, guidanceVoice, lang, copyCoreStore) {
        dailyContext?.let { ctx ->
            MyMoonK10gCopy.selectEveningEchoPrompt(
                context = ctx, voice = guidanceVoice, lang = lang,
                recentIds = copyCoreStore?.recentIdsExcludingToday(CopySurface.ECHO, ctx.localEpochDay).orEmpty(),
                avoidForms = copyCoreStore?.avoidForms(CopySurface.ECHO, ctx.localEpochDay).orEmpty(),
                learning = copyCoreStore?.loadLearningProfile(),
            )
        }
    }
    LaunchedEffect(dailyContext?.localEpochDay, promptSelection?.id) {
        val ctx = dailyContext ?: return@LaunchedEffect
        val sel = promptSelection ?: return@LaunchedEffect
        copyCoreStore?.recordExposure(CopySurface.ECHO, sel.id, sel.form, sel.axis, sel.tone, ctx.localEpochDay)
    }
    val reflectionPrompt = promptSelection?.text ?: remember(guidanceVoice, gender, hourNow, activeCalibration, lang) {
        val prompt = LunarCalibrationMath.eveningEchoPrompt(
            voice = guidanceVoice, gender = gender,
            window = IntradayLunarWindow.forHour(hourNow), activeCalibration = activeCalibration,
        )
        MyMoonK10gCopy.eveningEchoPromptText(prompt, lang)
    }

    var selectedMatch by remember { mutableStateOf<EveningEchoMatch?>(null) }
    var selectedDetail by remember { mutableStateOf<FeedbackDetail?>(null) }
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
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                )
                if (tonightPhase.isNotBlank()) {
                    Text(tonightPhase, color = textPalette.muted, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            if (isSaved) {
                EchoSavedBanner(text = k10cCopy.eveningEchoSavedToast)
            } else {
                Text(
                    text = MyMoonK10gCopy.eveningEchoAccuracyQuestion(lang),
                    color = textPalette.primary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 19.sp,
                )

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    EveningEchoMatch.entries.forEach { match ->
                        val active = selectedMatch == match
                        val label = k10cCopy.eveningEchoMatchLabels[match] ?: match.name
                        EchoSelectionChip(label = label, selected = active) {
                            LunariumHaptics.tickSoftTap(view)
                            selectedMatch = match
                        }
                    }
                }

                val chosenMatch = selectedMatch
                if (chosenMatch != null) {
                    Text(MyMoonK10gCopy.eveningEchoDetailPrompt(lang), color = textPalette.muted, fontSize = 12.sp)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        FeedbackDetail.entries.forEach { detail ->
                            val active = selectedDetail == detail
                            EchoSelectionChip(label = MyMoonK10gCopy.feedbackDetailLabel(detail, lang), selected = active) {
                                LunariumHaptics.tickSoftTap(view)
                                selectedDetail = if (active) null else detail
                            }
                        }
                    }

                    Text(reflectionPrompt, color = textPalette.primary.copy(alpha = 0.90f), fontSize = 13.sp, lineHeight = 18.5.sp)
                    Text(k10cCopy.eveningEchoMoodPrompt, color = textPalette.muted, fontSize = 12.5.sp)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        JournalMood.entries.forEach { mood ->
                            val moodLabel = copy.moodLabels[mood.name] ?: mood.name
                            EchoSelectionChip(label = moodLabel, selected = false) {
                                LunariumHaptics.tickSoftTap(view)
                                val now = System.currentTimeMillis()
                                val ymd = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(now))
                                val info = MoonCalculator.info(now)
                                val matchText = k10cCopy.eveningEchoMatchLabels[chosenMatch] ?: chosenMatch.name
                                val detailText = selectedDetail?.let { MyMoonK10gCopy.feedbackDetailLabel(it, lang) }
                                val noteText = if (detailText != null) "${k10cCopy.eveningEchoTitle}: $matchText · $detailText" else "${k10cCopy.eveningEchoTitle}: $matchText"
                                val entry = LunarJournalEntry(
                                    id = "evening_echo_$ymd", ymd = ymd, epochMillis = now, phaseNameIndex = info.nameIndex,
                                    illumPercent = (info.illum * 100.0).roundToInt().coerceIn(0, 100),
                                    lunarDay = floor(info.age).toInt().coerceIn(0, 29) + 1, mood = mood,
                                    note = noteText, updatedAtMillis = now,
                                    echoAccuracy = chosenMatch.name, echoDetail = selectedDetail?.name,
                                )
                                val updated = LunarJournalStore.upsert(context, entry)
                                val localDay = dailyContext?.localEpochDay ?: CopyDay.localEpochDay(now, TimeZone.getDefault())
                                val triggers = dailyContext?.let(::activeCycleTriggers).orEmpty()
                                copyCoreStore?.recordEveningEcho(localDay, chosenMatch.toFeedbackAccuracy(), selectedDetail, triggers)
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
