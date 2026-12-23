package app.lunarium.notifications

import app.lunarium.domain.astronomy.PerceptionMode
import app.lunarium.domain.copy.CopySeed
import app.lunarium.domain.copy.CopySpeechForm
import app.lunarium.domain.copy.CopySurface
import app.lunarium.domain.copy.DailyPersonalContext
import app.lunarium.domain.copy.DailyPersonalContextBuilder
import app.lunarium.domain.copy.LifeAxis
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.PushAstronomyFacts
import app.lunarium.ui.i18n.PushCopyEngine
import app.lunarium.ui.i18n.PushCopySelection
import app.lunarium.ui.i18n.PushEventKind
import app.lunarium.ui.i18n.myMoonK10CopyFor
import app.lunarium.ui.i18n.notificationCopyFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PushCopyVariabilityTest {
    private val baseDay = 20_400

    private val britishSpellings = listOf(
        "colour", "favour", "honour", "behaviour", "centre", "metre", "grey", "practise",
        "analyse", "realise", "recognise", "organise", "travelling", "cancelling", "labelled",
        "modelling", "programme", "catalogue", "fulfil", "towards", "whilst", "amongst",
        "defence", "offence", "licence", "neighbour", "rumour", "humour", "savour", "harbour",
        "vapour", "endeavour", "flavour", "odour", "splendour", "vigour", "rigour", "judgement",
        "sceptic", "tyre",
    )

    private val forbiddenScienceTerms = listOf(
        "таро", "tarot", "аркан", "arcana", "гороскоп", "horoscope", "биоритм", "biorhythm",
        "мистик", "mystic", "аура", "aura", "карма", "karma", "эзотер", "esoter",
        "маги", "magic", "предназначен", "destiny", "знак зодиак", "zodiac",
    )

    private fun astroFor(d: Int) = PushAstronomyFacts(
        phaseIndex = (d / 4) % 8,
        lunarDay = (d % 30) + 1,
        illumPercent = (d * 13) % 101,
        ageDays = (d % 29) + 0.4,
        distanceKm = 360_000 + (d * 1_900) % 45_000,
        angularDiameterArcmin = 29.5 + ((d % 40) * 0.1),
        elongationDeg = (d * 12) % 181,
    )

    private fun contextFor(birthDay: Int, salt: Long, day: Int, mode: PerceptionMode): DailyPersonalContext =
        DailyPersonalContextBuilder.build(
            personSeed = CopySeed.personSeed(birthDay, salt),
            birthEpochDay = birthDay,
            localEpochDay = day,
            phaseIndex = (day / 4) % 8,
            lunarDay = (day % 30) + 1,
            illumination = ((day * 13) % 101) / 100.0,
            daysToReturn = day % 29,
            biorhythmSnapshot = null,
            windowKey = "morning",
            perceptionModeKey = mode.name,
            voiceKey = "warm",
            calibrationStateKey = null,
            dailyArcanaIndex = if (mode == PerceptionMode.MYSTIC) (day + birthDay).mod(22) else null,
        )

    private fun simulateUserYear(
        birthDay: Int,
        salt: Long,
        mode: PerceptionMode,
        lang: AppLanguage,
        days: Int = 365,
    ): Triple<List<PushCopySelection>, List<PushCopySelection>, Int> {
        val amLog = ArrayDeque<String>()
        val pmLog = ArrayDeque<String>()
        val amPicks = ArrayList<PushCopySelection>(days)
        val pmPicks = ArrayList<PushCopySelection>(days)
        var echoes = 0
        for (d in 0 until days) {
            val day = baseDay + d
            val ctx = contextFor(birthDay, salt, day, mode)
            val astro = astroFor(d)
            val widgetId = "w_${(d + birthDay).mod(40)}"
            val widgetForm = CopySpeechForm.entries[(d + birthDay).mod(CopySpeechForm.entries.size)]
            val am = PushCopyEngine.selectDailyPush(
                CopySurface.PUSH_AM, ctx, mode, lang, astro, LinkedHashSet(amLog),
                setOfNotNull(amPicks.lastOrNull()?.form), setOf(widgetId), setOf(widgetForm),
            )
            val pm = PushCopyEngine.selectDailyPush(
                CopySurface.PUSH_PM, ctx, mode, lang, astro, LinkedHashSet(pmLog),
                setOfNotNull(pmPicks.lastOrNull()?.form), setOf(widgetId, am.bodyId), setOf(widgetForm, am.form),
            )
            if (am.bodyId == widgetId || pm.bodyId == widgetId || am.bodyId == pm.bodyId ||
                am.form == widgetForm || pm.form == widgetForm || am.form == pm.form
            ) echoes++
            amPicks += am
            pmPicks += pm
            amLog.addFirst(am.bodyId)
            if (amLog.size > 30) amLog.removeLast()
            pmLog.addFirst(pm.bodyId)
            if (pmLog.size > 30) pmLog.removeLast()
        }
        return Triple(amPicks, pmPicks, echoes)
    }

    @Test
    fun hundredPairsYearSimulationMeetsCollisionRepeatFormAndEchoTargets() {
        for (lang in AppLanguage.entries) {
            for (mode in listOf(PerceptionMode.RHYTHM, PerceptionMode.SCIENCE)) {
                var fullMatches = 0
                var totalPairsDays = 0
                var totalEchoes = 0
                for (pair in 0 until 100) {
                    val birthA = 9_000 + pair * 3
                    val birthB = birthA + 1 // 1-day-apart birthdates on every pair
                    val saltA = 100_000L + pair * 17L
                    val saltB = if (pair % 2 == 0) saltA else saltA + 9_991L
                    val (amA, pmA, echoA) = simulateUserYear(birthA, saltA, mode, lang)
                    val (amB, pmB, echoB) = simulateUserYear(birthB, saltB, mode, lang)
                    totalEchoes += echoA + echoB
                    for (d in 0 until 365) {
                        totalPairsDays++
                        if (amA[d].title == amB[d].title && amA[d].body == amB[d].body) fullMatches++
                    }
                    for (picks in listOf(amA, pmA, amB, pmB)) {
                        for (i in picks.indices) {
                            for (j in maxOf(0, i - 30) until i) {
                                assertTrue("30d repeat $mode/$lang d=$i/$j", picks[i].bodyId != picks[j].bodyId)
                            }
                            if (i > 0) assertTrue("Form repeat $mode/$lang d=$i", picks[i].form != picks[i - 1].form)
                        }
                    }
                }
                val matchRate = fullMatches.toDouble() / totalPairsDays.toDouble()
                assertTrue("Collision $mode/$lang = ${matchRate * 100}% > 0.5%", matchRate <= 0.005)
                assertEquals("Same-day echo must be 0 in $mode/$lang", 0, totalEchoes)
            }
        }
    }

    @Test
    fun poolsMeetSizeTaxonomyAndUniquenessRequirements() {
        for (lang in AppLanguage.entries) {
            val pool = PushCopyEngine.poolFor(lang)
            assertTrue("personalBodies >= 72 ($lang)", pool.personalBodies.size >= 72)
            assertTrue("personalTitles >= 36 ($lang)", pool.personalTitles.size >= 36)
            assertTrue("scienceBodies >= 36 ($lang)", pool.scienceBodies.size >= 36)
            assertTrue("eventBodies >= 36 ($lang)", pool.eventBodies.size >= 36)
            assertEquals(pool.personalBodies.size, pool.personalBodies.map { it.id }.toSet().size)
            assertEquals(pool.personalBodies.size, pool.personalBodies.map { it.text }.toSet().size)
            assertEquals(pool.personalTitles.size, pool.personalTitles.map { it.id }.toSet().size)
            assertEquals(pool.scienceBodies.size, pool.scienceBodies.map { it.id }.toSet().size)
            assertEquals(pool.eventBodies.size, pool.eventBodies.map { it.id }.toSet().size)
            assertEquals(LifeAxis.entries.toSet(), pool.personalBodies.map { it.axis }.toSet())
            assertEquals(CopySpeechForm.entries.toSet(), pool.personalBodies.map { it.form }.toSet())
            assertEquals(CopySpeechForm.entries.toSet(), pool.scienceBodies.map { it.form }.toSet())
            assertEquals(PushEventKind.entries.toSet(), pool.eventBodies.map { it.kind }.toSet())
            for (kind in PushEventKind.entries) {
                assertTrue("Event $kind needs >= 6 lines ($lang)", pool.eventBodies.count { it.kind == kind } >= 6)
            }
        }
    }

    @Test
    fun rhythmEmitsZeroArcanaAndTarotMentions() {
        val baseForbidden = listOf("таро", "tarot", "аркан", "arcana")
        for (lang in AppLanguage.entries) {
            // Exclude index 18 ("Луна" / "The Moon") since Moon is the app's subject; check all other 21 strictly.
            val arcanaNames = myMoonK10CopyFor(lang).majorArcana
                .filterIndexed { idx, _ -> idx != 18 }
                .map { it.name.lowercase().removePrefix("the ").trim() }
            val forbidden = baseForbidden + arcanaNames
            val fallback = notificationCopyFor(lang).dailyPersonalSymbolicBody.lowercase()
            for (term in forbidden) assertFalse("Fallback leaked '$term' ($lang)", term in fallback)
            val pool = PushCopyEngine.poolFor(lang)
            for (text in pool.personalTitles.map { it.text } + pool.personalBodies.map { it.text }) {
                val lower = text.lowercase()
                for (term in forbidden) {
                    val wordRe = Regex("(?<!\\p{L})${Regex.escape(term)}(?!\\p{L})")
                    assertFalse("Rhythm leaked '$term' ($lang): $text", wordRe.containsMatchIn(lower))
                }
            }
        }
    }

    @Test
    fun scienceModeIsVariedStrictlyScientificAndDropsArcana() {
        val ctx = contextFor(9_500, 42L, baseDay, PerceptionMode.SCIENCE)
        assertNull("Science DailyPersonalContext must drop dailyArcanaIndex", ctx.dailyArcanaIndex)
        for (lang in AppLanguage.entries) {
            val pool = PushCopyEngine.poolFor(lang)
            for (text in pool.scienceTitles.map { it.text } + pool.scienceBodies.map { it.text }) {
                val lower = text.lowercase()
                for (term in forbiddenScienceTerms) assertFalse("Science leaked '$term' ($lang): $text", term in lower)
            }
            val (am, _, _) = simulateUserYear(9_500, 42L, PerceptionMode.SCIENCE, lang, days = 40)
            assertTrue("Science must vary across 40 days ($lang)", am.map { it.bodyId }.toSet().size >= 31)
            for (sel in am) assertFalse("Unresolved placeholder ($lang): ${sel.body}", '{' in sel.body || '}' in sel.body)
        }
    }

    @Test
    fun eventPushesAreVariedWholeSentencesAndKeepExactTime() {
        val whenStamp = "2026-05-01, 19:22"
        val leadLabel = "in 12h"
        for (lang in AppLanguage.entries) {
            for (kind in PushEventKind.entries) {
                val bodies = (0 until 9).map { d ->
                    PushCopyEngine.selectEventPush(
                        kind, CopySeed.personSeed(9_200, 77L + d), baseDay + d,
                        PerceptionMode.RHYTHM, lang, whenStamp, leadLabel,
                    ).body
                }
                assertTrue("Event $kind ($lang) must be varied", bodies.toSet().size >= 4)
                for (body in bodies) {
                    assertTrue("Missing timestamp ($lang/$kind): $body", whenStamp in body)
                    assertFalse("Placeholder left ($lang/$kind): $body", '{' in body || '}' in body)
                    assertFalse("Legacy format leaked ($lang/$kind): $body", " · $leadLabel (" in body)
                }
            }
        }
    }

    @Test
    fun englishPoolsUseUsEnglishAndReceiverUsesSinglePerceptionSource() {
        val pool = PushCopyEngine.poolFor(AppLanguage.EN)
        val notifEn = notificationCopyFor(AppLanguage.EN)
        val allEn = pool.personalTitles.map { it.text } + pool.personalBodies.map { it.text } +
            pool.scienceTitles.map { it.text } + pool.scienceBodies.map { it.text } +
            pool.eventTitles.map { it.text } + pool.eventBodies.map { it.text } +
            listOf(notifEn.dailyPersonalPureAstroBody, notifEn.dailyPersonalSymbolicBody)
        for (text in allEn) {
            val lower = text.lowercase()
            for (word in britishSpellings) {
                assertFalse("British spelling '$word' in: $text", Regex("\\b${Regex.escape(word)}\\b").containsMatchIn(lower))
            }
        }
        val receiver = File("src/main/java/app/lunarium/notifications/LunarAlarmReceiver.kt")
        if (receiver.isFile) {
            val code = receiver.readText(Charsets.UTF_8)
            assertFalse("Receiver must not read config.pureAstronomy", "config.pureAstronomy" in code)
            assertFalse("Receiver must not read profile.pureAstronomy", "profile.pureAstronomy" in code)
            assertTrue("Receiver must read profile.perceptionMode", "profile.perceptionMode" in code)
            assertTrue("Receiver must use formatCountdownLead", "formatCountdownLead" in code)
        }
    }

    @Test
    fun countdownLeadRuDecimalsAndAntiAdviceRatioPass() {
        val ruNotif = notificationCopyFor(AppLanguage.RU)
        assertEquals("за 12 ч", ruNotif.formatLead(12, AppLanguage.RU))
        assertEquals("за сутки", ruNotif.formatLead(24, AppLanguage.RU))
        assertEquals("через 12 ч", ruNotif.formatCountdownLead(12, AppLanguage.RU))
        assertEquals("через сутки", ruNotif.formatCountdownLead(24, AppLanguage.RU))
        assertEquals("уже сейчас", ruNotif.formatCountdownLead(0, AppLanguage.RU))
        val body = ruNotif.notificationBody(
            app.lunarium.domain.astronomy.LunarReminderCategory.FULL_MOON,
            1_798_137_000_000L,
            12,
            AppLanguage.RU,
        )
        assertTrue(body.contains("через 12 ч"))
        assertFalse(body.contains("наступит за "))

        val ruAstro = PushCopyEngine.selectDailyPush(
            CopySurface.PUSH_AM, contextFor(9_500, 42L, baseDay, PerceptionMode.SCIENCE),
            PerceptionMode.SCIENCE, AppLanguage.RU, astroFor(1),
        )
        assertFalse("RU push must not use decimal dot: ${ruAstro.body}", Regex("\\d\\.\\d").containsMatchIn(ruAstro.body))

        val anti = PushCopyEngine.poolFor(AppLanguage.RU).personalBodies.filter { it.form == CopySpeechForm.ANTI_ADVICE }
        val neCount = anti.count { it.text.startsWith("Не ") }
        assertTrue("ANTI_ADVICE 'Не ' ratio $neCount/${anti.size} exceeds 45%", neCount * 100 <= anti.size * 45)
    }
}
