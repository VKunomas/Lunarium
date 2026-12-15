package app.lunarium.domain.astronomy

import java.util.Locale

data class OfflineCity(
    val id: String,
    val latDeg: Double,
    val lonDeg: Double,
    val timeZoneId: String,
    val nameRu: String,
    val nameEn: String,
) {
    fun displayName(isRussian: Boolean): String = if (isRussian) nameRu else nameEn
}

/**
 * Pure-JVM offline city dataset parser & bilingual search (`id|lat|lon|tz|name_ru|name_en`).
 */
object OfflineCityMath {
    fun parseCities(lines: Sequence<String>): List<OfflineCity> {
        val out = ArrayList<OfflineCity>()
        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#")) continue
            val parts = line.split('|')
            if (parts.size != 6) continue
            val id = parts[0].trim()
            val lat = parts[1].trim().toDoubleOrNull() ?: continue
            val lon = parts[2].trim().toDoubleOrNull() ?: continue
            val tz = parts[3].trim()
            val ru = parts[4].trim()
            val en = parts[5].trim()
            if (id.isEmpty() || tz.isEmpty() || ru.isEmpty() || en.isEmpty()) continue
            if (lat !in -90.0..90.0 || lon !in -180.0..180.0) continue
            out.add(OfflineCity(id, lat, lon, tz, ru, en))
        }
        return out
    }

    fun parseCitiesText(raw: String): List<OfflineCity> = parseCities(raw.lineSequence())

    fun findById(cities: List<OfflineCity>, id: String?): OfflineCity? {
        if (id.isNullOrBlank()) return null
        return cities.firstOrNull { it.id == id }
    }

    fun search(
        cities: List<OfflineCity>,
        query: String,
        isRussian: Boolean = false,
        limit: Int = 30,
    ): List<OfflineCity> {
        val needle = normalizeQuery(query)
        if (needle.isEmpty()) return cities.take(limit)

        val scored = ArrayList<Pair<Int, OfflineCity>>()
        for (city in cities) {
            val ru = normalizeQuery(city.nameRu)
            val en = normalizeQuery(city.nameEn)
            val id = normalizeQuery(city.id)
            val rank = when {
                ru == needle || en == needle || id == needle -> 0
                ru.startsWith(needle) || en.startsWith(needle) -> 1
                ru.contains(needle) || en.contains(needle) || id.contains(needle) -> 2
                else -> -1
            }
            if (rank >= 0) scored.add(rank to city)
        }
        return scored
            .sortedWith(compareBy<Pair<Int, OfflineCity>> { it.first }.thenBy { it.second.displayName(isRussian) })
            .take(limit)
            .map { it.second }
    }

    private fun normalizeQuery(text: String): String =
        text.trim().lowercase(Locale.ROOT).replace('ё', 'е')
}
