package app.lunarium.data

import android.content.Context
import android.content.SharedPreferences
import app.lunarium.domain.astronomy.LunarTarotAntiRepeatDirector
import app.lunarium.domain.copy.CopyDay
import app.lunarium.domain.copy.CopyExposureLog
import app.lunarium.domain.copy.ExposureRecord
import java.util.TimeZone

/**
 * Namespaced 30-day exposure-log persistence (≤ 4 KB) for Tarot synthesis,
 * question chips, and daily refraction anti-repeat, plus per-spread-kind sequences.
 */
class LunarTarotAntiRepeatStore(context: Context) {
    private val prefs: SharedPreferences =
        (context.applicationContext ?: context).getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun recentSynthesisIds(kindKey: String, lastN: Int = DEFAULT_SYNTH_LAST_N): Set<String> {
        val records = loadLog(fallbackToday())
        return CopyExposureLog.recentIdsLastN(records, synthNamespace(kindKey), lastN)
    }

    fun recordSynthesisIds(kindKey: String, ids: Collection<String>, todayDayIndex: Int) {
        val cleanIds = ids.map(::sanitizeToken).filter { it.isNotEmpty() }
        if (cleanIds.isEmpty()) return
        val existing = loadLog(todayDayIndex)
        val updated = CopyExposureLog.record(existing, synthNamespace(kindKey), cleanIds, todayDayIndex)
        saveLog(updated)
    }

    fun nextSpreadSequence(kindKey: String): Int {
        val key = sanitizeToken(kindKey).ifEmpty { LEGACY_KIND }
        val map = decodeSequenceMap(prefs.getString(KEY_SPREAD_SEQ_V2, null)).toMutableMap()
        val next = (map[key] ?: 0) + 1
        map[key] = next
        prefs.edit().putString(KEY_SPREAD_SEQ_V2, encodeSequenceMap(map)).apply()
        return next
    }

    fun recentChipKeys(todayDayIndex: Int, windowDays: Int = DEFAULT_CHIP_WINDOW_DAYS): Set<String> {
        val records = loadLog(todayDayIndex)
        return CopyExposureLog.recentIds(records, NS_CHIP, todayDayIndex, windowDays)
    }

    fun recordChipKeys(
        keys: Collection<String>,
        todayDayIndex: Int,
        windowDays: Int = DEFAULT_CHIP_WINDOW_DAYS,
    ) {
        val cleanKeys = keys.map(::sanitizeToken).filter { it.isNotEmpty() }
        if (cleanKeys.isEmpty()) return
        val existing = loadLog(todayDayIndex)
        val combined = ArrayList<ExposureRecord>(existing.size + cleanKeys.size).apply {
            addAll(existing)
            for (k in cleanKeys) add(ExposureRecord(NS_CHIP, k, todayDayIndex))
        }
        saveLog(CopyExposureLog.prune(combined, todayDayIndex, windowDays))
    }

    fun recentDailyIds(todayDayIndex: Int, windowDays: Int = DEFAULT_DAILY_WINDOW_DAYS): Set<String> {
        val records = loadLog(todayDayIndex)
        return CopyExposureLog.recentIds(records, NS_DAILY, todayDayIndex, windowDays)
    }

    fun recordDailyIds(
        ids: Collection<String>,
        todayDayIndex: Int,
        windowDays: Int = DEFAULT_DAILY_WINDOW_DAYS,
    ) {
        val cleanIds = ids.map(::sanitizeToken).filter { it.isNotEmpty() }
        if (cleanIds.isEmpty()) return
        val existing = loadLog(todayDayIndex)
        val combined = ArrayList<ExposureRecord>(existing.size + cleanIds.size).apply {
            addAll(existing)
            for (id in cleanIds) add(ExposureRecord(NS_DAILY, id, todayDayIndex))
        }
        saveLog(CopyExposureLog.prune(combined, todayDayIndex, windowDays))
    }

    @Deprecated("Use recentSynthesisIds(kindKey, lastN).")
    fun recentSynthesisIds(): List<String> =
        recentSynthesisIds(LEGACY_KIND, MAX_SYNTHESIS_IDS).toList()

