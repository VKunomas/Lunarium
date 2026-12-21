package app.lunarium.ui.passport

import app.lunarium.domain.astronomy.CalibrationStateTag
import app.lunarium.domain.astronomy.GuidanceVoice
import app.lunarium.domain.astronomy.LunarTarotEngine
import app.lunarium.domain.astronomy.MoonInfo
import app.lunarium.domain.astronomy.MoonPhaseName
import app.lunarium.domain.astronomy.TarotReadingStyle
import app.lunarium.domain.astronomy.TarotSpreadKind
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunarTarotCopy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LunarTarotCardExporterTest {
    @Test
    fun formatExportFooterMatchesLocale() {
        assertEquals("ЛУНАРИУМ · ЗАЛ ТАРО", LunarTarotCardExporter.formatExportFooter(AppLanguage.RU))
        assertEquals("LUNARIUM · TAROT SANCTUARY", LunarTarotCardExporter.formatExportFooter(AppLanguage.EN))
    }

    @Test
    fun formatExportLunarDayMatchesLocale() {
        assertEquals("1-й лунный день", LunarTarotCardExporter.formatExportLunarDay(1, AppLanguage.RU))
        assertEquals("15-й лунный день", LunarTarotCardExporter.formatExportLunarDay(15, AppLanguage.RU))
        assertEquals("Lunar day 1", LunarTarotCardExporter.formatExportLunarDay(1, AppLanguage.EN))
        assertEquals("Lunar day 29", LunarTarotCardExporter.formatExportLunarDay(29, AppLanguage.EN))
    }

    @Test
    fun wrapAndClampLinesKeepsShortTextSingleLineWithoutEllipsis() {
        val lines = LunarTarotCardExporter.wrapAndClampLines(
            text = "Полнолуние · Пик света · 15-й лунный день",
            maxWidth = 60f,
            maxLines = 3,
        )
        assertEquals(listOf("Полнолуние · Пик света · 15-й лунный день"), lines)
    }

    @Test
    fun wrapAndClampLinesWrapsAndClampsLongRussianSubtitleToThreeLines() {
        val longSubtitle = "Расклад «Лунный порог» под сегодняшней полной Луной в фазе наибольшей ясности и высокой резонансной чувствительности с акцентом на выбор"
        val maxWidth = 38f
        val lines = LunarTarotCardExporter.wrapAndClampLines(
            text = longSubtitle,
            maxWidth = maxWidth,
            maxLines = 3,
        )
        assertEquals(3, lines.size)
        assertTrue(lines.all { it.length <= maxWidth.toInt() })
        assertTrue(lines.last().endsWith("…"))
    }

    @Test
    fun wrapAndClampLinesClampsLongSynthesisAboveFooterBudget() {
        val lineHeight = 38f
        val synthTopY = 1000f
        val maxLinesAboveFooter = ((LunarTarotCardExporter.MAX_CONTENT_BOTTOM_Y - synthTopY) / lineHeight).toInt()
        assertTrue(LunarTarotCardExporter.MAX_CONTENT_BOTTOM_Y < LunarTarotCardExporter.FOOTER_Y)

        val longSynthesis = List(18) { "глубокий внутренний резонанс карты и лунной волны" }.joinToString(" ")
        val maxWidth = 48f
        val lines = LunarTarotCardExporter.wrapAndClampLines(
            text = longSynthesis,
            maxWidth = maxWidth,
            maxLines = maxLinesAboveFooter,
        )
        assertEquals(maxLinesAboveFooter, lines.size)
        assertTrue(lines.all { it.length <= maxWidth.toInt() })
        assertTrue(lines.last().endsWith("…"))
        assertTrue(synthTopY + lines.size * lineHeight <= LunarTarotCardExporter.MAX_CONTENT_BOTTOM_Y)
    }

    @Test
    fun wrapAndClampLinesHandlesSingleOverlongTokenAndEmptyInput() {
        val tokenLines = LunarTarotCardExporter.wrapAndClampLines("Абвгдеёжзийклмнопрстуфхцчшщ", maxWidth = 10f, maxLines = 1)
        assertEquals(1, tokenLines.size)
        assertTrue(tokenLines[0].length <= 10)
        assertTrue(tokenLines[0].endsWith("…"))

        assertEquals(emptyList<String>(), LunarTarotCardExporter.wrapAndClampLines("   ", maxWidth = 20f, maxLines = 2))
        assertEquals(emptyList<String>(), LunarTarotCardExporter.wrapAndClampLines("текст", maxWidth = 20f, maxLines = 0))
    }

    @Test
    fun computeCrossExportSlotsFitsInnerBorderWithoutOverlapAndLeavesSynthesisRoom() {
        for (contentTopY in listOf(294f, 322f)) {
            val layout = computeCrossExportSlots(contentTopY)
            assertEquals(4, layout.slots.size)
            for (slot in layout.slots) {
                assertTrue("left ${slot.left} outside border", slot.left >= 58f)
                assertTrue("right ${slot.right} outside border", slot.right <= 1022f)
                assertEquals(144f, slot.width, 0.01f)
                assertEquals(216f, slot.height, 0.01f)
                assertEquals(2f / 3f, slot.width / slot.height, 0.001f)
            }
            assertEquals(540f, layout.slots[0].centerX, 0.01f)
            assertEquals(contentTopY + 6f, layout.slots[0].top, 0.01f)
            assertEquals(236f, layout.slots[1].centerX, 0.01f)
            assertEquals(844f, layout.slots[2].centerX, 0.01f)
            assertEquals(540f, layout.slots[3].centerX, 0.01f)
            assertEquals(layout.slots[0].top + 302f, layout.slots[3].top, 0.01f)
            for (i in layout.slots.indices) {
                for (j in i + 1 until layout.slots.size) {
                    val a = layout.slots[i]; val b = layout.slots[j]
                    val separated = a.right <= b.left || b.right <= a.left || a.bottom <= b.top || b.bottom <= a.top
                    assertTrue("slots $i and $j overlap at contentTopY=$contentTopY", separated)
                }
            }
            val synthesisRoom = LunarTarotCardExporter.MAX_CONTENT_BOTTOM_Y - layout.synthesisTopY
            assertTrue("synthesis room $synthesisRoom < 300f at contentTopY=$contentTopY", synthesisRoom >= 300f)
        }
    }

    @Test
    fun fitsSynthesisBoxTrueForCompactTextsAcrossAllKindsLangsLongQuestionTurnedAndCalibrated() {
        val fullMoon = MoonInfo(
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
        // Approximate Roboto / Sans-Serif 30px glyph advance widths (average ~15.5px; wide Cyrillic/caps wider)
        val measure30px: (String) -> Float = { s ->
            var w = 0f
            for (ch in s) {
                w += when {
                    ch == ' ' -> 8.5f
                    ch in "iljtI1.,:;!'|()·-" -> 9.5f
                    ch in "MWЖШЩЮЫФДmжшщюыфд" -> 21f
                    ch == '—' -> 26f
                    ch.isUpperCase() -> 18f
                    else -> 15.2f
                }
            }
            w
        }
        val questionRu120 = "Как мне спокойно и честно договориться о новых границах в работе, чтобы не потерять силы и сохранить ясный фокус сейчас?"
        val questionEn120 = "How can I calmly and clearly renegotiate my boundaries at work this month without draining energy or losing clear focus?"
        assertEquals(120, questionRu120.length)
        assertEquals(120, questionEn120.length)

        val worstCardsByKind = mapOf(
            TarotSpreadKind.MOMENT_PULSE to listOf(10),
            TarotSpreadKind.FORK_IN_PATH to listOf(10, 14, 15),
            TarotSpreadKind.DIALOGUE_BOUNDARIES to listOf(10, 2, 14),
            TarotSpreadKind.POINT_OF_CLARITY to listOf(10, 2, 11),
            TarotSpreadKind.LUNAR_THRESHOLD to listOf(10, 2, 11),
            TarotSpreadKind.SMALL_CROSS to listOf(10, 2, 14, 15),
        )
        val calibration = app.lunarium.domain.astronomy.LunarCalibrationSnapshot(
            id = "cal-export",
            epochMillis = 1_751_000_000_000L,
            dayYmd = "2026-12-21",
            lunarDay = 15,
            phaseIndex = 4,
            window = app.lunarium.domain.astronomy.IntradayLunarWindow.MORNING_VECTOR,
            stateTag = CalibrationStateTag.CONFLICT,
            aimTag = app.lunarium.domain.astronomy.CalibrationAimTag.DECIDE,
            bodyEnergy = 45,
            emotionalGrounding = 40,
        )

        val failures = mutableListOf<String>()
        for (kind in TarotSpreadKind.entries) {
            for (lang in AppLanguage.entries) {
                val question = if (lang == AppLanguage.RU) questionRu120 else questionEn120
                val base = LunarTarotEngine.createSpreadReading(
                    spreadKind = kind,
                    selectedArcanaIndices = worstCardsByKind.getValue(kind),
                    epochMillis = 1_751_000_000_000L,
                    dayYmd = "2026-12-21",
                    moonInfo = fullMoon,
                    turnedAspectEnabled = true,
                    voice = GuidanceVoice.WARM,
                    readingStyle = TarotReadingStyle.ARCHETYPAL,
                    activeCalibration = calibration,
                    seedSalt = 3L,
                    question = question,
                )
                val allTurned = base.copy(
                    cards = base.cards.map { it.copy(isTurned = true) },
                    turnedCount = base.cards.size,
                )
                val directed = LunarTarotCopy.spreadSynthesisDirected(
                    allTurned, lang, personSeed = 12345L, localEpochDay = 20_800,
                )
                val compact = if (kind == TarotSpreadKind.SMALL_CROSS) {
                    LunarTarotCopy.compactCrossExportText(allTurned, lang, directed.usedVariantIds, question)
                } else {
                    LunarTarotCopy.compactSpreadExportText(allTurned, lang, directed.usedVariantIds, question)
                }
                if (compact.length > 420) {
                    failures += "$kind/$lang length=${compact.length} > 420: $compact"
                }
                if (!LunarTarotCardExporter.fitsSynthesisBox(compact, measure30px)) {
                    val lines = LunarTarotCardExporter.wrapAndClampLines(
                        compact,
                        LunarTarotCardExporter.SYNTHESIS_MAX_WIDTH_PX,
                        LunarTarotCardExporter.SYNTHESIS_MAX_LINES + 2,
                        measure30px,
                    )
                    failures += "$kind/$lang overflowed ${lines.size} lines (len=${compact.length}): ${lines.joinToString(" | ")}"
                }
            }
        }
        assertTrue("Compact export failed synthesis box check:\n${failures.joinToString("\n")}", failures.isEmpty())
    }
}
