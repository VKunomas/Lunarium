package app.lunarium.domain.copy

import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CopyCoreTest {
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
        assertNull(CopyDay.civilEpochDay(null))
        assertNull(CopyDay.civilEpochDay(""))
        assertNull(CopyDay.civilEpochDay("   "))
        assertNull(CopyDay.civilEpochDay("2023-02-29"))
        assertNull(CopyDay.civilEpochDay("2023-02-30"))
        assertNull(CopyDay.civilEpochDay("2023-13-01"))
        assertNull(CopyDay.civilEpochDay("2023-00-10"))
        assertNull(CopyDay.civilEpochDay("2023-04-31"))
        assertNull(CopyDay.civilEpochDay("abc"))
    }

    @Test
    fun personSeedSeparatesMissingBirthDateFromEpochZeroAndUsesSalt() {
        val saltA = 111_222_333L
        val saltB = 999_888_777L
        assertNotEquals(CopySeed.personSeed(null, saltA), CopySeed.personSeed(null, saltB))
        assertNotEquals(CopySeed.personSeed(null, saltA), CopySeed.personSeed(0, saltA))
        assertEquals(CopySeed.personSeed(100, saltA), CopySeed.personSeed(100, saltB))
    }

    @Test
    fun localEpochDayRespectsExtremeTimeZonesAroundMidnight() {
        // 2024-01-01T11:00:00Z -> UTC-12 is 2023-12-31T23:00, UTC+14 is 2024-01-02T01:00
        val utcMidnight2024 = 19723L * 86_400_000L
        val instant = utcMidnight2024 + 11L * 3_600_000L
        val utcMinus12 = TimeZone.getTimeZone("GMT-12:00")
        val utcPlus14 = TimeZone.getTimeZone("GMT+14:00")
        assertEquals(19722, CopyDay.localEpochDay(instant, utcMinus12))
        assertEquals(19724, CopyDay.localEpochDay(instant, utcPlus14))

        // At 2024-01-01T12:00:00Z UTC-12 flips to 2024-01-01
        assertEquals(19723, CopyDay.localEpochDay(utcMidnight2024 + 12L * 3_600_000L, utcMinus12))
    }

    @Test
    fun bijectiveIndexIsPermutationWithNoBoundaryRepeatAcrossThreeCycles() {
        val sizes = listOf(2, 4, 8, 15)
        for (size in sizes) {
            for (seed in listOf(0L, 42L, -987654321L, Long.MAX_VALUE)) {
                var prev = -1
                for (cycle in 0 until 3) {
                    val seen = mutableSetOf<Int>()
                    for (offset in 0 until size) {
                        val pos = (cycle * size + offset).toLong()
                        val idx = CopyPermutation.bijectiveIndex(pos, size, seed)
                        assertTrue("Out of bounds: $idx for size $size", idx in 0 until size)
                        assertTrue("Duplicate in cycle $cycle size $size seed $seed", seen.add(idx))
                        if (prev != -1) {
                            assertNotEquals(
                                "Back-to-back repeat at pos=$pos size=$size seed=$seed",
                                prev,
                                idx,
                            )
                        }
                        prev = idx
                    }
                    assertEquals(size, seen.size)
                }
            }
        }
    }

    private data class Candidate(
        val id: String,
        val form: CopySpeechForm,
        val allowed: Boolean = true,
    )

    @Test
    fun selectorRespectsTierOrderAndFallback() {
        val candidates = listOf(
            Candidate("a", CopySpeechForm.OBSERVATION, allowed = false),
            Candidate("b", CopySpeechForm.QUESTION, allowed = true),
            Candidate("c", CopySpeechForm.OBSERVATION, allowed = true),
            Candidate("d", CopySpeechForm.MICRO_ACTION, allowed = true),
        )

        fun pick(recent: Set<String>, avoid: Set<CopySpeechForm>): String {
            val idx = CopySelector.select(
                candidates = candidates,
                idOf = { it.id },
                formOf = { it.form },
                allowed = { it.allowed },
                seed = 7L,
                position = 0L,
                recentIds = recent,
                avoidForms = avoid,
            )
            return candidates[idx].id
        }

        // Tier 1: allowed && !recent && form not avoided (only "d")
        assertEquals("d", pick(recent = setOf("b"), avoid = setOf(CopySpeechForm.OBSERVATION)))
        // Allowed filter wins over recent even when all allowed are recent
        assertNotEquals("a", pick(recent = setOf("b", "c", "d"), avoid = emptySet()))
        // Tier 2 beats tier 3: "c" is allowed & !recent (form avoided); "b" is allowed & recent (form ok)
        assertEquals(
            "c",
            pick(recent = setOf("b", "d"), avoid = setOf(CopySpeechForm.OBSERVATION)),
        )
        // Tier 3: all allowed are recent, avoid OBSERVATION -> picks "b" or "d", never "c" or "a"
        val tier3Pick = pick(
            recent = setOf("b", "c", "d"),
            avoid = setOf(CopySpeechForm.OBSERVATION),
        )
        assertTrue(tier3Pick == "b" || tier3Pick == "d")
        // Tier 4: all allowed are recent and avoided -> still picks an allowed item
        assertNotEquals(
            "a",
            pick(
                recent = setOf("b", "c", "d"),
                avoid = CopySpeechForm.entries.toSet(),
            ),
        )
        // Tier 5: nothing allowed -> fallback returns a valid index
        val blocked = candidates.map { it.copy(allowed = false) }
        val fallbackIdx = CopySelector.select(
            candidates = blocked,
            idOf = { it.id },
            formOf = { it.form },
            allowed = { it.allowed },
            seed = 7L,
            position = 0L,
            recentIds = emptySet(),
            avoidForms = emptySet(),
        )
        assertTrue(fallbackIdx in blocked.indices)
    }

    @Test
    fun selectorAvoidsMostRecentWhilePreservingBijectiveOrderWhenAllCandidatesAreRecent() {
        val forms = CopySpeechForm.entries
        val candidates = (0 until 8).map { i ->
            Candidate("v$i", forms[i % forms.size], allowed = true)
        }
        val mostRecent = candidates[7]
        val oldest = candidates[0]
        val recentOrdered = candidates.mapTo(LinkedHashSet()) { it.id }

        // Test both Tier 3 (avoiding specific forms and no form) and Tier 4 (all forms avoided).
        val avoidCases = listOf(
            emptySet(),
            setOf(oldest.form),
            setOf(candidates[1].form),
            forms.toSet(),
        )
        for (seed in listOf(0L, 42L, 1337L, -999L)) {
            for (pos in 8L..12L) {
                for (avoid in avoidCases) {
                    val idx = CopySelector.select(
                        candidates = candidates,
                        idOf = { it.id },
                        formOf = { it.form },
                        allowed = { it.allowed },
                        seed = seed,
                        position = pos,
                        recentIds = recentOrdered,
                        avoidForms = avoid,
                    )
                    assertNotEquals(
                        "Repeated most recent candidate for seed=$seed pos=$pos avoid=$avoid",
                        mostRecent.id,
                        candidates[idx].id,
                    )
                }
            }
        }

        // Exact choice follows the bijective cycle order (skipping mostRecent and avoided forms).
        val seed = 7L
        val pos = 8L
        val avoid = setOf(oldest.form)
        val expectedIdx = (0 until candidates.size)
            .map { k -> CopyPermutation.bijectiveIndex(pos + k.toLong(), candidates.size, seed) }
            .first { idx -> candidates[idx].id != mostRecent.id && candidates[idx].form !in avoid }
        val actualIdx = CopySelector.select(
            candidates = candidates,
            idOf = { it.id },
            formOf = { it.form },
            allowed = { it.allowed },
            seed = seed,
            position = pos,
            recentIds = recentOrdered,
            avoidForms = avoid,
        )
        assertEquals(expectedIdx, actualIdx)

        // When position is mid-cycle (pos=7) and 7 of 8 are recent, selector still visits all 8
        // candidates and picks the sole unused one instead of crossing into another permutation.
        for (s in 0L..50L) {
            val firstSeven = (0 until 7)
                .map { p -> candidates[CopyPermutation.bijectiveIndex(p.toLong(), 8, s)].id }
                .toSet()
            val unused = candidates.first { it.id !in firstSeven }.id
            val picked = candidates[
                CopySelector.select(
                    candidates = candidates,
                    idOf = { it.id },
                    formOf = { it.form },
                    allowed = { it.allowed },
                    seed = s,
                    position = 7L,
                    recentIds = firstSeven,
                    avoidForms = emptySet(),
                ),
            ].id
            assertEquals("Missed sole unused candidate at mid-cycle pos=7 seed=$s", unused, picked)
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

        val any = CopyTags(CopySpeechForm.CONCRETE_IMAGE, valence = CopyValence.ANY)
        assertTrue(any.allowedIn(calm))
        assertTrue(any.allowedIn(crisisOther))
        assertTrue(any.allowedIn(crisisSupport))

        val support = CopyTags(CopySpeechForm.MICRO_ACTION, leansOnSupport = true)
        assertTrue(support.allowedIn(calm))
        assertTrue(support.allowedIn(crisisOther))
        assertFalse(support.allowedIn(crisisSupport))
    }

    @Test
    fun speechFormFromLegacyKeyMapsAndRejectsUnknown() {
        assertEquals(CopySpeechForm.OBSERVATION, CopySpeechForm.fromLegacyKey("OBSERVATION"))
        assertEquals(CopySpeechForm.CONCRETE_IMAGE, CopySpeechForm.fromLegacyKey("CONCRETE_IMAGE"))
        assertEquals(CopySpeechForm.ANTI_ADVICE, CopySpeechForm.fromLegacyKey("ANTI_ADVICE"))
        assertEquals(CopySpeechForm.MICRO_ACTION, CopySpeechForm.fromLegacyKey("CONCRETE_STEP"))
        assertEquals(CopySpeechForm.QUESTION, CopySpeechForm.fromLegacyKey("QUESTION"))
        assertEquals(CopySpeechForm.CONTRAST, CopySpeechForm.fromLegacyKey("CONTRAST"))

        var threw = false
        try {
            CopySpeechForm.fromLegacyKey("UNKNOWN_FORM")
        } catch (_: IllegalArgumentException) {
            threw = true
        }
        assertTrue("Expected IllegalArgumentException for unknown key", threw)
    }

    @Test
    fun exposureLogEncodeDecodeRoundTripAndMalformedTolerance() {
        val records = listOf(
            ExposureRecord("tarot_synth.lesser_cross", "dc_frec_12", 20810),
            ExposureRecord("tarot_chip", "cal_energized_0", 20811),
        )
        val encoded = CopyExposureLog.encode(records)
        assertEquals(records, CopyExposureLog.decode(encoded))

        val messy = ",bad,ns:id=notanint,a:b:c=1,ns:=5,:id=5,ns:id=,ok_ns:ok_id=20812,a:b=1=2,"
        assertEquals(
            listOf(ExposureRecord("ok_ns", "ok_id", 20812)),
            CopyExposureLog.decode(messy),
        )
        assertTrue(CopyExposureLog.decode(null).isEmpty())
        assertTrue(CopyExposureLog.decode("   ").isEmpty())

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
            listOf(
                ExposureRecord("ns", "edge_in", today - 29),
                ExposureRecord("ns", "dup", today - 2),
                ExposureRecord("ns", "future", today),
            ),
            pruned,
        )
        assertEquals(setOf("edge_in", "dup", "future"), CopyExposureLog.recentIds(pruned, "ns", today))

        val many = (0 until 400).map { i ->
            ExposureRecord("tarot_synth.lesser_cross", "dc_frec_$i", today - (i % 25))
        }
        val capped = CopyExposureLog.prune(many, today)
        val bytes = CopyExposureLog.encode(capped).toByteArray(Charsets.UTF_8).size
        assertTrue("Expected <= ${CopyExposureLog.MAX_BYTES}, got $bytes", bytes <= CopyExposureLog.MAX_BYTES)
        assertTrue(capped.isNotEmpty())
        assertTrue(capped.size < many.size)
        // Newest records survive the byte cap
        assertTrue(capped.all { it.day >= today - 25 })
        assertTrue(capped.any { it.day == today })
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
        assertEquals(
            setOf("c", "d"),
            CopyExposureLog.recentIdsLastN(log, "tarot_synth.cross", 2),
        )
        assertEquals(
            setOf("b", "c", "d"),
            CopyExposureLog.recentIdsLastN(log, "tarot_synth.cross", 3),
        )

        val updated = CopyExposureLog.record(log, "tarot_synth.cross", listOf("a", "e"), today)
        assertEquals(
            setOf("a", "e"),
            CopyExposureLog.recentIdsLastN(updated, "tarot_synth.cross", 2),
        )
    }
}
