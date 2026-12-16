package app.lunarium.domain.astronomy

enum class LunarFeatureKind {
    MARE,
    CRATER,
}

enum class LunarInstrument {
    NAKED_EYE,
    BINOCULARS,
}

data class LunarFeature(
    val id: String,
    val kind: LunarFeatureKind,
    val latDeg: Double,
    val lonDeg: Double,
    val diameterKm: Int,
    val minInstrument: LunarInstrument,
)

/**
 * Pure-JVM curated selenographic catalog of 22 iconic lunar maria and craters (IAU coordinates).
 * Positive latitude = North, positive longitude = East (Mare Crisium side).
 */
object LunarFeaturesCatalog {
    val FEATURES: List<LunarFeature> = listOf(
        // Maria / Seas (8)
        LunarFeature("mare_crisium", LunarFeatureKind.MARE, 17.0, 59.1, 555, LunarInstrument.NAKED_EYE),
        LunarFeature("mare_fecunditatis", LunarFeatureKind.MARE, -7.8, 51.3, 840, LunarInstrument.NAKED_EYE),
        LunarFeature("mare_tranquillitatis", LunarFeatureKind.MARE, 8.5, 31.4, 873, LunarInstrument.NAKED_EYE),
        LunarFeature("mare_nectaris", LunarFeatureKind.MARE, -15.2, 35.5, 333, LunarInstrument.NAKED_EYE),
        LunarFeature("mare_serenitatis", LunarFeatureKind.MARE, 28.0, 17.5, 674, LunarInstrument.NAKED_EYE),
        LunarFeature("mare_imbrium", LunarFeatureKind.MARE, 32.8, -15.6, 1145, LunarInstrument.NAKED_EYE),
        LunarFeature("mare_humorum", LunarFeatureKind.MARE, -24.4, -38.6, 389, LunarInstrument.BINOCULARS),
        LunarFeature("oceanus_procellarum", LunarFeatureKind.MARE, 18.4, -57.4, 2568, LunarInstrument.NAKED_EYE),
        // Craters (14)
        LunarFeature("petavius", LunarFeatureKind.CRATER, -25.3, 60.4, 184, LunarInstrument.BINOCULARS),
        LunarFeature("theophilus", LunarFeatureKind.CRATER, -11.4, 26.4, 98, LunarInstrument.BINOCULARS),
        LunarFeature("aristoteles", LunarFeatureKind.CRATER, 50.2, 17.4, 87, LunarInstrument.BINOCULARS),
        LunarFeature("archimedes", LunarFeatureKind.CRATER, 29.7, -4.0, 81, LunarInstrument.BINOCULARS),
        LunarFeature("plato", LunarFeatureKind.CRATER, 51.6, -9.3, 101, LunarInstrument.BINOCULARS),
        LunarFeature("eratosthenes", LunarFeatureKind.CRATER, 14.5, -11.3, 59, LunarInstrument.BINOCULARS),
        LunarFeature("tycho", LunarFeatureKind.CRATER, -43.3, -11.2, 85, LunarInstrument.BINOCULARS),
        LunarFeature("clavius", LunarFeatureKind.CRATER, -58.4, -14.4, 231, LunarInstrument.BINOCULARS),
        LunarFeature("copernicus", LunarFeatureKind.CRATER, 9.6, -20.1, 96, LunarInstrument.BINOCULARS),
        LunarFeature("kepler", LunarFeatureKind.CRATER, 8.1, -38.0, 29, LunarInstrument.BINOCULARS),
        LunarFeature("gassendi", LunarFeatureKind.CRATER, -17.5, -39.9, 111, LunarInstrument.BINOCULARS),
        LunarFeature("aristarchus", LunarFeatureKind.CRATER, 23.7, -47.4, 40, LunarInstrument.BINOCULARS),
        LunarFeature("schickard", LunarFeatureKind.CRATER, -44.4, -55.1, 212, LunarInstrument.BINOCULARS),
        LunarFeature("grimaldi", LunarFeatureKind.CRATER, -5.2, -68.6, 173, LunarInstrument.BINOCULARS),
    )

    private val BY_ID: Map<String, LunarFeature> = FEATURES.associateBy { it.id }

    fun byId(id: String): LunarFeature? = BY_ID[id]
}
