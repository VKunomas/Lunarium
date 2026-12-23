package app.lunarium.ui.discovery

import android.content.Context
import android.content.SharedPreferences

private const val DISCOVERY_PREFS_NAME = "lunarium_discovery"
private const val KEY_LAST_SHOWN_YMD = "last_shown_ymd"
private const val KEY_DISMISS_STREAK = "dismiss_streak"
private const val KEY_SHOWN_IDS = "shown_ids"
private const val KEY_BIRTH_SKIP_AT_MS = "birth_skip_at_ms"
private const val KEY_BIRTH_TIP_SHOWN = "birth_tip_shown"
private const val KEY_MEANINGFUL_VISITS = "meaningful_visits"
private const val KEY_LAST_SHOWN_VISIT = "last_shown_visit"
private const val MAX_DISMISS_STREAK = 10

internal object DiscoveryStore {
    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(DISCOVERY_PREFS_NAME, Context.MODE_PRIVATE)

    fun loadState(context: Context): DiscoveryStoreSnapshot {
        val sp = prefs(context)
        val rawIds = sp.getStringSet(KEY_SHOWN_IDS, emptySet()).orEmpty()
        val parsedIds = rawIds.mapNotNullTo(mutableSetOf()) { name ->
            runCatching { DiscoveryTipId.valueOf(name) }.getOrNull()
        }
        return DiscoveryStoreSnapshot(
            lastShownYmd = sp.getString(KEY_LAST_SHOWN_YMD, null)?.takeIf { it.isNotBlank() },
            dismissStreak = sp.getInt(KEY_DISMISS_STREAK, 0).coerceAtLeast(0),
            shownIds = parsedIds,
            birthSkipAtMs = sp.getLong(KEY_BIRTH_SKIP_AT_MS, 0L).coerceAtLeast(0L),
            birthTipShown = sp.getBoolean(KEY_BIRTH_TIP_SHOWN, false),
            meaningfulVisitCount = sp.getInt(KEY_MEANINGFUL_VISITS, 0).coerceAtLeast(0),
            lastShownVisitCount = sp.getInt(KEY_LAST_SHOWN_VISIT, -1),
        )
    }

    fun recordMeaningfulVisit(context: Context): Int {
        val sp = prefs(context)
        val next = sp.getInt(KEY_MEANINGFUL_VISITS, 0).coerceAtLeast(0) + 1
        sp.edit()
            .putInt(KEY_MEANINGFUL_VISITS, next)
            .apply()
        return next
    }

    fun recordShown(context: Context, id: DiscoveryTipId, todayYmd: String, visitCount: Int = -1) {
        val sp = prefs(context)
        val updated = sp.getStringSet(KEY_SHOWN_IDS, emptySet()).orEmpty().toMutableSet()
        updated.add(id.name)
        val editor = sp.edit()
            .putString(KEY_LAST_SHOWN_YMD, todayYmd)
            .putStringSet(KEY_SHOWN_IDS, updated)
        if (visitCount >= 0) {
            editor.putInt(KEY_LAST_SHOWN_VISIT, visitCount)
        }
        if (id == DiscoveryTipId.BIRTH_DATE_BENEFIT) {
            editor.putBoolean(KEY_BIRTH_TIP_SHOWN, true)
        }
        editor.apply()
    }

    fun recordDismissed(context: Context) {
        val sp = prefs(context)
        val nextStreak = (sp.getInt(KEY_DISMISS_STREAK, 0).coerceAtLeast(0) + 1)
            .coerceAtMost(MAX_DISMISS_STREAK)
        sp.edit()
            .putInt(KEY_DISMISS_STREAK, nextStreak)
            .apply()
    }

    fun recordAccepted(context: Context, id: DiscoveryTipId) {
        val sp = prefs(context)
        val updated = sp.getStringSet(KEY_SHOWN_IDS, emptySet()).orEmpty().toMutableSet()
        updated.add(id.name)
        val editor = sp.edit()
            .putInt(KEY_DISMISS_STREAK, 0)
            .putStringSet(KEY_SHOWN_IDS, updated)
        if (id == DiscoveryTipId.BIRTH_DATE_BENEFIT) {
            editor.putBoolean(KEY_BIRTH_TIP_SHOWN, true)
        }
        editor.apply()
    }

    fun recordBirthSkipped(context: Context, nowMs: Long = System.currentTimeMillis()) {
        val sp = prefs(context)
        if (!sp.getBoolean(KEY_BIRTH_TIP_SHOWN, false)) {
            sp.edit()
                .putLong(KEY_BIRTH_SKIP_AT_MS, nowMs.coerceAtLeast(1L))
                .apply()
        }
    }
}
