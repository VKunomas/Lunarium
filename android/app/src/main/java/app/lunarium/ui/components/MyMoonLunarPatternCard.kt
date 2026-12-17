package app.lunarium.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.data.LunarJournalEntry
import app.lunarium.domain.astronomy.*
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.i18n.MyMoonK10cVerdictCopy
import app.lunarium.ui.i18n.localeFor
import app.lunarium.ui.i18n.myMoonK10CopyFor
import app.lunarium.ui.i18n.myMoonK10cCopyFor
import app.lunarium.ui.theme.LunariumColors

/**
 * Calm Luxury Personal Lunar Pattern card enriched by local journal entries and calibration snapshots.
 */
@Composable
fun MyMoonLunarPatternCard(
    entries: List<LunarJournalEntry>,
    lang: AppLanguage,
    gender: ProfileGender,
    strings: LunariumStrings,
    modifier: Modifier = Modifier,
    calibrationHistory: List<LunarCalibrationSnapshot> = emptyList(),
) {
    val k10cCopy = remember(lang) { myMoonK10cCopyFor(lang) }
    val k10Copy = remember(lang) { myMoonK10CopyFor(lang) }
    val locale = remember(lang) { localeFor(lang) }

    val pattern = remember(entries, calibrationHistory) {
        val journalObs = entries.map { entry ->
            val mood = PatternMood.entries.firstOrNull { it.name == entry.mood.name } ?: PatternMood.CALM
            PatternObservation(phaseNameIndex = entry.phaseNameIndex, lunarDay = entry.lunarDay, mood = mood)
        }
        val calibrationObs = LunarPatternMath.observationsFromCalibrations(calibrationHistory)
        LunarPatternMath.analyze(journalObs + calibrationObs)
    }

    Surface(
        color = LunariumColors.SurfaceGlass,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(0.9.dp, LunariumColors.Border),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = k10cCopy.patternTitle,
                color = LunariumColors.Text,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            if (!pattern.isReady) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    for (idx in 0 until pattern.requiredEntries) {
                        val filled = idx < pattern.totalEntries
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(if (filled) LunariumColors.AccentGold else LunariumColors.SurfaceElevated)
                                .border(1.dp, if (filled) LunariumColors.AccentGold else LunariumColors.Border, CircleShape),
                        )
                    }
                }
                val progressText = remember(k10cCopy.patternProgressTemplate, pattern.totalEntries, pattern.requiredEntries, locale) {
                    String.format(locale, k10cCopy.patternProgressTemplate, pattern.totalEntries, pattern.requiredEntries)
                }
                Text(progressText, color = LunariumColors.Text.copy(alpha = 0.90f), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Text(k10cCopy.patternNoDataHint, color = LunariumColors.Muted, fontSize = 12.sp, lineHeight = 17.sp)
            } else {
                val energyIdx = pattern.highEnergyPhaseIndex
                if (energyIdx != null && strings.phases.isNotEmpty()) {
                    val phaseName = strings.phases[energyIdx.coerceIn(0, strings.phases.lastIndex)]
                    Text(MyMoonK10cVerdictCopy.patternEnergySummary(lang, gender, phaseName, pattern.highEnergySharePercent), color = LunariumColors.Text.copy(alpha = 0.92f), fontSize = 13.sp, lineHeight = 18.5.sp)
                }

                val calmIdx = pattern.calmPhaseIndex
                if (calmIdx != null && strings.phases.isNotEmpty()) {
                    val phaseName = strings.phases[calmIdx.coerceIn(0, strings.phases.lastIndex)]
                    Text(MyMoonK10cVerdictCopy.patternCalmSummary(lang, gender, phaseName, pattern.calmSharePercent), color = LunariumColors.AccentSilver, fontSize = 13.sp, lineHeight = 18.5.sp)
                }

                if (energyIdx == null && calmIdx == null) {
                    Text(k10cCopy.patternNoDataHint, color = LunariumColors.Muted, fontSize = 12.5.sp)
                }

                HorizontalDivider(color = LunariumColors.Border)

                val topPhaseIdx = pattern.topPhaseIndex
                if (topPhaseIdx != null && strings.phases.isNotEmpty()) {
                    val topPhaseName = strings.phases[topPhaseIdx.coerceIn(0, strings.phases.lastIndex)]
                    Text(String.format(locale, k10cCopy.patternTopPhaseTemplate, topPhaseName), color = LunariumColors.Muted, fontSize = 12.sp)
                }

                val dominantMood = pattern.dominantMood
                if (dominantMood != null) {
                    val moodLabel = k10Copy.moodLabels[dominantMood.name] ?: dominantMood.name
                    Text(String.format(locale, k10cCopy.patternDominantMoodTemplate, moodLabel), color = LunariumColors.AccentGold, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}
