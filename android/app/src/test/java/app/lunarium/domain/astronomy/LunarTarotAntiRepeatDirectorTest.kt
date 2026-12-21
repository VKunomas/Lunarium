package app.lunarium.domain.astronomy

import app.lunarium.data.LunarTarotAntiRepeatStore
import app.lunarium.domain.copy.CopyDay
import app.lunarium.domain.copy.CopyExposureLog
import app.lunarium.domain.copy.CopyPermutation
import app.lunarium.domain.copy.CopySeed
import app.lunarium.domain.copy.ExposureRecord
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunarTarotCopy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LunarTarotAntiRepeatDirectorTest {
    private val fullMoon = MoonInfo(
        phase = 0.50,
        illum = 1.0,
        age = 14.76,
        nameIndex = 4,
        phaseName = MoonPhaseName.fromIndex(4),
        waxing = false,
        prevNewMillis = 1_750_000_000_000L,
        nextNewMillis = 1_752_551_400_000L,
        nextFullMillis = 1_751_275_700_000L,
    )

    @Test
    fun selectVariantCyclesWithoutRepeatsThenWrapsCleanly() {
        val ids = listOf("dign_0", "dign_1", "dign_2", "dign_3")
        val forms = TarotSpeechForm.entries
        val recent = LinkedHashSet<String>()
        val firstCycle = mutableListOf<String>()

        for (step in ids.indices) {
            val choice = LunarTarotAntiRepeatDirector.selectVariantIndex(
                blockKey = "dignity",
                variantIds = ids,
                speechForms = forms,
                seed = 1000L + step,
                recentIds = recent,
            )
            assertFalse("Unexpected repeat at step $step: ${choice.id}", choice.id in recent)
            firstCycle.add(choice.id)
            recent.add(choice.id)
        }
        assertEquals(ids.size, firstCycle.distinct().size)

        val wrapped = LunarTarotAntiRepeatDirector.selectVariantIndex(
            blockKey = "dignity",
            variantIds = ids,
            speechForms = forms,
            seed = 9999L,
            recentIds = recent,
        )
        assertTrue(wrapped.id in ids)
        assertEquals(ids[wrapped.index], wrapped.id)

        val single = LunarTarotAntiRepeatDirector.selectVariantIndex(
            blockKey = "only",
            variantIds = listOf("solo"),
            speechForms = emptyList(),
            seed = 42L,
            recentIds = setOf("solo"),
            avoidForms = TarotSpeechForm.entries.toSet(),
        )
        assertEquals(0, single.index)
        assertEquals("solo", single.id)
    }

    @Test
    fun selectVariantDiversifiesSpeechFormsAndFallsBackWhenAllAvoided() {
        val ids = listOf("v0", "v1", "v2", "v3")
        val forms = listOf(
            TarotSpeechForm.OBSERVATION,
            TarotSpeechForm.OBSERVATION,
            TarotSpeechForm.CONCRETE_IMAGE,
            TarotSpeechForm.CONCRETE_STEP,
        )
        for (seed in 0L..25L) {
            val choice = LunarTarotAntiRepeatDirector.selectVariantIndex(
                blockKey = "optic",
                variantIds = ids,
                speechForms = forms,
                seed = seed,
                avoidForms = setOf(TarotSpeechForm.OBSERVATION, TarotSpeechForm.CONCRETE_IMAGE),
            )
            assertEquals(TarotSpeechForm.CONCRETE_STEP, choice.speechForm)
            assertEquals("v3", choice.id)
        }
        val fallback = LunarTarotAntiRepeatDirector.selectVariantIndex(
            blockKey = "optic",
            variantIds = ids,
            speechForms = forms,
            seed = 7L,
            avoidForms = TarotSpeechForm.entries.toSet(),
        )
        assertTrue(fallback.id in ids)
    }

    @Test
    fun crisisArcanaMatchesDeathDevilAndTowerOnly() {
        assertEquals(setOf(13, 15, 16), LunarTarotAntiRepeatDirector.CRISIS_ARCANA_INDICES)
        for (idx in 0 until TarotDeckCatalog.MAJOR_ARCANA_COUNT) {
            assertEquals(idx in setOf(13, 15, 16), LunarTarotAntiRepeatDirector.isCrisisArcana(idx))
        }
    }

    @Test
    fun civilEpochDayHandlesValidLeapAndReturnsNullForMissingOrInvalidDates() {
        assertEquals(0, CopyDay.civilEpochDay("1970-01-01"))
        assertEquals(1, CopyDay.civilEpochDay("1970-01-02"))
        assertEquals(
            CopyDay.civilEpochDay("2024-02-28")!! + 1,
            CopyDay.civilEpochDay("2024-02-29"),
        )
        assertNull(CopyDay.civilEpochDay(null))
        assertNull(CopyDay.civilEpochDay(""))
        assertNull(CopyDay.civilEpochDay("2025-02-29"))
        assertNull(CopyDay.civilEpochDay("2026-13-01"))
        assertNull(CopyDay.civilEpochDay("not-a-date"))
    }

    @Test
    fun dailyAndSpreadSeedsUsePersonSeedSaltArcanaAndTurnedFlag() {
        val localDay = CopyDay.civilEpochDay("2026-12-21")!!
        val birthA = CopySeed.personSeed(CopyDay.civilEpochDay("1990-05-14"), installSalt = 101L)
        val birthB = CopySeed.personSeed(CopyDay.civilEpochDay("1992-11-03"), installSalt = 101L)
        val noBirthSalt1 = CopySeed.personSeed(null, installSalt = 111L)
        val noBirthSalt2 = CopySeed.personSeed(null, installSalt = 222L)
        val epoch1970 = CopySeed.personSeed(0, installSalt = 111L)

        assertNotEquals("Different install salts must diverge for null birth", noBirthSalt1, noBirthSalt2)
        assertNotEquals("Null birth must never collide with 1970-01-01", noBirthSalt1, epoch1970)

        val seedA = LunarTarotAntiRepeatDirector.computeDailySeed(birthA, localDay, arcanaIndex = 7, isTurned = false)
        val seedB = LunarTarotAntiRepeatDirector.computeDailySeed(birthB, localDay, arcanaIndex = 7, isTurned = false)
        val seedTurned = LunarTarotAntiRepeatDirector.computeDailySeed(birthA, localDay, arcanaIndex = 7, isTurned = true)
        val seedOtherCard = LunarTarotAntiRepeatDirector.computeDailySeed(birthA, localDay, arcanaIndex = 8, isTurned = false)
        assertNotEquals(seedA, seedB)
        assertNotEquals(seedA, seedTurned)
        assertNotEquals(seedA, seedOtherCard)
        assertEquals(seedA, LunarTarotAntiRepeatDirector.computeDailySeed(birthA, localDay, arcanaIndex = 7, isTurned = false))

        val reading = LunarTarotEngine.createSpreadReading(
            TarotSpreadKind.POINT_OF_CLARITY, listOf(1, 9, 17), 1_751_000_000_000L, "2026-12-21",
            fullMoon, true, GuidanceVoice.FOCUSED, TarotReadingStyle.ARCHETYPAL, seedSalt = 5L,
        )
        val otherReading = LunarTarotEngine.createSpreadReading(
            TarotSpreadKind.POINT_OF_CLARITY, listOf(2, 9, 17), 1_751_000_000_000L, "2026-12-21",
            fullMoon, true, GuidanceVoice.FOCUSED, TarotReadingStyle.ARCHETYPAL, seedSalt = 5L,
        )
        val s1 = LunarTarotAntiRepeatDirector.computeSpreadSeed(reading, birthA, localDay)
        val s2 = LunarTarotAntiRepeatDirector.computeSpreadSeed(reading, birthA, localDay + 1)
        val s3 = LunarTarotAntiRepeatDirector.computeSpreadSeed(reading, birthB, localDay)
        val s4 = LunarTarotAntiRepeatDirector.computeSpreadSeed(otherReading, birthA, localDay)
        assertNotEquals(s1, s2)
        assertNotEquals(s1, s3)
        assertNotEquals(s1, s4)
        assertEquals(s1, LunarTarotAntiRepeatDirector.computeSpreadSeed(reading, birthA, localDay))
    }

    @Test
    fun exposureLogClampsClockRollbackAndFitsRealWorstCaseIdsWithin4096Bytes() {
        val today = CopyDay.civilEpochDay("2026-12-21")!!
        val initial = listOf(
            ExposureRecord(LunarTarotAntiRepeatStore.NS_CHIP, "spr_point_of_clarity_0", today),
            ExposureRecord(LunarTarotAntiRepeatStore.NS_CHIP, "spr_point_of_clarity_1", today - 29),
            ExposureRecord(LunarTarotAntiRepeatStore.NS_CHIP, "spr_point_of_clarity_2", today - 30),
            ExposureRecord(LunarTarotAntiRepeatStore.NS_CHIP, "spr_point_of_clarity_3", today - 45),
            ExposureRecord(LunarTarotAntiRepeatStore.NS_CHIP, "spr_point_of_clarity_future", today + 2),
        )
        val pruned = CopyExposureLog.prune(initial, today, windowDays = 30)
        val keptIds = pruned.map { it.variantId }.toSet()
        assertEquals(
            setOf("spr_point_of_clarity_0", "spr_point_of_clarity_1", "spr_point_of_clarity_future"),
            keptIds,
        )
        val clampedFuture = pruned.first { it.variantId == "spr_point_of_clarity_future" }
        assertEquals("Future day must clamp to today on clock rollback", today, clampedFuture.day)

        // Worst-case store size using REAL variant IDs generated through synthesis + real chip & daily IDs
        var records = emptyList<ExposureRecord>()
        val personSeed = CopySeed.personSeed(CopyDay.civilEpochDay("1990-05-14"), installSalt = 77L)
        for (kind in TarotSpreadKind.entries) {
            val ns = LunarTarotAntiRepeatStore.synthNamespace(kind.key)
            for (step in 0 until 10) {
                val draw = (0 until kind.cardCount).map { (step * 3 + it * 5) % 22 }
                val reading = LunarTarotEngine.createSpreadReading(
                    kind, draw, 1_751_000_000_000L + step * 1000L, "2026-12-21",
                    fullMoon, turnedAspectEnabled = true, GuidanceVoice.WARM, TarotReadingStyle.ARCHETYPAL,
                    activeCalibration = LunarCalibrationSnapshot(
                        id = "cal", epochMillis = 1_751_000_000_000L, dayYmd = "2026-12-21",
                        lunarDay = 15, phaseIndex = 4, window = IntradayLunarWindow.MORNING_VECTOR,
                        stateTag = CalibrationStateTag.UNCERTAIN, aimTag = CalibrationAimTag.DECIDE,
                        bodyEnergy = 60, emotionalGrounding = 60,
                    ),
                )
                val lang = if (step % 2 == 0) AppLanguage.RU else AppLanguage.EN
                val recent = CopyExposureLog.recentIdsLastN(records, ns, 50)
                val directed = LunarTarotCopy.spreadSynthesisDirected(
                    reading, lang, personSeed, today, position = step.toLong(), recentIds = recent,
                )
                assertTrue("Expected real variant IDs for $kind", directed.usedVariantIds.isNotEmpty())
                records = CopyExposureLog.record(records, ns, directed.usedVariantIds, today - (step % 5))
            }
        }
        val realChipIds = (0 until 15).flatMap { i ->
            listOf("spr_point_of_clarity_$i", "spr_dialogue_boundaries_$i", "cal_uncertain_$i", "bio_hi_phys_$i")
        }
        records = CopyExposureLog.record(records, LunarTarotAntiRepeatStore.NS_CHIP, realChipIds, today)
        val realDailyIds = (0 until 30).map { "daily_lead_${it % 8}" }
        records = CopyExposureLog.record(records, LunarTarotAntiRepeatStore.NS_DAILY, realDailyIds, today)

        val encoded = CopyExposureLog.encode(records)
        val byteSize = encoded.toByteArray(Charsets.UTF_8).size
        assertTrue("Expected real exposure log <= ${CopyExposureLog.MAX_BYTES} bytes, got $byteSize", byteSize <= CopyExposureLog.MAX_BYTES)
        assertEquals(records, CopyExposureLog.decode(encoded))
        assertTrue("Daily IDs should remain after pruning", CopyExposureLog.recentIds(records, LunarTarotAntiRepeatStore.NS_DAILY, today, 30).isNotEmpty())
        assertTrue("Chip IDs should remain after pruning", CopyExposureLog.recentIds(records, LunarTarotAntiRepeatStore.NS_CHIP, today, 30).isNotEmpty())

        // Per-kind namespace isolation with active recent set well inside the 4 KB budget
        var activeRecords = emptyList<ExposureRecord>()
        for (kind in TarotSpreadKind.entries) {
            val draw = (0 until kind.cardCount).map { (it * 5 + kind.ordinal) % 22 }
            val reading = LunarTarotEngine.createSpreadReading(
                kind, draw, 1_751_000_000_000L, "2026-12-21",
                fullMoon, turnedAspectEnabled = false, GuidanceVoice.WARM, TarotReadingStyle.ARCHETYPAL,
            )
            val ns = LunarTarotAntiRepeatStore.synthNamespace(kind.key)
            val directed = LunarTarotCopy.spreadSynthesisDirected(reading, AppLanguage.EN, personSeed, today)
            activeRecords = CopyExposureLog.record(activeRecords, ns, directed.usedVariantIds, today)
        }
        val activeBytes = CopyExposureLog.encode(activeRecords).toByteArray(Charsets.UTF_8).size
        assertTrue("Expected active 6-kind log <= ${CopyExposureLog.MAX_BYTES} bytes, got $activeBytes", activeBytes <= CopyExposureLog.MAX_BYTES)
        val keptCross = CopyExposureLog.recentIdsLastN(activeRecords, LunarTarotAntiRepeatStore.synthNamespace(TarotSpreadKind.SMALL_CROSS.key), 50)
        val keptFork = CopyExposureLog.recentIdsLastN(activeRecords, LunarTarotAntiRepeatStore.synthNamespace(TarotSpreadKind.FORK_IN_PATH.key), 50)
        assertTrue("Expected distinct per-kind namespaces", keptCross != keptFork)
        for (kind in TarotSpreadKind.entries) {
            val kept = CopyExposureLog.recentIdsLastN(activeRecords, LunarTarotAntiRepeatStore.synthNamespace(kind.key), 50)
            assertTrue("Expected retained synthesis IDs for $kind", kept.isNotEmpty())
        }

        // Realistic long-key encoding check matching passport examples
        val exampleRecords = listOf(
            ExposureRecord("tarot_synth.lesser_cross", "dc_frec_8", 20810),
            ExposureRecord("tarot_chip", "cal_low_energy_14", 20810),
        )
        assertEquals(
            "tarot_synth.lesser_cross:dc_frec_8=20810,tarot_chip:cal_low_energy_14=20810",
            CopyExposureLog.encode(exampleRecords),
        )
    }

    @Test
    fun bijectiveCyclingHasNoBackToBackRepeatAcrossCycleBoundaries() {
        for (size in listOf(2, 3, 4, 8)) {
            for (seed in listOf(0L, 42L, 987_654_321L)) {
                var prev = -1
                val seenInCycle = mutableSetOf<Int>()
                for (pos in 0L until (size * 4L)) {
                    val idx = CopyPermutation.bijectiveIndex(pos, size, seed)
                    assertTrue("Index out of range: $idx for size=$size", idx in 0 until size)
                    assertNotEquals(
                        "Back-to-back repeat at pos=$pos size=$size seed=$seed",
                        prev,
                        idx,
                    )
                    seenInCycle += idx
                    if ((pos + 1L) % size == 0L) {
                        assertEquals("Incomplete cycle at pos=$pos size=$size", size, seenInCycle.size)
                        seenInCycle.clear()
                    }
                    prev = idx
                }
            }
        }
    }

    @Test
    fun reconstructSpreadReadingPreservesSavedVoiceKeyAndFallsBackWhenNull() {
        val reading = LunarTarotEngine.createSpreadReading(
            TarotSpreadKind.FORK_IN_PATH, listOf(2, 13, 19), 1_751_000_000_000L, "2026-12-21",
            fullMoon, false, GuidanceVoice.PRECISE, TarotReadingStyle.CLASSICAL, seedSalt = 11L,
        )
        val entryWithoutVoiceKey = LunarTarotEngine.buildSpreadMirrorEntry(reading)
        assertNull(entryWithoutVoiceKey.voiceKey)
        assertEquals(GuidanceVoice.WARM, LunarTarotEngine.reconstructSpreadReading(entryWithoutVoiceKey).voice)
        assertEquals(
            GuidanceVoice.FOCUSED,
            LunarTarotEngine.reconstructSpreadReading(entryWithoutVoiceKey, GuidanceVoice.FOCUSED).voice,
        )

        val entryWithVoiceKey = LunarTarotEngine.buildSpreadMirrorEntry(
            reading,
            usedVariantIds = listOf("dc_frec_0"),
            voiceKey = GuidanceVoice.PRECISE.key,
        )
        assertEquals(
            GuidanceVoice.PRECISE,
            LunarTarotEngine.reconstructSpreadReading(entryWithVoiceKey, GuidanceVoice.WARM).voice,
        )
    }
}
