package app.lunarium.domain.astronomy

import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.MyMoonK10gCopy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LunarMythCatalogTest {
    @Test
    fun catalogHasSixtyUniqueMythsBalancedAcrossAllEightPhases() {
        val entries = LunarMythCatalog.ENTRIES
        assertEquals(60, entries.size)
        assertEquals(60, entries.map { it.id }.distinct().size)
        assertTrue(entries.all { it.phaseIndex in 0..7 })

        for (phase in 0..7) {
            val count = entries.count { it.phaseIndex == phase }
            assertTrue("Phase $phase expected >= 7 myths, got $count", count >= 7)
            assertTrue("Phase $phase expected <= 8 myths, got $count", count <= 8)
        }

        for (entry in entries) {
            assertNotNull("Unknown featureId ${entry.featureId}", LunarFeaturesCatalog.byId(entry.featureId))
        }
    }

    @Test
    fun everyMythHasUniqueNonBlankRuAndEnCopy() {
        val entries = LunarMythCatalog.ENTRIES
        for (lang in AppLanguage.entries) {
            val titles = entries.map { MyMoonK10gCopy.mythTitle(it.id, lang) }
            assertEquals("Duplicate titles for $lang", 60, titles.distinct().size)

            val cultureChips = entries.map {
                MyMoonK10gCopy.mythCulture(it.id, lang).substringBefore(" ·").trim()
            }
            assertTrue("Blank culture chip for $lang", cultureChips.all { it.isNotBlank() })

            for (entry in entries) {
                val title = MyMoonK10gCopy.mythTitle(entry.id, lang)
                val culture = MyMoonK10gCopy.mythCulture(entry.id, lang)
                val teaser = MyMoonK10gCopy.mythTeaser(entry.id, lang)
                val story = MyMoonK10gCopy.mythFullStory(entry.id, lang)
                val reflection = MyMoonK10gCopy.mythReflectionPrompt(entry.id, lang)

                assertNotEquals(entry.id, title)
                assertTrue(title.isNotBlank() && culture.isNotBlank())
                assertTrue("Short teaser for ${entry.id}/$lang", teaser.length >= 20)
                assertTrue("Short story for ${entry.id}/$lang", story.length >= 80)
                assertTrue("Short reflection for ${entry.id}/$lang", reflection.length >= 20)
            }
        }
    }

    @Test
    fun forDayReturnsMatchingPhaseEntriesAndCyclesAcrossDays() {
        val dayMs = 86_400_000L
        val base = 1_750_000_000_000L
        for (phase in 0..7) {
            val seen = (0 until 8).map { offset ->
                val myth = LunarMythCatalog.forDay(base + offset * dayMs, phase)
                assertEquals(phase, myth.phaseIndex)
                myth.id
            }.toSet()
            assertTrue("Phase $phase should rotate across >= 7 myths", seen.size >= 7)
        }
    }
}
