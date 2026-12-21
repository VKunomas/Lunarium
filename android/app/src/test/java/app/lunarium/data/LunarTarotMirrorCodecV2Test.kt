package app.lunarium.data

import app.lunarium.domain.astronomy.GuidanceVoice
import app.lunarium.domain.astronomy.LunarTarotEngine
import app.lunarium.domain.astronomy.MoonInfo
import app.lunarium.domain.astronomy.MoonPhaseName
import app.lunarium.domain.astronomy.TarotLunarWave
import app.lunarium.domain.astronomy.TarotMirrorEntry
import app.lunarium.domain.astronomy.TarotReadingStyle
import app.lunarium.domain.astronomy.TarotSpreadKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LunarTarotMirrorCodecV2Test {
    private val sampleMoon = MoonInfo(
        phase = 0.25,
        illum = 0.5,
        age = 7.4,
        nameIndex = 2,
        phaseName = MoonPhaseName.fromIndex(2),
        waxing = true,
        prevNewMillis = 1_750_000_000_000L,
        nextNewMillis = 1_752_551_400_000L,
        nextFullMillis = 1_751_275_700_000L,
    )

    @Test
    fun roundTripsUsedVariantIdsAndVoiceKey() {
        val entry = TarotMirrorEntry(
            id = "spread_v2_1",
            epochMillis = 1_750_600_000_000L,
            dayYmd = "2026-06-22",
            isDaily = false,
            spreadKind = TarotSpreadKind.SMALL_CROSS,
            cardIndices = listOf(4, 2, 1, 3),
            turnedFlags = listOf(false, true, false, false),
            lunarDay = 8,
            phaseIndex = 2,
            waxing = true,
            lunarWave = TarotLunarWave.WAXING_BUILDING,
            readingStyle = TarotReadingStyle.ARCHETYPAL,
            usedVariantIds = listOf("dc_frec_2", "tr_rise_1", "mod_open_0"),
            voiceKey = GuidanceVoice.FOCUSED.key,
        )

        val encoded = LunarTarotMirrorCodec.encode(listOf(entry))
        assertTrue(encoded.contains("\"usedVariantIds\":[\"dc_frec_2\",\"tr_rise_1\",\"mod_open_0\"]"))
        assertTrue(encoded.contains("\"voiceKey\":\"focused\""))

        val decoded = LunarTarotMirrorCodec.decode(encoded)
        assertEquals(listOf(entry), decoded)
    }

    @Test
    fun roundTripsNullVoiceKeyAndEmptyVariantIds() {
        val entry = TarotMirrorEntry(
            id = "daily_v2_null",
            epochMillis = 1_750_600_000_000L,
            dayYmd = "2026-06-22",
            isDaily = true,
            spreadKind = TarotSpreadKind.MOMENT_PULSE,
            cardIndices = listOf(0),
            turnedFlags = listOf(false),
            lunarDay = 8,
            phaseIndex = 2,
            waxing = true,
            lunarWave = TarotLunarWave.WAXING_BUILDING,
            readingStyle = TarotReadingStyle.CLASSICAL,
            usedVariantIds = emptyList(),
            voiceKey = null,
        )

        val encoded = LunarTarotMirrorCodec.encode(listOf(entry))
        assertTrue(encoded.contains("\"voiceKey\":null"))
        val decoded = LunarTarotMirrorCodec.decode(encoded)
        assertEquals(1, decoded.size)
        assertTrue(decoded[0].usedVariantIds.isEmpty())
        assertNull(decoded[0].voiceKey)
    }

    @Test
    fun legacyJsonWithoutV2FieldsDecodesToDefaults() {
        val legacyJson = """
            [{"id":"legacy-v1","epochMillis":1750000000000,"dayYmd":"2026-06-01","isDaily":false,
              "spreadKind":"point_of_clarity","cardIndices":[4,2,3],"turnedFlags":[false,false,false],
              "lunarDay":5,"phaseIndex":1,"waxing":true,"lunarWave":"waxing_building",
              "readingStyle":"archetypal","resonance":"none","note":"old"}]
        """.trimIndent()
        val decoded = LunarTarotMirrorCodec.decode(legacyJson)
        assertEquals(1, decoded.size)
        assertEquals(emptyList<String>(), decoded[0].usedVariantIds)
        assertNull(decoded[0].voiceKey)
    }

    @Test
    fun engineComputesMixedElementsForTripleAndSingleCard() {
        // 4 = Emperor (FIRE), 2 = High Priestess (WATER), 3 = Empress (EARTH)
        val mixedTriple = LunarTarotEngine.createSpreadReading(
            spreadKind = TarotSpreadKind.POINT_OF_CLARITY,
            selectedArcanaIndices = listOf(4, 2, 3),
            epochMillis = 1_750_600_000_000L,
            dayYmd = "2026-06-22",
            moonInfo = sampleMoon,
            turnedAspectEnabled = false,
            voice = GuidanceVoice.PRECISE,
            readingStyle = TarotReadingStyle.ARCHETYPAL,
        )
        assertTrue(mixedTriple.mixedElements)

        // 4 = Emperor (FIRE), 8 = Strength (FIRE), 2 = High Priestess (WATER)
        val sharedTriple = LunarTarotEngine.createSpreadReading(
            spreadKind = TarotSpreadKind.POINT_OF_CLARITY,
            selectedArcanaIndices = listOf(4, 8, 2),
            epochMillis = 1_750_600_000_000L,
            dayYmd = "2026-06-22",
            moonInfo = sampleMoon,
            turnedAspectEnabled = false,
            voice = GuidanceVoice.PRECISE,
            readingStyle = TarotReadingStyle.ARCHETYPAL,
        )
        assertFalse(sharedTriple.mixedElements)

        val single = LunarTarotEngine.createSpreadReading(
            spreadKind = TarotSpreadKind.MOMENT_PULSE,
            selectedArcanaIndices = listOf(4),
            epochMillis = 1_750_600_000_000L,
            dayYmd = "2026-06-22",
            moonInfo = sampleMoon,
            turnedAspectEnabled = false,
            voice = GuidanceVoice.PRECISE,
            readingStyle = TarotReadingStyle.ARCHETYPAL,
        )
        assertFalse(single.mixedElements)
    }

    @Test
    fun reconstructSpreadReadingPrefersSavedVoiceKeyAndFallsBackOnUnknownOrNull() {
        val reading = LunarTarotEngine.createSpreadReading(
            spreadKind = TarotSpreadKind.POINT_OF_CLARITY,
            selectedArcanaIndices = listOf(4, 2, 3),
            epochMillis = 1_750_600_000_000L,
            dayYmd = "2026-06-22",
            moonInfo = sampleMoon,
            turnedAspectEnabled = false,
            voice = GuidanceVoice.PRECISE,
            readingStyle = TarotReadingStyle.ARCHETYPAL,
        )
        val savedEntry = LunarTarotEngine.buildSpreadMirrorEntry(
            reading = reading,
            usedVariantIds = listOf("dc_frec_2"),
            voiceKey = GuidanceVoice.PRECISE.key,
        )
        assertEquals(listOf("dc_frec_2"), savedEntry.usedVariantIds)
        assertEquals("precise", savedEntry.voiceKey)

        val reconstructed = LunarTarotEngine.reconstructSpreadReading(savedEntry, voice = GuidanceVoice.WARM)
        assertEquals(GuidanceVoice.PRECISE, reconstructed.voice)
        assertTrue(reconstructed.mixedElements)

        val unknownVoiceEntry = savedEntry.copy(voiceKey = "future_unknown_voice")
        assertEquals(
            GuidanceVoice.FOCUSED,
            LunarTarotEngine.reconstructSpreadReading(unknownVoiceEntry, voice = GuidanceVoice.FOCUSED).voice,
        )

        val nullVoiceEntry = savedEntry.copy(voiceKey = null)
        assertEquals(
            GuidanceVoice.WARM,
            LunarTarotEngine.reconstructSpreadReading(nullVoiceEntry, voice = GuidanceVoice.WARM).voice,
        )
    }
}
