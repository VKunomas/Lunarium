package app.lunarium.notifications

import android.content.Context
import android.content.SharedPreferences
import app.lunarium.domain.astronomy.LunarReminderConfig
import app.lunarium.ui.i18n.AppLanguage

object LunarReminderPrefs {
    private const val PREFS_NAME = "lunarium_prefs"
    private const val KEY_LANG = "lang"
    private const val KEY_FULL_MOON = "notify_full_moon"
    private const val KEY_NEW_MOON = "notify_new_moon"
    private const val KEY_ECLIPSES = "notify_eclipses"
    private const val KEY_LEAD_HOURS = "notify_lead_hours"
    private const val KEY_LAST_FIRED = "notify_last_fired_key"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun readLanguage(context: Context): AppLanguage =
        AppLanguage.fromCode(prefs(context).getString(KEY_LANG, "ru"))

    fun loadConfig(context: Context): LunarReminderConfig {
        val sp = prefs(context)
        val lead = LunarReminderConfig.clampLeadHours(sp.getInt(KEY_LEAD_HOURS, 0))
        return LunarReminderConfig(
            fullMoonEnabled = sp.getBoolean(KEY_FULL_MOON, false),
            newMoonEnabled = sp.getBoolean(KEY_NEW_MOON, false),
            eclipseEnabled = sp.getBoolean(KEY_ECLIPSES, false),
            leadHours = lead,
            lastFiredEventKey = sp.getString(KEY_LAST_FIRED, null),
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

    fun getLastFiredEventKey(context: Context): String? =
        prefs(context).getString(KEY_LAST_FIRED, null)

    fun setLastFiredEventKey(context: Context, eventKey: String) {
        prefs(context).edit().putString(KEY_LAST_FIRED, eventKey).apply()
    }
}
