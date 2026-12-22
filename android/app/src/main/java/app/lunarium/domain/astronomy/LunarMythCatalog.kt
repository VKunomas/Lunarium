package app.lunarium.domain.astronomy

/**
 * 60 world lunar myths covering diverse cultures across every continent,
 * evenly distributed across all 8 lunar phase indices (0..7; 7-8 myths per phase)
 * and paired with real landmarks from [LunarFeaturesCatalog].
 */
object LunarMythCatalog {
    private val BASE_ENTRIES: List<LunarMythEntry> = listOf(
        LunarMythEntry("myth_slavic", 0, "mare_tranquillitatis"),
        LunarMythEntry("myth_norse", 1, "mare_frigoris"),
        LunarMythEntry("myth_greek", 2, "aristarchus"),
        LunarMythEntry("myth_japanese", 3, "mare_serenitatis"),
        LunarMythEntry("myth_mayan", 4, "copernicus"),
        LunarMythEntry("myth_celtic", 5, "plato"),
        LunarMythEntry("myth_polynesian", 6, "mare_humorum"),
        LunarMythEntry("myth_hindu", 7, "mare_nectaris"),
        LunarMythEntry("myth_chinese", 0, "sinus_iridum"),
        LunarMythEntry("myth_cherokee", 1, "eratosthenes"),
        LunarMythEntry("myth_inuit", 2, "endymion"),
        LunarMythEntry("myth_lakota", 3, "tycho"),
        LunarMythEntry("myth_egyptian", 4, "mare_crisium"),
        LunarMythEntry("myth_sumerian", 5, "clavius"),
        LunarMythEntry("myth_korean", 6, "mare_fecunditatis"),
        LunarMythEntry("myth_aztec", 7, "oceanus_procellarum"),
        LunarMythEntry("myth_maori", 0, "mare_imbrium"),
        LunarMythEntry("myth_yoruba", 1, "gassendi"),
        LunarMythEntry("myth_aboriginal", 2, "schickard"),
        LunarMythEntry("myth_persian", 3, "petavius"),
        LunarMythEntry("myth_tibetan", 4, "archimedes"),
        LunarMythEntry("myth_finnish", 5, "aristoteles"),
        LunarMythEntry("myth_baltic", 6, "kepler"),
        LunarMythEntry("myth_georgian", 7, "theophilus"),
        LunarMythEntry("myth_bedouin", 0, "albategnius"),
        LunarMythEntry("myth_inca", 1, "posidonius"),
        LunarMythEntry("myth_mongolian", 2, "mare_nubium"),
        LunarMythEntry("myth_scottish", 3, "grimaldi"),
    )

    val ENTRIES: List<LunarMythEntry> =
        BASE_ENTRIES + LunarMythCatalogExtraA.ENTRIES + LunarMythCatalogExtraB.ENTRIES

    fun forDay(epochMillis: Long, phaseIndex: Int): LunarMythEntry {
        val exact = ENTRIES.filter { it.phaseIndex == phaseIndex.mod(8) }
        val pool = if (exact.isNotEmpty()) exact else ENTRIES
        val dayIndex = (epochMillis / 86_400_000L).toInt()
        return pool[dayIndex.mod(pool.size)]
    }

    fun featuredLandmark(epochMillis: Long): LunarFeature {
        val dayIndex = (epochMillis / 86_400_000L).toInt()
        val entry = ENTRIES[dayIndex.mod(ENTRIES.size)]
        return LunarFeaturesCatalog.byId(entry.featureId) ?: LunarFeaturesCatalog.ALL.first()
    }
}
