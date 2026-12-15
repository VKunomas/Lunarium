package app.mooncover.domain.astronomy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone
import kotlin.math.abs

class MoonCalculatorParityTest {
    private data class GoldenInfoVector(
        val label: String,
        val epochMillis: Long,
        val phase: Double,
        val illum: Double,
        val age: Double,
        val nameIndex: Int,
        val waxing: Boolean,
        val prevNewMillis: Long,
        val nextNewMillis: Long,
        val nextFullMillis: Long,
    )

    private val vectors = listOf(
        GoldenInfoVector("exact_new_2024", 1712600522056L, 0.0, 0.0000028476287944334544, 0.0, 0, true, 1712600522056L, 1715138584963L, 1713916213272L),
        GoldenInfoVector("exact_new_2024_minus_1ms", 1712600522055L, 0.9999999996061797, 0.000002847623972512814, 29.38922923611111, 0, false, 1710061292649L, 1712600522056L, 1713916213272L),
        GoldenInfoVector("exact_new_2024_plus_1ms", 1712600522057L, 3.940012665730196e-10, 0.000002847633616409606, 1.1574074074074074e-8, 0, true, 1712600522056L, 1715138584963L, 1713916213272L),
        GoldenInfoVector("exact_first_2024", 1713208456648L, 0.2395269992415519, 0.501532873284662, 7.03628, 2, true, 1712600522056L, 1715138584963L, 1713916213272L),
        GoldenInfoVector("exact_full_2024", 1713916213272L, 0.5183840055229962, 0.9999991424546305, 15.227907592592592, 4, false, 1712600522056L, 1715138584963L, 1713916213272L),
        GoldenInfoVector("exact_full_2024_minus_1ms", 1713916213271L, 0.518384005128995, 0.9999991424566608, 15.227907581018519, 4, false, 1712600522056L, 1715138584963L, 1713916213272L),
        GoldenInfoVector("exact_full_2024_plus_1ms", 1713916213273L, 0.5183840059169975, 0.9999991424525159, 15.227907604166667, 4, false, 1712600522056L, 1715138584963L, 1716472460744L),
        GoldenInfoVector("exact_last_2024", 1714562904987L, 0.7731813603152745, 0.5027753420457418, 22.712765405092593, 6, false, 1712600522056L, 1715138584963L, 1716472460744L),
        GoldenInfoVector("thresh_0_0338", 1712686308582L, 0.03379999989889927, 0.014972089068636507, 0.9928996064814815, 0, true, 1712600522056L, 1715138584963L, 1713916213272L),
        GoldenInfoVector("thresh_0_0340", 1712686816195L, 0.0340000000638282, 0.015144915927946256, 0.9987747569444444, 1, true, 1712600522056L, 1715138584963L, 1713916213272L),
        GoldenInfoVector("thresh_0_2160", 1713148743644L, 0.21600000003467212, 0.4326637630732299, 6.345157268518519, 1, true, 1712600522056L, 1715138584963L, 1713916213272L),
        GoldenInfoVector("thresh_0_2162", 1713149251256L, 0.21619999980559979, 0.43325178048589547, 6.351032407407407, 2, true, 1712600522056L, 1715138584963L, 1713916213272L),
        GoldenInfoVector("thresh_0_2838", 1713320824309L, 0.2837999999973996, 0.6268079855662132, 8.336831631944445, 2, true, 1712600522056L, 1715138584963L, 1713916213272L),
        GoldenInfoVector("thresh_0_2840", 1713321331922L, 0.2840000001623285, 0.627353990795197, 8.342706782407408, 3, true, 1712600522056L, 1715138584963L, 1713916213272L),
        GoldenInfoVector("thresh_0_4660", 1713783259371L, 0.46600000013317244, 0.978070090665888, 13.689089293981482, 3, true, 1712600522056L, 1715138584963L, 1713916213272L),
        GoldenInfoVector("thresh_0_4662", 1713783766983L, 0.4661999999041001, 0.9782355856096694, 13.694964432870371, 4, true, 1712600522056L, 1715138584963L, 1713916213272L),
        GoldenInfoVector("thresh_0_5338", 1713955340036L, 0.5338000000958999, 0.9979339752657035, 15.680763657407407, 4, false, 1712600522056L, 1715138584963L, 1716472460744L),
        GoldenInfoVector("thresh_0_5340", 1713955847648L, 0.5339999998668276, 0.9978810092356386, 15.686638796296297, 5, false, 1712600522056L, 1715138584963L, 1716472460744L),
        GoldenInfoVector("thresh_0_7160", 1714417775097L, 0.7159999998376715, 0.6843850381592379, 21.03302130787037, 5, false, 1712600522056L, 1715138584963L, 1716472460744L),
        GoldenInfoVector("thresh_0_7162", 1714418282710L, 0.7162000000026004, 0.683792117636888, 21.038896458333333, 6, false, 1712600522056L, 1715138584963L, 1716472460744L),
        GoldenInfoVector("thresh_0_7838", 1714589855763L, 0.7838000001944002, 0.46740608070808776, 23.02469568287037, 6, false, 1712600522056L, 1715138584963L, 1716472460744L),
        GoldenInfoVector("thresh_0_7840", 1714590363375L, 0.7839999999653279, 0.46673842324007636, 23.03057082175926, 7, false, 1712600522056L, 1715138584963L, 1716472460744L),
        GoldenInfoVector("thresh_0_9660", 1715052290824L, 0.9659999999361718, 0.013698902825965864, 28.376953333333333, 7, false, 1712600522056L, 1715138584963L, 1716472460744L),
        GoldenInfoVector("thresh_0_9662", 1715052798437L, 0.9662000001011007, 0.013535502473833394, 28.382828483796295, 0, false, 1712600522056L, 1715138584963L, 1716472460744L),
        GoldenInfoVector("leap_2024_02_29_noon", 1709208000000L, 0.6642796650793611, 0.7946035863151437, 19.541485381944444, 5, false, 1707519615663L, 1710061292649L, 1711350090314L),
        GoldenInfoVector("leap_2024_02_29_end", 1709251199000L, 0.6812759239422881, 0.7542142088407252, 20.04147380787037, 5, false, 1707519615663L, 1710061292649L, 1711350090314L),
        GoldenInfoVector("hist_1905_03_14", -2044958400000L, 0.2782338306672826, 0.5126917394336779, 8.27824761574074, 2, true, -2045673640594L, -2043102994917L, -2044379073538L),
        GoldenInfoVector("hist_1928_11_11", -1298215800000L, 0.9648340744229102, 0.0101751809101841, 28.689880706018517, 7, false, -1300694605693L, -1298125453381L, -1296831250840L),
        GoldenInfoVector("hist_1969_07_20", -14182940000L, 0.21107725565403782, 0.3299146132259678, 6.253897719907408, 1, true, -14723276763L, -12163376307L, -13468465144L),
        GoldenInfoVector("hist_1986_04_26", 514862625000L, 0.5663347112731909, 0.9652030501388201, 16.801866712962962, 5, false, 513410943716L, 515974235803L, 517265138670L),
        GoldenInfoVector("hist_1999_12_31", 946684799000L, 0.8068375839232628, 0.27071226167928913, 24.060589699074075, 7, false, 944605964050L, 947182486254L, 948429688270L),
        GoldenInfoVector("hist_2000_01_01", 946684800000L, 0.8068379720433413, 0.2707112721671152, 24.060601273148148, 7, false, 944605964050L, 947182486254L, 948429688270L),
        GoldenInfoVector("year_2023_12_31", 1704067199000L, 0.6443144561249032, 0.7814616239411357, 19.018630104166668, 5, false, 1702423989359L, 1704974311838L, 1706205309877L),
        GoldenInfoVector("year_2024_01_01", 1704067200000L, 0.6443148482321792, 0.7814607213310392, 19.01864167824074, 5, false, 1702423989359L, 1704974311838L, 1706205309877L),
        GoldenInfoVector("future_2050_05_05", 2535364800000L, 0.4778318430866835, 0.9782881583691543, 14.064605717592592, 4, true, 2534149618066L, 2536692734335L, 2535488842645L),
        GoldenInfoVector("future_2095_12_25", 3975663600000L, 0.9615169724006633, 0.0131844094901431, 28.585238090277777, 7, false, 3973193835429L, 3975762447988L, 3976975380033L),
    )

