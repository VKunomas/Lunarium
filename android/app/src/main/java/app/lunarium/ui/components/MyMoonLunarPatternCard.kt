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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.data.CopyCoreStore
import app.lunarium.data.LunarJournalEntry
import app.lunarium.data.LunarJournalStore
import app.lunarium.data.LunarTarotMirrorStore
import app.lunarium.domain.astronomy.*
import app.lunarium.domain.copy.CopyLearningProfile
import app.lunarium.domain.copy.ExtractiveWordMirror
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.i18n.MyMoonK10cVerdictCopy
import app.lunarium.ui.i18n.MyMoonK10gCopy
import app.lunarium.ui.i18n.localeFor
import app.lunarium.ui.i18n.myMoonK10CopyFor
import app.lunarium.ui.i18n.myMoonK10cCopyFor
import app.lunarium.ui.theme.DarkLeatherTextPalette
import app.lunarium.ui.theme.LunariumColors
import app.lunarium.ui.theme.MyMoonLeatherCard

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
    @Suppress("UNUSED_PARAMETER") pureAstronomy: Boolean = false,
) {
    val context = LocalContext.current
    val k10cCopy = remember(lang) { myMoonK10cCopyFor(lang) }
    val k10Copy = remember(lang) { myMoonK10CopyFor(lang) }
    val locale = remember(lang) { localeFor(lang) }
    val learningInsight = remember(context, lang, entries.size, calibrationHistory.size) {
        val summary = CopyCoreStore(context).loadLearningProfile().summarize()
        if (summary.totalSignals >= CopyLearningProfile.MIN_SUMMARY_SIGNALS) {
            MyMoonK10gCopy.formatLearningInsight(summary, lang)
        } else {
            null
        }
    }
    val mirrorLine = remember(context, lang, entries) {
        val isRu = lang == AppLanguage.RU
        val notes = runCatching {
            val journalNotes = LunarJournalStore.load(context).map { it.note }
            val tarotNotes = LunarTarotMirrorStore(context).loadAll().flatMap { listOf(it.note, it.outcomeNote) }
            (journalNotes + tarotNotes).filter { it.isNotBlank() }
        }.getOrDefault(entries.map { it.note }.filter { it.isNotBlank() })
        val mirrors = ExtractiveWordMirror.extractTopMirrors(notes, maxCount = 3, minOccurrences = 2, isRu = isRu)
        ExtractiveWordMirror.formatMirrorLine(mirrors, isRu = isRu)
    }

    val pattern = remember(entries, calibrationHistory) {
        val journalObs = entries.map { entry ->
            val mood = PatternMood.entries.firstOrNull { it.name == entry.mood.name } ?: PatternMood.CALM
            PatternObservation(phaseNameIndex = entry.phaseNameIndex, lunarDay = entry.lunarDay, mood = mood)
        }
        val calibrationObs = LunarPatternMath.observationsFromCalibrations(calibrationHistory)
        LunarPatternMath.analyze(journalObs + calibrationObs)
    }

    val textPalette = DarkLeatherTextPalette

    MyMoonLeatherCard(
        cornerRadius = 16.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = k10cCopy.patternTitle,
                color = textPalette.sectionHeaderGold,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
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
                                .background(if (filled) LunariumColors.AccentGold else textPalette.insetSurface)
                                .border(1.dp, if (filled) LunariumColors.AccentGold else textPalette.innerBorder, CircleShape),
                        )
                    }
                }
                val progressText = remember(k10cCopy.patternProgressTemplate, pattern.totalEntries, pattern.requiredEntries, locale) {
                    String.format(locale, k10cCopy.patternProgressTemplate, pattern.totalEntries, pattern.requiredEntries)
                }
                Text(progressText, color = textPalette.primary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Text(k10cCopy.patternNoDataHint, color = textPalette.muted, fontSize = 12.sp, lineHeight = 17.sp)
            } else {
                val energyIdx = pattern.highEnergyPhaseIndex
                if (energyIdx != null && strings.phases.isNotEmpty()) {
                    val phaseName = strings.phases[energyIdx.coerceIn(0, strings.phases.lastIndex)]
                    Text(MyMoonK10cVerdictCopy.patternEnergySummary(lang, gender, phaseName, pattern.highEnergySharePercent), color = textPalette.primary, fontSize = 13.sp, lineHeight = 18.5.sp)
                }

                val calmIdx = pattern.calmPhaseIndex
                if (calmIdx != null && strings.phases.isNotEmpty()) {
                    val phaseName = strings.phases[calmIdx.coerceIn(0, strings.phases.lastIndex)]
                    Text(MyMoonK10cVerdictCopy.patternCalmSummary(lang, gender, phaseName, pattern.calmSharePercent), color = textPalette.secondary, fontSize = 13.sp, lineHeight = 18.5.sp)
                }

                if (energyIdx == null && calmIdx == null) {
                    Text(k10cCopy.patternNoDataHint, color = textPalette.muted, fontSize = 12.5.sp)
                }

                HorizontalDivider(color = textPalette.divider)

                val topPhaseIdx = pattern.topPhaseIndex
                if (topPhaseIdx != null && strings.phases.isNotEmpty()) {
                    val topPhaseName = strings.phases[topPhaseIdx.coerceIn(0, strings.phases.lastIndex)]
                    Text(String.format(locale, k10cCopy.patternTopPhaseTemplate, topPhaseName), color = textPalette.muted, fontSize = 12.sp)
                }

                val dominantMood = pattern.dominantMood
                if (dominantMood != null) {
                    val moodLabel = k10Copy.moodLabels[dominantMood.name] ?: dominantMood.name
                    Text(String.format(locale, k10cCopy.patternDominantMoodTemplate, moodLabel), color = LunariumColors.AccentGold, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }

            if (!mirrorLine.isNullOrBlank()) {
                Surface(
                    color = textPalette.insetSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(0.75.dp, LunariumColors.AccentGold.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = mirrorLine,
                        color = textPalette.primary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
                    )
                }
            }

            if (!learningInsight.isNullOrBlank()) {
                Surface(
                    color = textPalette.insetSurface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(0.75.dp, LunariumColors.AccentGold.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = learningInsight,
                        color = textPalette.secondary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
                    )
                }
            }
        }
    }
}
