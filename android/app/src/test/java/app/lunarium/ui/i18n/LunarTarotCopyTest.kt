package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.CalibrationAimTag
import app.lunarium.domain.astronomy.CalibrationStateTag
import app.lunarium.domain.astronomy.GuidanceVoice
import app.lunarium.domain.astronomy.IntradayLunarWindow
import app.lunarium.domain.astronomy.LunarCalibrationSnapshot
import app.lunarium.domain.astronomy.LunarTarotEngine
import app.lunarium.domain.astronomy.ProfileGender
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LunarTarotCopyTest {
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
        assertEquals("Аркан дня", ru.tabDaily)
        assertEquals("Расклады", ru.tabSpreads)
        assertEquals("Зеркало", ru.tabMirror)
        assertEquals("Колода", ru.tabDeck)
        assertEquals("Daily Arcana", en.tabDaily)
        assertEquals("Spreads", en.tabSpreads)
        assertEquals("Mirror", en.tabMirror)
        assertEquals("Deck", en.tabDeck)
        assertEquals("Архетипы и психология", ru.styleArchetypal)
        assertEquals("Классический символизм", ru.styleClassical)
        assertEquals("Archetypes & Psychology", en.styleArchetypal)
        assertEquals("Classical Symbolism", en.styleClassical)
        assertEquals("Обращённая грань", ru.turnedToggleTitle)
        assertEquals("Inner / Turned Aspect", en.turnedToggleTitle)
        assertEquals("Срезонировало", ru.resonanceYes)
        assertEquals("Проявилось иначе", ru.resonanceDifferent)
        assertEquals("Resonated", en.resonanceYes)
        assertEquals("Showed Up Differently", en.resonanceDifferent)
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
    fun allFiveSpreadsAndAllPhaseAdaptiveSlotsHaveRuEnLabels() {
        for (lang in AppLanguage.entries) {
            val spreads = LunarTarotCopy.allSpreads(lang)
            assertEquals(5, spreads.size)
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
    fun underTodaysMoonAndStateOverlayCoverAllVoicesGendersStatesAndStyles() {
        val card = TarotDeckCatalog.metaFor(2)
        val calBase = LunarCalibrationSnapshot(
            id = "c1", epochMillis = 1_740_000_000_000L, dayYmd = "2025-02-20",
            lunarDay = 14, phaseIndex = 4, window = IntradayLunarWindow.MIDDAY_CHECKIN,
            stateTag = CalibrationStateTag.STUCK, aimTag = CalibrationAimTag.MOVE_WORK,
        )

        for (lang in AppLanguage.entries) {
            val waveOutputs = TarotLunarWave.entries.map { wave ->
                LunarTarotCopy.underTodaysMoon(
                    TarotRefractionResult(
                        card = card, lunarWave = wave, lunarDay = 14, resonancePercent = 76,
                        isTurned = false, readingStyle = TarotReadingStyle.ARCHETYPAL,
                        voice = GuidanceVoice.WARM, gender = ProfileGender.FEMALE,
                        activeCalibration = calBase, lunarHarmonyScore = 85, waveMatchesAffinity = true,
                    ),
                    lang,
                )
            }
            assertEquals(4, waveOutputs.distinct().size)

            for (state in CalibrationStateTag.entries) {
                val cal = calBase.copy(stateTag = state)
                val short = LunarTarotCopy.calibrationStateShortLabel(state, lang)
                assertNotEquals(state.key, short)
                val threeArg = LunarTarotCopy.stateOverlay(cal, card, lang)
                assertTrue(threeArg.length >= 40)

                val fullVariants = mutableSetOf<String>()
                for (voice in GuidanceVoice.entries) {
                    for (gender in ProfileGender.entries) {
                        for (style in TarotReadingStyle.entries) {
                            val r = TarotRefractionResult(
                                card = card, lunarWave = TarotLunarWave.FULL_ILLUMINATION, lunarDay = 14,
                                resonancePercent = 65, isTurned = style == TarotReadingStyle.CLASSICAL,
                                readingStyle = style, voice = voice, gender = gender,
                                activeCalibration = cal, lunarHarmonyScore = 70, waveMatchesAffinity = false,
                            )
                            val moonTxt = LunarTarotCopy.underTodaysMoon(r, lang)
                            val stateTxt = LunarTarotCopy.stateOverlay(r, lang)
                            val leadTxt = LunarTarotCopy.voiceFramingLead(voice, gender, r.isTurned, lang)
                            assertTrue(moonTxt.contains("14") && stateTxt.length >= 45 && leadTxt.length >= 25)
                            fullVariants.add(stateTxt)
                        }
                    }
                }
                assertEquals(9, fullVariants.size / 2)
            }
        }
    }

    @Test
    fun spreadSynthesisReferencesCardTitlesAndSynodicInsightCoversCycleSignals() {
        val cards = listOf(
            TarotDrawnCard(0, "fork_path_a", 1, "major_01", isTurned = false),
            TarotDrawnCard(1, "fork_path_b", 9, "major_09", isTurned = true),
            TarotDrawnCard(2, "fork_criterion", 17, "major_17", isTurned = false),
        )
        for (lang in AppLanguage.entries) {
            val reading = TarotSpreadReading(
                id = "s1", spreadKind = TarotSpreadKind.FORK_IN_PATH, epochMillis = 1_740_000_000_000L,
                dayYmd = "2025-02-20", lunarDay = 12, phaseIndex = 3, lunarWave = TarotLunarWave.WAXING_BUILDING,
                waxing = true, cards = cards, dominantElement = TarotElement.AIR, turnedCount = 1,
                pattern = TarotSpreadPattern.LUNAR_CONVERGENCE, voice = GuidanceVoice.FOCUSED,
                readingStyle = TarotReadingStyle.ARCHETYPAL, calibrationState = CalibrationStateTag.CONFLICT,
            )
            val syn = LunarTarotCopy.spreadSynthesis(reading, ProfileGender.FEMALE, lang)
            assertTrue(syn.contains(LunarTarotCopy.arcana(1, lang).title))
            assertTrue(syn.contains(LunarTarotCopy.arcana(9, lang).title))
            assertTrue(syn.contains(LunarTarotCopy.arcana(17, lang).title))
            assertTrue(syn.contains(LunarTarotCopy.slotLabel("fork_path_a", lang)))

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
}
