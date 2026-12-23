package app.lunarium.widget

import app.lunarium.domain.astronomy.BiorhythmClassicAnalyzer
import app.lunarium.domain.astronomy.IntradayLunarWindow
import app.lunarium.domain.copy.CopySeed
import app.lunarium.domain.copy.CopySpeechForm
import app.lunarium.domain.copy.TaggedCopyLine
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.MyMoonK10gCopy
import app.lunarium.ui.i18n.myMoonK10CopyFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetCopyAndGaugeTest {

    private val informalRuRegex = Regex(
        """(?iu)(?<![\p{L}])(ты|твой|твоя|твоё|твои|тебе|тебя|тобой|твоего|твоей|твоему|твоих|твоими|твоём|твоем|бери|берись|делай|торопи|оставь|слушай|прислушайся|проверь|отложи|лови|решайся|держи|укрепляй|начинай|записывай|собирай|сбавь|спеши|доверься|поверни|смотри|иди|будь|дай)(?![\p{L}])""",
    )
    private val britishRegex = Regex(
        """(?i)\b(colour|favour|centre|grey|honour|behaviour|realise|organise|analyse|travelling|labelled|cancelled|towards|defence|neighbour|programme|catalogue|cosy|calibre|fulfil|enrol|skilful)\b""",
    )
    private val timeWordRuRegex = Regex(
        """(?iu)(?<![\p{L}])(утро|утром|утренн\p{L}*|вечер|вечером|вечерн\p{L}*|сон|сна|сну|сном)(?![\p{L}])""",
    )
    private val bannedRuCliches = listOf(
        "убаюкать спешку", "звёзды подмигивают", "свежая мысль", "записывайте идеи",
        "вас сегодня слышат", "делитесь светом", "ловите вдохновение", "лучше подвигов", "мир откликается",
    )

    @Test
    fun personalStateLine_allPhasesLanguagesModesAndPeakAreConciseAndDistinct() {
        for (lang in AppLanguage.entries) {
            for (phaseIndex in 0..7) {
                val r = WidgetStrings.personalStateLine(lang, phaseIndex, isPeak = false, isMystic = false)
                val rp = WidgetStrings.personalStateLine(lang, phaseIndex, isPeak = true, isMystic = false)
                val m = WidgetStrings.personalStateLine(lang, phaseIndex, isPeak = false, isMystic = true)
                val mp = WidgetStrings.personalStateLine(lang, phaseIndex, isPeak = true, isMystic = true)
                for (line in listOf(r, rp, m, mp)) {
                    assertTrue("Blank line", line.isNotBlank())
                    assertTrue("Line > 48 chars: $line", line.length <= 48)
                }
                assertNotEquals(r, m)
                assertNotEquals(rp, mp)
                assertNotEquals(r, rp)
                assertNotEquals(m, mp)
            }
        }
    }

    @Test
    fun personalGaugeAndUnderline_areBoundedAndStrictlyMonotonic() {
        assertEquals(0.18f, WidgetMoonRenderer.computePersonalGaugeFill(0f), 1e-5f)
        assertEquals(1.0f, WidgetMoonRenderer.computePersonalGaugeFill(1f), 1e-5f)
        assertEquals(0.18f, WidgetMoonRenderer.computePersonalGaugeFill(Float.NaN), 1e-5f)
        assertEquals(0.32f, WidgetMoonRenderer.computeUnderlineWidthFraction(0f), 1e-5f)
        assertEquals(0.94f, WidgetMoonRenderer.computeUnderlineWidthFraction(1f), 1e-5f)
        assertEquals(0.32f, WidgetMoonRenderer.computeUnderlineWidthFraction(Float.NaN), 1e-5f)

        var prevG = WidgetMoonRenderer.computePersonalGaugeFill(0f)
        var prevU = WidgetMoonRenderer.computeUnderlineWidthFraction(0f)
        for (step in 1..20) {
            val x = step / 20f
            val curG = WidgetMoonRenderer.computePersonalGaugeFill(x)
            val curU = WidgetMoonRenderer.computeUnderlineWidthFraction(x)
            assertTrue(curG > prevG && curG in 0.18f..1.0f)
            assertTrue(curU > prevU && curU in 0.32f..0.94f)
            prevG = curG
            prevU = curU
        }
    }

    @Test
    fun poolSizes_uniqueness_and_charLimits_meetPassportTargets() {
        for (lang in AppLanguage.entries) {
            val b = WidgetPersonalCopyPools.forLang(lang)
            assertTrue("${lang} headlines < 48", b.headlines.size >= 48)
            assertTrue("${lang} compactBodies < 72", b.compactBodies.size >= 72)
            assertTrue("${lang} scienceCompact < 36", b.scienceCompact.size >= 36)
            assertTrue("${lang} return0 < 12", b.return0Bodies.size >= 12)
            assertTrue("${lang} return1 < 12", b.return1Bodies.size >= 12)
            assertTrue("${lang} return2 < 12", b.return2Bodies.size >= 12)
            assertTrue("${lang} critical < 12", b.criticalBodies.size >= 12)
            assertTrue("${lang} peak < 12", b.peakBodies.size >= 12)

            val allLists: List<List<TaggedCopyLine>> = listOf(
                b.headlines, b.mysticHeadlines, b.returnHeadlines, b.criticalHeadlines, b.peakHeadlines,
                b.compactBodies, b.expandedBodies, b.return0Bodies, b.return1Bodies, b.return2Bodies,
                b.criticalBodies, b.peakBodies, b.scienceHeadlines, b.scienceCompact, b.scienceExpanded,
            )
            val ids = allLists.flatten().map { it.id }
            assertEquals("Duplicate IDs in $lang", ids.size, ids.toSet().size)
            for (id in ids) assertFalse("Bad codec char in ID $id", id.any { it == ':' || it == ',' || it == '=' || it.isWhitespace() })

            val allHeadlines = b.headlines + b.mysticHeadlines + b.returnHeadlines + b.criticalHeadlines + b.peakHeadlines + b.scienceHeadlines
            allHeadlines.forEach { assertTrue("HL > 15 (${it.text.length}): ${it.text}", it.text.length <= 15) }
            val allCompact = b.compactBodies + b.return0Bodies + b.return1Bodies + b.return2Bodies + b.criticalBodies + b.peakBodies + b.scienceCompact
            allCompact.forEach { assertTrue("Compact > 36 (${it.text.length}): ${it.text}", it.text.length <= 36) }
            val allExpanded = b.expandedBodies + b.scienceExpanded
            allExpanded.forEach { assertTrue("Expanded > 110 (${it.text.length}): ${it.text}", it.text.length <= 110) }

            // All 6 speech forms covered in everyday pools
            assertEquals(6, b.headlines.map { it.form }.toSet().size)
            assertEquals(6, b.compactBodies.map { it.form }.toSet().size)
            assertEquals(6, b.expandedBodies.map { it.form }.toSet().size)
        }
    }

    @Test
    fun simulation_100PairsBy365Days_zeroSelfRepeat_zeroConsecutiveForm_lowCoupleCollision() {
        val baseDay = 20_442
        val days = 365
        val pairs = 100
        for (lang in AppLanguage.entries) {
            var totalPairDays = 0
            var fullCardMatches = 0
            for (p in 0 until pairs) {
                val birthA = 6_000 + p * 73
                val birthB = birthA + 1 // worst-case 1-day-apart birthdates!
                val seedA = CopySeed.personSeed(birthA, 1001L + p * 2L)
                val seedB = CopySeed.personSeed(birthB, 1001L + p * 2L) // even same salt diverges? test same salt below
                val seedB1 = if (p % 2 == 0) CopySeed.personSeed(birthB, 1001L + p * 2L) else seedB
                val hlLogA = ArrayDeque<Pair<Int, String>>()
                val bdLogA = ArrayDeque<Pair<Int, String>>()
                var prevHlFormA: CopySpeechForm? = null
                var prevBdFormA: CopySpeechForm? = null

                for (d in 0 until days) {
                    val day = baseDay + d
                    while (hlLogA.isNotEmpty() && day - hlLogA.first().first >= 30) hlLogA.removeFirst()
                    while (bdLogA.isNotEmpty() && day - bdLogA.first().first >= 30) bdLogA.removeFirst()
                    val stateA = WidgetCopyState(
                        recentHeadlineIds = hlLogA.map { it.second }.toSet(),
                        recentBodyIds = bdLogA.map { it.second }.toSet(),
                        avoidHeadlineForms = prevHlFormA?.let { setOf(it) } ?: emptySet(),
                        avoidBodyForms = prevBdFormA?.let { setOf(it) } ?: emptySet(),
                    )
                    val sigA = WidgetPersonalSignal(
                        isPeak = false, isRising = d % 2 == 0, alignmentPct = 55, channel = PersonalBioChannel.BODY,
                        birthDateKey = birthA, localEpochDay = day.toLong(), personSeed = seedA,
                    )
                    val sigB = sigA.copy(birthDateKey = birthB, personSeed = seedB1)
                    val cardA = WidgetPersonalCopy.pickCard(lang, sigA, stateA, expanded = false)
                    val cardB = WidgetPersonalCopy.pickCard(lang, sigB, WidgetCopyState(), expanded = false)
                    val expA = WidgetPersonalCopy.pickCard(lang, sigA, stateA, expanded = true)

                    assertFalse("30d HL repeat ($lang p=$p d=$d): ${cardA.headlineId}", hlLogA.any { it.second == cardA.headlineId })
                    assertFalse("30d BD repeat ($lang p=$p d=$d): ${cardA.bodyId}", bdLogA.any { it.second == cardA.bodyId })
                    assertNotEquals("Consecutive HL form ($lang p=$p d=$d)", prevHlFormA, cardA.headlineForm)
                    assertNotEquals("Consecutive BD form ($lang p=$p d=$d)", prevBdFormA, cardA.bodyForm)
                    assertTrue("HL > 15: ${cardA.headline}", cardA.headline.length <= 15)
                    assertTrue("Narrow BD > 36: ${cardA.body}", cardA.body.length <= 36)
                    assertTrue("Wide BD > 46: ${cardA.body}", cardA.body.length <= 46)
                    assertTrue("Expanded BD > 110: ${expA.body}", expA.body.length <= 110)

                    hlLogA.addLast(day to cardA.headlineId)
                    bdLogA.addLast(day to cardA.bodyId)
                    prevHlFormA = cardA.headlineForm
                    prevBdFormA = cardA.bodyForm
                    totalPairDays++
                    if (cardA.headline == cardB.headline && cardA.body == cardB.body) fullCardMatches++
                }
            }
            val pct = fullCardMatches * 100.0 / totalPairDays
            assertTrue("Couple full-card match $pct% > 0.5% ($lang)", pct <= 0.5)
        }
    }

    @Test
    fun modeBoundaries_rhythmNoArcana_sciencePure_mysticBadgeSeparate_noBritishOrInformal() {
        for (lang in AppLanguage.entries) {
            val b = WidgetPersonalCopyPools.forLang(lang)
            val arcanaNames = myMoonK10CopyFor(lang).majorArcana.map { it.name.lowercase() }
            val arcanaRegex = arcanaNames.map { Regex("""(?iu)(?<![\p{L}])""" + Regex.escape(it) + """(?![\p{L}])""") }

            val rhythmLines = (b.headlines + b.returnHeadlines + b.criticalHeadlines + b.peakHeadlines +
                b.compactBodies + b.expandedBodies + b.return0Bodies + b.return1Bodies + b.return2Bodies +
                b.criticalBodies + b.peakBodies).map { it.text } +
                (0..7).flatMap { p -> listOf(false, true).map { k -> WidgetStrings.personalStateLine(lang, p, k, false) } }

            for (text in rhythmLines) {
                assertFalse("Percent sign in Rhythm copy ($lang): $text", text.contains('%'))
                assertFalse("Abbreviation 'дн.' ($lang): $text", text.contains("дн."))
                for (rx in arcanaRegex) {
                    assertFalse("Arcana leak in Rhythm ($lang): $text", rx.containsMatchIn(text))
                }
                if (lang == AppLanguage.RU) {
                    assertFalse("Informal 'ты' in RU: $text", informalRuRegex.containsMatchIn(text))
                    assertFalse("Time word in RU: $text", timeWordRuRegex.containsMatchIn(text))
                    val low = text.lowercase()
                    bannedRuCliches.forEach { assertFalse("Cliche '$it': $text", low.contains(it)) }
                } else {
                    assertFalse("British spelling in EN: $text", britishRegex.containsMatchIn(text))
                }
            }

            // Science mode strictly astronomical (no biorhythm/mystic/personal advice)
            val forbiddenScience = if (lang == AppLanguage.RU) {
                listOf("ваш", "настрой", "аркан", "таро", "ритм тела", "биоритм", "спокойно", "подскажет", "подарит")
            } else {
                listOf("your", "mood", "tarot", "arcana", "biorhythm", "destiny", "calm down", "breathe", "guidance")
            }
            for (item in b.scienceHeadlines + b.scienceCompact + b.scienceExpanded) {
                val low = item.text.lowercase()
                for (term in forbiddenScience) assertFalse("Non-science '$term' in: ${item.text}", low.contains(term))
                if (lang == AppLanguage.EN) assertFalse("British spelling in Science EN: ${item.text}", britishRegex.containsMatchIn(item.text))
            }

            // Mystic mode: Arcana ONLY in badge, NEVER glued into body sentence
            val sampleArcana = myMoonK10CopyFor(lang).majorArcana.first().name
            val mCard = WidgetPersonalCopy.pickCard(
                lang,
                WidgetPersonalSignal(false, true, 66, PersonalBioChannel.MIND, 7, 20_442L, isMystic = true, dailyArcana = sampleArcana),
            )
            assertEquals(sampleArcana, mCard.arcanaBadge)
            assertFalse("Arcana glued into body: ${mCard.body}", mCard.body.contains("—") && mCard.body.contains(sampleArcana))
            val rCard = WidgetPersonalCopy.pickCard(
                lang,
                WidgetPersonalSignal(false, true, 66, PersonalBioChannel.MIND, 7, 20_442L, isMystic = false, dailyArcana = sampleArcana),
            )
            assertNull("Rhythm mode must not emit arcanaBadge", rCard.arcanaBadge)
        }
    }

    @Test
    fun unifiedCriticalRule_matchesBiorhythmClassicAnalyzer() {
        assertTrue(BiorhythmClassicAnalyzer.isCriticalPoint(0.2f, 0.08f, -0.05f))
        assertFalse("0.12f without sign change must NOT be critical", BiorhythmClassicAnalyzer.isCriticalPoint(0.25f, 0.12f, 0.05f))
        assertTrue("Sign change crossing closer to zero IS critical", BiorhythmClassicAnalyzer.isCriticalPoint(0.11f, -0.09f, -0.25f))
    }

    @Test
    fun scienceDiurnalLine_and_skyFacts_remainPureAndFormal() {
        val forbidden = listOf("ваш", "ваша", "аркан", "your moon", "tarot", "arcana", "%")
        for (lang in AppLanguage.entries) {
            for (window in IntradayLunarWindow.entries) {
                val line = MyMoonK10gCopy.windowWidgetLine(window, lang)
                assertTrue(line.isNotBlank())
                forbidden.forEach { assertFalse(line.lowercase().contains(it)) }
            }
        }
        val canned = AppLanguage.entries.flatMap { l -> (0..7).flatMap { p -> listOf(false, true).flatMap { m -> listOf(false, true).map { k -> WidgetStrings.personalStateLine(l, p, k, m) } } } }.toSet()
        for (l in AppLanguage.entries) for (d in 0..15) for (f in listOf(true, false)) {
            with(WidgetSkyFacts.compose(l, "x", "x", 12.3, 87, SkySyzygy(f, d))) {
                for (t in listOf(dayLine, syzygyCompact, syzygyFull)) {
                    assertTrue(t, t !in canned && !informalRuRegex.containsMatchIn(t) && !t.lowercase().let { "ваш" in it || "your" in it })
                }
            }
        }
    }
}
