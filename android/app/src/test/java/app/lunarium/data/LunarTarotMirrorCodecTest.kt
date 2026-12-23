package app.lunarium.data

import app.lunarium.domain.astronomy.CalibrationStateTag
import app.lunarium.domain.astronomy.TarotLunarWave
import app.lunarium.domain.astronomy.TarotMirrorEntry
import app.lunarium.domain.astronomy.TarotReadingStyle
import app.lunarium.domain.astronomy.TarotResonanceTag
import app.lunarium.domain.astronomy.TarotSpreadKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class LunarTarotMirrorCodecTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun emptyAndMalformedInputsRecoverGracefully() {
        assertTrue(LunarTarotMirrorCodec.decode("").isEmpty())
        assertTrue(LunarTarotMirrorCodec.decode("   \n\t  ").isEmpty())
        assertTrue(LunarTarotMirrorCodec.decode("[]").isEmpty())
        assertTrue(LunarTarotMirrorCodec.decode("not-json").isEmpty())
        assertTrue(LunarTarotMirrorCodec.decode("{}").isEmpty())
        assertTrue(LunarTarotMirrorCodec.decode("[{\"id\":\"x\",\"epochMillis\":\"bad\"}]").isEmpty())
        assertTrue(LunarTarotMirrorCodec.decode("[{\"id\":\"x\",\"dayYmd\":\"2026-06-20\",\"epochMillis\":nope}]").isEmpty())
        assertTrue(LunarTarotMirrorCodec.decode("[{\"id\":\"truncated\"").isEmpty())
    }

    @Test
    fun roundTripPreservesCyrillicEscapingAndAllFields() {
        val entries = listOf(
            TarotMirrorEntry(
                id = "daily_2026-06-20",
                epochMillis = 1_750_400_000_000L,
                dayYmd = "2026-06-20",
                isDaily = true,
                spreadKind = TarotSpreadKind.MOMENT_PULSE,
                cardIndices = listOf(17),
                turnedFlags = listOf(true),
                lunarDay = 14,
                phaseIndex = 4,
                waxing = false,
                lunarWave = TarotLunarWave.FULL_ILLUMINATION,
                readingStyle = TarotReadingStyle.ARCHETYPAL,
                resonance = TarotResonanceTag.RESONATED,
                note = "Сон под \"Луной\"\nСтрока 2\tслэш \\ и возврат\rок",
                calibrationState = CalibrationStateTag.STEADY,
                usedVariantIds = listOf("dc_frec_0", "tr_open_3", "cv_warm_2"),
                voiceKey = "precise",
            ),
            TarotMirrorEntry(
                id = "spread_2026-06-19_lunar_threshold_1750300000000",
                epochMillis = 1_750_300_000_000L,
                dayYmd = "2026-06-19",
                isDaily = false,
                spreadKind = TarotSpreadKind.LUNAR_THRESHOLD,
                cardIndices = listOf(0, 12, 21),
                turnedFlags = listOf(false, true, false),
                lunarDay = 13,
                phaseIndex = 3,
                waxing = true,
                lunarWave = TarotLunarWave.WAXING_BUILDING,
                readingStyle = TarotReadingStyle.CLASSICAL,
                resonance = TarotResonanceTag.DIFFERENT,
                note = "",
                calibrationState = null,
            ),
        )

        val encoded = LunarTarotMirrorCodec.encode(entries)
        assertFalse(encoded.contains('\n'))
        val decoded = LunarTarotMirrorCodec.decode(encoded)
        assertEquals(entries, decoded)
    }

    @Test
    fun decodesUnicodeEscapesAndIgnoresUnknownNestedObjects() {
        val raw = """
            [
              {
                "extra": {"nested": [1, 2, "x"]},
                "id": "ext-1",
                "epochMillis": 1750000000000,
                "dayYmd": "2026-06-10",
                "isDaily": false,
                "spreadKind": "fork_in_path",
                "cardIndices": [1, 5, 19],
                "turnedFlags": [false, true, false],
                "lunarDay": 6,
                "phaseIndex": 2,
                "waxing": true,
                "lunarWave": "waxing_building",
                "readingStyle": "classical",
                "resonance": "resonated",
                "note": "\u041B\u0443\u043D\u0430",
                "calibrationState": "energized"
              }
            ]
        """.trimIndent()
        val decoded = LunarTarotMirrorCodec.decode(raw)
        assertEquals(1, decoded.size)
        assertEquals("Луна", decoded[0].note)
        assertEquals(TarotSpreadKind.FORK_IN_PATH, decoded[0].spreadKind)
        assertEquals(CalibrationStateTag.ENERGIZED, decoded[0].calibrationState)
    }

    @Test
    fun fileStorePersistsUpTo180NewestFirstTrimsNotesAndDeletesCleanly() {
        val file = File(tempFolder.root, "lunar_tarot_mirror.json")
        assertTrue(LunarTarotMirrorStore.loadFromFile(file).isEmpty())
        assertNull(LunarTarotMirrorStore.loadTodayDailyFromFile(file, "2026-06-20"))

        for (i in 1..185) {
            val day = String.format("2026-06-%02d", ((i - 1) % 28) + 1)
            val entry = TarotMirrorEntry(
                id = if (i == 185) "daily_2026-09-01" else "entry-$i",
                epochMillis = 1_750_000_000_000L + i * 1_000L,
                dayYmd = if (i == 185) "2026-09-01" else day,
                isDaily = i == 185,
                spreadKind = if (i == 185) TarotSpreadKind.MOMENT_PULSE else TarotSpreadKind.POINT_OF_CLARITY,
                cardIndices = listOf(i % 22),
                turnedFlags = listOf(false),
                lunarDay = ((i - 1) % 29) + 1,
                phaseIndex = i % 8,
                waxing = (i % 2) == 0,
                lunarWave = TarotLunarWave.WAXING_BUILDING,
                readingStyle = TarotReadingStyle.ARCHETYPAL,
            )
            LunarTarotMirrorStore.upsertToFile(file, entry)
        }

        val loaded = LunarTarotMirrorStore.loadFromFile(file)
        assertEquals(LunarTarotMirrorStore.MAX_ENTRIES, loaded.size)
        assertEquals("daily_2026-09-01", loaded.first().id)
        assertEquals("entry-6", loaded.last().id)
        assertFalse(File(tempFolder.root, "lunar_tarot_mirror.json.tmp").exists())

        val spreadSameDay = TarotMirrorEntry(
            id = "spread_2026-09-01_1",
            epochMillis = 1_750_000_999_000L,
            dayYmd = "2026-09-01",
            isDaily = false,
            spreadKind = TarotSpreadKind.FORK_IN_PATH,
            cardIndices = listOf(1, 2, 3),
            turnedFlags = listOf(false, false, false),
            lunarDay = 10,
            phaseIndex = 2,
            waxing = true,
            lunarWave = TarotLunarWave.WAXING_BUILDING,
            readingStyle = TarotReadingStyle.ARCHETYPAL,
        )
        LunarTarotMirrorStore.upsertToFile(file, spreadSameDay)
        assertEquals("daily_2026-09-01", LunarTarotMirrorStore.loadTodayDailyFromFile(file, "2026-09-01")?.id)

        val longNote = "   " + "Я".repeat(200) + "   "
        val afterResonance = LunarTarotMirrorStore.updateResonanceInFile(
            file, "daily_2026-09-01", TarotResonanceTag.RESONATED, longNote,
        )
        val updatedDaily = afterResonance.first { it.id == "daily_2026-09-01" }
        assertEquals(TarotResonanceTag.RESONATED, updatedDaily.resonance)
        assertEquals(LunarTarotMirrorStore.MAX_NOTE_LENGTH, updatedDaily.note.length)

        val afterDelete = LunarTarotMirrorStore.deleteFromFile(file, "daily_2026-09-01")
        assertNull(LunarTarotMirrorStore.loadTodayDailyFromFile(file, "2026-09-01"))
        assertEquals(179, afterDelete.size)
    }

    @Test
    fun questionRoundTripsSanitizesAndRemainsBackwardCompatibleWhenOmitted() {
        val file = File(tempFolder.root, "question_mirror.json")
        val longQuestion = "  " + "Вопрос про \"выбор\"\n" + "а".repeat(160) + "  "
        val entry = TarotMirrorEntry(
            id = "spread_q_1", epochMillis = 1_750_500_000_000L, dayYmd = "2026-06-21",
            isDaily = false, spreadKind = TarotSpreadKind.POINT_OF_CLARITY,
            cardIndices = listOf(10, 16, 17), turnedFlags = listOf(false, true, false),
            lunarDay = 15, phaseIndex = 4, waxing = false, lunarWave = TarotLunarWave.FULL_ILLUMINATION,
            readingStyle = TarotReadingStyle.MYSTIC, question = longQuestion,
        )
        LunarTarotMirrorStore.upsertToFile(file, entry)
        val loaded = LunarTarotMirrorStore.loadFromFile(file)
        assertEquals(1, loaded.size)
        assertEquals(LunarTarotMirrorStore.MAX_QUESTION_LENGTH, loaded[0].question.length)
        assertTrue(loaded[0].question.startsWith("Вопрос про \"выбор\"\n"))
        assertEquals(TarotReadingStyle.MYSTIC, loaded[0].readingStyle)

        val encoded = LunarTarotMirrorCodec.encode(loaded)
        assertEquals(loaded, LunarTarotMirrorCodec.decode(encoded))

        val legacyJson = """
            [{"id":"legacy-1","epochMillis":1750000000000,"dayYmd":"2026-06-01","isDaily":true,
              "spreadKind":"moment_pulse","cardIndices":[2],"turnedFlags":[false],
              "lunarDay":1,"phaseIndex":0,"waxing":true,"lunarWave":"new_seeding",
              "readingStyle":"symbolism","resonance":"none","note":"old"}]
        """.trimIndent()
        val legacyDecoded = LunarTarotMirrorCodec.decode(legacyJson)
        assertEquals(1, legacyDecoded.size)
        assertEquals("", legacyDecoded[0].question)
        assertEquals(TarotReadingStyle.CLASSICAL, legacyDecoded[0].readingStyle)
        assertEquals(emptyList<String>(), legacyDecoded[0].usedVariantIds)
        assertNull(legacyDecoded[0].voiceKey)
        assertFalse(legacyDecoded[0].isPhysicalDeck)
        assertEquals("", legacyDecoded[0].outcomeNote)
        assertNull(legacyDecoded[0].outcomeEpochMillis)
        assertFalse(legacyDecoded[0].outcomeDismissed)
    }

    @Test
    fun outcomeAndPhysicalDeckFieldsRoundTripAndFileHelpersWork() {
        val file = File(tempFolder.root, "outcome_mirror.json")
        val entry = TarotMirrorEntry(
            id = "spread_phys_1",
            epochMillis = 1_750_000_000_000L,
            dayYmd = "2026-06-01",
            isDaily = false,
            spreadKind = TarotSpreadKind.SMALL_CROSS,
            cardIndices = listOf(0, 7, 14, 21),
            turnedFlags = listOf(false, true, false, true),
            lunarDay = 15,
            phaseIndex = 4,
            waxing = false,
            lunarWave = TarotLunarWave.FULL_ILLUMINATION,
            readingStyle = TarotReadingStyle.CLASSICAL,
            isPhysicalDeck = true,
            outcomeNote = "Развернулось через \"разговор\"\nспокойно",
            outcomeEpochMillis = 1_751_300_000_000L,
            outcomeDismissed = true,
        )
        assertEquals(listOf(entry), LunarTarotMirrorCodec.decode(LunarTarotMirrorCodec.encode(listOf(entry))))

        LunarTarotMirrorStore.upsertToFile(file, entry.copy(outcomeNote = "", outcomeEpochMillis = null, outcomeDismissed = false))
        val afterDismiss = LunarTarotMirrorStore.dismissOutcomeInFile(file, "spread_phys_1")
        assertTrue(afterDismiss.first().outcomeDismissed)
        assertTrue(afterDismiss.first().isPhysicalDeck)

        val longOutcome = "  " + "О".repeat(320) + "  "
        val nowTs = 1_751_500_000_000L
        val afterUpdate = LunarTarotMirrorStore.updateOutcomeInFile(file, "spread_phys_1", longOutcome, nowTs)
        assertEquals(LunarTarotMirrorStore.MAX_OUTCOME_NOTE_LENGTH, afterUpdate.first().outcomeNote.length)
        assertEquals(nowTs, afterUpdate.first().outcomeEpochMillis)
        assertFalse(afterUpdate.first().outcomeDismissed)

        val afterClear = LunarTarotMirrorStore.updateOutcomeInFile(file, "spread_phys_1", "   ", nowTs + 1000L)
        assertEquals("", afterClear.first().outcomeNote)
        assertNull(afterClear.first().outcomeEpochMillis)
        assertFalse(afterClear.first().outcomeDismissed)
    }

    @Test
    fun readingStyleFromKeyMapsLegacyAliasesMysticAndFallback() {
        assertEquals(TarotReadingStyle.ARCHETYPAL, TarotReadingStyle.fromKey("archetypal"))
        assertEquals(TarotReadingStyle.ARCHETYPAL, TarotReadingStyle.fromKey("psychology"))
        assertEquals(TarotReadingStyle.CLASSICAL, TarotReadingStyle.fromKey("classical"))
        assertEquals(TarotReadingStyle.CLASSICAL, TarotReadingStyle.fromKey("symbolism"))
        assertEquals(TarotReadingStyle.MYSTIC, TarotReadingStyle.fromKey("MYSTIC"))
        assertEquals(TarotReadingStyle.ARCHETYPAL, TarotReadingStyle.fromKey("unknown"))
        assertEquals(TarotReadingStyle.ARCHETYPAL, TarotReadingStyle.fromKey(null))
    }
}
