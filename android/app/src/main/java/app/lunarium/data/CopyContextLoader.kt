package app.lunarium.data

import android.content.Context
import app.lunarium.domain.astronomy.BiorhythmSnapshot
import app.lunarium.domain.astronomy.GuidanceVoice
import app.lunarium.domain.astronomy.IntradayLunarWindow
import app.lunarium.domain.astronomy.LunarCalendarMath
import app.lunarium.domain.astronomy.MoonCalculator
import app.lunarium.domain.astronomy.MyMoonBiorhythmMath
import app.lunarium.domain.astronomy.PerceptionMode
import app.lunarium.domain.astronomy.PersonalResonanceMath
import app.lunarium.domain.astronomy.PersonalResonanceSnapshot
import app.lunarium.domain.astronomy.PersonalTarotMath
import app.lunarium.domain.copy.CopyDay
import app.lunarium.domain.copy.CopySeed
import app.lunarium.domain.copy.DailyPersonalContext
import app.lunarium.domain.copy.DailyPersonalContextBuilder
import app.lunarium.domain.copy.LensManifest
import app.lunarium.domain.copy.LifeAxis
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.floor

/** Canonical per-day context bundle shared by My Moon, TodayPhaseWidget, and LunarAlarmReceiver. */
data class LoadedCopyContext(
    val context: DailyPersonalContext,
    val profile: UserProfileState,
    val store: CopyCoreStore,
    val resonance: PersonalResonanceSnapshot?,
    val biorhythm: BiorhythmSnapshot?,
    val dailyArcanaIndex: Int?,
    val window: IntradayLunarWindow,
    val dominantNoteAxis: LifeAxis?,
)

/**
 * Single canonical loader eliminating the divergent `DailyPersonalContext` builders across
 * My Moon, Widgets, and Push Alarms. Always populates note semantics, shift drift, Sunday evening,
 * lowercase canonical keys, and `LensManifest`-gated Arcana index.
 */
object CopyContextLoader {
    fun isSundayEvening(nowMillis: Long, tz: TimeZone = TimeZone.getDefault()): Boolean {
        val cal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
        return cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY && cal.get(Calendar.HOUR_OF_DAY) >= 17
    }

    @Suppress("LongParameterList")
    fun load(
        context: Context,
        nowMillis: Long = System.currentTimeMillis(),
        tz: TimeZone = TimeZone.getDefault(),
        store: CopyCoreStore = CopyCoreStore(context),
        profile: UserProfileState = UserProfilePrefs.load(context),
        modeOverride: PerceptionMode? = null,
        voiceOverride: GuidanceVoice? = null,
        calibrationStateKeyOverride: String? = null,
        hasCalibrationOverride: Boolean = false,
        biorhythmOverride: BiorhythmSnapshot? = null,
        resonanceOverride: PersonalResonanceSnapshot? = null,
        phaseIndexOverride: Int? = null,
        lunarDayOverride: Int? = null,
        illuminationOverride: Double? = null,
        arcanaIndexOverride: Int? = null,
    ): LoadedCopyContext {
        val mode = modeOverride ?: profile.perceptionMode
        val voice = voiceOverride ?: profile.guidanceVoice
        val cal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
        val window = IntradayLunarWindow.forHour(cal.get(Calendar.HOUR_OF_DAY))
        val localEpochDay = CopyDay.localEpochDay(nowMillis, tz)
        val birthEpochDay = CopyDay.civilEpochDay(profile.birthYmd)
        val personSeed = CopySeed.personSeed(birthEpochDay, CopyInstallSalt.get(context))
        val moon = MoonCalculator.info(nowMillis)
        val phaseIdx = phaseIndexOverride ?: moon.nameIndex.coerceIn(0, 7)
        val lunarDay = lunarDayOverride ?: (floor(moon.age).toInt().coerceIn(0, 29) + 1)
        val illum = illuminationOverride ?: moon.illum
        val resonance = resonanceOverride ?: PersonalResonanceMath.computeSnapshot(profile.birthYmd, nowMillis)
        val birthNoon = profile.birthYmd?.let { LunarCalendarMath.parseAndValidateBirthDate(it, isRussianFormat = false) }
        val bio = biorhythmOverride ?: birthNoon?.let { MyMoonBiorhythmMath.compute(it, nowMillis, curveDays = 3) }
        val calKey = if (hasCalibrationOverride) {
            calibrationStateKeyOverride
        } else {
            val ymd = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = tz }.format(Date(nowMillis))
            runCatching { LunarCalibrationStore(context).loadToday(ymd)?.stateTag?.key }.getOrNull()
        }
        val allowArcana = LensManifest.forMode(mode).allowArcanaBridge
        val rawArcana = arcanaIndexOverride ?: if (allowArcana && birthNoon != null) {
            PersonalTarotMath.computeDailySynthesis(birthNoon, nowMillis).arcanaIndex
        } else {
            null
        }
        val arcanaIndex = if (allowArcana) rawArcana else null
        val learning = store.loadLearningProfile()
        val noteSummary = store.loadNoteSemanticSummary()
        val ctx = DailyPersonalContextBuilder.build(
            personSeed = personSeed,
            birthEpochDay = birthEpochDay,
            localEpochDay = localEpochDay,
            phaseIndex = phaseIdx,
            lunarDay = lunarDay,
            illumination = illum,
            daysToReturn = resonance?.daysUntilNextReturn,
            biorhythmSnapshot = bio,
            windowKey = window.key,
            perceptionModeKey = mode.key,
            voiceKey = voice.key,
            calibrationStateKey = calKey,
            dailyArcanaIndex = arcanaIndex,
            learning = learning,
            softenVoice = noteSummary.shouldSoftenVoice,
            dominantNoteStateKey = noteSummary.dominantState?.name,
            daysSinceLastActive = learning.daysSinceLastActive(localEpochDay),
            consecutiveMisses = learning.consecutiveMisses(),
            isSundayEvening = cal.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY && cal.get(Calendar.HOUR_OF_DAY) >= 17,
        )
        return LoadedCopyContext(
            context = ctx,
            profile = profile,
            store = store,
            resonance = resonance,
            biorhythm = bio,
            dailyArcanaIndex = arcanaIndex,
            window = window,
            dominantNoteAxis = noteSummary.dominantAxis,
        )
    }
}
