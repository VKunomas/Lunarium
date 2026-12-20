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
    private const val KEY_NOTIFICATION_PERMISSION_PROMPTED = "notification_permission_prompted"

    internal const val DEFAULT_FULL_MOON_ENABLED = true
    internal const val DEFAULT_NEW_MOON_ENABLED = true
    internal const val DEFAULT_ECLIPSE_ENABLED = true
    internal const val DEFAULT_LUNAR_RETURN_ENABLED = true
    internal const val DEFAULT_DAILY_PERSONAL_ENABLED = true
    internal const val DEFAULT_DAILY_PERSONAL_HOUR = 9
    internal const val DEFAULT_DAILY_SECOND_IMPULSE_ENABLED = false
    internal const val DEFAULT_DAILY_SECOND_IMPULSE_HOUR = 18

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun readLanguage(context: Context): AppLanguage =
        AppLanguage.fromCode(prefs(context).getString(KEY_LANG, "ru"))

    fun defaultConfig(
        lastFiredEventKey: String? = null,
        birthNoonMillis: Long? = null,
        pureAstronomy: Boolean = false,
        utcOffsetMillis: Long = 0L,
    ): LunarReminderConfig = LunarReminderConfig(
        fullMoonEnabled = DEFAULT_FULL_MOON_ENABLED,
        newMoonEnabled = DEFAULT_NEW_MOON_ENABLED,
        eclipseEnabled = DEFAULT_ECLIPSE_ENABLED,
        leadHours = 0,
        lastFiredEventKey = lastFiredEventKey,
        lunarReturnEnabled = DEFAULT_LUNAR_RETURN_ENABLED,
        dailyPersonalEnabled = DEFAULT_DAILY_PERSONAL_ENABLED,
        dailyPersonalHour = DEFAULT_DAILY_PERSONAL_HOUR,
        dailySecondImpulseEnabled = DEFAULT_DAILY_SECOND_IMPULSE_ENABLED,
        dailySecondImpulseHour = DEFAULT_DAILY_SECOND_IMPULSE_HOUR,
        birthNoonMillis = birthNoonMillis,
        pureAstronomy = pureAstronomy,
        utcOffsetMillis = utcOffsetMillis,
    )

    fun loadConfig(context: Context): LunarReminderConfig {
        val sp = prefs(context)
        val lead = LunarReminderConfig.clampLeadHours(sp.getInt(KEY_LEAD_HOURS, 0))
        val profile = UserProfilePrefs.load(context)
        val birthNoonMillis = profile.birthYmd?.let {
            LunarCalendarMath.parseAndValidateBirthDate(it, isRussianFormat = false)
        }
        val utcOffsetMillis = TimeZone.getDefault().getOffset(System.currentTimeMillis()).toLong()
        val dailyPersonal = sp.getBoolean(KEY_DAILY_PERSONAL, DEFAULT_DAILY_PERSONAL_ENABLED)
        return LunarReminderConfig(
            fullMoonEnabled = sp.getBoolean(KEY_FULL_MOON, DEFAULT_FULL_MOON_ENABLED),
            newMoonEnabled = sp.getBoolean(KEY_NEW_MOON, DEFAULT_NEW_MOON_ENABLED),
            eclipseEnabled = sp.getBoolean(KEY_ECLIPSES, DEFAULT_ECLIPSE_ENABLED),
            leadHours = lead,
            lastFiredEventKey = sp.getString(KEY_LAST_FIRED, null),
            lunarReturnEnabled = sp.getBoolean(KEY_LUNAR_RETURN, DEFAULT_LUNAR_RETURN_ENABLED),
            dailyPersonalEnabled = dailyPersonal,
            dailyPersonalHour = sp.getInt(KEY_DAILY_PERSONAL_HOUR, DEFAULT_DAILY_PERSONAL_HOUR).coerceIn(0, 23),
            dailySecondImpulseEnabled = dailyPersonal && sp.getBoolean(KEY_DAILY_SECOND_IMPULSE, DEFAULT_DAILY_SECOND_IMPULSE_ENABLED),
            dailySecondImpulseHour = sp.getInt(KEY_DAILY_SECOND_IMPULSE_HOUR, DEFAULT_DAILY_SECOND_IMPULSE_HOUR).coerceIn(0, 23),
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
        dailySecondImpulseEnabled: Boolean = DEFAULT_DAILY_SECOND_IMPULSE_ENABLED,
        dailySecondImpulseHour: Int = DEFAULT_DAILY_SECOND_IMPULSE_HOUR,
    ) {
        prefs(context).edit()
            .putBoolean(KEY_LUNAR_RETURN, lunarReturnEnabled)
            .putBoolean(KEY_DAILY_PERSONAL, dailyPersonalEnabled)
            .putInt(KEY_DAILY_PERSONAL_HOUR, dailyPersonalHour.coerceIn(0, 23))
            .putBoolean(KEY_DAILY_SECOND_IMPULSE, dailySecondImpulseEnabled)
            .putInt(KEY_DAILY_SECOND_IMPULSE_HOUR, dailySecondImpulseHour.coerceIn(0, 23))
            .apply()
    }

    fun wasNotificationPermissionPrompted(context: Context): Boolean =
        prefs(context).getBoolean(KEY_NOTIFICATION_PERMISSION_PROMPTED, false)

    fun markNotificationPermissionPrompted(context: Context) {
        prefs(context).edit().putBoolean(KEY_NOTIFICATION_PERMISSION_PROMPTED, true).apply()
    }

    fun getLastFiredEventKey(context: Context): String? =
        prefs(context).getString(KEY_LAST_FIRED, null)

    fun setLastFiredEventKey(context: Context, eventKey: String) {
        prefs(context).edit().putString(KEY_LAST_FIRED, eventKey).apply()
    }
}
