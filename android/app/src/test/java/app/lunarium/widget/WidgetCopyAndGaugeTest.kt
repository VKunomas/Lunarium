package app.lunarium.widget

import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.myMoonK10CopyFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetCopyAndGaugeTest {

    private val informalRuRegex = Regex(
        """(?iu)(?<![\p{L}])(ты|твой|твоя|твоё|твои|тебе|тебя|тобой|твоего|твоей|твоему|твоих|твоими|твоём|твоем|бери|берись|делай|торопи|оставь|слушай|прислушайся|проверь|отложи|лови|решайся|держи|укрепляй|начинай|записывай|собирай|сбавь|спеши|доверься|поверни|смотри|иди|будь|дай)(?![\p{L}])""",
    )
    private val bannedRuCliches = listOf(
        "свежая мысль",
        "записывайте идеи",
        "вас сегодня слышат",
        "делитесь светом",
        "ловите вдохновение",
        "лучше подвигов",
        "мир откликается",
    )

    @Test
    fun personalStateLine_allPhasesLanguagesModesAndPeakAreConciseAndDistinct() {
        for (lang in AppLanguage.entries) {
            for (phaseIndex in 0..7) {
                val rhythmNormal = WidgetStrings.personalStateLine(lang, phaseIndex, isPeak = false, isMystic = false)
                val rhythmPeak = WidgetStrings.personalStateLine(lang, phaseIndex, isPeak = true, isMystic = false)
                val mysticNormal = WidgetStrings.personalStateLine(lang, phaseIndex, isPeak = false, isMystic = true)
                val mysticPeak = WidgetStrings.personalStateLine(lang, phaseIndex, isPeak = true, isMystic = true)

                for (line in listOf(rhythmNormal, rhythmPeak, mysticNormal, mysticPeak)) {
                    assertTrue("Blank line for $lang phase=$phaseIndex", line.isNotBlank())
                    assertTrue("Line too long (${line.length} > 48) for $lang phase=$phaseIndex: $line", line.length <= 48)
                }

                assertNotEquals("Rhythm vs Mystic should differ ($lang phase=$phaseIndex)", rhythmNormal, mysticNormal)
                assertNotEquals("Rhythm Peak vs Mystic Peak should differ ($lang phase=$phaseIndex)", rhythmPeak, mysticPeak)
                assertNotEquals("Rhythm Normal vs Peak should differ ($lang phase=$phaseIndex)", rhythmNormal, rhythmPeak)
                assertNotEquals("Mystic Normal vs Peak should differ ($lang phase=$phaseIndex)", mysticNormal, mysticPeak)
            }
        }
    }

    @Test
    fun personalGaugeFill_isBoundedAndStrictlyMonotonic() {
        assertEquals(0.18f, WidgetMoonRenderer.computePersonalGaugeFill(0f), 1e-5f)
        assertEquals(1.0f, WidgetMoonRenderer.computePersonalGaugeFill(1f), 1e-5f)
        assertEquals(0.18f, WidgetMoonRenderer.computePersonalGaugeFill(-0.5f), 1e-5f)
        assertEquals(1.0f, WidgetMoonRenderer.computePersonalGaugeFill(1.5f), 1e-5f)
        assertEquals(0.18f, WidgetMoonRenderer.computePersonalGaugeFill(Float.NaN), 1e-5f)

        var prev = WidgetMoonRenderer.computePersonalGaugeFill(0f)
        for (step in 1..20) {
            val x = step / 20f
            val cur = WidgetMoonRenderer.computePersonalGaugeFill(x)
            assertTrue("Expected strictly increasing at x=$x: prev=$prev cur=$cur", cur > prev)
            assertTrue("Expected bounded in [0.18, 1.0]: cur=$cur", cur in 0.18f..1.0f)
            prev = cur
        }
    }

    @Test
    fun underlineWidthFraction_isBoundedAndStrictlyMonotonic() {
        assertEquals(0.32f, WidgetMoonRenderer.computeUnderlineWidthFraction(0f), 1e-5f)
        assertEquals(0.94f, WidgetMoonRenderer.computeUnderlineWidthFraction(1f), 1e-5f)
        assertEquals(0.32f, WidgetMoonRenderer.computeUnderlineWidthFraction(-0.5f), 1e-5f)
        assertEquals(0.94f, WidgetMoonRenderer.computeUnderlineWidthFraction(1.5f), 1e-5f)
        assertEquals(0.32f, WidgetMoonRenderer.computeUnderlineWidthFraction(Float.NaN), 1e-5f)

        var prev = WidgetMoonRenderer.computeUnderlineWidthFraction(0f)
        for (step in 1..20) {
            val x = step / 20f
            val cur = WidgetMoonRenderer.computeUnderlineWidthFraction(x)
            assertTrue("Expected strictly increasing at x=$x: prev=$prev cur=$cur", cur > prev)
            assertTrue("Expected bounded in [0.32, 0.94]: cur=$cur", cur in 0.32f..0.94f)
            prev = cur
        }
    }

    @Test
    fun personalDailyCopy_distinctAcrossUsersAndConsecutiveDaysAndConciseHeadlines() {
        val day0 = 20_442L
        val birthDates = listOf("1984-01-19", "1990-05-14", "1994-09-02", "2001-12-27")
        val everydayTiers = listOf(
            Triple(false, true, 68),
            Triple(false, true, 42),
            Triple(false, false, 58),
            Triple(false, false, 28),
        )

        for (lang in AppLanguage.entries) {
            for ((isPeak, isRising, align) in everydayTiers) {
                for (channel in PersonalBioChannel.entries) {
                    val userHeadlines = mutableSetOf<String>()
                    val userLines = mutableSetOf<String>()
                    for (ymd in birthDates) {
                        val key = WidgetStrings.birthDateKey(ymd)
                        val h = WidgetStrings.personalHeadline(lang, isPeak, isRising, align, channel, key, day0)
                        val l = WidgetStrings.personalCompanionLine(lang, isPeak, isRising, align, channel, key, day0)
                        assertTrue("Headline blank ($lang)", h.isNotBlank())
                        assertTrue("Headline too long (${h.length} > 15): $h", h.length <= 15)
                        assertTrue("Line blank ($lang)", l.isNotBlank())
                        assertTrue("Line too long (${l.length} > 52): $l", l.length <= 52)
                        userHeadlines.add(h)
                        userLines.add(l)

                        val dayHeadlines = (0L..7L).map { d ->
                            WidgetStrings.personalHeadline(lang, isPeak, isRising, align, channel, key, day0 + d)
                        }
                        val dayLines = (0L..7L).map { d ->
                            WidgetStrings.personalCompanionLine(lang, isPeak, isRising, align, channel, key, day0 + d)
                        }
                        assertEquals("8 consecutive days should yield 8 distinct headlines ($lang/$ymd/$channel/$align)", 8, dayHeadlines.toSet().size)
                        assertEquals("8 consecutive days should yield 8 distinct lines ($lang/$ymd/$channel/$align)", 8, dayLines.toSet().size)
                        for (d in 0L..15L) {
                            val hCur = WidgetStrings.personalHeadline(lang, isPeak, isRising, align, channel, key, day0 + d)
                            val hNext = WidgetStrings.personalHeadline(lang, isPeak, isRising, align, channel, key, day0 + d + 1L)
                            assertNotEquals("Adjacent day headline repeat ($lang/$ymd/$channel/$align day=$d): $hCur", hCur, hNext)
                            assertTrue("Headline too long (${hCur.length} > 15): $hCur", hCur.length <= 15)
                        }
                    }
                    assertTrue(
                        "Different birth dates should vary headline ($lang/$channel/$align): $userHeadlines",
                        userHeadlines.size >= 2,
                    )
                    assertTrue(
                        "Different birth dates should vary line ($lang/$channel/$align): $userLines",
                        userLines.size >= 2,
                    )
                }
            }
        }
    }

    @Test
    fun personalCopy_strictlyFormalVyAndZeroClichesInRussian() {
        val ruStrings = mutableListOf<String>()
        for (phase in 0..7) {
            for (isPeak in listOf(false, true)) {
                for (isMystic in listOf(false, true)) {
                    ruStrings += WidgetStrings.personalStateLine(AppLanguage.RU, phase, isPeak, isMystic)
                }
            }
        }
        val ruArcanaNames = myMoonK10CopyFor(AppLanguage.RU).majorArcana.map { it.name }
        for (day in 20_440L..20_450L) {
            for (channel in PersonalBioChannel.entries) {
                for (daysReturn in listOf(0, 1, 2, 14)) {
                    for (critical in listOf(null, channel)) {
                        for ((isPeak, isRising, align) in listOf(
                            Triple(true, true, 92),
                            Triple(false, true, 68),
                            Triple(false, true, 42),
                            Triple(false, false, 58),
                            Triple(false, false, 28),
                        )) {
                            ruStrings += WidgetStrings.personalHeadline(
                                AppLanguage.RU, isPeak, isRising, align, channel, 1234, day,
                                isMystic = false, daysToLunarReturn = daysReturn, criticalChannel = critical,
                            )
                            ruStrings += WidgetStrings.personalCompanionLine(
                                AppLanguage.RU, isPeak, isRising, align, channel, 1234, day,
                                isMystic = false, daysToLunarReturn = daysReturn, criticalChannel = critical,
                            )
                        }
                    }
                }
                for (arcana in ruArcanaNames) {
                    ruStrings += WidgetStrings.personalHeadline(
                        AppLanguage.RU, isPeak = false, isRising = true, alignmentPct = 64,
                        channel = channel, birthDateKey = 1234, localEpochDay = day,
                        isMystic = true, daysToLunarReturn = 14, criticalChannel = null, dailyArcana = arcana,
                    )
                    ruStrings += WidgetStrings.personalCompanionLine(
                        AppLanguage.RU, isPeak = false, isRising = true, alignmentPct = 64,
                        channel = channel, birthDateKey = 1234, localEpochDay = day,
                        isMystic = true, daysToLunarReturn = 14, criticalChannel = null, dailyArcana = arcana,
                    )
                }
            }
        }

        val bannedDryFragments = listOf("переход ритма", "смена:", "% к вашей луне", "противофаза цикла")
        for (text in ruStrings.distinct()) {
            assertFalse("Informal 'ты' token found in RU widget string: $text", informalRuRegex.containsMatchIn(text))
            assertFalse("Percent sign should not duplicate the gold bar in widget copy: $text", text.contains('%'))
            val lower = text.lowercase()
            for (cliche in bannedRuCliches) {
                assertFalse("Banned cliche '$cliche' found in RU widget string: $text", lower.contains(cliche))
            }
            for (dry in bannedDryFragments) {
                assertFalse("Dry fragment '$dry' found in RU widget string: $text", lower.contains(dry))
            }
        }
    }

    @Test
    fun personalCopy_rareEventsAndMysticArcanaProduceDistinctConciseOutput() {
        for (lang in AppLanguage.entries) {
            val arcanaList = myMoonK10CopyFor(lang).majorArcana.map { it.name }
            val returnTodayH = WidgetStrings.personalHeadline(lang, true, true, 98, PersonalBioChannel.MIND, 7, 20_442L, daysToLunarReturn = 0)
            val return1dH = WidgetStrings.personalHeadline(lang, false, true, 90, PersonalBioChannel.MIND, 7, 20_442L, daysToLunarReturn = 1)
            val return2dH = WidgetStrings.personalHeadline(lang, false, true, 84, PersonalBioChannel.MIND, 7, 20_442L, daysToLunarReturn = 2)
            val criticalH = WidgetStrings.personalHeadline(lang, false, false, 60, PersonalBioChannel.BODY, 7, 20_442L, daysToLunarReturn = 12, criticalChannel = PersonalBioChannel.EMOTION)
            val peakH = WidgetStrings.personalHeadline(lang, true, true, 92, PersonalBioChannel.MIND, 7, 20_442L, daysToLunarReturn = 12)
            val everydayH = WidgetStrings.personalHeadline(lang, false, true, 64, PersonalBioChannel.MIND, 7, 20_442L, daysToLunarReturn = 12)

            val eventHeadlines = listOf(returnTodayH, return1dH, return2dH, criticalH, peakH, everydayH)
            assertEquals("Rare events should have distinct headlines ($lang): $eventHeadlines", eventHeadlines.size, eventHeadlines.toSet().size)
            for (h in eventHeadlines) {
                assertTrue("Event headline too long (${h.length} > 15): $h", h.length <= 15)
            }

            // Return countdown specificity (days 1..5 mention countdown with proper RU plurals)
            for (d in 1..5) {
                val line = WidgetStrings.personalCompanionLine(
                    lang, isPeak = false, isRising = true, alignmentPct = 70, channel = PersonalBioChannel.BODY,
                    birthDateKey = 7, localEpochDay = 20_442L, daysToLunarReturn = d,
                )
                val ok = if (lang == AppLanguage.RU && d == 1) line.contains("Завтра") else line.contains("$d")
                assertTrue("Return countdown line missing day '$d' ($lang): $line", ok)
                if (lang == AppLanguage.RU && d in 2..5) {
                    assertTrue("Expected proper RU plural '${WidgetPersonalCopy.ruDaysWord(d)}' in: $line", line.contains(WidgetPersonalCopy.ruDaysWord(d)))
                }
                assertFalse("Abbreviation 'дн.' forbidden ($lang): $line", line.contains("дн."))
                assertTrue("Return countdown line too long (${line.length} > 52): $line", line.length <= 52)
            }

            // Birth-vs-today phase geometry yields distinct personal companion cues
            val conjLine = WidgetStrings.personalCompanionLine(
                lang, false, true, 66, PersonalBioChannel.MIND, 7, 20_442L, daysToLunarReturn = 14, birthPhase = 0.1, todayPhase = 0.11,
            )
            val squareLine = WidgetStrings.personalCompanionLine(
                lang, false, true, 66, PersonalBioChannel.MIND, 7, 20_442L, daysToLunarReturn = 14, birthPhase = 0.1, todayPhase = 0.35,
            )
            val trineLine = WidgetStrings.personalCompanionLine(
                lang, false, true, 66, PersonalBioChannel.MIND, 7, 20_442L, daysToLunarReturn = 14, birthPhase = 0.1, todayPhase = 0.43,
            )
            val oppLine = WidgetStrings.personalCompanionLine(
                lang, false, true, 66, PersonalBioChannel.MIND, 7, 20_442L, daysToLunarReturn = 14, birthPhase = 0.1, todayPhase = 0.60,
            )
            assertEquals("Phase geometries should yield distinct personal cues ($lang)", 4, setOf(conjLine, squareLine, trineLine, oppLine).size)

            val criticalLine = WidgetStrings.personalCompanionLine(lang, false, false, 60, PersonalBioChannel.BODY, 7, 20_442L, daysToLunarReturn = 12, criticalChannel = PersonalBioChannel.EMOTION)
            assertTrue("Critical line too long (${criticalLine.length} > 52): $criticalLine", criticalLine.length <= 52)
            assertFalse("Critical line must not duplicate percentage: $criticalLine", criticalLine.contains('%'))

            val mysticReturnH = WidgetStrings.personalHeadline(lang, true, true, 98, PersonalBioChannel.MIND, 7, 20_442L, isMystic = true, daysToLunarReturn = 0, dailyArcana = arcanaList.first())
            val mysticPeakH = WidgetStrings.personalHeadline(lang, true, true, 92, PersonalBioChannel.MIND, 7, 20_442L, isMystic = true, daysToLunarReturn = 12, dailyArcana = arcanaList.first())
            assertNotEquals("Mystic return and peak headlines should differ ($lang)", mysticReturnH, mysticPeakH)

            for (arcana in arcanaList) {
                val mysticH = WidgetStrings.personalHeadline(
                    lang, isPeak = false, isRising = true, alignmentPct = 66,
                    channel = PersonalBioChannel.MIND, birthDateKey = 7, localEpochDay = 20_442L,
                    isMystic = true, daysToLunarReturn = 12, criticalChannel = null, dailyArcana = arcana,
                )
                val rhythmH = WidgetStrings.personalHeadline(
                    lang, isPeak = false, isRising = true, alignmentPct = 66,
                    channel = PersonalBioChannel.MIND, birthDateKey = 7, localEpochDay = 20_442L,
                    isMystic = false, daysToLunarReturn = 12, criticalChannel = null,
                )
                val mysticLine = WidgetStrings.personalCompanionLine(
                    lang, isPeak = false, isRising = true, alignmentPct = 66,
                    channel = PersonalBioChannel.MIND, birthDateKey = 7, localEpochDay = 20_442L,
                    isMystic = true, daysToLunarReturn = 12, criticalChannel = null, dailyArcana = arcana,
                )
                assertNotEquals("Mystic headline should be cohesive and distinct from Rhythm headline ($lang): $mysticH", rhythmH, mysticH)
                assertTrue("Mystic headline too long (${mysticH.length} > 15): $mysticH", mysticH.length <= 15)
                assertTrue("Mystic line should include Arcana '$arcana': $mysticLine", mysticLine.contains(arcana))
                val channelTokens = if (lang == AppLanguage.RU) listOf("ума", "мысли", "разума") else listOf("mind", "wit")
                assertTrue("Mystic line should link active channel + Arcana ($lang): $mysticLine", channelTokens.any { mysticLine.lowercase().contains(it) })
                assertFalse("Mystic line must not duplicate percentage: $mysticLine", mysticLine.contains('%'))
                assertTrue("Mystic line too long (${mysticLine.length} > 52): $mysticLine", mysticLine.length <= 52)
            }
            val mysticDayHeadlines = (0L..7L).map { d ->
                WidgetStrings.personalHeadline(lang, false, true, 66, PersonalBioChannel.MIND, 7, 20_442L + d, isMystic = true, daysToLunarReturn = 12, dailyArcana = arcanaList.first())
            }
            assertEquals("Mystic should rotate 8 distinct headlines over 8 days ($lang)", 8, mysticDayHeadlines.toSet().size)
            for (d in 0L..15L) {
                val hCur = WidgetStrings.personalHeadline(lang, false, true, 66, PersonalBioChannel.MIND, 7, 20_442L + d, isMystic = true, daysToLunarReturn = 12, dailyArcana = arcanaList.first())
                val hNext = WidgetStrings.personalHeadline(lang, false, true, 66, PersonalBioChannel.MIND, 7, 20_442L + d + 1L, isMystic = true, daysToLunarReturn = 12, dailyArcana = arcanaList.first())
                assertNotEquals("Mystic adjacent day headline repeat ($lang day=$d): $hCur", hCur, hNext)
            }
        }
    }

    @Test
    fun scienceDiurnalLine_isPureAstronomyWithoutPersonalOrTarotTerms() {
        val forbidden = listOf("ваш", "ваша", "аркан", "your moon", "tarot", "arcana", "%")
        for (lang in AppLanguage.entries) {
            for (window in app.lunarium.domain.astronomy.IntradayLunarWindow.entries) {
                val line = app.lunarium.ui.i18n.MyMoonK10gCopy.windowWidgetLine(window, lang)
                assertTrue("Science diurnal line blank ($lang/$window)", line.isNotBlank())
                val lower = line.lowercase()
                for (term in forbidden) {
                    assertFalse("Non-science term '$term' in diurnal line ($lang/$window): $line", lower.contains(term))
                }
            }
        }
    }

    @Test
    fun everydayCopyPools_mixRegistersWithoutImperativeSpamOrPushyOpenings() {
        val ruImperativeStart = Regex(
            """^(направьте|выберите|займитесь|набирайте|дайте|держите|сберегите|отложите|скажите|проведите|подарите|откройтесь|говорите|заметьте|сделайте|побудьте|разберите|наметьте|набросайте|запишите|сверьте|закройте|разгрузите)\b""",
            RegexOption.IGNORE_CASE,
        )
        val enImperativeStart = Regex(
            """^(channel|pick|ease|give|keep|save|favor|let|share|spend|offer|leave|speak|notice|pause|tackle|sketch|jot|note|check|close|trim|take)\b""",
            RegexOption.IGNORE_CASE,
        )
        val ruPushyStart = Regex("""^(ваш|ваша|ваше|ваши)\b""", RegexOption.IGNORE_CASE)
        val enPushyStart = Regex("""^your\b""", RegexOption.IGNORE_CASE)

        val ruLeads = WidgetPersonalCopyPools.RU_PHASE_CONJUNCTION + WidgetPersonalCopyPools.RU_PHASE_NEAR +
            WidgetPersonalCopyPools.RU_PHASE_SQUARE + WidgetPersonalCopyPools.RU_PHASE_TRINE +
            WidgetPersonalCopyPools.RU_PHASE_OPPOSITION + WidgetPersonalCopyPools.RU_PHASE_TOWARD +
            WidgetPersonalCopyPools.RU_PHASE_AWAY
        val enLeads = WidgetPersonalCopyPools.EN_PHASE_CONJUNCTION + WidgetPersonalCopyPools.EN_PHASE_NEAR +
            WidgetPersonalCopyPools.EN_PHASE_SQUARE + WidgetPersonalCopyPools.EN_PHASE_TRINE +
            WidgetPersonalCopyPools.EN_PHASE_OPPOSITION + WidgetPersonalCopyPools.EN_PHASE_TOWARD +
            WidgetPersonalCopyPools.EN_PHASE_AWAY

        ruLeads.forEach { assertFalse("Pushy RU phase lead: $it", ruPushyStart.containsMatchIn(it)) }
        enLeads.forEach { assertFalse("Pushy EN phase lead: $it", enPushyStart.containsMatchIn(it)) }

        for (ch in 0..2) {
            for (tier in 0..3) {
                val ruPool = WidgetPersonalCopyPools.RU_BODIES[ch][tier]
                val enPool = WidgetPersonalCopyPools.EN_BODIES[ch][tier]
                assertEquals(8, ruPool.size)
                assertEquals(8, enPool.size)
                assertEquals(8, ruPool.toSet().size)
                assertEquals(8, enPool.toSet().size)

                val ruImp = ruPool.map { ruImperativeStart.containsMatchIn(it) }
                val enImp = enPool.map { enImperativeStart.containsMatchIn(it) }
                assertTrue("Too many RU imperatives in ch=$ch tier=$tier: $ruPool", ruImp.count { it } <= 2)
                assertTrue("Too many EN imperatives in ch=$ch tier=$tier: $enPool", enImp.count { it } <= 3)
                assertTrue("Expected at least one non-imperative RU line in ch=$ch tier=$tier", ruImp.any { !it })
                assertTrue("Expected at least one non-imperative EN line in ch=$ch tier=$tier", enImp.any { !it })

                for (i in ruPool.indices) {
                    assertTrue("RU cue too long (${ruPool[i].length} > 32): ${ruPool[i]}", ruPool[i].length <= 32)
                    assertTrue("EN cue too long (${enPool[i].length} > 32): ${enPool[i]}", enPool[i].length <= 32)
                    assertFalse("Pushy RU cue: ${ruPool[i]}", ruPushyStart.containsMatchIn(ruPool[i]))
                    assertFalse("Pushy EN cue: ${enPool[i]}", enPushyStart.containsMatchIn(enPool[i]))
                    if (i > 0) {
                        assertFalse("Adjacent RU imperatives in ch=$ch tier=$tier idx=$i", ruImp[i] && ruImp[i - 1])
                        assertFalse("Adjacent EN imperatives in ch=$ch tier=$tier idx=$i", enImp[i] && enImp[i - 1])
                    }
                }
            }
        }
    }

    @Test
    fun ruCopy_zeroAbbreviationsTimeOfDayLocksOrDuplicatesAndProperPlurals() {
        val ruRare = listOf(WidgetPersonalCopyPools.RU_RETURN_TODAY, WidgetPersonalCopyPools.RU_RETURN_1D, WidgetPersonalCopyPools.RU_RETURN_2D) +
            WidgetPersonalCopyPools.RU_CRITICAL_HEADLINES + WidgetPersonalCopyPools.RU_PEAK_HEADLINES
        val ruEverydayH = WidgetPersonalCopyPools.RU_HEADLINES.flatten().flatten()
        val ruMysticH = WidgetPersonalCopyPools.RU_MYSTIC_HEADLINES.flatten()
        val ruBodies = WidgetPersonalCopyPools.RU_BODIES.flatten().flatten()
        val ruLeads = WidgetPersonalCopyPools.RU_PHASE_CONJUNCTION + WidgetPersonalCopyPools.RU_PHASE_NEAR +
            WidgetPersonalCopyPools.RU_PHASE_SQUARE + WidgetPersonalCopyPools.RU_PHASE_TRINE +
            WidgetPersonalCopyPools.RU_PHASE_OPPOSITION + WidgetPersonalCopyPools.RU_PHASE_TOWARD +
            WidgetPersonalCopyPools.RU_PHASE_AWAY
        assertEquals("RU everyday + rare headlines must be globally unique", (ruEverydayH + ruRare).size, (ruEverydayH + ruRare).toSet().size)
        val timeWordRegex = Regex("""(?iu)(?<![\p{L}])(утро|утром|утренн\p{L}*|вечер|вечером|вечерн\p{L}*|сон|сна|сну|сном)(?![\p{L}])""")
        for (text in ruRare + ruEverydayH + ruMysticH + ruBodies + ruLeads) {
            assertFalse("No period abbreviation allowed in RU copy: $text", text.contains('.'))
            assertFalse("No 'дн.' abbreviation allowed in RU copy: $text", text.contains("дн."))
            assertFalse("Time-of-day word forbidden in RU widget copy: $text", timeWordRegex.containsMatchIn(text))
        }
        (ruRare + ruEverydayH + ruMysticH).forEach { assertTrue("RU headline > 15 chars: $it", it.length <= 15) }
        ruBodies.forEach { assertTrue("RU cue + 'До возврата 5 дней — ' exceeds 52 chars: $it", "До возврата 5 дней — $it".length <= 52) }
        assertEquals(listOf("1 день", "2 дня", "3 дня", "4 дня", "5 дней"), (1..5).map { WidgetPersonalCopy.ruDaysWord(it) })
        for (d in 1..5) {
            val mystic = WidgetStrings.personalCompanionLine(
                AppLanguage.RU, false, true, 66, PersonalBioChannel.BODY, 7, 20_442L,
                isMystic = true, daysToLunarReturn = d, dailyArcana = "Маг",
            )
            assertTrue("Mystic tail missing proper RU plural for d=$d: $mystic", mystic.contains(WidgetPersonalCopy.ruDaysWord(d)))
        }
    }

    @Test
    fun skyFacts_noPersonalOrCannedFillerCopy() {
        val canned = AppLanguage.entries.flatMap { l -> (0..7).flatMap { p -> listOf(false, true).flatMap { m -> listOf(false, true).map { k -> WidgetStrings.personalStateLine(l, p, k, m) } } } }.toSet()
        for (l in AppLanguage.entries) for (d in 0..15) for (f in listOf(true, false)) with(WidgetSkyFacts.compose(l, "x", "x", 12.3, 87, SkySyzygy(f, d))) {
            for (t in listOf(dayLine, syzygyCompact, syzygyFull)) assertTrue(t, t !in canned && !informalRuRegex.containsMatchIn(t) && !t.lowercase().let { "ваш" in it || "your" in it })
        }
    }
}
