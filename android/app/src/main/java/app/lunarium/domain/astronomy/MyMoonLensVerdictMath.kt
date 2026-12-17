package app.lunarium.domain.astronomy

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Pure-JVM deterministic focus-lens verdict math, intrigue selection, and breathing mode suggestion.
 */
object MyMoonLensVerdictMath {
    const val VARIANT_COUNT = 4

    fun computeLensVerdict(
        synthesis: PersonalDailySynthesis,
        lens: VerdictFocusLens,
        dialogueChoice: VerdictDialogueChoice? = null,
    ): LensVerdictComputation {
        val bio = synthesis.biorhythm
        val rawScore = when (lens) {
            VerdictFocusLens.GENERAL ->
                synthesis.verdictScorePercent * 0.85 + synthesis.resonanceScorePercent * 0.15

            VerdictFocusLens.WORK -> {
                val momentum = phaseMomentumPercent(synthesis.todayPhaseIndex)
                val blend = synthesis.resonanceScorePercent * 0.60 + momentum * 0.40
                normalizeBio(bio.intellectualPercent) * 0.65 + blend * 0.35
            }

            VerdictFocusLens.RELATIONSHIPS -> {
                val cadence = arcanaCadencePercent(synthesis.arcanaIndex)
                normalizeBio(bio.emotionalPercent) * 0.55 +
                    synthesis.resonanceScorePercent * 0.30 +
                    cadence * 0.15
            }

            VerdictFocusLens.ENERGY -> {
                val vitality = lunarDayVitalityPercent(synthesis.lunarDay)
                normalizeBio(bio.physicalPercent) * 0.65 + vitality * 0.35
            }
        }
        val scorePercent = rawScore.roundToInt().coerceIn(0, 100)
        val tone = classifyTone(scorePercent)

        val seed = synthesis.arcanaIndex * 7 +
            synthesis.horoscopeIndex * 5 +
            synthesis.lunarDay * 3 +
            synthesis.todayPhaseIndex * 2 +
            lens.ordinal * 11
        val baseWave = positiveMod(seed + synthesis.dominantBioChannel.ordinal, VARIANT_COUNT)
        val baseBlind = positiveMod(seed + synthesis.lowBioChannel.ordinal + 1, VARIANT_COUNT)
        val baseDo = positiveMod(seed + synthesis.birthPhaseIndex + 2, VARIANT_COUNT)
        val baseDont = positiveMod(seed + synthesis.horoscopeIndex + 3, VARIANT_COUNT)

        val (waveIndex, blindSpotIndex, doIndex, dontIndex) = when (dialogueChoice) {
            null -> Quad(baseWave, baseBlind, baseDo, baseDont)
            VerdictDialogueChoice.FOCUS_A -> Quad(
                baseWave,
                baseBlind,
                (baseDo + 1) % VARIANT_COUNT,
                baseDont,
            )
            VerdictDialogueChoice.FOCUS_B -> Quad(
                (baseWave + 1) % VARIANT_COUNT,
                baseBlind,
                (baseDo + 2) % VARIANT_COUNT,
                (baseDont + 2) % VARIANT_COUNT,
            )
            VerdictDialogueChoice.OPPORTUNITY -> Quad(
                (baseWave + 2) % VARIANT_COUNT,
                baseBlind,
                (baseDo + 3) % VARIANT_COUNT,
                (baseDont + 1) % VARIANT_COUNT,
            )
            VerdictDialogueChoice.PRECAUTION -> Quad(
                baseWave,
                (baseBlind + 1) % VARIANT_COUNT,
                baseDo,
                (baseDont + 1) % VARIANT_COUNT,
            )
        }

        return LensVerdictComputation(
            lens = lens,
            scorePercent = scorePercent,
            tone = tone,
            waveIndex = waveIndex,
            blindSpotIndex = blindSpotIndex,
            doIndex = doIndex,
            dontIndex = dontIndex,
            dialogueChoice = dialogueChoice,
        )
    }

    fun pickDailyIntrigueIndex(synthesis: PersonalDailySynthesis, tableSize: Int): Int {
        if (tableSize <= 0) return 0
        val mixed = synthesis.arcanaIndex * 13 +
            synthesis.horoscopeIndex * 17 +
            synthesis.lunarDay * 7 +
            synthesis.todayPhaseIndex * 5 +
            synthesis.birthPhaseIndex * 3 +
            synthesis.verdictScorePercent
        return positiveMod(mixed, tableSize)
    }

    fun suggestBreathingMode(
        hourOfDay: Int,
        lens: VerdictFocusLens,
        synthesis: PersonalDailySynthesis?,
    ): BreathingModeId {
        val h = ((hourOfDay % 24) + 24) % 24
        if (h >= 21 || h < 5) return BreathingModeId.LUNAR_SLEEP
        if (synthesis?.todayPhaseIndex == 4 || (synthesis != null && normalizeBio(synthesis.biorhythm.emotionalPercent) < 40.0)) {
            return BreathingModeId.ANXIETY_RESET
        }
        if (h in 5..10 || lens == VerdictFocusLens.ENERGY || (synthesis != null && normalizeBio(synthesis.biorhythm.physicalPercent) < 42.0)) {
            return BreathingModeId.MORNING_IMPULSE
        }
        return BreathingModeId.CLEAR_FOCUS
    }

    private fun normalizeBio(signedPercent: Int): Double =
        ((signedPercent.coerceIn(-100, 100) + 100) / 2.0)

    private fun phaseMomentumPercent(phaseIndex: Int): Double = when (((phaseIndex % 8) + 8) % 8) {
        1, 2, 3 -> 78.0
        4 -> 84.0
        5, 6 -> 62.0
        else -> 48.0
    }

    private fun arcanaCadencePercent(arcanaIndex: Int): Double {
        val norm = ((arcanaIndex % 22) + 22) % 22
        return 42.0 + ((norm * 7) % 11) * 5.0
    }

    private fun lunarDayVitalityPercent(lunarDay: Int): Double {
        val day = lunarDay.coerceIn(1, 30)
        val distFromPeak = abs(day - 14)
        return (92.0 - distFromPeak * 3.2).coerceIn(36.0, 92.0)
    }

    private fun classifyTone(scorePercent: Int): DailyVerdictTone = when {
        scorePercent >= 74 -> DailyVerdictTone.RADIANT_FLOW
        scorePercent >= 58 -> DailyVerdictTone.FOCUSED_MOMENTUM
        scorePercent >= 42 -> DailyVerdictTone.BALANCED_HARMONY
        else -> DailyVerdictTone.GENTLE_REFLECTION
    }

    private fun positiveMod(value: Int, modulus: Int): Int {
        val rem = value % modulus
        return if (rem < 0) rem + modulus else rem
    }

    private data class Quad(val a: Int, val b: Int, val c: Int, val d: Int)
}