    @Deprecated("Use recordSynthesisIds(kindKey, ids, todayDayIndex).")
    fun recordSynthesisIds(ids: Collection<String>) {
        recordSynthesisIds(LEGACY_KIND, ids, fallbackToday())
    }

    @Deprecated("Use nextSpreadSequence(kindKey).")
    fun nextSpreadSequence(): Int = nextSpreadSequence(LEGACY_KIND)

    private fun loadLog(todayDayIndex: Int): List<ExposureRecord> {
        val hasLegacy = prefs.contains(KEY_SYNTHESIS_IDS) || prefs.contains(KEY_CHIP_HISTORY)
        val currentRaw = prefs.getString(KEY_EXPOSURE_LOG_V2, null)
        if (!hasLegacy) return CopyExposureLog.decode(currentRaw)
        val migrated = migrateLegacy(
            existingLogRaw = currentRaw,
            legacySynthesisRaw = prefs.getString(KEY_SYNTHESIS_IDS, null),
            legacyChipRaw = prefs.getString(KEY_CHIP_HISTORY, null),
            todayDayIndex = todayDayIndex,
        )
        prefs.edit()
            .putString(KEY_EXPOSURE_LOG_V2, CopyExposureLog.encode(migrated))
            .remove(KEY_SYNTHESIS_IDS)
            .remove(KEY_CHIP_HISTORY)
            .apply()
        return migrated
    }

    private fun saveLog(records: List<ExposureRecord>) {
        prefs.edit().putString(KEY_EXPOSURE_LOG_V2, CopyExposureLog.encode(records)).apply()
    }

    private fun fallbackToday(): Int =
        CopyDay.localEpochDay(System.currentTimeMillis(), TimeZone.getDefault())

