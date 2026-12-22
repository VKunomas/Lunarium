package app.lunarium.domain.astronomy

/**
 * First 16 additional world lunar myths (2 per phase index 0..7) extending
 * [LunarMythCatalog] from 28 to 44 entries with distinct global cultures.
 */
internal object LunarMythCatalogExtraA {
    val ENTRIES: List<LunarMythEntry> = listOf(
        LunarMythEntry("myth_vietnamese", 0, "alphonsus"),
        LunarMythEntry("myth_armenian", 0, "arzachel"),
        LunarMythEntry("myth_navajo", 1, "langrenus"),
        LunarMythEntry("myth_basque", 1, "atlas"),
        LunarMythEntry("myth_yakut", 2, "hercules"),
        LunarMythEntry("myth_ainu", 2, "cyrillus"),
        LunarMythEntry("myth_ethiopian", 3, "catharina"),
        LunarMythEntry("myth_burmese", 3, "cassini"),
        LunarMythEntry("myth_polish", 4, "aristillus"),
        LunarMythEntry("myth_bulgarian", 4, "autolycus"),
        LunarMythEntry("myth_berber", 5, "eudoxus"),
        LunarMythEntry("myth_hittite", 5, "fracastorius"),
        LunarMythEntry("myth_romanian", 6, "maginus"),
        LunarMythEntry("myth_guarani", 6, "walter"),
        LunarMythEntry("myth_zulu", 7, "longomontanus"),
        LunarMythEntry("myth_thai", 7, "cleomedes"),
    )
}
