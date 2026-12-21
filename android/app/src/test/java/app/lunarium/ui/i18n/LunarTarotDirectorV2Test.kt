package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.CalibrationStateTag
import app.lunarium.domain.astronomy.GuidanceVoice
import app.lunarium.domain.astronomy.LunarTarotCrossMethodology
import app.lunarium.domain.astronomy.TarotDeckCatalog
import app.lunarium.domain.astronomy.TarotDrawnCard
import app.lunarium.domain.astronomy.TarotElement
import app.lunarium.domain.astronomy.TarotLunarWave
import app.lunarium.domain.astronomy.TarotReadingStyle
import app.lunarium.domain.astronomy.TarotSpreadKind
import app.lunarium.domain.astronomy.TarotSpreadPattern
import app.lunarium.domain.astronomy.TarotSpreadReading
import app.lunarium.domain.copy.CopySeed
import app.lunarium.domain.copy.CopySpeechForm
import app.lunarium.domain.copy.CopyTags
import app.lunarium.domain.copy.CopyValence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LunarTarotDirectorV2Test {
    private fun makeReading(
        kind: TarotSpreadKind,
        cardIndices: List<Int>,
        turned: List<Boolean> = List(cardIndices.size) { false },
        wave: TarotLunarWave = TarotLunarWave.FULL_ILLUMINATION,
        voice: GuidanceVoice = GuidanceVoice.WARM,
        style: TarotReadingStyle = TarotReadingStyle.ARCHETYPAL,
        state: CalibrationStateTag? = CalibrationStateTag.STUCK,
        question: String = "",
        mixedElements: Boolean = false,
    ): TarotSpreadReading {
        val slots = TarotDeckCatalog.slotKeysFor(kind, wave)
        val cards = cardIndices.mapIndexed { idx, arc ->
            val meta = TarotDeckCatalog.metaFor(arc)
            TarotDrawnCard(
                slotIndex = idx,
                slotKey = slots.getOrElse(idx) { "slot_$idx" },
                arcanaIndex = arc,
                cardId = meta.cardId,
                isTurned = turned.getOrElse(idx) { false },
            )
        }
        return TarotSpreadReading(
            id = "r-${kind.key}",
            spreadKind = kind,
            epochMillis = 1_760_000_000_000L,
            dayYmd = "2026-12-21",
            lunarDay = 14,
            phaseIndex = 4,
            lunarWave = wave,
            waxing = false,
            cards = cards,
            dominantElement = TarotDeckCatalog.metaFor(cardIndices.first()).element,
            turnedCount = cards.count { it.isTurned },
            pattern = if (kind == TarotSpreadKind.MOMENT_PULSE) TarotSpreadPattern.SINGLE_ANCHOR else TarotSpreadPattern.ELEMENTAL_HARMONY,
            voice = voice,
            readingStyle = style,
            calibrationState = state,
            question = question,
            mixedElements = mixedElements,
        )
    }

    @Test
    fun replayReturnsIdenticalTextForCrossAndThreeCardInRuAndEn() {
        val cross = makeReading(TarotSpreadKind.SMALL_CROSS, listOf(1, 3, 7, 19), listOf(false, true, false, true))
        val tri = makeReading(TarotSpreadKind.POINT_OF_CLARITY, listOf(0, 2, 11), listOf(true, false, true))
        for (lang in AppLanguage.entries) {
            for (reading in listOf(cross, tri)) {
                val orig = LunarTarotCopy.spreadSynthesisDirected(
                    reading = reading,
                    lang = lang,
                    personSeed = 123_456L,
                    localEpochDay = 20_800,
                    position = 3L,
                )
                val replayed = LunarTarotCopy.spreadSynthesisReplay(
                    reading = reading,
                    lang = lang,
                    voice = reading.voice,
                    usedVariantIds = orig.usedVariantIds,
                )
                assertEquals("Replay mismatch for ${reading.spreadKind} / $lang", orig.text, replayed)
            }
        }
    }

    @Test
    fun calmOnlyNeverChosenWhenCrisisInSlot1OrSlot2Alone() {
        val pool = listOf(
            TarotCopyVariant("calm_1", CopyTags(CopySpeechForm.OBSERVATION, CopyValence.CALM_ONLY), "Quiet harbor ahead."),
            TarotCopyVariant("calm_2", CopyTags(CopySpeechForm.CONCRETE_IMAGE, CopyValence.CALM_ONLY), "Clear tide carries you."),
            TarotCopyVariant("any_1", CopyTags(CopySpeechForm.ANTI_ADVICE, CopyValence.ANY), "Hold off on forced shortcuts."),
            TarotCopyVariant("crisis_1", CopyTags(CopySpeechForm.MICRO_ACTION, CopyValence.CRISIS_ONLY), "Name the break before acting."),
        )
        for (cards in listOf(listOf(0, 13, 2, 4), listOf(0, 2, 16, 4), listOf(0, 15, 4), listOf(0, 2, 13))) {
            val mood = LunarTarotCrossMethodology.moodOf(cards, supportSlot = 1)
            assertTrue("Expected hasCrisis for $cards", mood.hasCrisis)
            for (seed in 0L..50L) {
                val picker = LunarTarotCrossCopy.BlockPicker(seed = seed, initialRecent = emptySet(), mood = mood)
                val picked = picker.pick("test_block", pool)
                assertFalse("CALM_ONLY leaked for $cards seed=$seed: $picked", picked.contains("Quiet") || picked.contains("Clear"))
            }
        }
    }

    @Test
    fun leansOnSupportExcludedWhenSlot1IsCrisis() {
        val pool = listOf(
            TarotCopyVariant("sup_1", CopyTags(CopySpeechForm.MICRO_ACTION, leansOnSupport = true), "Lean on the Support card."),
            TarotCopyVariant("safe_1", CopyTags(CopySpeechForm.OBSERVATION, leansOnSupport = false), "Check the facts directly."),
        )
        val crisisInSupport = LunarTarotCrossMethodology.moodOf(listOf(0, 15, 2, 4), supportSlot = 1)
        assertTrue(crisisInSupport.crisisInSupport)
        for (seed in 0L..30L) {
            val picked = LunarTarotCrossCopy.BlockPicker(seed, emptySet(), crisisInSupport).pick("sup_test", pool)
            assertEquals("Check the facts directly.", picked)
        }
        val crisisElsewhere = LunarTarotCrossMethodology.moodOf(listOf(0, 2, 15, 4), supportSlot = 1)
        assertTrue(crisisElsewhere.hasCrisis)
        assertFalse(crisisElsewhere.crisisInSupport)
    }

    @Test
    fun openerUniquenessWithinParagraphAndSoftFallbackPreservesMood() {
        val poolA = listOf(
            TarotCopyVariant("a1", CopyTags(CopySpeechForm.OBSERVATION), "Hold steady before speaking today."),
            TarotCopyVariant("a2", CopyTags(CopySpeechForm.MICRO_ACTION), "Track one clear signal first."),
        )
        val poolB = listOf(
            TarotCopyVariant("b1", CopyTags(CopySpeechForm.CONCRETE_IMAGE), "Hold steady like a compass needle."),
            TarotCopyVariant("b2", CopyTags(CopySpeechForm.ANTI_ADVICE), "Do not force quick closure."),
        )
        val picker = LunarTarotCrossCopy.BlockPicker(seed = 42L, initialRecent = emptySet())
        val first = picker.pick("b_a", poolA)
        val second = picker.pick("b_b", poolB)
        assertNotEquals(LunarTarotCrossCopy.openerKey(first), LunarTarotCrossCopy.openerKey(second))

        val forcedConflict = listOf(
            TarotCopyVariant("c_calm", CopyTags(CopySpeechForm.OBSERVATION, CopyValence.CALM_ONLY), "Smooth waters wait ahead."),
            TarotCopyVariant("c_any", CopyTags(CopySpeechForm.ANTI_ADVICE, CopyValence.ANY), "Hold steady through the rupture."),
        )
        val crisisPicker = LunarTarotCrossCopy.BlockPicker(
            seed = 7L,
            initialRecent = emptySet(),
            mood = LunarTarotCrossMethodology.moodOf(listOf(16, 2, 4), supportSlot = 1),
        )
        crisisPicker.pick("p1", listOf(TarotCopyVariant("p1", CopyTags(CopySpeechForm.OBSERVATION), "Hold steady and check details.")))
        assertEquals("Hold steady through the rupture.", crisisPicker.pick("p2", forcedConflict))
    }

    @Test
    fun compactExportsStayWithin420CharsAcrossAllSpreadsAndLanguages() {
        val longQuestion = "Should I take the new leadership path this spring or stay steady and finish the current commitments before moving forward?"
        assertTrue(longQuestion.length >= 120)
        for (kind in TarotSpreadKind.entries) {
            val indices = when (kind.cardCount) {
                1 -> listOf(10)
                3 -> listOf(10, 2, 3)
                else -> listOf(10, 2, 3, 11)
            }
            val reading = makeReading(
                kind = kind,
                cardIndices = indices,
                turned = List(indices.size) { true },
                question = longQuestion,
            )
            for (lang in AppLanguage.entries) {
                val directed = LunarTarotCopy.spreadSynthesisDirected(reading, lang, personSeed = 55L, localEpochDay = 20_800)
                val compact = if (kind == TarotSpreadKind.SMALL_CROSS) {
                    LunarTarotCopy.compactCrossExportText(reading, lang, directed.usedVariantIds, longQuestion)
                } else {
                    LunarTarotCopy.compactSpreadExportText(reading, lang, directed.usedVariantIds, longQuestion)
                }
                assertTrue(
                    "Compact export too long (${compact.length}) for $kind / $lang:\n$compact",
                    compact.length <= LunarTarotCrossCopy.MAX_COMPACT_EXPORT_CHARS,
                )
                val qLine = compact.substringBefore('\n')
                assertTrue("Question line too long (${qLine.length}): $qLine", qLine.length <= 80)
                assertTrue("Question line should end with ellipsis: $qLine", qLine.endsWith("…"))
            }
        }
    }

    @Test
    fun dailyLeadDiffersAcrossArcanaWithSameTurnedFlag() {
        val personSeed = CopySeed.personSeed(9_500, 11L)
        for (turned in listOf(false, true)) {
            val distinctIds = (0 until TarotDeckCatalog.MAJOR_ARCANA_COUNT).mapTo(mutableSetOf()) { arc ->
                LunarTarotCopy.voiceFramingLeadDirected(
                    voice = GuidanceVoice.WARM,
                    arcanaIndex = arc,
                    isTurned = turned,
                    lang = AppLanguage.RU,
                    personSeed = personSeed,
                    localEpochDay = 20_800,
                ).usedVariantIds.first()
            }
            assertTrue("Expected distinct daily lead IDs across arcana (turned=$turned), got $distinctIds", distinctIds.size > 1)
        }
    }

    @Test
    fun missingBirthWithDifferentInstallSaltsProducesDistinctDailyLeadsOver30Days() {
        val seedA = CopySeed.personSeed(null, 100_001L)
        val seedB = CopySeed.personSeed(null, 999_999_777L)
        var equalDays = 0
        val totalDays = 30
        for (day in 20_800 until 20_800 + totalDays) {
            val idA = LunarTarotCopy.voiceFramingLeadDirected(
                voice = GuidanceVoice.WARM,
                arcanaIndex = 7,
                isTurned = false,
                lang = AppLanguage.EN,
                personSeed = seedA,
                localEpochDay = day,
            ).usedVariantIds.first()
            val idB = LunarTarotCopy.voiceFramingLeadDirected(
                voice = GuidanceVoice.WARM,
                arcanaIndex = 7,
                isTurned = false,
                lang = AppLanguage.EN,
                personSeed = seedB,
                localEpochDay = day,
            ).usedVariantIds.first()
            if (idA == idB) equalDays += 1
        }
        assertTrue("Expected <= 30% equal daily lead IDs over 30 days, got $equalDays/$totalDays", equalDays <= 9)
    }

    @Test
    fun leadFixesAndStateNoteParityHold() {
        val dialogue = makeReading(
            kind = TarotSpreadKind.DIALOGUE_BOUNDARIES,
            cardIndices = listOf(1, 3, 19),
            turned = listOf(false, false, true),
            wave = TarotLunarWave.FULL_ILLUMINATION,
            mixedElements = true,
        )
        val enText = LunarTarotCopy.spreadSynthesisDirected(dialogue, AppLanguage.EN, 1L, 20_800).text
        assertTrue("Missing 'and the Bridge between you is': $enText", enText.contains("and the Bridge between you is"))
        assertFalse("Double parens found: $enText", enText.contains(") ("))
        assertTrue("Missing 'mixed elements': $enText", enText.contains("mixed elements"))
        assertFalse("Raw slash or slot two in EN prose: $enText", enText.contains("slot two") || enText.contains(" / "))

        val ruText = LunarTarotCopy.spreadSynthesisDirected(dialogue, AppLanguage.RU, 1L, 20_800).text
        assertTrue("Missing 'смешанные стихии': $ruText", ruText.contains("смешанные стихии"))
        assertTrue("Expected 'полнолуние': $ruText", ruText.lowercase().contains("полнолуние"))
        assertFalse("Old 'пик полнолуния' leaked: $ruText", ruText.lowercase().contains("пик полнолуния"))

        val threshold = makeReading(
            kind = TarotSpreadKind.LUNAR_THRESHOLD,
            cardIndices = listOf(1, 2, 3),
            wave = TarotLunarWave.WAXING_BUILDING,
        )
        val ruThreshold = LunarTarotCopy.spreadSynthesisDirected(threshold, AppLanguage.RU, 1L, 20_800).text
        assertFalse("Wave/slot collision found: $ruThreshold", ruThreshold.contains("(рост,"))

        for (state in CalibrationStateTag.entries) {
            val enNote = LunarTarotCrossCopy.stateNoteVariants(state, AppLanguage.EN).single().text
            assertFalse("Quotes in EN state note: $enNote", enNote.contains('\'') || enNote.contains('"'))
            assertFalse("Slash in EN state note: $enNote", enNote.contains('/'))
            assertFalse("slot two in EN state note: $enNote", enNote.lowercase().contains("slot two"))
        }
    }
}