    @Test
    fun infoMatchesMoonCalcAcrossAllGoldenVectors() {
        assertTrue(vectors.size >= 24)
        for (v in vectors) {
            val actual = MoonCalculator.info(v.epochMillis)
            assertEquals("${v.label} phase", v.phase, actual.phase, 1e-9)
            assertEquals("${v.label} illum", v.illum, actual.illum, 1e-9)
            assertEquals("${v.label} age", v.age, actual.age, 1e-8)
            assertEquals("${v.label} nameIndex", v.nameIndex, actual.nameIndex)
            assertEquals("${v.label} phaseName", MoonPhaseName.fromIndex(v.nameIndex), actual.phaseName)
            assertEquals("${v.label} waxing", v.waxing, actual.waxing)
            assertTrue(
                "${v.label} prevNew diff=${abs(actual.prevNewMillis - v.prevNewMillis)}",
                abs(actual.prevNewMillis - v.prevNewMillis) <= 1L,
            )
            assertTrue(
                "${v.label} nextNew diff=${abs(actual.nextNewMillis - v.nextNewMillis)}",
                abs(actual.nextNewMillis - v.nextNewMillis) <= 1L,
            )
            assertTrue(
                "${v.label} nextFull diff=${abs(actual.nextFullMillis - v.nextFullMillis)}",
                abs(actual.nextFullMillis - v.nextFullMillis) <= 1L,
            )
        }
    }

