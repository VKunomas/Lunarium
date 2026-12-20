package app.lunarium.domain.astronomy

import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt

enum class BiorhythmChannel {
    PHYSICAL,
    EMOTIONAL,
    INTELLECTUAL,
}

enum class DailyVerdictTone {
    RADIANT_FLOW,
    FOCUSED_MOMENTUM,
    BALANCED_HARMONY,
    GENTLE_REFLECTION,
}

data class PersonalDailySynthesis(
    val arcanaIndex: Int,
    val horoscopeIndex: Int,
    val lunarDay: Int,
    val birthPhaseIndex: Int,
    val todayPhaseIndex: Int,
    val biorhythm: BiorhythmSnapshot,
    val geomagneticIndex: Int? = null,
    val verdictScorePercent: Int = 50,
    val verdictTone: DailyVerdictTone = DailyVerdictTone.BALANCED_HARMONY,
    val dominantBioChannel: BiorhythmChannel = BiorhythmChannel.PHYSICAL,
    val lowBioChannel: BiorhythmChannel = BiorhythmChannel.INTELLECTUAL,
    val resonanceScorePercent: Int = 50,
)

/**
 * Pure-JVM deterministic personal daily tarot and lunar synthesis.
 */
object PersonalTarotMath {
    const val MAJOR_ARCANA_COUNT = 22
    const val HOROSCOPE_THEME_COUNT = 8

    private const val MS_PER_DAY_LONG = 86_400_000L
    private val ARCANA_SALT = 0x517cc1b727220a95L
    private val HOROSCOPE_SALT = 0x9e3779b97f4a7c15uL.toLong()
    private val GOLDEN_GAMMA = 0x9e3779b97f4a7c15uL.toLong()
    private val MIX_MUL_1 = 0xbf58476d1ce4e5b9uL.toLong()
    private val MIX_MUL_2 = 0x94d049bb133111ebuL.toLong()

    fun computeDailySynthesis(
        birthNoonMillis: Long,
        todayNoonMillis: Long,
    ): PersonalDailySynthesis {
        val birthInfo = MoonCalculator.info(birthNoonMillis)
        val todayInfo = MoonCalculator.info(todayNoonMillis)
        val biorhythm = MyMoonBiorhythmMath.compute(birthNoonMillis, todayNoonMillis)

        val birthDayIndex = localDayIndex(birthNoonMillis)
        val todayDayIndex = localDayIndex(todayNoonMillis)

        val arcanaSeed = mixPair(birthDayIndex, todayDayIndex, ARCANA_SALT)
        val horoscopeSeed = mixPair(birthDayIndex, todayDayIndex, HOROSCOPE_SALT)

        val arcanaIndex = positiveMod(arcanaSeed, MAJOR_ARCANA_COUNT)
        val horoscopeIndex = positiveMod(horoscopeSeed, HOROSCOPE_THEME_COUNT)
        val lunarDay = floor(todayInfo.age).toInt().coerceIn(0, 29) + 1

        val resonanceScorePercent = computeResonancePercent(birthInfo, todayInfo)
        val lunarRhythmPercent = ((0.40 + 0.60 * todayInfo.illum) * 100.0).roundToInt().coerceIn(0, 100)
        val normalizedBioAverage = ((biorhythm.averagePercent.coerceIn(-100, 100) + 100) / 2.0)
        val verdictScorePercent = (
            normalizedBioAverage * 0.50 +
                resonanceScorePercent * 0.35 +
                lunarRhythmPercent * 0.15
            ).roundToInt().coerceIn(0, 100)
        val verdictTone = classifyVerdictTone(verdictScorePercent)

        val channels = listOf(
            BiorhythmChannel.PHYSICAL to biorhythm.physicalPercent,
            BiorhythmChannel.EMOTIONAL to biorhythm.emotionalPercent,
            BiorhythmChannel.INTELLECTUAL to biorhythm.intellectualPercent,
        )
        val dominantBioChannel = channels.maxByOrNull { it.second }?.first ?: BiorhythmChannel.PHYSICAL
        val lowBioChannel = channels
            .filter { it.first != dominantBioChannel }
            .minByOrNull { it.second }
            ?.first ?: BiorhythmChannel.INTELLECTUAL

        return PersonalDailySynthesis(
            arcanaIndex = arcanaIndex,
            horoscopeIndex = horoscopeIndex,
            lunarDay = lunarDay,
            birthPhaseIndex = birthInfo.nameIndex,
            todayPhaseIndex = todayInfo.nameIndex,
            biorhythm = biorhythm,
            geomagneticIndex = biorhythm.geomagneticIndex,
            verdictScorePercent = verdictScorePercent,
            verdictTone = verdictTone,
            dominantBioChannel = dominantBioChannel,
            lowBioChannel = lowBioChannel,
            resonanceScorePercent = resonanceScorePercent,
        )
    }

    private fun computeResonancePercent(birthInfo: MoonInfo, todayInfo: MoonInfo): Int {
        val rawDiff = abs(birthInfo.phase - todayInfo.phase)
        val circularDist = min(rawDiff, 1.0 - rawDiff)
        val phaseResonance = (1.0 - 2.0 * circularDist).coerceIn(0.0, 1.0)
        val illumBalance = (1.0 - abs(birthInfo.illum - todayInfo.illum)).coerceIn(0.0, 1.0)
        return ((phaseResonance * 0.70 + illumBalance * 0.30) * 100.0).roundToInt().coerceIn(0, 100)
    }

    private fun classifyVerdictTone(scorePercent: Int): DailyVerdictTone = when {
        scorePercent >= 74 -> DailyVerdictTone.RADIANT_FLOW
        scorePercent >= 58 -> DailyVerdictTone.FOCUSED_MOMENTUM
        scorePercent >= 42 -> DailyVerdictTone.BALANCED_HARMONY
        else -> DailyVerdictTone.GENTLE_REFLECTION
    }

    /**
     * Converts an epoch timestamp into a local-timezone calendar day index so daily
     * arcana and horoscope transitions happen cleanly at the user's local midnight.
     */
    fun localDayIndex(
        epochMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): Long {
        val localMillis = epochMillis + timeZone.getOffset(epochMillis).toLong()
        val quotient = localMillis / MS_PER_DAY_LONG
        val remainder = localMillis % MS_PER_DAY_LONG
        return if (remainder < 0L) quotient - 1L else quotient
    }

    private fun mixPair(a: Long, b: Long, salt: Long): Long {
        var z = (a * GOLDEN_GAMMA) xor b xor salt
        z = (z xor (z ushr 30)) * MIX_MUL_1
        z = (z xor (z ushr 27)) * MIX_MUL_2
        return z xor (z ushr 31)
    }

    private fun positiveMod(value: Long, modulus: Int): Int {
        val rem = (value % modulus).toInt()
        return if (rem < 0) rem + modulus else rem
    }
}
