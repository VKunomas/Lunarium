package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.BreathingModeId
import app.lunarium.domain.astronomy.BreathingVibrationLevel
import app.lunarium.domain.astronomy.CalibrationAimTag
import app.lunarium.domain.astronomy.CalibrationGuidanceModel
import app.lunarium.domain.astronomy.CalibrationHorizon
import app.lunarium.domain.astronomy.CalibrationNeedTag
import app.lunarium.domain.astronomy.CalibrationPressureTag
import app.lunarium.domain.astronomy.CalibrationStateTag
import app.lunarium.domain.astronomy.CycleStateAlignment
import app.lunarium.domain.astronomy.EveningEchoVoicePrompt
import app.lunarium.domain.astronomy.GuidanceVoice
import app.lunarium.domain.astronomy.IntradayLunarWindow
import app.lunarium.domain.astronomy.LunarCalibrationSnapshot
import app.lunarium.domain.astronomy.LunarFeature
import app.lunarium.domain.astronomy.LunarFeatureKind
import app.lunarium.domain.astronomy.LunarFeaturesCatalog
import app.lunarium.domain.astronomy.LunarInstrument
import app.lunarium.domain.astronomy.LunarMythCatalog
import app.lunarium.domain.astronomy.ProfileGender
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MyMoonK10gCopyTest {
    @Test
    fun ownerLockedThreeVoicesMatchExactRuAndEnTitlesAndDescriptions() {
        assertEquals("Точный", MyMoonK10gCopy.voiceTitle(GuidanceVoice.PRECISE, AppLanguage.RU))
        assertEquals("Тёплый", MyMoonK10gCopy.voiceTitle(GuidanceVoice.WARM, AppLanguage.RU))
        assertEquals("Собранный", MyMoonK10gCopy.voiceTitle(GuidanceVoice.FOCUSED, AppLanguage.RU))

        assertEquals("Precise", MyMoonK10gCopy.voiceTitle(GuidanceVoice.PRECISE, AppLanguage.EN))
        assertEquals("Warm", MyMoonK10gCopy.voiceTitle(GuidanceVoice.WARM, AppLanguage.EN))
        assertEquals("Focused", MyMoonK10gCopy.voiceTitle(GuidanceVoice.FOCUSED, AppLanguage.EN))

        for (lang in AppLanguage.entries) {
            for (voice in GuidanceVoice.entries) {
                val desc = MyMoonK10gCopy.voiceDescription(voice, lang)
                assertTrue(desc.length >= 40)
                assertNotEquals(voice.key, desc)
            }
        }
    }

    @Test
    fun allDiurnalWindowsAndCalibrationTagsHaveNonBlankRuEnParity() {
        for (lang in AppLanguage.entries) {
            for (window in IntradayLunarWindow.entries) {
                assertNotEquals(window.key, MyMoonK10gCopy.windowTitle(window, lang))
                assertNotEquals(window.key, MyMoonK10gCopy.windowWidgetLine(window, lang))
                assertTrue(MyMoonK10gCopy.windowTitle(window, lang).isNotBlank())
                assertTrue(MyMoonK10gCopy.windowWidgetLine(window, lang).isNotBlank())
            }
            for (state in CalibrationStateTag.entries) {
                assertNotEquals(state.key, MyMoonK10gCopy.stateLabel(state, lang))
            }
            for (aim in CalibrationAimTag.entries) {
                assertNotEquals(aim.key, MyMoonK10gCopy.aimLabel(aim, lang))
            }
            for (pressure in CalibrationPressureTag.entries) {
                assertNotEquals(pressure.key, MyMoonK10gCopy.pressureLabel(pressure, lang))
            }
            for (need in CalibrationNeedTag.entries) {
                assertNotEquals(need.key, MyMoonK10gCopy.needLabel(need, lang))
            }
            for (horizon in CalibrationHorizon.entries) {
                assertNotEquals(horizon.key, MyMoonK10gCopy.horizonLabel(horizon, lang))
            }
            for (level in BreathingVibrationLevel.entries) {
                assertNotEquals(level.key, MyMoonK10gCopy.vibrationLevelLabel(level, lang))
            }
            val sliders = MyMoonK10gCopy.sliderLabels(lang)
            assertTrue(sliders.first.isNotBlank() && sliders.second.isNotBlank() && sliders.third.isNotBlank())
        }
    }

    @Test
    fun allAlignmentsVoicesAndGendersProduceRichNonStubGuidance() {
        val baseSnapshot = LunarCalibrationSnapshot(
            id = "cal-1",
            epochMillis = 1_740_000_000_000L,
            dayYmd = "2025-02-20",
            lunarDay = 21,
            phaseIndex = 6,
            window = IntradayLunarWindow.MORNING_VECTOR,
            stateTag = CalibrationStateTag.STUCK,
            aimTag = CalibrationAimTag.MOVE_WORK,
            isDeep = true,
            pressureTags = listOf(CalibrationPressureTag.TASK_OVERLOAD),
            needTag = CalibrationNeedTag.CLARITY_STRUCTURE,
            horizon = CalibrationHorizon.NEXT_2_HOURS,
        )

        for (lang in AppLanguage.entries) {
            for (alignment in CycleStateAlignment.entries) {
                for (voice in GuidanceVoice.entries) {
                    for (gender in ProfileGender.entries) {
                        val model = CalibrationGuidanceModel(
                            snapshot = baseSnapshot,
                            alignment = alignment,
                            voice = voice,
                            gender = gender,
                            matchedBreathing = BreathingModeId.CLEAR_FOCUS,
                            resonanceKey = "res_key",
                            trapKey = "trap_key",
                            ifThenKey = "ifthen_key",
                            tarotPromptKey = "tarot_key",
                        )
                        val resonance = MyMoonK10gCopy.guidanceResonance(model, lang)
                        val trap = MyMoonK10gCopy.guidanceTrap(model, lang)
                        val ifThen = MyMoonK10gCopy.guidanceIfThen(model, lang)
                        val tarot = MyMoonK10gCopy.tarotCalibrationContext(model, lang)
                        assertNotEquals("res_key", resonance)
                        assertNotEquals("trap_key", trap)
                        assertNotEquals("ifthen_key", ifThen)
                        assertNotEquals("tarot_key", tarot)
                        assertTrue(resonance.length >= 25 && trap.length >= 25 && ifThen.length >= 25)
                    }
                }
            }
        }
    }

    @Test
    fun allSixtyMythsEchoPromptsAndDailyImpulsesHaveFullRuEnCopy() {
        val entries = LunarMythCatalog.ENTRIES
        assertEquals(60, entries.size)
        assertEquals(60, entries.map { it.id }.distinct().size)
        assertTrue(entries.all { it.phaseIndex in 0..7 })
        assertTrue((0..7).all { phase -> entries.count { it.phaseIndex == phase } >= 7 })
        for (entry in entries) {
            assertNotNull("Unknown featureId ${entry.featureId}", LunarFeaturesCatalog.byId(entry.featureId))
        }
        assertEquals("Коллекция мифов Луны", MyMoonK10gCopy.mythBrowseAllTitle(AppLanguage.RU))
        assertEquals("Lunar Myths Collection", MyMoonK10gCopy.mythBrowseAllTitle(AppLanguage.EN))

        for (lang in AppLanguage.entries) {
            val titles = entries.map { MyMoonK10gCopy.mythTitle(it.id, lang) }
            assertEquals(60, titles.distinct().size)
            for (entry in entries) {
                val title = MyMoonK10gCopy.mythTitle(entry.id, lang)
                val culture = MyMoonK10gCopy.mythCulture(entry.id, lang)
                val teaser = MyMoonK10gCopy.mythTeaser(entry.id, lang)
                val story = MyMoonK10gCopy.mythFullStory(entry.id, lang)
                val prompt = MyMoonK10gCopy.mythReflectionPrompt(entry.id, lang)
                assertNotEquals(entry.id, title)
                assertTrue(title.isNotBlank() && culture.isNotBlank())
                assertTrue(teaser.length >= 20 && story.length >= 80 && prompt.length >= 20)
            }
            for (voice in GuidanceVoice.entries) {
                for (gender in ProfileGender.entries) {
                    for (window in IntradayLunarWindow.entries) {
                        val echo = MyMoonK10gCopy.eveningEchoPromptText(
                            EveningEchoVoicePrompt(voice, gender, window, CalibrationStateTag.STEADY, "echo_key"),
                            lang,
                        )
                        assertNotEquals("echo_key", echo)
                        assertTrue(echo.length >= 20)

                        val symbolic = MyMoonK10gCopy.dailyImpulseText(voice, window, 4, false, gender, lang)
                        val pure = MyMoonK10gCopy.dailyImpulseText(voice, window, 4, true, gender, lang)
                        assertTrue(symbolic.length >= 25 && pure.length >= 25)
                        assertNotEquals(symbolic, pure)
                    }
                }
            }
        }
    }

    @Test
    fun formatLandmarkHeadlineFormatsCratersAndAvoidsDoublePrefixingMaria() {
        val ruCopy = exploreCopyFor(AppLanguage.RU)
        val enCopy = exploreCopyFor(AppLanguage.EN)
        val tycho = LunarFeaturesCatalog.byId("tycho")!!
        val mareTranquillitatis = LunarFeaturesCatalog.byId("mare_tranquillitatis")!!

        val tychoRu = MyMoonK10gCopy.formatLandmarkHeadline(tycho, ruCopy, isRu = true)
        val tychoEn = MyMoonK10gCopy.formatLandmarkHeadline(tycho, enCopy, isRu = false)
        assertEquals("Кратер Тихо · 85 км", tychoRu)
        assertEquals("Tycho Crater · 85 km", tychoEn)
        assertNotEquals("Тихо", tychoRu)

        assertEquals(
            "Море Спокойствия · 873 км",
            MyMoonK10gCopy.formatLandmarkHeadline(mareTranquillitatis, ruCopy, isRu = true),
        )
        assertEquals(
            "Mare Tranquillitatis · 873 km",
            MyMoonK10gCopy.formatLandmarkHeadline(mareTranquillitatis, enCopy, isRu = false),
        )

        val seaCopy = enCopy.copy(
            features = enCopy.features + ("mare_tranquillitatis" to FeatureCopy("Sea of Tranquility", "")),
        )
        assertEquals(
            "Sea of Tranquility · 873 km",
            MyMoonK10gCopy.formatLandmarkHeadline(mareTranquillitatis, seaCopy, isRu = false),
        )

        val forbiddenDoubles = listOf(
            "море море", "кратер кратер", "океан океан", "залив залив",
            "mare mare", "sea sea", "crater crater", "oceanus oceanus", "sinus sinus", "mare sea", "море океан",
        )
        for (feature in LunarFeaturesCatalog.ALL) {
            val ruLine = MyMoonK10gCopy.formatLandmarkHeadline(feature, ruCopy, isRu = true)
            val enLine = MyMoonK10gCopy.formatLandmarkHeadline(feature, enCopy, isRu = false)
            assertTrue(ruLine.contains("${feature.diameterKm} км"))
            assertTrue(enLine.contains("${feature.diameterKm} km"))
            if (feature.kind == LunarFeatureKind.CRATER) {
                assertTrue(ruLine.startsWith("Кратер "))
                assertTrue(enLine.contains("Crater · "))
            }
            val ruLower = ruLine.lowercase()
            val enLower = enLine.lowercase()
            for (bad in forbiddenDoubles) {
                assertFalse("Double prefix '$bad' in $ruLine", bad in ruLower)
                assertFalse("Double prefix '$bad' in $enLine", bad in enLower)
            }
        }
        val syntheticMare = LunarFeature("test_mare", LunarFeatureKind.MARE, 0.0, 0.0, 120, LunarInstrument.NAKED_EYE)
        val syntheticCopy = ruCopy.copy(features = ruCopy.features + ("test_mare" to FeatureCopy("Тест", "")))
        assertEquals("Море Тест · 120 км", MyMoonK10gCopy.formatLandmarkHeadline(syntheticMare, syntheticCopy, isRu = true))
    }
}
