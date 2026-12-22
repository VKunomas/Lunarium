package app.lunarium.ui.i18n

internal data class LunarMythLangCopy(
    val title: String,
    val culture: String,
    val teaser: String,
    val fullStory: String,
    val reflection: String,
)

internal object MyMoonK10gMythCopy {
    private val RU_ENTRIES: Map<String, LunarMythLangCopy> by lazy {
        MyMoonK10gMythsRuPart1.ENTRIES +
            MyMoonK10gMythsRuPart2.ENTRIES +
            MyMoonK10gMythsRuPart3.ENTRIES +
            MyMoonK10gMythsRuPart4.ENTRIES
    }
    private val EN_ENTRIES: Map<String, LunarMythLangCopy> by lazy {
        MyMoonK10gMythsEnPart1.ENTRIES +
            MyMoonK10gMythsEnPart2.ENTRIES +
            MyMoonK10gMythsEnPart3.ENTRIES +
            MyMoonK10gMythsEnPart4.ENTRIES
    }

    private fun entry(entryId: String, lang: AppLanguage): LunarMythLangCopy? =
        if (lang == AppLanguage.RU) RU_ENTRIES[entryId] else EN_ENTRIES[entryId]

    fun title(entryId: String, lang: AppLanguage): String =
        entry(entryId, lang)?.title ?: entryId

    fun culture(entryId: String, lang: AppLanguage): String =
        entry(entryId, lang)?.culture ?: ""

    fun teaser(entryId: String, lang: AppLanguage): String =
        entry(entryId, lang)?.teaser ?: ""

    fun fullStory(entryId: String, lang: AppLanguage): String =
        entry(entryId, lang)?.fullStory ?: ""

    fun reflectionPrompt(entryId: String, lang: AppLanguage): String =
        entry(entryId, lang)?.reflection ?: ""
}
