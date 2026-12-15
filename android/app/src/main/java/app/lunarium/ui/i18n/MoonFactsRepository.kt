package app.lunarium.ui.i18n

import android.content.Context
import app.lunarium.R

object MoonFactsRepository {
    fun parseFacts(rawText: String): List<String> = rawText
        .lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .toList()

    fun loadFacts(context: Context, lang: AppLanguage, fallback: List<String>): List<String> {
        val resId = when (lang) {
            AppLanguage.RU -> R.raw.moon_facts_ru
            AppLanguage.EN -> R.raw.moon_facts_en
        }
        val parsed = try {
            context.resources.openRawResource(resId).bufferedReader(Charsets.UTF_8).use { reader ->
                parseFacts(reader.readText())
            }
        } catch (_: Throwable) {
            emptyList()
        }
        return parsed.ifEmpty { fallback }
    }
}
