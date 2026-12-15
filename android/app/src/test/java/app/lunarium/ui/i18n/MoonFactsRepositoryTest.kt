package app.lunarium.ui.i18n

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MoonFactsRepositoryTest {
    private fun resolveRawFile(name: String): File {
        val candidates = listOf(
            File("src/main/res/raw/$name"),
            File("android/app/src/main/res/raw/$name"),
        )
        return candidates.firstOrNull { it.isFile }
            ?: error("Could not locate raw resource $name from ${File(".").absolutePath}")
    }

    @Test
    fun parseFactsSkipsBlankLinesAndTrims() {
        val parsed = MoonFactsRepository.parseFacts("  First fact.  \n\n  \nSecond fact.\r\n")
        assertEquals(listOf("First fact.", "Second fact."), parsed)
    }

    @Test
    fun rawFactDecksMeetCountUniquenessAndFormatRules() {
        val ruFacts = MoonFactsRepository.parseFacts(resolveRawFile("moon_facts_ru.txt").readText(Charsets.UTF_8))
        val enFacts = MoonFactsRepository.parseFacts(resolveRawFile("moon_facts_en.txt").readText(Charsets.UTF_8))

        assertTrue("Expected at least 250 RU facts, got ${ruFacts.size}", ruFacts.size >= 250)
        assertTrue("Expected at least 250 EN facts, got ${enFacts.size}", enFacts.size >= 250)
        assertEquals("RU and EN fact counts must match", ruFacts.size, enFacts.size)

        val numberPrefix = Regex("""^\d+\.""")
        for ((lang, facts) in listOf("RU" to ruFacts, "EN" to enFacts)) {
            val seen = HashSet<String>(facts.size)
            facts.forEachIndexed { idx, fact ->
                assertTrue("$lang fact #$idx length ${fact.length} out of 25..360", fact.length in 25..360)
                assertFalse("$lang fact #$idx must not have leading numbering: $fact", numberPrefix.containsMatchIn(fact))
                val norm = fact.lowercase().replace(Regex("""\s+"""), " ").trim()
                assertTrue("Duplicate $lang fact #$idx: $fact", seen.add(norm))
            }
        }
    }
}
