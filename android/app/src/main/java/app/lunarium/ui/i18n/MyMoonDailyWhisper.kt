package app.lunarium.ui.i18n

import app.lunarium.domain.copy.CopyDay
import app.lunarium.domain.copy.CopyLearningProfile
import app.lunarium.domain.copy.CopySeed
import app.lunarium.domain.copy.CopySelector
import app.lunarium.domain.copy.CopySpeechForm
import app.lunarium.domain.copy.CopySurface
import app.lunarium.domain.copy.LifeAxis
import app.lunarium.domain.copy.ToneRegister
import java.util.TimeZone

/** One chosen whisper plus its tags, so callers can log the exposure and attribute learning. */
data class WhisperSelection(
    val id: String,
    val text: String,
    val form: CopySpeechForm,
    val axis: LifeAxis,
    val tone: ToneRegister,
)

/**
 * Daily "My Moon" whisper, routed through the shared copy core: local calendar day (not UTC),
 * person seed from birth date plus install salt, and [CopySelector.selectWeighted] with recent ids,
 * speech-form avoidance, 14-day counts and the optional learning profile.
 */
object MyMoonDailyWhisper {
    private const val MS_PER_DAY = 86_400_000L

    /** Phase similarity 0..100 -> band 0 (far), 1 (midway), 2 (close). */
    fun bandFor(similarityPercent: Int): Int = when (similarityPercent.coerceIn(0, 100) / 20) {
        0, 1 -> 0
        2 -> 1
        else -> 2
    }

    fun selectWhisper(
        lang: AppLanguage,
        similarityPercent: Int,
        todayEpochMillis: Long = System.currentTimeMillis(),
        birthYmd: String?,
        installSalt: Long = 0L,
        timeZone: TimeZone = TimeZone.getDefault(),
        recentIds: Set<String> = emptySet(),
        avoidForms: Set<CopySpeechForm> = emptySet(),
        learning: CopyLearningProfile? = null,
        recentForms14d: Map<CopySpeechForm, Int> = emptyMap(),
        recentAxes14d: Map<LifeAxis, Int> = emptyMap(),
        total14d: Int = 0,
    ): WhisperSelection = selectWhisperForDay(
        lang = lang,
        similarityPercent = similarityPercent,
        localEpochDay = CopyDay.localEpochDay(todayEpochMillis, timeZone),
        birthEpochDay = CopyDay.civilEpochDay(birthYmd),
        installSalt = installSalt,
        recentIds = recentIds,
        avoidForms = avoidForms,
        learning = learning,
        recentForms14d = recentForms14d,
        recentAxes14d = recentAxes14d,
        total14d = total14d,
    )

    fun selectWhisperForDay(
        lang: AppLanguage,
        similarityPercent: Int,
        localEpochDay: Int,
        birthEpochDay: Int?,
        installSalt: Long = 0L,
        recentIds: Set<String> = emptySet(),
        avoidForms: Set<CopySpeechForm> = emptySet(),
        learning: CopyLearningProfile? = null,
        recentForms14d: Map<CopySpeechForm, Int> = emptyMap(),
        recentAxes14d: Map<LifeAxis, Int> = emptyMap(),
        total14d: Int = 0,
    ): WhisperSelection {
        val band = bandFor(similarityPercent)
        val candidates = MyMoonDailyWhisperPools.linesFor(lang)
            .filter { it.cluster == MyMoonDailyWhisperPools.ANY_BAND || it.cluster == band }
        val person = CopySeed.personSeed(birthEpochDay, installSalt)
        val index = CopySelector.selectWeighted(
            candidates = candidates,
            idOf = { it.id },
            formOf = { it.form },
            allowed = { true },
            seed = CopySeed.surfaceSeed(person, CopySurface.WHISPER, localEpochDay),
            position = localEpochDay.toLong().coerceAtLeast(0L),
            recentIds = recentIds,
            avoidForms = avoidForms,
            axisOf = { it.axis },
            toneOf = { it.tone },
            learning = learning,
            recentForms14d = recentForms14d,
            recentAxes14d = recentAxes14d,
            total14d = total14d,
        )
        val line = candidates[index]
        return WhisperSelection(line.id, line.text, line.form, line.axis, line.tone)
    }

    /**
     * Stateless entry point kept for existing callers: [birthNoonMillis] is the birth-date noon, so
     * its UTC day number is the civil birth day. Today's day follows the device time zone.
     */
    fun pickWhisper(
        lang: AppLanguage,
        similarityPercent: Int,
        todayEpochMillis: Long = System.currentTimeMillis(),
        birthNoonMillis: Long,
    ): String = selectWhisperForDay(
        lang = lang,
        similarityPercent = similarityPercent,
        localEpochDay = CopyDay.localEpochDay(todayEpochMillis, TimeZone.getDefault()),
        birthEpochDay = Math.floorDiv(birthNoonMillis, MS_PER_DAY).toInt(),
    ).text

    /** Same as [pickWhisper] with an explicit time zone and the full anti-repeat inputs. */
    fun whisperFor(
        lang: AppLanguage,
        similarityPercent: Int,
        todayEpochMillis: Long,
        birthNoonMillis: Long,
        timeZone: TimeZone,
        installSalt: Long = 0L,
        recentIds: Set<String> = emptySet(),
        avoidForms: Set<CopySpeechForm> = emptySet(),
        learning: CopyLearningProfile? = null,
    ): WhisperSelection = selectWhisperForDay(
        lang = lang,
        similarityPercent = similarityPercent,
        localEpochDay = CopyDay.localEpochDay(todayEpochMillis, timeZone),
        birthEpochDay = Math.floorDiv(birthNoonMillis, MS_PER_DAY).toInt(),
        installSalt = installSalt,
        recentIds = recentIds,
        avoidForms = avoidForms,
        learning = learning,
    )
}
