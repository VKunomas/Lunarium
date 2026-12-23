package app.lunarium.ui.components

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.data.CopyCoreStore
import app.lunarium.data.CopyInstallSalt
import app.lunarium.domain.astronomy.*
import app.lunarium.domain.copy.*
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.DirectedVerdictSelection
import app.lunarium.ui.i18n.MyMoonK10gCopy
import app.lunarium.ui.i18n.VerdictThreePartCopy
import app.lunarium.ui.theme.LocalMyMoonTextPalette
import app.lunarium.ui.theme.LunariumColors
import java.util.Calendar
import java.util.TimeZone

internal fun mergeDirectedVerdict(
    base: VerdictThreePartCopy,
    directed: DirectedVerdictSelection?,
    tone: DailyVerdictTone,
    lang: AppLanguage,
): VerdictThreePartCopy {
    if (directed == null) return base
    val lead = if (lang == AppLanguage.RU) when (tone) {
        DailyVerdictTone.RADIANT_FLOW -> "Ясный поток"
        DailyVerdictTone.FOCUSED_MOMENTUM -> "Тонус собранный"
        DailyVerdictTone.BALANCED_HARMONY -> "Темп ровный"
        DailyVerdictTone.GENTLE_REFLECTION -> "Бережный ритм"
    } else when (tone) {
        DailyVerdictTone.RADIANT_FLOW -> "Clear flow"
        DailyVerdictTone.FOCUSED_MOMENTUM -> "Focused momentum"
        DailyVerdictTone.BALANCED_HARMONY -> "Balanced pace"
        DailyVerdictTone.GENTLE_REFLECTION -> "Gentle pacing"
    }
    return base.copy(waveBody = "$lead. ${directed.wave}", blindSpotBody = directed.insight, doBody = directed.action)
}

@Composable
internal fun ThreeNodeShareGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width; val h = size.height; val col = LunariumColors.AccentGold
        val nodeR = size.minDimension * 0.135f; val strokeW = size.minDimension * 0.105f
        val left = Offset(w * 0.24f, h * 0.50f); val topRight = Offset(w * 0.74f, h * 0.22f); val bottomRight = Offset(w * 0.74f, h * 0.78f)
        drawLine(col, left, topRight, strokeWidth = strokeW, cap = StrokeCap.Round)
        drawLine(col, left, bottomRight, strokeWidth = strokeW, cap = StrokeCap.Round)
        drawCircle(col, radius = nodeR, center = left)
        drawCircle(col, radius = nodeR, center = topRight)
        drawCircle(col, radius = nodeR, center = bottomRight)
    }
}

internal fun activeCycleTriggers(context: DailyPersonalContext): Set<CycleTrigger> = buildSet {
    addAll(context.criticalChannels)
    add(context.dominantTrigger)
    if (context.calibrationStateKey != null) add(CycleTrigger.CALIBRATION)
}

internal fun CopyCoreStore.recentIdsExcludingToday(surface: CopySurface, today: Int): Set<String> {
    val shownToday = todayShownMeta(today, surface)?.variantId
    return if (shownToday == null) recentIds(surface, today) else recentIds(surface, today) - shownToday
}

internal fun EveningEchoMatch.toFeedbackAccuracy(): FeedbackAccuracy = when (this) {
    EveningEchoMatch.SPOT_ON -> FeedbackAccuracy.SPOT_ON
    EveningEchoMatch.PARTIAL -> FeedbackAccuracy.PARTIAL
    EveningEchoMatch.DIFFERENT -> FeedbackAccuracy.DIFFERENT
}