    companion object {
        const val PREFS_NAME = "lunarium_tarot_antirepeat_v1"
        const val MAX_SYNTHESIS_IDS = LunarTarotAntiRepeatDirector.DEFAULT_MAX_RECENT_SYNTHESIS_IDS
        const val DEFAULT_SYNTH_LAST_N = 50
        const val MAX_CHIP_ENTRIES = 64
        const val DEFAULT_CHIP_WINDOW_DAYS = CopyExposureLog.DEFAULT_WINDOW_DAYS
        const val DEFAULT_DAILY_WINDOW_DAYS = CopyExposureLog.DEFAULT_WINDOW_DAYS

        const val NS_CHIP = "tarot_chip"
        const val NS_DAILY = "tarot_daily"
        const val NS_SYNTH_PREFIX = "tarot_synth."
        const val LEGACY_KIND = "legacy"
        const val NS_SYNTH_LEGACY = "$NS_SYNTH_PREFIX$LEGACY_KIND"

        const val KEY_EXPOSURE_LOG_V2 = "exposure_log_v2"
        const val KEY_SPREAD_SEQ_V2 = "spread_seq_v2"
        internal const val KEY_SYNTHESIS_IDS = "synthesis_ids"
        internal const val KEY_CHIP_HISTORY = "chip_history"

        private const val ENTRY_SEP = ","
        private const val PAIR_SEP = "="

        fun synthNamespace(kindKey: String): String {
            val clean = sanitizeToken(kindKey).ifEmpty { LEGACY_KIND }
            return "$NS_SYNTH_PREFIX$clean"
        }

        internal fun migrateLegacy(
            existingLogRaw: String?,
            legacySynthesisRaw: String?,
            legacyChipRaw: String?,
            todayDayIndex: Int,
        ): List<ExposureRecord> {
            val combined = ArrayList<ExposureRecord>()
            combined.addAll(CopyExposureLog.decode(existingLogRaw))
            for (id in decodeSynthesisIds(legacySynthesisRaw.orEmpty())) {
                combined.add(ExposureRecord(NS_SYNTH_LEGACY, id, todayDayIndex))
            }
            for ((chipKey, day) in decodeChipHistory(legacyChipRaw.orEmpty())) {
                combined.add(ExposureRecord(NS_CHIP, chipKey, day))
            }
            return CopyExposureLog.prune(combined, todayDayIndex, DEFAULT_CHIP_WINDOW_DAYS)
        }

        internal fun encodeSequenceMap(entries: Map<String, Int>): String {
            if (entries.isEmpty()) return ""
            return entries.entries
                .asSequence()
                .map { (k, v) -> sanitizeToken(k) to v }
                .filter { (k, v) -> k.isNotEmpty() && v > 0 }
                .sortedBy { it.first }
                .joinToString(ENTRY_SEP) { (k, v) -> "$k$PAIR_SEP$v" }
        }

        internal fun decodeSequenceMap(raw: String?): Map<String, Int> {
            if (raw.isNullOrBlank()) return emptyMap()
            val out = LinkedHashMap<String, Int>()
            for (token in raw.split(ENTRY_SEP)) {
                val sepIdx = token.lastIndexOf(PAIR_SEP)
                if (sepIdx <= 0 || sepIdx >= token.lastIndex) continue
                val key = sanitizeToken(token.substring(0, sepIdx))
                val value = token.substring(sepIdx + 1).trim().toIntOrNull() ?: continue
                if (key.isNotEmpty() && value > 0) out[key] = value
            }
            return out
        }

        @Deprecated("Legacy format helper kept for migration and backwards-compatibility tests.")
        fun encodeSynthesisIds(ids: List<String>, maxSize: Int = MAX_SYNTHESIS_IDS): String {
            if (maxSize <= 0 || ids.isEmpty()) return ""
            val clean = ids.asSequence().map(::sanitizeToken).filter { it.isNotEmpty() }.toList()
            val bounded = if (clean.size <= maxSize) clean else clean.subList(clean.size - maxSize, clean.size)
            return bounded.joinToString(ENTRY_SEP)
        }

        @Deprecated("Legacy format helper kept for migration and backwards-compatibility tests.")
        fun decodeSynthesisIds(raw: String): List<String> {
            if (raw.isBlank()) return emptyList()
            return raw.split(ENTRY_SEP).asSequence().map(::sanitizeToken).filter { it.isNotEmpty() }.distinct().toList()
        }

        @Deprecated("Legacy format helper kept for migration and backwards-compatibility tests.")
        fun encodeChipHistory(entries: Map<String, Int>): String {
            if (entries.isEmpty()) return ""
            return entries.entries
                .asSequence()
                .map { (k, v) -> sanitizeToken(k) to v }
                .filter { (k, _) -> k.isNotEmpty() }
                .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first })
                .take(MAX_CHIP_ENTRIES)
                .joinToString(ENTRY_SEP) { (k, day) -> "$k$PAIR_SEP$day" }
        }

        @Deprecated("Legacy format helper kept for migration and backwards-compatibility tests.")
        fun decodeChipHistory(raw: String): Map<String, Int> {
            if (raw.isBlank()) return emptyMap()
            val out = LinkedHashMap<String, Int>()
            for (token in raw.split(ENTRY_SEP)) {
                val sepIdx = token.lastIndexOf(PAIR_SEP)
                if (sepIdx <= 0 || sepIdx >= token.lastIndex) continue
                val key = sanitizeToken(token.substring(0, sepIdx))
                val day = token.substring(sepIdx + 1).trim().toIntOrNull() ?: continue
                if (key.isNotEmpty()) out[key] = day
            }
            return out
        }

        @Deprecated("Use CopyExposureLog.prune (clamps future days instead of deleting on rollback).")
        fun pruneChipHistory(
            entries: Map<String, Int>,
            todayDayIndex: Int,
            windowDays: Int = DEFAULT_CHIP_WINDOW_DAYS,
        ): Map<String, Int> {
            if (windowDays <= 0 || entries.isEmpty()) return emptyMap()
            val minKeepDay = todayDayIndex.toLong() - windowDays.toLong() + 1L
            val out = LinkedHashMap<String, Int>()
            for ((key, day) in entries) {
                val clamped = if (day > todayDayIndex) todayDayIndex else day
                if (clamped.toLong() >= minKeepDay) out[key] = clamped
            }
            return out
        }

        internal fun sanitizeToken(raw: String): String =
            raw.trim().replace(ENTRY_SEP, "").replace(PAIR_SEP, "").replace(":", "")
    }
}
