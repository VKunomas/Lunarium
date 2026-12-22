package app.lunarium.ui.components

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import app.lunarium.ui.sky.SkyRewards
import app.lunarium.widget.FullMoonCountdownWidgetReceiver
import app.lunarium.widget.TodayPhaseWidgetReceiver
import app.lunarium.widget.WeekAheadWidgetReceiver
import java.util.Calendar

private const val MASTERY_PREFS = "lunarium_secrets_mastery"
private const val PROFILE_PREFS = "lunarium_prefs"
private const val KEY_MOON_SCRUBBED = "moon_scrubbed"
private const val KEY_BIRTH_FLIGHT_REPLAYED = "birth_flight_replayed"
private const val KEY_DEEP_NIGHT_SEEN = "deep_night_seen"
private const val KEY_OBSERVATORY_TAPPED = "observatory_icon_tapped_v1"
private const val KEY_TELESCOPE_TAPPED = "telescope_stabilizer_tapped_v2"
private const val KEY_BIRTH_YMD = "birth_ymd"
private const val KEY_PERCEPTION_MODE = "perception_mode"

internal data class SecretsDiscoveryState(
    val scrubMastered: Boolean = false,
    val guestsMastered: Boolean = false,
    val observatoryMastered: Boolean = false,
    val widgetsMastered: Boolean = false,
    val birthAndToneMastered: Boolean = false,
    val deepNightMastered: Boolean = false,
    val sputnikSignalMastered: Boolean = false,
    val birthFlightMastered: Boolean = false,
) {
    fun isDiscoveryMastered(index: Int): Boolean = when (index) {
        0 -> scrubMastered
        1 -> guestsMastered
        2 -> observatoryMastered
        3 -> widgetsMastered
        4 -> birthAndToneMastered
        else -> false
    }

    fun isMysteryMastered(id: String): Boolean = when (id) {
        "deep_night" -> deepNightMastered
        "sputnik_signal" -> sputnikSignalMastered
        "birth_flight" -> birthFlightMastered
        else -> false
    }
}

internal object SecretsMasteryFlags {
    fun markMoonScrubbed(context: Context) {
        setFlag(context, KEY_MOON_SCRUBBED)
    }

    fun markBirthFlightReplayed(context: Context) {
        setFlag(context, KEY_BIRTH_FLIGHT_REPLAYED)
    }

    fun markDeepNightSeen(context: Context) {
        setFlag(context, KEY_DEEP_NIGHT_SEEN)
    }

    private fun setFlag(context: Context, key: String) {
        context.getSharedPreferences(MASTERY_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(key, true)
            .apply()
    }
}

internal fun loadSecretsDiscoveryState(context: Context): SecretsDiscoveryState {
    SkyRewards.ensureLoaded(context)
    val masteryPrefs = context.getSharedPreferences(MASTERY_PREFS, Context.MODE_PRIVATE)
    val profilePrefs = context.getSharedPreferences(PROFILE_PREFS, Context.MODE_PRIVATE)
    val isDeepNightNow = Calendar.getInstance().get(Calendar.HOUR_OF_DAY) in 0..4
    if (isDeepNightNow && !masteryPrefs.getBoolean(KEY_DEEP_NIGHT_SEEN, false)) {
        SecretsMasteryFlags.markDeepNightSeen(context)
    }
    val hasActiveWidget = runCatching {
        val manager = AppWidgetManager.getInstance(context)
        val receivers = arrayOf(
            TodayPhaseWidgetReceiver::class.java,
            WeekAheadWidgetReceiver::class.java,
            FullMoonCountdownWidgetReceiver::class.java,
        )
        receivers.any { receiver -> manager.getAppWidgetIds(ComponentName(context, receiver)).isNotEmpty() }
    }.getOrDefault(false)
    val hasBirth = !profilePrefs.getString(KEY_BIRTH_YMD, null).isNullOrBlank()
    val hasMode = !profilePrefs.getString(KEY_PERCEPTION_MODE, null).isNullOrBlank()
    return SecretsDiscoveryState(
        scrubMastered = masteryPrefs.getBoolean(KEY_MOON_SCRUBBED, false),
        guestsMastered = SkyRewards.sputnikCatches > 0 || SkyRewards.cometCatches > 0,
        observatoryMastered = profilePrefs.getBoolean(KEY_OBSERVATORY_TAPPED, false) ||
            profilePrefs.getBoolean(KEY_TELESCOPE_TAPPED, false),
        widgetsMastered = hasActiveWidget,
        birthAndToneMastered = hasBirth && hasMode,
        deepNightMastered = masteryPrefs.getBoolean(KEY_DEEP_NIGHT_SEEN, false) || isDeepNightNow,
        sputnikSignalMastered = SkyRewards.sputnikCatches > 0,
        birthFlightMastered = masteryPrefs.getBoolean(KEY_BIRTH_FLIGHT_REPLAYED, false),
    )
}