internal fun buildMyMoonDailyContext(
    context: Context,
    copyCoreStore: CopyCoreStore,
    evaluation: BirthDateEvaluation,
    synthesis: PersonalDailySynthesis,
    todayMillis: Long,
    perceptionMode: PerceptionMode,
    guidanceVoice: GuidanceVoice,
    activeCalibration: LunarCalibrationSnapshot?,
): DailyPersonalContext {
    val localEpochDay = CopyDay.localEpochDay(todayMillis, TimeZone.getDefault())
    val birthEpochDay = CopyDay.civilEpochDay(evaluation.ymdStorage)
    val personSeed = CopySeed.personSeed(birthEpochDay, CopyInstallSalt.get(context))
    val moonInfo = MoonCalculator.info(todayMillis)
    val daysToReturn = PersonalResonanceMath.computeSnapshot(evaluation.ymdStorage, todayMillis)?.daysUntilNextReturn
    val window = IntradayLunarWindow.forHour(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
    val dailyArcanaIndex = if (perceptionMode == PerceptionMode.SCIENCE) null else synthesis.arcanaIndex
    return DailyPersonalContextBuilder.build(
        personSeed = personSeed,
        birthEpochDay = birthEpochDay,
        localEpochDay = localEpochDay,
        phaseIndex = synthesis.todayPhaseIndex,
        lunarDay = synthesis.lunarDay,
        illumination = moonInfo.illum,
        daysToReturn = daysToReturn,
        biorhythmSnapshot = synthesis.biorhythm,
        windowKey = window.key,
        perceptionModeKey = perceptionMode.name,
        voiceKey = guidanceVoice.key,
        calibrationStateKey = activeCalibration?.stateTag?.key,
        dailyArcanaIndex = dailyArcanaIndex,
        learning = copyCoreStore.loadLearningProfile(),
    )
}

@Composable
internal fun VerdictArcanaBridgeBlock(
    text: String,
    lang: AppLanguage,
    modifier: Modifier = Modifier,
) {
    val textPalette = LocalMyMoonTextPalette.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(LunariumColors.AccentGold.copy(alpha = 0.08f))
            .border(0.7.dp, LunariumColors.AccentGold.copy(alpha = 0.34f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = if (lang == AppLanguage.RU) "Мост к аркану дня" else "Bridge to daily card",
            color = LunariumColors.AccentGold,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = text,
            color = textPalette.primary.copy(alpha = 0.90f),
            fontSize = 12.5.sp,
            lineHeight = 18.sp,
        )
    }
}

@Composable
internal fun VerdictFeedbackFooter(
    lang: AppLanguage,
    selectedFeedback: VerdictFeedback?,
    canUseAnotherAngle: Boolean,
    alternateUsed: Boolean,
    onFeedback: (VerdictFeedback) -> Unit,
    onAnotherAngle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val textPalette = LocalMyMoonTextPalette.current
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                VerdictFeedbackTextAction(
                    label = MyMoonK10gCopy.verdictFeedbackLabel(VerdictFeedback.RESONATES, lang),
                    selected = selectedFeedback == VerdictFeedback.RESONATES,
                    onClick = {
                        LunariumHaptics.tickSoftTap(view)
                        onFeedback(VerdictFeedback.RESONATES)
                    },
                )
                VerdictFeedbackTextAction(
                    label = MyMoonK10gCopy.verdictFeedbackLabel(VerdictFeedback.NOT_ME, lang),
                    selected = selectedFeedback == VerdictFeedback.NOT_ME,
                    onClick = {
                        LunariumHaptics.tickSoftTap(view)
                        onFeedback(VerdictFeedback.NOT_ME)
                    },
                )
            }
            if (selectedFeedback == VerdictFeedback.NOT_ME && canUseAnotherAngle && !alternateUsed) {
                Text(
                    text = MyMoonK10gCopy.verdictAnotherAngleLabel(lang),
                    color = LunariumColors.AccentGold,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button) {
                            LunariumHaptics.tickSoftTap(view)
                            onAnotherAngle()
                        }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                )
            }
        }
        val ack = when {
            alternateUsed -> if (lang == AppLanguage.RU) "Открыт другой ракурс на сегодня" else "Showing another angle for today"
            selectedFeedback == VerdictFeedback.RESONATES -> if (lang == AppLanguage.RU) "Спасибо — учтём это в подаче" else "Noted — we'll keep this tone in mind"
            selectedFeedback == VerdictFeedback.NOT_ME -> if (lang == AppLanguage.RU) "Принято — скорректируем подачу" else "Noted — we'll adjust the tone"
            else -> null
        }
        if (ack != null) {
            Text(
                text = ack,
                color = textPalette.muted,
                fontSize = 11.5.sp,
                lineHeight = 15.5.sp,
            )
        }
    }
}

@Composable
private fun VerdictFeedbackTextAction(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val textPalette = LocalMyMoonTextPalette.current
    Text(
        text = label,
        color = if (selected) LunariumColors.AccentGold else textPalette.muted,
        fontSize = 12.sp,
        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 4.dp),
    )
}

@Composable
internal fun EchoSelectionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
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

@Composable
internal fun EchoSavedBanner(
    text: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(LunariumColors.AccentGold.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
            .border(0.8.dp, LunariumColors.AccentGold.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text("✓ $text", color = LunariumColors.AccentGold, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}
