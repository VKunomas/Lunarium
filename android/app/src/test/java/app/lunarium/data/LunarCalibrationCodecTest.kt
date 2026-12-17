package app.lunarium.data

import app.lunarium.domain.astronomy.CalibrationAimTag
import app.lunarium.domain.astronomy.CalibrationHorizon
import app.lunarium.domain.astronomy.CalibrationNeedTag
import app.lunarium.domain.astronomy.CalibrationPressureTag
import app.lunarium.domain.astronomy.CalibrationStateTag
import app.lunarium.domain.astronomy.IntradayLunarWindow
import app.lunarium.domain.astronomy.LunarCalibrationSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LunarCalibrationCodecTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun roundTripPreservesQuickAndDeepSnapshotsWithAllFields() {
        val quick = LunarCalibrationSnapshot(
            id = "cal-quick-1",
            epochMillis = 1_750_000_000_000L,
            dayYmd = "2026-06-20",
            lunarDay = 14,
            phaseIndex = 4,
            window = IntradayLunarWindow.MORNING_VECTOR,
            stateTag = CalibrationStateTag.STEADY,
            aimTag = CalibrationAimTag.MOVE_WORK,
        )
        val deep = LunarCalibrationSnapshot(
            id = "cal-\"deep\"\\2\n",
            epochMillis = 1_750_010_000_000L,
            dayYmd = "2026-06-20",
            lunarDay = 25,
            phaseIndex = 6,
            window = IntradayLunarWindow.NIGHT_ECHO,
            stateTag = CalibrationStateTag.ANXIOUS,
            aimTag = CalibrationAimTag.RECOVER,
            isDeep = true,
            bodyEnergy = 24,
            mentalClarity = 67,
            emotionalGrounding = 19,
            pressureTags = listOf(
                CalibrationPressureTag.POOR_SLEEP,
                CalibrationPressureTag.TASK_OVERLOAD,
                CalibrationPressureTag.INNER_CRITIC,
            ),
            needTag = CalibrationNeedTag.WARMTH_ANCHOR,
            horizon = CalibrationHorizon.NEXT_2_HOURS,
        )

        val encoded = LunarCalibrationCodec.encode(listOf(quick, deep))
        val decoded = LunarCalibrationCodec.decode(encoded)
        assertEquals(listOf(quick, deep), decoded)
    }

    @Test
    fun decodeRecoversSafelyFromBlankOrCorruptJson() {
        assertTrue(LunarCalibrationCodec.decode("").isEmpty())
        assertTrue(LunarCalibrationCodec.decode("   \n\t ").isEmpty())
        assertTrue(LunarCalibrationCodec.decode("{not:valid").isEmpty())
        assertTrue(LunarCalibrationCodec.decode("[{\"id\":\"x\",\"epochMillis\":\"bad\"}]").isEmpty())
        assertTrue(LunarCalibrationCodec.decode("[{\"id\":\"truncated\"").isEmpty())
    }

    @Test
    fun fileStoreSupportsSaveLoadTodayClearTodayAnd90EntryCapNewestFirst() {
        val file = tempFolder.newFile("lunar_calibrations.json")
        file.delete()

        assertTrue(LunarCalibrationStore.loadFromFile(file).isEmpty())
        assertNull(LunarCalibrationStore.loadTodayFromFile(file, "2026-06-20"))

        for (i in 1..95) {
            val day = String.format("2026-06-%02d", (i % 28) + 1)
            LunarCalibrationStore.saveToFile(
                file,
                LunarCalibrationSnapshot(
                    id = "entry-$i",
                    epochMillis = 1_750_000_000_000L + i * 1_000L,
                    dayYmd = if (i == 95) "2026-09-01" else day,
                    lunarDay = ((i - 1) % 29) + 1,
                    phaseIndex = i % 8,
                    window = IntradayLunarWindow.MIDDAY_CHECKIN,
                    stateTag = CalibrationStateTag.ENERGIZED,
                    aimTag = CalibrationAimTag.DECIDE,
                ),
            )
        }

        val loaded = LunarCalibrationStore.loadFromFile(file)
        assertEquals(LunarCalibrationStore.MAX_ENTRIES, loaded.size)
        assertEquals("entry-95", loaded.first().id)
        assertEquals("entry-6", loaded.last().id)

        val todayEntry = LunarCalibrationStore.loadTodayFromFile(file, "2026-09-01")
        assertEquals("entry-95", todayEntry?.id)

        val afterClear = LunarCalibrationStore.clearTodayFromFile(file, "2026-09-01")
        assertNull(LunarCalibrationStore.loadTodayFromFile(file, "2026-09-01"))
        assertEquals(89, afterClear.size)
        assertEquals("entry-94", afterClear.first().id)
    }
}
