package app.lunarium.notifications

import android.content.Context
import android.content.SharedPreferences
import app.lunarium.data.UserProfilePrefs
import app.lunarium.domain.astronomy.LunarCalendarMath
import app.lunarium.domain.astronomy.LunarReminderConfig
import app.lunarium.ui.i18n.AppLanguage
import java.util.TimeZone

object LunarReminderPrefs {
    private const val PREFS_NAME = "lunarium_prefs"
    private const val KEY_LANG = "lang"
    private const val KEY_FULL_MOON = "notify_full_moon"
    private const val KEY_NEW_MOON = "notify_new_moon"
    private const val KEY_ECLIPSES = "notify_eclipses"
    private const val KEY_LEAD_HOURS = "notify_lead_hours"
    private const val KEY_LAST_FIRED = "notify_last_fired_key"
    private const val KEY_LUNAR_RETURN = "notify_lunar_return"
    private const val KEY_DAILY_PERSONAL = "notify_daily_personal"
    private const val KEY_DAILY_PERSONAL_HOUR = "notify_daily_personal_hour"
    private const val KEY_DAILY_SECOND_IMPULSE = "notify_daily_second_impulse"
    private const val KEY_DAILY_SECOND_IMPULSE_HOUR = "notify_daily_second_impulse_hour"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun readLanguage(context: Context): AppLanguage =
        AppLanguage.fromCode(prefs(context).getString(KEY_LANG, "ru"))

    fun loadConfig(context: Context): LunarReminderConfig {
        val sp = prefs(context)
        val lead = LunarReminderConfig.clampLeadHours(sp.getInt(KEY_LEAD_HOURS, 0))
        val profile = UserProfilePrefs.load(context)
        val birthNoonMillis = profile.birthYmd?.let {
            LunarCalendarMath.parseAndValidateBirthDate(it, isRussianFormat = false)
        }
        val utcOffsetMillis = TimeZone.getDefault().getOffset(System.currentTimeMillis()).toLong()
        val dailyPersonal = sp.getBoolean(KEY_DAILY_PERSONAL, false)
        return LunarReminderConfig(
            fullMoonEnabled = sp.getBoolean(KEY_FULL_MOON, false),
            newMoonEnabled = sp.getBoolean(KEY_NEW_MOON, false),
            eclipseEnabled = sp.getBoolean(KEY_ECLIPSES, false),
            leadHours = lead,
            lastFiredEventKey = sp.getString(KEY_LAST_FIRED, null),
            lunarReturnEnabled = sp.getBoolean(KEY_LUNAR_RETURN, false),
            dailyPersonalEnabled = dailyPersonal,
            dailyPersonalHour = sp.getInt(KEY_DAILY_PERSONAL_HOUR, 9).coerceIn(0, 23),
            dailySecondImpulseEnabled = dailyPersonal && sp.getBoolean(KEY_DAILY_SECOND_IMPULSE, false),
            dailySecondImpulseHour = sp.getInt(KEY_DAILY_SECOND_IMPULSE_HOUR, 18).coerceIn(0, 23),
            birthNoonMillis = birthNoonMillis,
            pureAstronomy = profile.pureAstronomy,
            utcOffsetMillis = utcOffsetMillis,
        )
    }

    fun saveTogglesAndLead(
        context: Context,
        fullMoonEnabled: Boolean,
        newMoonEnabled: Boolean,
        eclipseEnabled: Boolean,
        leadHours: Int,
    ) {
        val safeLead = LunarReminderConfig.clampLeadHours(leadHours)
        prefs(context).edit()
            .putBoolean(KEY_FULL_MOON, fullMoonEnabled)
            .putBoolean(KEY_NEW_MOON, newMoonEnabled)
            .putBoolean(KEY_ECLIPSES, eclipseEnabled)
            .putInt(KEY_LEAD_HOURS, safeLead)
            .apply()
    }

    fun savePersonalConfig(
        context: Context,
        lunarReturnEnabled: Boolean,
        dailyPersonalEnabled: Boolean,
        dailyPersonalHour: Int,
        dailySecondImpulseEnabled: Boolean = false,
        dailySecondImpulseHour: Int = 18,
    ) {
        prefs(context).edit()
            .putBoolean(KEY_LUNAR_RETURN, lunarReturnEnabled)
            .putBoolean(KEY_DAILY_PERSONAL, dailyPersonalEnabled)
            .putInt(KEY_DAILY_PERSONAL_HOUR, dailyPersonalHour.coerceIn(0, 23))
            .putBoolean(KEY_DAILY_SECOND_IMPULSE, dailySecondImpulseEnabled)
            .putInt(KEY_DAILY_SECOND_IMPULSE_HOUR, dailySecondImpulseHour.coerceIn(0, 23))
            .apply()
    }

    fun getLastFiredEventKey(context: Context): String? =
        prefs(context).getString(KEY_LAST_FIRED, null)

    fun setLastFiredEventKey(context: Context, eventKey: String) {
        prefs(context).edit().putString(KEY_LAST_FIRED, eventKey).apply()
    }
}
