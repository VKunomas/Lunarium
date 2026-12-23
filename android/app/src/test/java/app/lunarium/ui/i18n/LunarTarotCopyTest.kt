package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.CalibrationAimTag
import app.lunarium.domain.astronomy.CalibrationStateTag
import app.lunarium.domain.astronomy.GuidanceVoice
import app.lunarium.domain.astronomy.IntradayLunarWindow
import app.lunarium.domain.astronomy.LunarCalibrationSnapshot
import app.lunarium.domain.astronomy.LunarTarotEngine
import app.lunarium.domain.astronomy.MoonInfo
import app.lunarium.domain.astronomy.MoonPhaseName
import app.lunarium.domain.astronomy.TarotDeckCatalog
import app.lunarium.domain.astronomy.TarotDrawnCard
import app.lunarium.domain.astronomy.TarotElement
import app.lunarium.domain.astronomy.TarotLunarWave
import app.lunarium.domain.astronomy.TarotReadingStyle
import app.lunarium.domain.astronomy.TarotRefractionResult
import app.lunarium.domain.astronomy.TarotSpreadKind
import app.lunarium.domain.astronomy.TarotSpreadPattern
import app.lunarium.domain.astronomy.TarotSpreadReading
import app.lunarium.domain.astronomy.TarotSynodicAnalytics
import app.lunarium.domain.astronomy.ProfileGender
import app.lunarium.domain.copy.CopyDay
import app.lunarium.domain.copy.CopySeed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LunarTarotCopyTest {
    private val personSeed = CopySeed.personSeed(CopyDay.civilEpochDay("1991-04-12"), 0L)
    private val epochDay = CopyDay.civilEpochDay("2026-03-15")!!

    @Test
    fun lockedUiStringsMatchSpecificationInRuAndEn() {
        val ru = LunarTarotCopy.ui(AppLanguage.RU)
        val en = LunarTarotCopy.ui(AppLanguage.EN)

        assertEquals("Зал Таро", ru.sanctuaryTitle)
        assertEquals("Tarot Sanctuary", en.sanctuaryTitle)
        assertEquals("Ваш Аркан дня", ru.feedCardTitle)
        assertEquals("Your Daily Arcana", en.feedCardTitle)
        assertEquals("Удерживайте, чтобы открыть карту Таро", ru.feedHoldPrompt)
        assertEquals("Hold to reveal your Tarot card", en.feedHoldPrompt)
        assertEquals("Сегодня", ru.tabDaily)
        assertEquals("Расклады", ru.tabSpreads)
        assertEquals("Зеркало", ru.tabMirror)
        assertEquals("Колода", ru.tabDeck)
        assertEquals("Daily", en.tabDaily)
        assertEquals("Spreads", en.tabSpreads)
        assertEquals("Mirror", en.tabMirror)
        assertEquals("Deck", en.tabDeck)
        assertEquals("Психология", ru.styleArchetypal)
        assertEquals("Символика", ru.styleClassical)
        assertEquals("Мистика", ru.styleMystic)
        assertEquals("Psychology", en.styleArchetypal)
        assertEquals("Symbolism", en.styleClassical)
        assertEquals("Mystic", en.styleMystic)
        assertEquals("Случайные перевёрнутые карты", ru.turnedToggleTitle)
        assertEquals("Random reversed cards", en.turnedToggleTitle)
        assertEquals("Перевёрнутая", ru.turnedBadge)
        assertEquals("Reversed", en.turnedBadge)
        val ruValues = listOf(ru.tabDaily, ru.tabSpreads, ru.tabMirror, ru.tabDeck, ru.turnedToggleTitle, ru.turnedToggleSubtitle, ru.turnedBadge, ru.uprightBadge)
        val enValues = listOf(en.tabDaily, en.tabSpreads, en.tabMirror, en.tabDeck, en.turnedToggleTitle, en.turnedToggleSubtitle, en.turnedBadge, en.uprightBadge)
        assertTrue(ruValues.none { it.lowercase().contains("обращён") })
        assertTrue(enValues.none { it.lowercase().contains("turned") })
        assertEquals("Срезонировало", ru.resonanceYes)
        assertEquals("Проявилось иначе", ru.resonanceDifferent)
        assertEquals("Resonated", en.resonanceYes)
        assertEquals("Showed Up Differently", en.resonanceDifferent)
    }

    @Test
    fun lunarWaveAndDayLabelsAreNaturalAndLocalized() {
        assertEquals("Посев", LunarTarotCopy.lunarWaveLabel(TarotLunarWave.NEW_SEEDING, AppLanguage.RU))
        assertEquals("Рост", LunarTarotCopy.lunarWaveLabel(TarotLunarWave.WAXING_BUILDING, AppLanguage.RU))
        assertEquals("Полнолуние", LunarTarotCopy.lunarWaveLabel(TarotLunarWave.FULL_ILLUMINATION, AppLanguage.RU))
        assertEquals("Убывание", LunarTarotCopy.lunarWaveLabel(TarotLunarWave.WANING_RELEASE, AppLanguage.RU))

        assertEquals("New Moon seeding", LunarTarotCopy.lunarWaveLabel(TarotLunarWave.NEW_SEEDING, AppLanguage.EN))
        assertEquals("Waxing", LunarTarotCopy.lunarWaveLabel(TarotLunarWave.WAXING_BUILDING, AppLanguage.EN))
        assertEquals("Full Moon", LunarTarotCopy.lunarWaveLabel(TarotLunarWave.FULL_ILLUMINATION, AppLanguage.EN))
        assertEquals("Waning", LunarTarotCopy.lunarWaveLabel(TarotLunarWave.WANING_RELEASE, AppLanguage.EN))

        assertEquals("14-й лунный день", LunarTarotCopy.lunarDayLabel(14, AppLanguage.RU))
        assertEquals("Lunar day 14", LunarTarotCopy.lunarDayLabel(14, AppLanguage.EN))
        assertEquals("1-й лунный день", LunarTarotCopy.lunarDayLabel(1, AppLanguage.RU))
        assertEquals("Lunar day 29", LunarTarotCopy.lunarDayLabel(29, AppLanguage.EN))
    }

    @Test
    fun all22MajorArcanaAreDistinctNonBlankAndBilingual() {
        for (lang in AppLanguage.entries) {
            val all = LunarTarotCopy.allArcana(lang)
            assertEquals(22, all.size)
            assertEquals(22, all.map { it.title }.distinct().size)
            all.forEachIndexed { idx, card ->
                assertEquals(idx, card.index)
                assertEquals(TarotDeckCatalog.metaFor(idx).romanNumeral, card.romanNumeral)
                assertTrue(card.title.isNotBlank() && !card.title.startsWith("Аркан ") && !card.title.startsWith("Arcana "))
                assertTrue(card.archetypeKeywords.length >= 10)
                assertTrue(card.directResource.length >= 25)
                assertTrue(card.shadowTrap.length >= 25)
                assertTrue(card.reflectionQuestion.endsWith("?"))
                assertTrue(card.relationships.length >= 20)
                assertTrue(card.workAndDecisions.length >= 20)
                assertTrue(card.innerGuidance.length >= 20)
                assertTrue(card.classicalSymbolism.length >= 25)
                assertTrue(card.turnedAspectHint.length >= 20)
                assertTrue(card.planetaryLabel.isNotBlank())
            }
        }
        for (i in 0 until 22) {
            assertNotEquals(LunarTarotCopy.arcana(i, AppLanguage.RU).title, LunarTarotCopy.arcana(i, AppLanguage.EN).title)
        }
    }

    @Test
    fun allSixSpreadsAndAllPhaseAdaptiveSlotsHaveRuEnLabels() {
        for (lang in AppLanguage.entries) {
            val spreads = LunarTarotCopy.allSpreads(lang)
            assertEquals(6, spreads.size)
            for (meta in spreads) {
                assertTrue(meta.title.isNotBlank() && meta.subtitle.isNotBlank() && meta.promptLine.isNotBlank())
            }
            for (kind in TarotSpreadKind.entries) {
                for (wave in TarotLunarWave.entries) {
                    val keys = TarotDeckCatalog.slotKeysFor(kind, wave)
                    assertEquals(kind.cardCount, keys.size)
                    for (key in keys) {
                        val label = LunarTarotCopy.slotLabel(key, lang)
                        assertNotEquals(key, label)
                        assertTrue(label.isNotBlank())
                    }
                }
            }
        }
    }

    @Test
    fun dailyDirectedCopyCoversAllWavesVoicesStatesAndDependsOnArcanaIndex() {
        val card = TarotDeckCatalog.metaFor(2)
        val calBase = LunarCalibrationSnapshot(
            id = "c1", epochMillis = 1_740_000_000_000L, dayYmd = "2026-03-15",
            lunarDay = 14, phaseIndex = 4, window = IntradayLunarWindow.MIDDAY_CHECKIN,
            stateTag = CalibrationStateTag.STUCK, aimTag = CalibrationAimTag.MOVE_WORK,
        )

        for (lang in AppLanguage.entries) {
            val waveOutputs = TarotLunarWave.entries.map { wave ->
                val ref = TarotRefractionResult(
                    card = card, lunarWave = wave, lunarDay = 14, resonancePercent = 76,
                    isTurned = false, readingStyle = TarotReadingStyle.ARCHETYPAL,
                    voice = GuidanceVoice.WARM, gender = ProfileGender.UNSPECIFIED,
                    activeCalibration = calBase, lunarHarmonyScore = 85, waveMatchesAffinity = true,
                )
                LunarTarotCopy.underTodaysMoonDirected(ref, lang, personSeed, epochDay).text
            }
            assertEquals(4, waveOutputs.distinct().size)

            // Lead must vary with real arcana index (not hard-coded 0).
            val leadsByArcana = (0 until 22).map { idx ->
                LunarTarotCopy.voiceFramingLeadDirected(
                    GuidanceVoice.WARM, idx, false, lang, personSeed, epochDay,
                ).usedVariantIds.first()
            }.toSet()
            assertTrue("Expected voiceFramingLead to vary by arcana index ($lang): $leadsByArcana", leadsByArcana.size >= 4)

            for (state in CalibrationStateTag.entries) {
                val cal = calBase.copy(stateTag = state)
                val short = LunarTarotCopy.calibrationStateShortLabel(state, lang)
                assertNotEquals(state.key, short)

                val fullVariants = mutableSetOf<String>()
                val leadVariants = mutableSetOf<String>()
                for (voice in GuidanceVoice.entries) {
                    for (turned in listOf(false, true)) {
                        val style = if (turned) TarotReadingStyle.CLASSICAL else TarotReadingStyle.ARCHETYPAL
                        val baseR = TarotRefractionResult(
                            card, TarotLunarWave.FULL_ILLUMINATION, 14, 65, turned,
                            style, voice, ProfileGender.UNSPECIFIED, cal, 70, false,
                        )
                        val moon = LunarTarotCopy.underTodaysMoonDirected(baseR, lang, personSeed, epochDay)
                        val st = LunarTarotCopy.stateOverlayDirected(baseR, lang, personSeed, epochDay)
                        val lead = LunarTarotCopy.voiceFramingLeadDirected(voice, card.index, turned, lang, personSeed, epochDay)
                        assertTrue(moon.text.contains("14") && moon.usedVariantIds.isNotEmpty())
                        assertTrue(st.text.length >= 45 && st.usedVariantIds.isNotEmpty())
                        assertTrue(lead.text.length >= 25 && lead.usedVariantIds.isNotEmpty())
                        assertTrue("No raw slash label in state overlay: ${st.text}", !st.text.contains('/'))
                        assertTrue("No quoted state tag in state overlay: ${st.text}", !st.text.contains("'${state.key}'"))
                        fullVariants.add(st.text)
                        leadVariants.add(lead.text)
                    }
                }
                assertEquals(6, fullVariants.size)
                assertEquals(6, leadVariants.size)
            }
        }
    }

    @Test
    fun spreadSynthesisReferencesCardsNaturalLeadsMixedElementsAndSynodicInsight() {
        val forkCards = listOf(
            TarotDrawnCard(0, "fork_path_a", 1, "major_01", isTurned = false),
            TarotDrawnCard(1, "fork_path_b", 9, "major_09", isTurned = true),
            TarotDrawnCard(2, "fork_criterion", 17, "major_17", isTurned = false),
        )
        val dialogueCards = listOf(
            TarotDrawnCard(0, "dialogue_self", 4, "major_04", isTurned = false),
            TarotDrawnCard(1, "dialogue_other", 2, "major_02", isTurned = false),
            TarotDrawnCard(2, "dialogue_bridge", 6, "major_06", isTurned = false),
        )
        val crossCards = listOf(
            TarotDrawnCard(0, "cross_essence", 16, "major_16", isTurned = false),
            TarotDrawnCard(1, "cross_support", 4, "major_04", isTurned = false),
            TarotDrawnCard(2, "cross_obstacle", 2, "major_02", isTurned = false),
            TarotDrawnCard(3, "cross_outcome", 19, "major_19", isTurned = true),
        )
        val forcedPrefixes = listOf("Итог:", "Коротко и точно:", "Спокойный взгляд:", "К делу:", "Bottom line:", "Plainly put:", "Steady note:", "Action cut:")

        for (lang in AppLanguage.entries) {
            val baseReading = TarotSpreadReading(
                id = "s1", spreadKind = TarotSpreadKind.FORK_IN_PATH, epochMillis = 1_740_000_000_000L,
                dayYmd = "2026-03-15", lunarDay = 12, phaseIndex = 3, lunarWave = TarotLunarWave.WAXING_BUILDING,
                waxing = true, cards = forkCards, dominantElement = TarotElement.AIR, turnedCount = 1,
                pattern = TarotSpreadPattern.LUNAR_CONVERGENCE, voice = GuidanceVoice.FOCUSED,
                readingStyle = TarotReadingStyle.ARCHETYPAL, calibrationState = CalibrationStateTag.CONFLICT,
                question = if (lang == AppLanguage.RU) "Что выбрать?" else "Which way?",
                mixedElements = true,
            )
            val syn = LunarTarotCopy.spreadSynthesisDirected(baseReading, lang, personSeed, epochDay).text
            assertTrue(syn.contains(baseReading.question))
            assertTrue(syn.contains(LunarTarotCopy.arcana(1, lang).title))
            assertTrue(syn.contains(LunarTarotCopy.arcana(9, lang).title))
            assertTrue(syn.contains(LunarTarotCopy.arcana(17, lang).title))
            assertTrue(syn.contains(LunarTarotCopy.slotLabel("fork_path_a", lang)))
            assertTrue(
                "Expected mixed elements label in $lang: $syn",
                syn.lowercase().contains(if (lang == AppLanguage.RU) "смешанные стихии" else "mixed elements"),
            )
            assertTrue("Forced prefix found in $lang: $syn", forcedPrefixes.none { syn.contains(it) })

            val dialogueSyn = LunarTarotCopy.spreadSynthesisDirected(
                baseReading.copy(id = "sd", spreadKind = TarotSpreadKind.DIALOGUE_BOUNDARIES, cards = dialogueCards, turnedCount = 0),
                lang, personSeed, epochDay,
            ).text
            if (lang == AppLanguage.EN) {
                assertTrue("Expected 'and the Bridge between you is' in EN dialogue: $dialogueSyn", dialogueSyn.contains("and the Bridge between you is"))
            }

            val crossSyn = LunarTarotCopy.spreadSynthesisDirected(
                baseReading.copy(id = "sx", spreadKind = TarotSpreadKind.SMALL_CROSS, cards = crossCards, turnedCount = 1, mixedElements = false),
                lang, personSeed, epochDay,
            ).text
            assertTrue(crossSyn.contains(LunarTarotCopy.slotLabel("cross_outcome", lang)))
            assertTrue(crossSyn.contains(LunarTarotCopy.arcana(19, lang).title))
            assertTrue("Forced prefix found in cross $lang: $crossSyn", forcedPrefixes.none { crossSyn.contains(it) })

            val emptyAnalytics = TarotSynodicAnalytics(0L, 1L, 0, 0, 0, emptyList(), emptyMap(), null, 0, 0, emptyMap())
            val fullAnalytics = TarotSynodicAnalytics(
                0L, 1L, 5, 3, 1, listOf(2 to 3, 17 to 2),
                mapOf(TarotElement.WATER to 3, TarotElement.AIR to 2), TarotElement.WATER,
                3, 2, mapOf(CalibrationStateTag.ANXIOUS to 2),
            )
            for (voice in GuidanceVoice.entries) {
                assertTrue(LunarTarotCopy.synodicInsight(emptyAnalytics, voice, lang).isNotBlank())
                val rich = LunarTarotCopy.synodicInsight(fullAnalytics, voice, lang)
                assertTrue(rich.contains(LunarTarotCopy.arcana(2, lang).title))
                assertTrue(rich.contains(LunarTarotCopy.elementLabel(TarotElement.WATER, lang).lowercase()))
            }
        }
    }

    @Test
    fun searchableTextIncludesNumeralArabicIndexTitleKeywordsElementAndPlanet() {
        for (lang in AppLanguage.entries) {
            val foolText = LunarTarotCopy.searchableText(0, lang)
            val worldText = LunarTarotCopy.searchableText(21, lang)
            assertTrue(foolText.contains("0") && foolText.contains(LunarTarotCopy.arcana(0, lang).title))
            assertTrue(worldText.contains("XXI") && worldText.contains("21") && worldText.contains(LunarTarotCopy.arcana(21, lang).planetaryLabel))

            val matchByIndex = LunarTarotEngine.filterDeckIndices("21", null) { LunarTarotCopy.searchableText(it, lang) }
            assertTrue(matchByIndex.contains(21))
            val matchByPlanet = LunarTarotEngine.filterDeckIndices(LunarTarotCopy.arcana(0, lang).planetaryLabel, null) {
                LunarTarotCopy.searchableText(it, lang)
            }
            assertEquals(listOf(0), matchByPlanet)
        }
    }

    @Test
    fun spreadQuestionChipsAndSlotFacetRoutingWorkAcrossAllSpreads() {
        for (lang in AppLanguage.entries) {
            for (kind in TarotSpreadKind.entries) {
                for (wave in TarotLunarWave.entries) {
                    val chips = spreadQuestionChips(kind, wave, 50, 55, 60, null, lang, personSeed, epochDay)
                    assertEquals(3, chips.size)
                    assertEquals(3, chips.distinct().size)
                    assertTrue(chips.all { it.isNotBlank() && it.endsWith("?") && it.length <= 44 })
                }
            }
            val stuck = spreadQuestionChips(TarotSpreadKind.POINT_OF_CLARITY, TarotLunarWave.NEW_SEEDING, 50, 50, 50, "stuck", lang, personSeed, epochDay)
            val lowPhys = spreadQuestionChips(TarotSpreadKind.POINT_OF_CLARITY, TarotLunarWave.NEW_SEEDING, 20, 55, 55, null, lang, personSeed, epochDay)
            assertNotEquals(stuck[0], lowPhys[0])
        }

        val copy = LunarTarotCopy.arcana(1, AppLanguage.RU)
        assertEquals(copy.shadowTrap, slotFacetText("clarity_shadow", copy, false))
        assertEquals(copy.shadowTrap, slotFacetText("threshold_release", copy, false))
        assertEquals(copy.workAndDecisions, slotFacetText("fork_path_a", copy, false))
        assertEquals(copy.workAndDecisions, slotFacetText("threshold_harvest", copy, false))
        assertEquals(copy.relationships, slotFacetText("dialogue_other", copy, false))
        assertEquals(copy.relationships, slotFacetText("dialogue_bridge", copy, false))
        assertEquals(copy.innerGuidance, slotFacetText("fork_criterion", copy, false))
        assertEquals(copy.innerGuidance, slotFacetText("threshold_rest", copy, false))
        assertEquals(copy.directResource, slotFacetText("moment_anchor", copy, false))
        assertEquals(copy.directResource, slotFacetText("threshold_peak", copy, false))
        assertEquals("${copy.turnedAspectHint}\n\n${copy.shadowTrap}", slotFacetText("clarity_shadow", copy, true))
        assertEquals("${copy.turnedAspectHint}\n\n${copy.workAndDecisions}", slotFacetText("fork_path_a", copy, true))
        assertEquals(copy.directResource, slotFacetText("cross_essence", copy, false))
        assertEquals(copy.innerGuidance, slotFacetText("cross_support", copy, false))
        assertEquals(copy.shadowTrap, slotFacetText("cross_obstacle", copy, false))
        assertEquals(copy.workAndDecisions, slotFacetText("cross_outcome", copy, false))
        assertEquals("${copy.turnedAspectHint}\n\n${copy.workAndDecisions}", slotFacetText("cross_outcome", copy, true))
        val revSupport = slotFacetText("cross_support", copy, true)
        val revObstacle = slotFacetText("cross_obstacle", copy, true)
        val revOutcome = slotFacetText("cross_outcome", copy, true)
        assertEquals(3, listOf(revSupport, revObstacle, revOutcome).distinct().size)
    }

    @Test
    fun mirrorEntryBuildersPropagatePhysicalDeckAndTrimmedNote() {
        val moon = MoonInfo(0.50, 1.0, 14.76, 4, MoonPhaseName.fromIndex(4), false, 1_750_000_000_000L, 1_752_551_400_000L, 1_751_275_700_000L)
        val ref = TarotRefractionResult(TarotDeckCatalog.metaFor(2), TarotLunarWave.FULL_ILLUMINATION, 15, 70, true, TarotReadingStyle.ARCHETYPAL, GuidanceVoice.WARM, ProfileGender.UNSPECIFIED, null, 80, true)
        val daily = LunarTarotEngine.buildDailyMirrorEntry(ref, 1_751_000_000_000L, "2026-06-20", moon, isPhysicalDeck = true, note = "  " + "a".repeat(200) + "  ")
        assertTrue(daily.isPhysicalDeck)
        assertEquals(160, daily.note.length)
        val reading = TarotSpreadReading("s_note", TarotSpreadKind.MOMENT_PULSE, 1_751_000_000_000L, "2026-06-20", 15, 4, TarotLunarWave.FULL_ILLUMINATION, false, listOf(TarotDrawnCard(0, "moment_anchor", 2, "major_02", false)), TarotElement.WATER, 0, TarotSpreadPattern.SINGLE_ANCHOR, GuidanceVoice.WARM, TarotReadingStyle.ARCHETYPAL, null, isPhysicalDeck = true)
        val spread = LunarTarotEngine.buildSpreadMirrorEntry(reading, note = "  Clear signal  ")
        assertTrue(spread.isPhysicalDeck)
        assertEquals("Clear signal", spread.note)
    }

    @Test
    fun ruSpreadCopyAndChipsContainZeroBannedClichesAndBadPunctuation() {
        val banned = listOf("подсвечивает", "точка опоры", "точку опоры", "для трекинга", "приглашает к", "приглашая", "бережно", "бережный", "скрытое трение", "фокус внимания")
        val texts = mutableListOf<String>()
        val card = TarotDeckCatalog.metaFor(2)
        val cal = LunarCalibrationSnapshot("c1", 1_740_000_000_000L, "2026-03-15", 14, 4, IntradayLunarWindow.MIDDAY_CHECKIN, CalibrationStateTag.STUCK, CalibrationAimTag.MOVE_WORK)
        for (voice in GuidanceVoice.entries) {
            for (turned in listOf(false, true)) {
                texts += LunarTarotCopy.voiceFramingLeadDirected(voice, card.index, turned, AppLanguage.RU, personSeed, epochDay).text
                texts += LunarTarotCopy.stateOverlayDirected(TarotRefractionResult(card, TarotLunarWave.FULL_ILLUMINATION, 14, 65, turned, TarotReadingStyle.MYSTIC, voice, ProfileGender.UNSPECIFIED, cal, 70, false), AppLanguage.RU, personSeed, epochDay).text
                texts += LunarTarotCopy.underTodaysMoonDirected(TarotRefractionResult(card, TarotLunarWave.NEW_SEEDING, 1, 80, turned, TarotReadingStyle.ARCHETYPAL, voice, ProfileGender.UNSPECIFIED, cal, 80, true), AppLanguage.RU, personSeed, epochDay).text
            }
            texts += LunarTarotCopy.synodicInsight(TarotSynodicAnalytics(0L, 1L, 0, 0, 0, emptyList(), emptyMap(), null, 0, 0, emptyMap()), voice, AppLanguage.RU)
            texts += LunarTarotCopy.synodicInsight(TarotSynodicAnalytics(0L, 1L, 4, 2, 1, listOf(1 to 2), mapOf(TarotElement.AIR to 3), TarotElement.AIR, 2, 2, mapOf(CalibrationStateTag.STUCK to 1)), voice, AppLanguage.RU)
        }
        for (kind in TarotSpreadKind.entries) {
            val slotKeys = TarotDeckCatalog.slotKeysFor(kind, TarotLunarWave.WAXING_BUILDING)
            val drawn = slotKeys.mapIndexed { i, k -> TarotDrawnCard(i, k, (i * 4) + 1, "major_01", i == 1) }
            for (style in TarotReadingStyle.entries) {
                val r = TarotSpreadReading("s", kind, 0L, "2026-03-15", 10, 2, TarotLunarWave.WAXING_BUILDING, true, drawn, TarotElement.AIR, 1, TarotSpreadPattern.CREATIVE_TENSION, GuidanceVoice.WARM, style, CalibrationStateTag.STEADY, question = "Как действовать?")
                texts += LunarTarotCopy.spreadSynthesisDirected(r, AppLanguage.RU, personSeed, epochDay).text
            }
            for (wave in TarotLunarWave.entries) texts += spreadQuestionChips(kind, wave, 25, 80, 50, null, AppLanguage.RU, personSeed, epochDay)
        }
        val lowered = texts.joinToString("\n").lowercase()
        val hits = banned.filter { lowered.contains(it) }
        assertTrue("Banned clichés found: $hits", hits.isEmpty())
        val badPunct = listOf("..", ".,", ",.", "?.", "!.", ";;", "::", ". (")
        assertTrue("Double punctuation found", texts.none { t -> badPunct.any { t.contains(it) } })
    }
}
