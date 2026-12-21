package app.lunarium.domain.copy

data class ExposureRecord(
    val namespace: String,
    val variantId: String,
    val day: Int,
)

object CopyExposureLog {
    const val DEFAULT_WINDOW_DAYS = 30
    const val MAX_BYTES = 4096

    private const val ENTRY_SEP = ","
    private const val NS_SEP = ":"
    private const val DAY_SEP = "="

    fun encode(records: List<ExposureRecord>): String {
        if (records.isEmpty()) return ""
        return records.joinToString(ENTRY_SEP) { record ->
            requireToken(record.namespace, "namespace")
            requireToken(record.variantId, "variantId")
            "${record.namespace}$NS_SEP${record.variantId}$DAY_SEP${record.day}"
        }
    }

    fun decode(raw: String?): List<ExposureRecord> {
        if (raw.isNullOrBlank()) return emptyList()
        val result = ArrayList<ExposureRecord>()
        for (token in raw.split(ENTRY_SEP)) {
            if (token.isBlank()) continue
            val colonIdx = token.indexOf(NS_SEP)
            val eqIdx = token.indexOf(DAY_SEP)
            if (colonIdx <= 0 || eqIdx <= colonIdx + 1 || eqIdx >= token.length - 1) continue
            if (token.indexOf(NS_SEP, colonIdx + 1) != -1) continue
            if (token.indexOf(DAY_SEP, eqIdx + 1) != -1) continue
            val namespace = token.substring(0, colonIdx)
            val variantId = token.substring(colonIdx + 1, eqIdx)
            val day = token.substring(eqIdx + 1).toIntOrNull() ?: continue
            result.add(ExposureRecord(namespace, variantId, day))
        }
        return result
    }

    fun prune(
        records: List<ExposureRecord>,
        today: Int,
        windowDays: Int = DEFAULT_WINDOW_DAYS,
        maxBytes: Int = MAX_BYTES,
    ): List<ExposureRecord> {
        if (windowDays <= 0 || maxBytes <= 0 || records.isEmpty()) return emptyList()
        val minDay = today.toLong() - windowDays.toLong() + 1L
        val deduped = LinkedHashMap<Pair<String, String>, ExposureRecord>()

        for (record in records) {
            val clampedDay = if (record.day > today) today else record.day
            if (clampedDay.toLong() < minDay) continue
            val key = record.namespace to record.variantId
            val existing = deduped[key]
            if (existing == null || clampedDay >= existing.day) {
                deduped.remove(key)
                deduped[key] = ExposureRecord(record.namespace, record.variantId, clampedDay)
            }
        }

        val ordered = deduped.values.sortedBy { it.day }
        if (ordered.isEmpty()) return emptyList()

        val entrySizes = IntArray(ordered.size) { idx ->
            val r = ordered[idx]
            "${r.namespace}$NS_SEP${r.variantId}$DAY_SEP${r.day}".toByteArray(Charsets.UTF_8).size
        }
        var totalBytes = entrySizes.sum() + (ordered.size - 1)
        var startIdx = 0
        while (startIdx < ordered.size && totalBytes > maxBytes) {
            totalBytes -= entrySizes[startIdx]
            if (startIdx < ordered.size - 1) {
                totalBytes -= 1
            }
            startIdx++
        }
        return if (startIdx == 0) ordered else ordered.subList(startIdx, ordered.size).toList()
    }

    fun recentIds(
        records: List<ExposureRecord>,
        namespace: String,
        today: Int,
        windowDays: Int = DEFAULT_WINDOW_DAYS,
    ): Set<String> {
        if (windowDays <= 0 || records.isEmpty()) return emptySet()
        val minDay = today.toLong() - windowDays.toLong() + 1L
        val ids = LinkedHashSet<String>()
        for (record in records) {
            if (record.namespace != namespace) continue
            val clampedDay = if (record.day > today) today else record.day
            if (clampedDay.toLong() >= minDay) {
                ids.add(record.variantId)
            }
        }
        return ids
    }

    fun recentIdsLastN(
        records: List<ExposureRecord>,
        namespace: String,
        n: Int,
    ): Set<String> {
        if (n <= 0 || records.isEmpty()) return emptySet()
        val deduped = LinkedHashMap<String, ExposureRecord>()
        for (record in records) {
            if (record.namespace != namespace) continue
            val existing = deduped[record.variantId]
            if (existing == null || record.day >= existing.day) {
                deduped.remove(record.variantId)
                deduped[record.variantId] = record
            }
        }
        return deduped.values
            .sortedBy { it.day }
            .takeLast(n)
            .mapTo(LinkedHashSet()) { it.variantId }
    }

    fun record(
        records: List<ExposureRecord>,
        namespace: String,
        ids: Collection<String>,
        today: Int,
    ): List<ExposureRecord> {
        val combined = ArrayList<ExposureRecord>(records.size + ids.size)
        combined.addAll(records)
        for (id in ids) {
            combined.add(ExposureRecord(namespace, id, today))
        }
        return prune(combined, today)
    }

    private fun requireToken(value: String, label: String) {
        require(value.isNotEmpty()) { "$label must not be empty" }
        require(ENTRY_SEP !in value && NS_SEP !in value && DAY_SEP !in value) {
            "$label must not contain ':', '=', or ',': $value"
        }
    }
}
