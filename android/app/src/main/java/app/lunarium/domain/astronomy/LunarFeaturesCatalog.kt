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
 * Pure-JVM curated selenographic catalog of 48 iconic lunar maria and craters (IAU coordinates).
 * Positive latitude = North, positive longitude = East (Mare Crisium side).
 * [FEATURES] preserves the original 22 K-07 landmarks; [ALL] exposes the expanded 48-feature atlas.
 */
object LunarFeaturesCatalog {
    val FEATURES: List<LunarFeature> = listOf(
        // Core Maria / Seas (8)
        LunarFeature("mare_crisium", LunarFeatureKind.MARE, 17.0, 59.1, 555, LunarInstrument.NAKED_EYE),
        LunarFeature("mare_fecunditatis", LunarFeatureKind.MARE, -7.8, 51.3, 840, LunarInstrument.NAKED_EYE),
        LunarFeature("mare_tranquillitatis", LunarFeatureKind.MARE, 8.5, 31.4, 873, LunarInstrument.NAKED_EYE),
        LunarFeature("mare_nectaris", LunarFeatureKind.MARE, -15.2, 35.5, 333, LunarInstrument.NAKED_EYE),
        LunarFeature("mare_serenitatis", LunarFeatureKind.MARE, 28.0, 17.5, 674, LunarInstrument.NAKED_EYE),
        LunarFeature("mare_imbrium", LunarFeatureKind.MARE, 32.8, -15.6, 1145, LunarInstrument.NAKED_EYE),
        LunarFeature("mare_humorum", LunarFeatureKind.MARE, -24.4, -38.6, 389, LunarInstrument.BINOCULARS),
        LunarFeature("oceanus_procellarum", LunarFeatureKind.MARE, 18.4, -57.4, 2568, LunarInstrument.NAKED_EYE),
        // Core Craters (14)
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

    val ALL: List<LunarFeature> = FEATURES + listOf(
        // Additional Maria / Bays (5)
        LunarFeature("mare_nubium", LunarFeatureKind.MARE, -21.3, -16.6, 715, LunarInstrument.NAKED_EYE),
        LunarFeature("mare_frigoris", LunarFeatureKind.MARE, 56.0, 1.4, 1596, LunarInstrument.NAKED_EYE),
        LunarFeature("mare_vaporum", LunarFeatureKind.MARE, 13.3, 3.6, 245, LunarInstrument.BINOCULARS),
        LunarFeature("sinus_iridum", LunarFeatureKind.MARE, 44.1, -31.5, 236, LunarInstrument.BINOCULARS),
        LunarFeature("mare_cognitum", LunarFeatureKind.MARE, -10.0, -23.1, 376, LunarInstrument.BINOCULARS),
        // Additional Iconic Craters (21)
        LunarFeature("ptolemaeus", LunarFeatureKind.CRATER, -9.2, -1.8, 154, LunarInstrument.BINOCULARS),
        LunarFeature("alphonsus", LunarFeatureKind.CRATER, -13.4, -2.8, 119, LunarInstrument.BINOCULARS),
        LunarFeature("arzachel", LunarFeatureKind.CRATER, -18.2, -1.9, 97, LunarInstrument.BINOCULARS),
        LunarFeature("langrenus", LunarFeatureKind.CRATER, -8.9, 61.0, 132, LunarInstrument.BINOCULARS),
        LunarFeature("posidonius", LunarFeatureKind.CRATER, 31.8, 29.9, 95, LunarInstrument.BINOCULARS),
        LunarFeature("atlas", LunarFeatureKind.CRATER, 46.7, 44.4, 87, LunarInstrument.BINOCULARS),
        LunarFeature("hercules", LunarFeatureKind.CRATER, 46.7, 39.1, 69, LunarInstrument.BINOCULARS),
        LunarFeature("cyrillus", LunarFeatureKind.CRATER, -13.2, 24.0, 98, LunarInstrument.BINOCULARS),
        LunarFeature("catharina", LunarFeatureKind.CRATER, -18.1, 23.4, 100, LunarInstrument.BINOCULARS),
        LunarFeature("cassini", LunarFeatureKind.CRATER, 40.2, 4.6, 57, LunarInstrument.BINOCULARS),
        LunarFeature("aristillus", LunarFeatureKind.CRATER, 33.9, 1.2, 55, LunarInstrument.BINOCULARS),
        LunarFeature("autolycus", LunarFeatureKind.CRATER, 30.7, 1.5, 39, LunarInstrument.BINOCULARS),
        LunarFeature("eudoxus", LunarFeatureKind.CRATER, 44.3, 16.3, 67, LunarInstrument.BINOCULARS),
        LunarFeature("fracastorius", LunarFeatureKind.CRATER, -21.5, 33.2, 124, LunarInstrument.BINOCULARS),
        LunarFeature("maginus", LunarFeatureKind.CRATER, -50.0, -6.3, 163, LunarInstrument.BINOCULARS),
        LunarFeature("walter", LunarFeatureKind.CRATER, -33.1, 1.0, 132, LunarInstrument.BINOCULARS),
        LunarFeature("longomontanus", LunarFeatureKind.CRATER, -49.6, -21.7, 145, LunarInstrument.BINOCULARS),
        LunarFeature("albategnius", LunarFeatureKind.CRATER, -11.2, 4.1, 131, LunarInstrument.BINOCULARS),
        LunarFeature("endymion", LunarFeatureKind.CRATER, 53.9, 57.0, 122, LunarInstrument.BINOCULARS),
        LunarFeature("cleomedes", LunarFeatureKind.CRATER, 27.7, 56.0, 126, LunarInstrument.BINOCULARS),
        LunarFeature("piccolomini", LunarFeatureKind.CRATER, -29.7, 32.2, 88, LunarInstrument.BINOCULARS),
    )

    private val BY_ID: Map<String, LunarFeature> = ALL.associateBy { it.id }

    fun byId(id: String): LunarFeature? = BY_ID[id]
}
