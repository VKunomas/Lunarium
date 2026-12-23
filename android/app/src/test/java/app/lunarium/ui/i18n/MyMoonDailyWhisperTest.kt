package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.PerceptionMode
import app.lunarium.domain.copy.CopyDay
import app.lunarium.domain.copy.CopySpeechForm
import app.lunarium.domain.copy.CycleTrigger
import app.lunarium.domain.copy.DailyPersonalContext
import app.lunarium.domain.copy.EnergyPolarity
import app.lunarium.domain.copy.LifeAxis
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MyMoonDailyWhisperTest {
    private val dayMs = 86_400_000L
    private val utc = TimeZone.getTimeZone("UTC")
    private val baseDay = 20_000L
    private val british = listOf("favour", "judgement", "neighbour", "colour", "centre", "honour", "grey", "whilst")

    private fun noonOf(day: Long) = day * dayMs + 43_200_000L

    /** Stateful year of whispers the way a real caller drives it: last 30 ids + yesterday's form. */
    private fun simulate(
        lang: AppLanguage,
        birthYmd: String,
        salt: Long,
        days: Int,
        similarityOf: (Int) -> Int,
    ): List<WhisperSelection> {
        val recent = ArrayDeque<String>()
        val picks = ArrayList<WhisperSelection>()
        for (d in 0 until days) {
            val pick = MyMoonDailyWhisper.selectWhisper(
                lang = lang,
                similarityPercent = similarityOf(d),
                todayEpochMillis = noonOf(baseDay + d),
                birthYmd = birthYmd,
                installSalt = salt,
                timeZone = utc,
                recentIds = LinkedHashSet(recent),
                avoidForms = setOfNotNull(picks.lastOrNull()?.form),
            )
            picks += pick
            recent.addFirst(pick.id)
            if (recent.size > 30) recent.removeLast()
        }
        return picks
    }

    @Test
    fun localDayRolloverFollowsTimeZoneNotUtc() {
        val plus3 = TimeZone.getTimeZone("GMT+03:00")
        val minus5 = TimeZone.getTimeZone("GMT-05:00")
        val lateUtc = baseDay * dayMs + 23 * 3_600_000L + 30 * 60_000L
        assertEquals(CopyDay.localEpochDay(lateUtc, minus5) + 1, CopyDay.localEpochDay(lateUtc, plus3))
        val birthNoon = noonOf(9_000L)
        var differing = 0
        for (lang in AppLanguage.entries) {
            for (offset in 0 until 30) {
                val now = lateUtc + offset * dayMs
                val east = MyMoonDailyWhisper.whisperFor(lang, 50, now, birthNoon, plus3)
                val west = MyMoonDailyWhisper.whisperFor(lang, 50, now, birthNoon, minus5)
                // Midday of each zone's own local day must give the same whisper as 23:30 UTC.
                val eastLocalNoon = (baseDay + offset + 1) * dayMs + 9 * 3_600_000L
                val westLocalNoon = (baseDay + offset) * dayMs + 17 * 3_600_000L
                assertEquals(east, MyMoonDailyWhisper.whisperFor(lang, 50, eastLocalNoon, birthNoon, plus3))
                assertEquals(west, MyMoonDailyWhisper.whisperFor(lang, 50, westLocalNoon, birthNoon, minus5))
                if (east.id != west.id) differing++
            }
        }
        assertTrue("Different local days should mostly give different whispers: $differing/60", differing >= 50)
    }

    @Test
    fun birthdatesFourDaysApartDivergeAndNeverRepeatWithinThirtyDays() {
        for (lang in AppLanguage.entries) {
            for (similarityOf in listOf<(Int) -> Int>({ 50 }, { (it * 37) % 101 })) {
                val a = simulate(lang, "1990-05-12", 0L, 365, similarityOf)
                val b = simulate(lang, "1990-05-16", 0L, 365, similarityOf)
                val collisions = a.indices.count { a[it].id == b[it].id }
                assertTrue("Same-day collisions $collisions/365 ($lang)", collisions <= 22)
                for (picks in listOf(a, b)) {
                    for (i in picks.indices) {
                        for (j in maxOf(0, i - 30) until i) {
                            assertTrue("Repeat inside 30 days at $i vs $j", picks[i].id != picks[j].id)
                        }
                        if (i > 0) assertTrue("Same form twice in a row at $i", picks[i].form != picks[i - 1].form)
                    }
                }
            }
        }
    }

    @Test
    fun sameBirthdayDivergesWithInstallSalt() {
        val a = simulate(AppLanguage.EN, "1990-05-12", 11L, 120, { 50 })
        val b = simulate(AppLanguage.EN, "1990-05-12", 12L, 120, { 50 })
        assertTrue(a.indices.count { a[it].id != b[it].id } >= 100)
    }

    @Test
    fun legacyPickWhisperClampsTiersAndStaysStableWithinDay() {
        val birthNoon = 800_000_000_000L + 43_200_000L
        val today = 1_750_000_000_000L
        for (lang in AppLanguage.entries) {
            for (sim in listOf(-10, 0, 19, 20, 39, 40, 59, 60, 79, 80, 100, 150)) {
                assertTrue(MyMoonDailyWhisper.pickWhisper(lang, sim, today, birthNoon).isNotBlank())
            }
            assertEquals(
                MyMoonDailyWhisper.pickWhisper(lang, 0, today, birthNoon),
                MyMoonDailyWhisper.pickWhisper(lang, -10, today, birthNoon),
            )
            assertEquals(
                MyMoonDailyWhisper.pickWhisper(lang, 100, today, birthNoon),
                MyMoonDailyWhisper.pickWhisper(lang, 150, today, birthNoon),
            )
            assertEquals(0, MyMoonDailyWhisper.bandFor(19))
            assertEquals(1, MyMoonDailyWhisper.bandFor(40))
            assertEquals(2, MyMoonDailyWhisper.bandFor(60))
        }
    }

    @Test
    fun legacyBirthdatesFourDaysApartNoLongerMirrorEachOther() {
        val start = 20_000L * dayMs
        val ids = (0 until 365).count { d ->
            val now = start + d * dayMs + 3_600_000L
            MyMoonDailyWhisper.pickWhisper(AppLanguage.EN, 50, now, noonOf(9_000L)) ==
                MyMoonDailyWhisper.pickWhisper(AppLanguage.EN, 50, now, noonOf(9_004L))
        }
        assertTrue("Legacy callers still collide on $ids/365 days", ids <= 40)
    }

    @Test
    fun poolsCoverEveryAxisAndFormWithSharedIdsAndUsEnglish() {
        val ru = MyMoonDailyWhisperPools.linesFor(AppLanguage.RU)
        val en = MyMoonDailyWhisperPools.linesFor(AppLanguage.EN)
        assertTrue(ru.size >= 42 && en.size >= 42)
        assertEquals(ru.map { it.id }, en.map { it.id })
        assertEquals(en.size, en.map { it.id }.toSet().size)
        for (lines in listOf(ru, en)) {
            for (axis in LifeAxis.entries) {
                for (form in CopySpeechForm.entries) {
                    assertTrue("Missing $axis/$form", lines.any { it.axis == axis && it.form == form })
                }
            }
            for (band in 0..2) assertTrue(lines.count { it.cluster == band } >= 4)
            assertEquals(lines.size, lines.map { it.text }.toSet().size)
            for (line in lines) {
                assertTrue(line.text, line.text.length in 20..135)
                assertTrue(line.text, line.text.last() in ".?!")
            }
        }
        for (line in en) {
            val lower = line.text.lowercase()
            for (word in british) assertFalse("British '$word' in ${line.text}", lower.contains(word))
        }
        for (line in en + ru) assertFalse(line.text, line.text.contains("wink"))
    }

    @Test
    fun majorArcanaDeriveFromSingleTarotSource() {
        for (lang in AppLanguage.entries) {
            val derived = myMoonK10CopyFor(lang).majorArcana
            val source = LunarTarotCopy.allArcana(lang)
            assertEquals(22, derived.size)
            for (i in 0 until 22) {
                assertEquals(source[i].romanNumeral, derived[i].numeral)
                assertEquals(source[i].title, derived[i].name)
                assertEquals(source[i].directResource, derived[i].insight)
            }
        }
        assertEquals("Judgment", myMoonK10CopyFor(AppLanguage.EN).majorArcana[20].name)
    }

    private fun context(modeKey: String, arcana: Int?, day: Int = 20_100) = DailyPersonalContext(
        personSeed = 42L, birthEpochDay = 7_000, localEpochDay = day, phaseIndex = 3, lunarDay = 10,
        illumination = 0.6, daysToReturn = 9, physicalPct = 20, emotionalPct = -10, intellectualPct = 45,
        physicalRising = true, emotionalRising = false, intellectualRising = true,
        criticalChannels = emptySet(), dominantTrigger = CycleTrigger.SKY_PHASE, polarity = EnergyPolarity.STEADY,
        windowKey = "w", perceptionModeKey = modeKey, voiceKey = "warm", calibrationStateKey = null,
        dailyArcanaIndex = if (modeKey == "SCIENCE") null else arcana,
        dailyArcanaIsCrisis = arcana in setOf(13, 15, 16),
    )

    @Test
    fun bridgeIsMysticOnlyAndNeverCopiesTarotProfileText() {
        for (lang in AppLanguage.entries) {
            val profiles = LunarTarotCopy.allArcana(lang)
            for (arcana in 0..21) {
                assertNull(selectBridge(arcana, PerceptionMode.SCIENCE, context("SCIENCE", null), lang))
                assertNull(selectBridge(arcana, PerceptionMode.RHYTHM, context("RHYTHM", arcana), lang))
                val pick = selectBridge(arcana, PerceptionMode.MYSTIC, context("MYSTIC", arcana), lang)
                assertNotNull(pick)
                val lines = arcanaBridgeLines(lang).filter { it.cluster == arcana }
                assertEquals(2, lines.size)
                assertTrue(lines.any { it.id == pick!!.id && it.text == pick.text })
                val forbidden = with(profiles[arcana]) {
                    listOf(directResource, classicalSymbolism, innerGuidance, reflectionQuestion)
                }
                for (line in lines) {
                    assertFalse("Bridge copies Tarot text: ${line.text}", line.text in forbidden)
                    assertTrue(line.text, line.text.length <= 115)
                    assertFalse(line.text, british.any { line.text.lowercase().contains(it) })
                }
            }
            assertNull(selectBridge(22, PerceptionMode.MYSTIC, context("MYSTIC", 21), lang))
            assertNull(selectBridge(null, PerceptionMode.MYSTIC, context("MYSTIC", null), lang))
            assertEquals(44, arcanaBridgeLines(lang).size)
        }
    }

    @Test
    fun bridgeAvoidsRecentVariantAndIsStablePerDay() {
        for (arcana in listOf(0, 13, 16, 21)) {
            val first = selectBridge(arcana, PerceptionMode.MYSTIC, context("MYSTIC", arcana), AppLanguage.EN)!!
            val again = selectBridge(arcana, PerceptionMode.MYSTIC, context("MYSTIC", arcana), AppLanguage.EN)!!
            assertEquals(first, again)
            val other = selectBridge(
                arcana, PerceptionMode.MYSTIC, context("MYSTIC", arcana), AppLanguage.EN, recentIds = setOf(first.id),
            )!!
            assertTrue(other.id != first.id)
        }
    }
}
