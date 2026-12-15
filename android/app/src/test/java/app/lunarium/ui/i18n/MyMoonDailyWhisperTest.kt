package app.lunarium.ui.i18n

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MyMoonDailyWhisperTest {
    private val dayMs = 86_400_000L
    private val birthNoon = 800_000_000_000L + 43_200_000L

    @Test
    fun coversAllFiveTiersAndClampsOutOfRangeValues() {
        val boundaryInputs = listOf(-10, 0, 19, 20, 39, 40, 50, 59, 60, 79, 80, 100, 150)
        for (lang in AppLanguage.entries) {
            val tierRepresentatives = listOf(0, 20, 40, 60, 80).map { sim ->
                MyMoonDailyWhisper.pickWhisper(lang, sim, 1_750_000_000_000L, birthNoon)
            }
            assertEquals(5, tierRepresentatives.toSet().size)
            for (sim in boundaryInputs) {
                val phrase = MyMoonDailyWhisper.pickWhisper(lang, sim, 1_750_000_000_000L, birthNoon)
                assertTrue(phrase.isNotBlank())
            }
            assertEquals(
                MyMoonDailyWhisper.pickWhisper(lang, 0, 1_750_000_000_000L, birthNoon),
                MyMoonDailyWhisper.pickWhisper(lang, -10, 1_750_000_000_000L, birthNoon),
            )
            assertEquals(
                MyMoonDailyWhisper.pickWhisper(lang, 100, 1_750_000_000_000L, birthNoon),
                MyMoonDailyWhisper.pickWhisper(lang, 150, 1_750_000_000_000L, birthNoon),
            )
            assertEquals(
                MyMoonDailyWhisper.pickWhisper(lang, 0, 1_750_000_000_000L, birthNoon),
                MyMoonDailyWhisper.pickWhisper(lang, 19, 1_750_000_000_000L, birthNoon),
            )
            assertEquals(
                MyMoonDailyWhisper.pickWhisper(lang, 80, 1_750_000_000_000L, birthNoon),
                MyMoonDailyWhisper.pickWhisper(lang, 100, 1_750_000_000_000L, birthNoon),
            )
        }
    }

    @Test
    fun deterministicWithinSameDayAndVariesAcrossConsecutiveDays() {
        val baseDayStart = 20_000L * dayMs
        for (lang in AppLanguage.entries) {
            for (sim in listOf(10, 30, 50, 70, 90)) {
                val morning = MyMoonDailyWhisper.pickWhisper(lang, sim, baseDayStart + 3_600_000L, birthNoon)
                val lateNight = MyMoonDailyWhisper.pickWhisper(lang, sim, baseDayStart + dayMs - 60_000L, birthNoon)
                assertEquals(morning, lateNight)

                val fourDays = (0 until 4).map { offset ->
                    MyMoonDailyWhisper.pickWhisper(lang, sim, baseDayStart + offset * dayMs + 43_200_000L, birthNoon)
                }
                assertEquals(4, fourDays.toSet().size)
            }
        }
    }
}
