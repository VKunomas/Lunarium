package app.lunarium.domain.astronomy

/**
 * Second 16 additional world lunar myths (2 per phase index 0..7) extending
 * [LunarMythCatalog] from 44 to 60 entries with distinct global cultures.
 */
internal object LunarMythCatalogExtraB {
    val ENTRIES: List<LunarMythEntry> = listOf(
        LunarMythEntry("myth_breton", 0, "piccolomini"),
        LunarMythEntry("myth_hungarian", 0, "mare_vaporum"),
        LunarMythEntry("myth_sami", 1, "mare_cognitum"),
        LunarMythEntry("myth_javanese", 1, "mare_tranquillitatis"),
        LunarMythEntry("myth_filipino", 2, "aristarchus"),
        LunarMythEntry("myth_tongan", 2, "mare_frigoris"),
        LunarMythEntry("myth_evenki", 3, "mare_serenitatis"),
        LunarMythEntry("myth_swahili", 3, "mare_humorum"),
        LunarMythEntry("myth_hopi", 4, "copernicus"),
        LunarMythEntry("myth_mapuche", 4, "mare_crisium"),
        LunarMythEntry("myth_malagasy", 5, "plato"),
        LunarMythEntry("myth_khmer", 5, "clavius"),
        LunarMythEntry("myth_czech", 6, "mare_fecunditatis"),
        LunarMythEntry("myth_haida", 6, "kepler"),
        LunarMythEntry("myth_roman", 7, "mare_nectaris"),
        LunarMythEntry("myth_amis", 7, "oceanus_procellarum"),
    )
}
