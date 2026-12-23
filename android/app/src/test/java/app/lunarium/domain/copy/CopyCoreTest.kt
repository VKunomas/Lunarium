package app.lunarium.domain.copy

import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CopyCoreTest {
    private data class Candidate(
        val id: String,
        val form: CopySpeechForm,
        val allowed: Boolean = true,
        val axis: LifeAxis? = null,
        val tone: ToneRegister? = null,
    )

    private fun pick(
        c: List<Candidate>,
        recent: Set<String> = emptySet(),
        avoid: Set<CopySpeechForm> = emptySet(),
        seed: Long = 7L,
        pos: Long = 0L,
    ): Int = CopySelector.select(c, { it.id }, { it.form }, { it.allowed }, seed, pos, recent, avoid)

    @Test
    fun fnv1a64MatchesKnownVectors() {
        assertEquals(0xcbf29ce484222325uL.toLong(), CopyHash.fnv1a64(""))
        assertEquals(0xaf63dc4c8601ec8cuL.toLong(), CopyHash.fnv1a64("a"))
        assertNotEquals(CopyHash.combine(1L, 2L), CopyHash.combine(2L, 1L))
        assertNotEquals(CopyHash.mix64(1L), CopyHash.mix64(2L))
    }

    @Test
    fun civilEpochDayParsesValidDatesAndRejectsInvalid() {
        assertEquals(0, CopyDay.civilEpochDay("1970-01-01"))
        assertEquals(19723, CopyDay.civilEpochDay("2024-01-01"))
        assertEquals(19782, CopyDay.civilEpochDay("2024-02-29"))
        assertEquals(-1, CopyDay.civilEpochDay("1969-12-31"))
        listOf(null, "", "   ", "2023-02-29", "2023-02-30", "2023-13-01", "2023-00-10", "2023-04-31", "abc")
            .forEach { assertNull(it, CopyDay.civilEpochDay(it)) }
    }

    @Test
    fun personSeedMixesBirthDateAndInstallSaltWithAvalanche() {
        val saltA = 111_222_333L
        val saltB = saltA xor 1L
        assertNotEquals(CopySeed.personSeed(null, saltA), CopySeed.personSeed(null, 999_888_777L))
        assertNotEquals(CopySeed.personSeed(null, saltA), CopySeed.personSeed(0, saltA))
        // Same birth date + different salt -> different seed.
        assertNotEquals(CopySeed.personSeed(100, saltA), CopySeed.personSeed(100, 999_888_777L))
        // 1-day birth delta (same salt) and 1-bit salt delta (same birth) both avalanche.
        for (birth in listOf(0, 8_000, 19_723)) {
            val base = CopySeed.personSeed(birth, saltA)
            val dayBits = java.lang.Long.bitCount(base xor CopySeed.personSeed(birth + 1, saltA))
            val saltBits = java.lang.Long.bitCount(base xor CopySeed.personSeed(birth, saltB))
            assertTrue("day avalanche $dayBits", dayBits in 16..48)
            assertTrue("salt avalanche $saltBits", saltBits in 16..48)
        }
        assertEquals(CopySeed.personSeed(5, 9L), CopySeed.personSeed(5, 9L))
    }

    @Test
    fun surfacesKeepLegacyKeysAndAddNewUniqueKeys() {
        val keys = CopySurface.entries.map { it.key }
        assertEquals(keys.size, keys.toSet().size)
        assertEquals(18, keys.size)
        assertEquals("tarot_synth", CopySurface.TAROT_SYNTH.key)
        assertEquals("arcana_bridge", CopySurface.ARCANA_BRIDGE.key)
        assertEquals("widget_hl", CopySurface.WIDGET_HEADLINE.key)
        assertEquals("journal", CopySurface.JOURNAL.key)
    }

    @Test
    fun localEpochDayRespectsExtremeTimeZonesAroundMidnight() {
        val utcMidnight2024 = 19723L * 86_400_000L
        val instant = utcMidnight2024 + 11L * 3_600_000L
        val utcMinus12 = TimeZone.getTimeZone("GMT-12:00")
        val utcPlus14 = TimeZone.getTimeZone("GMT+14:00")
        assertEquals(19722, CopyDay.localEpochDay(instant, utcMinus12))
        assertEquals(19724, CopyDay.localEpochDay(instant, utcPlus14))
        assertEquals(19723, CopyDay.localEpochDay(utcMidnight2024 + 12L * 3_600_000L, utcMinus12))
    }

    @Test
    fun bijectiveIndexIsPermutationWithNoBoundaryRepeatAcrossThreeCycles() {
        for (size in listOf(2, 4, 8, 15)) {
            for (seed in listOf(0L, 42L, -987654321L, Long.MAX_VALUE)) {
                var prev = -1
                for (cycle in 0 until 3) {
                    val seen = mutableSetOf<Int>()
                    for (offset in 0 until size) {
                        val idx = CopyPermutation.bijectiveIndex((cycle * size + offset).toLong(), size, seed)
                        assertTrue(idx in 0 until size)
                        assertTrue("Duplicate in cycle $cycle size $size seed $seed", seen.add(idx))
                        assertNotEquals("Back-to-back repeat size=$size seed=$seed", prev, idx)
                        prev = idx
                    }
                    assertEquals(size, seen.size)
                }
            }
        }
    }

    @Test
    fun selectorRespectsTierOrderAndFallback() {
        val c = listOf(
            Candidate("a", CopySpeechForm.OBSERVATION, allowed = false),
            Candidate("b", CopySpeechForm.QUESTION),
            Candidate("c", CopySpeechForm.OBSERVATION),
            Candidate("d", CopySpeechForm.MICRO_ACTION),
        )
        val obs = setOf(CopySpeechForm.OBSERVATION)
        assertEquals("d", c[pick(c, setOf("b"), obs)].id)
        assertNotEquals("a", c[pick(c, setOf("b", "c", "d"))].id)
        assertEquals("c", c[pick(c, setOf("b", "d"), obs)].id)
        assertTrue(c[pick(c, setOf("b", "c", "d"), obs)].id in setOf("b", "d"))
        assertNotEquals("a", c[pick(c, setOf("b", "c", "d"), CopySpeechForm.entries.toSet())].id)
        val blocked = c.map { it.copy(allowed = false) }
        assertTrue(pick(blocked) in blocked.indices)
    }

    @Test
    fun selectorAvoidsMostRecentWhilePreservingBijectiveOrderWhenAllCandidatesAreRecent() {
        val forms = CopySpeechForm.entries
        val c = (0 until 8).map { Candidate("v$it", forms[it % forms.size]) }
        val recentOrdered = c.mapTo(LinkedHashSet()) { it.id }
        val avoidCases = listOf(emptySet(), setOf(c[0].form), setOf(c[1].form), forms.toSet())
        for (seed in listOf(0L, 42L, 1337L, -999L)) {
            for (pos in 8L..12L) {
                for (avoid in avoidCases) {
                    assertNotEquals("v7", c[pick(c, recentOrdered, avoid, seed, pos)].id)
                }
            }
        }
        val avoid = setOf(c[0].form)
        val expected = (0 until c.size)
            .map { k -> CopyPermutation.bijectiveIndex(8L + k, c.size, 7L) }
            .first { c[it].id != "v7" && c[it].form !in avoid }
        assertEquals(expected, pick(c, recentOrdered, avoid, 7L, 8L))
        for (s in 0L..50L) {
            val firstSeven = (0 until 7).map { c[CopyPermutation.bijectiveIndex(it.toLong(), 8, s)].id }.toSet()
            val unused = c.first { it.id !in firstSeven }.id
            assertEquals("seed=$s", unused, c[pick(c, firstSeven, emptySet(), s, 7L)].id)
        }
    }

    @Test
    fun copyTagsAllowedInTruthTable() {
        val calm = CopyMood.CALM
        val crisisOther = CopyMood(hasCrisis = true, crisisInSupport = false)
        val crisisSupport = CopyMood(hasCrisis = true, crisisInSupport = true)
        val calmOnly = CopyTags(CopySpeechForm.OBSERVATION, valence = CopyValence.CALM_ONLY)
        assertTrue(calmOnly.allowedIn(calm))
        assertFalse(calmOnly.allowedIn(crisisOther))
        assertFalse(calmOnly.allowedIn(crisisSupport))
        val crisisOnly = CopyTags(CopySpeechForm.ANTI_ADVICE, valence = CopyValence.CRISIS_ONLY)
        assertFalse(crisisOnly.allowedIn(calm))
        assertTrue(crisisOnly.allowedIn(crisisOther))
        assertTrue(crisisOnly.allowedIn(crisisSupport))
        val any = CopyTags(CopySpeechForm.CONCRETE_IMAGE)
        assertTrue(any.allowedIn(calm) && any.allowedIn(crisisOther) && any.allowedIn(crisisSupport))
        val support = CopyTags(CopySpeechForm.MICRO_ACTION, leansOnSupport = true)
        assertTrue(support.allowedIn(calm) && support.allowedIn(crisisOther))
        assertFalse(support.allowedIn(crisisSupport))
    }

    @Test
    fun speechFormFromLegacyKeyMapsAndRejectsUnknown() {
        assertEquals(CopySpeechForm.MICRO_ACTION, CopySpeechForm.fromLegacyKey("CONCRETE_STEP"))
        assertEquals(CopySpeechForm.QUESTION, CopySpeechForm.fromLegacyKey("QUESTION"))
        assertEquals(CopySpeechForm.CONTRAST, CopySpeechForm.fromLegacyKey("CONTRAST"))
        assertEquals(CopySpeechForm.OBSERVATION, CopySpeechForm.fromLegacyKey("OBSERVATION"))
        var threw = false
        try {
            CopySpeechForm.fromLegacyKey("UNKNOWN_FORM")
        } catch (_: IllegalArgumentException) {
            threw = true
        }
        assertTrue(threw)
    }

    @Test
    fun exposureLogEncodeDecodeRoundTripAndMalformedTolerance() {
        val records = listOf(
            ExposureRecord("tarot_synth.lesser_cross", "dc_frec_12", 20810),
            ExposureRecord("tarot_chip", "cal_energized_0", 20811),
        )
        assertEquals(records, CopyExposureLog.decode(CopyExposureLog.encode(records)))
        val messy = ",bad,ns:id=notanint,a:b:c=1,ns:=5,:id=5,ns:id=,ok_ns:ok_id=20812,a:b=1=2,"
        assertEquals(listOf(ExposureRecord("ok_ns", "ok_id", 20812)), CopyExposureLog.decode(messy))
        assertTrue(CopyExposureLog.decode(null).isEmpty() && CopyExposureLog.decode("   ").isEmpty())
        var threw = false
        try {
            CopyExposureLog.encode(listOf(ExposureRecord("bad:ns", "id", 1)))
        } catch (_: IllegalArgumentException) {
            threw = true
        }
        assertTrue(threw)
    }

    @Test
    fun exposureLogPruneRollbackClampWindowDedupAndMaxBytes() {
        val today = 20810
        val raw = listOf(
            ExposureRecord("ns", "too_old", today - 30),
            ExposureRecord("ns", "edge_in", today - 29),
            ExposureRecord("ns", "dup", today - 10),
            ExposureRecord("ns", "dup", today - 2),
            ExposureRecord("ns", "future", today + 5),
        )
        val pruned = CopyExposureLog.prune(raw, today)
        assertEquals(
            listOf(ExposureRecord("ns", "edge_in", today - 29), ExposureRecord("ns", "dup", today - 2), ExposureRecord("ns", "future", today)),
            pruned,
        )
        assertEquals(setOf("edge_in", "dup", "future"), CopyExposureLog.recentIds(pruned, "ns", today))
        val many = (0 until 400).map { ExposureRecord("tarot_synth.lesser_cross", "dc_frec_$it", today - (it % 25)) }
        val capped = CopyExposureLog.prune(many, today)
        assertTrue(CopyExposureLog.encode(capped).toByteArray(Charsets.UTF_8).size <= CopyExposureLog.MAX_BYTES)
        assertTrue(capped.isNotEmpty() && capped.size < many.size)
        assertTrue(capped.all { it.day >= today - 25 } && capped.any { it.day == today })
    }

    @Test
    fun exposureLogRecentIdsLastNAndRecord() {
        val today = 20810
        val log = listOf(
            ExposureRecord("tarot_synth.cross", "a", today - 5),
            ExposureRecord("tarot_synth.cross", "b", today - 4),
            ExposureRecord("tarot_daily", "other", today),
            ExposureRecord("tarot_synth.cross", "c", today - 3),
            ExposureRecord("tarot_synth.cross", "d", today - 3),
        )
        assertEquals(setOf("c", "d"), CopyExposureLog.recentIdsLastN(log, "tarot_synth.cross", 2))
        assertEquals(setOf("b", "c", "d"), CopyExposureLog.recentIdsLastN(log, "tarot_synth.cross", 3))
        val updated = CopyExposureLog.record(log, "tarot_synth.cross", listOf("a", "e"), today)
        assertEquals(setOf("a", "e"), CopyExposureLog.recentIdsLastN(updated, "tarot_synth.cross", 2))
    }
}
