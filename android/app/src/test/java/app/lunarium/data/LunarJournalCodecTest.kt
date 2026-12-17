package app.lunarium.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class LunarJournalCodecTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun emptyAndMalformedInputsReturnEmptyList() {
        assertTrue(LunarJournalCodec.decode("").isEmpty())
        assertTrue(LunarJournalCodec.decode("   \n\t  ").isEmpty())
        assertTrue(LunarJournalCodec.decode("[]").isEmpty())
        assertTrue(LunarJournalCodec.decode("not-json").isEmpty())
        assertTrue(LunarJournalCodec.decode("{}").isEmpty())
    }

    @Test
    fun roundTripPreservesEscapedCharactersAndUnicode() {
        val entries = listOf(
            LunarJournalEntry(
                id = "entry-1",
                ymd = "2025-04-13",
                epochMillis = 1_744_545_600_000L,
                phaseNameIndex = 4,
                illumPercent = 100,
                lunarDay = 15,
                mood = JournalMood.INSPIRED,
                note = "Line 1 \"quoted\"\nLine 2\tbackslash \\ and CR\r\nПривет, Луна!",
                updatedAtMillis = 1_744_546_000_000L,
            ),
            LunarJournalEntry(
                id = "entry-2",
                ymd = "2025-04-01",
                epochMillis = 1_743_508_800_000L,
                phaseNameIndex = 1,
                illumPercent = 18,
                lunarDay = 4,
                mood = JournalMood.DREAMY,
                note = "",
                updatedAtMillis = 1_743_509_000_000L,
            ),
        )

        val encoded = LunarJournalCodec.encode(entries)
        val decoded = LunarJournalCodec.decode(encoded)
        assertEquals(entries, decoded)
    }

    @Test
    fun decodesAllMoodsAndFallsBackSafelyOnUnknownMoodOrExtraFields() {
        val allMoods = JournalMood.entries.mapIndexed { idx, mood ->
            LunarJournalEntry(
                id = "m-$idx",
                ymd = "2025-05-0${idx + 1}",
                epochMillis = 1_746_000_000_000L + idx * 86_400_000L,
                phaseNameIndex = idx % 8,
                illumPercent = idx * 20,
                lunarDay = idx + 1,
                mood = mood,
                note = "Mood ${mood.name}",
                updatedAtMillis = 1_746_000_000_000L + idx,
            )
        }
        assertEquals(allMoods, LunarJournalCodec.decode(LunarJournalCodec.encode(allMoods)))

        val withExtras = """
            [
              {
                "extraObj": {"nested": [1, 2, true]},
                "id": "ext-1",
                "ymd": "2025-06-01",
                "epochMillis": 1748779200000,
                "phaseNameIndex": 2,
                "illumPercent": 45,
                "lunarDay": 6,
                "mood": "MYSTERIOUS_UNKNOWN",
                "note": "Escaped \u0041",
                "updatedAtMillis": 1748779300000
              }
            ]
        """.trimIndent()
        val decoded = LunarJournalCodec.decode(withExtras)
        assertEquals(1, decoded.size)
        assertEquals(JournalMood.CALM, decoded[0].mood)
        assertEquals("Escaped A", decoded[0].note)
    }

    @Test
    fun storeSortsNewestEpochThenUpdatedAtAndSupportsUpsertAndDelete() {
        val file = File(tempFolder.root, "lunar_journal.json")
        val older = LunarJournalEntry("a", "2025-03-01", 1_000L, 0, 1, 1, JournalMood.CALM, "older", 10L)
        val sameDayOlderEdit = LunarJournalEntry("b", "2025-03-10", 5_000L, 2, 50, 10, JournalMood.REFLECTIVE, "v1", 20L)
        val sameDayNewerEdit = LunarJournalEntry("c", "2025-03-10", 5_000L, 2, 50, 10, JournalMood.ENERGIZED, "c", 30L)
        val newest = LunarJournalEntry("d", "2025-03-15", 9_000L, 4, 99, 15, JournalMood.INSPIRED, "newest", 15L)

        LunarJournalStore.upsertToFile(file, older)
        LunarJournalStore.upsertToFile(file, sameDayOlderEdit)
        LunarJournalStore.upsertToFile(file, sameDayNewerEdit)
        val afterInserts = LunarJournalStore.upsertToFile(file, newest)

        assertEquals(listOf("d", "c", "b", "a"), afterInserts.map { it.id })

        val updatedB = sameDayOlderEdit.copy(note = "v2", updatedAtMillis = 99L)
        val afterUpsert = LunarJournalStore.upsertToFile(file, updatedB)
        assertEquals(listOf("d", "b", "c", "a"), afterUpsert.map { it.id })
        assertEquals("v2", afterUpsert[1].note)

        val afterDelete = LunarJournalStore.deleteFromFile(file, "c")
        assertEquals(listOf("d", "b", "a"), afterDelete.map { it.id })
        assertEquals(afterDelete, LunarJournalStore.loadFromFile(file))
    }
}