    @Test
    fun phaseJdeAndEpochConversionMatchNodeReference() {
        val jdeCases = listOf(
            Triple(100.0, 0.0, Pair(2454503.656602614, 1202355930466L)),
            Triple(100.25, 0.25, Pair(2454510.649098691, 1202960082127L)),
            Triple(100.5, 0.5, Pair(2454517.64694257, 1203564695838L)),
            Triple(100.75, 0.75, Pair(2454525.596732742, 1204251557709L)),
            Triple(-1174.0, 0.0, Pair(2416880.9624960525, -2048244840341L)),
            Triple(1182.5, 0.5, Pair(2486470.2194967107, 3964266964516L)),
        )
        for ((k, q, expected) in jdeCases) {
            val jde = MoonCalculator.phaseJDE(k, q)
            assertEquals("phaseJDE($k, $q)", expected.first, jde, 1e-9)
            assertTrue(
                "jdeToEpochMillis($k, $q)",
                abs(MoonCalculator.jdeToEpochMillis(jde) - expected.second) <= 1L,
            )
        }
    }

    @Test
    fun phaseNearNextPhaseAndPrevNewMoonBoundarySemantics() {
        val exactNew = 1712600522056L
        assertEquals(exactNew, MoonCalculator.phaseNear(1712600000000L, MoonQuarter.NEW))
        assertEquals(1713208456648L, MoonCalculator.phaseNear(1713208000000L, MoonQuarter.FIRST_QUARTER))
        assertEquals(1713916213272L, MoonCalculator.phaseNear(1713916000000L, MoonQuarter.FULL))
        assertEquals(1714562904987L, MoonCalculator.phaseNear(1714562000000L, MoonQuarter.LAST_QUARTER))

        val nextInclusive = MoonCalculator.nextPhase(exactNew, MoonQuarter.NEW, inclusive = true)
        val nextExclusive = MoonCalculator.nextPhase(exactNew, MoonQuarter.NEW, inclusive = false)
        assertNotNull(nextInclusive)
        assertNotNull(nextExclusive)
        assertEquals(exactNew, nextInclusive!!)
        assertEquals(1715138584963L, nextExclusive!!)

        val prevAtExact = MoonCalculator.prevNewMoon(exactNew)
        val prevBeforeExact = MoonCalculator.prevNewMoon(exactNew - 1L)
        assertEquals(exactNew, prevAtExact)
        assertEquals(1710061292649L, prevBeforeExact)
    }

    @Test
    fun decimalYearAndQuarterMarksForMonthMatchCalendarJs() {
        assertEquals(1905.2043010752689, MoonCalculator.decimalYear(-2044958400000L), 1e-12)
        assertEquals(2024.1612903225807, MoonCalculator.decimalYear(1709208000000L), 1e-12)
        assertEquals(2095.983870967742, MoonCalculator.decimalYear(3975663600000L), 1e-12)

        val feb2024Utc = MoonCalculator.quarterMarksForMonth(2024, 2, TimeZone.getTimeZone("UTC"))
        assertEquals(
            listOf(
                QuarterMark(MoonQuarter.LAST_QUARTER, 1706915951626L, 2024, 2, 2),
                QuarterMark(MoonQuarter.NEW, 1707519615663L, 2024, 2, 9),
                QuarterMark(MoonQuarter.FIRST_QUARTER, 1708095726039L, 2024, 2, 16),
                QuarterMark(MoonQuarter.FULL, 1708777894541L, 2024, 2, 24),
            ),
            feb2024Utc,
        )

        val may2026UtcPlus3 = MoonCalculator.quarterMarksForMonth(2026, 5, TimeZone.getTimeZone("GMT+03:00"))
        assertEquals(
            listOf(
                QuarterMark(MoonQuarter.FULL, 1777656265679L, 2026, 5, 1),
                QuarterMark(MoonQuarter.LAST_QUARTER, 1778361104264L, 2026, 5, 10),
                QuarterMark(MoonQuarter.NEW, 1778961731431L, 2026, 5, 16),
                QuarterMark(MoonQuarter.FIRST_QUARTER, 1779534727449L, 2026, 5, 23),
                QuarterMark(MoonQuarter.FULL, 1780217186571L, 2026, 5, 31),
            ),
            may2026UtcPlus3,
        )
    }

    @Test
    fun enumsCoverAllIndices() {
        assertEquals(4, MoonQuarter.entries.size)
        for (i in 0..3) assertEquals(i, MoonQuarter.fromIndex(i).index)
        assertEquals(8, MoonPhaseName.entries.size)
        for (i in 0..7) assertEquals(i, MoonPhaseName.fromIndex(i).index)
    }
}
