package app.lunarium.data

import app.lunarium.domain.astronomy.BiorhythmClassicAnalyzer
import app.lunarium.domain.astronomy.BiorhythmSnapshot
import app.lunarium.domain.copy.CopyExposureLog
import app.lunarium.domain.copy.CopyLearningCodec
import app.lunarium.domain.copy.CopyLearningProfile
import app.lunarium.domain.copy.CopySpeechForm
import app.lunarium.domain.copy.CopySurface
import app.lunarium.domain.copy.CycleTrigger
import app.lunarium.domain.copy.DailyPersonalContextBuilder
import app.lunarium.domain.copy.EnergyPolarity
import app.lunarium.domain.copy.ExposureRecord
import app.lunarium.domain.copy.FeedbackAccuracy
import app.lunarium.domain.copy.LifeAxis
import app.lunarium.domain.copy.ToneRegister
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CopyCoreStoreAndJournalTest {
    private val codec = CopySurfaceStateCodec

    // ---- CopySurfaceStateCodec ------------------------------------------------------------------

    @Test fun lastFormsRoundTripAndAvoidPreviousDayOnly() {
        var entries = codec.recordLastForm(emptyList(), CopySurface.WIDGET, CopySpeechForm.QUESTION, 100)
        assertEquals(emptySet<CopySpeechForm>(), codec.avoidForms(entries, CopySurface.WIDGET, 100))
        entries = codec.recordLastForm(entries, CopySurface.WIDGET, CopySpeechForm.CONTRAST, 101)
        entries = codec.recordLastForm(entries, CopySurface.WIDGET, CopySpeechForm.CONTRAST, 101)
        assertEquals(setOf(CopySpeechForm.QUESTION), codec.avoidForms(entries, CopySurface.WIDGET, 101))
        assertEquals(setOf(CopySpeechForm.CONTRAST), codec.avoidForms(entries, CopySurface.WIDGET, 102))
        assertEquals(emptySet<CopySpeechForm>(), codec.avoidForms(entries, CopySurface.PUSH_AM, 101))
        assertEquals(entries, codec.decodeLastForms(codec.encodeLastForms(entries)))
    }

    @Test fun lastFormsStayBoundedAndSkipGarbage() {
        var entries = emptyList<LastFormEntry>()
        for (day in 1..60) entries = codec.recordLastForm(entries, CopySurface.VERDICT, CopySpeechForm.OBSERVATION, day)
        assertTrue(entries.size <= 2)
        assertEquals(1, codec.decodeLastForms("bogus,widget:5:NOPE,widget:5:QUESTION,widget:x:QUESTION").size)
        assertTrue(codec.decodeLastForms(null).isEmpty())
    }

    @Test fun tagWindowDedupesSurfaceDayAndExpiresAfter14Days() {
        var tags = codec.recordTag(emptyList(), 100, CopySurface.WIDGET, CopySpeechForm.QUESTION, LifeAxis.WORK_FOCUS)
        tags = codec.recordTag(tags, 100, CopySurface.WIDGET, CopySpeechForm.CONTRAST, LifeAxis.BODY_RHYTHM)
        tags = codec.recordTag(tags, 100, CopySurface.PUSH_AM, CopySpeechForm.CONTRAST, null)
        val counts = codec.tagCounts(tags, 100)
        assertEquals(2, counts.total)
        assertEquals(2, counts.forms[CopySpeechForm.CONTRAST])
        assertNull(counts.forms[CopySpeechForm.QUESTION])
        assertEquals(1, counts.axes[LifeAxis.BODY_RHYTHM])
        assertEquals(2, codec.tagCounts(tags, 113).total)
        assertEquals(0, codec.tagCounts(tags, 114).total)
        assertEquals(tags, codec.decodeTags(codec.encodeTags(tags)))
    }

    @Test fun tagWindowIsByteCapped() {
        var tags = emptyList<TagEntry>()
        val surfaces = CopySurface.entries
        for (day in 1..14) for (surface in surfaces) {
            tags = codec.recordTag(tags, day, surface, CopySpeechForm.CONCRETE_IMAGE, LifeAxis.BOUNDARIES_SILENCE)
        }
        assertTrue(codec.encodeTags(tags).toByteArray().size <= CopySurfaceStateCodec.MAX_BYTES)
        assertTrue(codec.tagCounts(tags, 14).total in 1..tags.size)
    }

    @Test fun todayShownEnablesCrossSurfaceEchoChecks() {
        var shown = emptyList<ShownCopyMeta>()
        shown = codec.recordShown(shown, ShownCopyMeta(7, CopySurface.WIDGET, "w1", CopySpeechForm.QUESTION, LifeAxis.WORK_FOCUS, ToneRegister.WARM))
        shown = codec.recordShown(shown, ShownCopyMeta(7, CopySurface.PUSH_AM, "p1", CopySpeechForm.CONTRAST, null, null))
        assertEquals(setOf("w1", "p1"), codec.usedIds(shown, 7, null))
        assertEquals(setOf("p1"), codec.usedIds(shown, 7, CopySurface.WIDGET))
        assertEquals(setOf(CopySpeechForm.QUESTION), codec.usedForms(shown, 7, CopySurface.PUSH_AM))
        assertEquals(LifeAxis.WORK_FOCUS, codec.metaFor(shown, 7, CopySurface.WIDGET)?.axis)
        assertTrue(codec.usedIds(shown, 8, null).isEmpty())
        shown = codec.recordShown(shown, ShownCopyMeta(8, CopySurface.WIDGET, "w2", CopySpeechForm.OBSERVATION, null, ToneRegister.PRECISE))
        assertEquals(1, shown.size)
        assertEquals(shown, codec.decodeShown(codec.encodeShown(shown)))
    }

    @Test fun primaryShownFollowsPriorityAndSkipsMissing() {
        val shown = listOf(
            ShownCopyMeta(7, CopySurface.WIDGET, "w", CopySpeechForm.QUESTION, LifeAxis.WORK_FOCUS, ToneRegister.WARM),
            ShownCopyMeta(7, CopySurface.VERDICT, "v", CopySpeechForm.CONTRAST, LifeAxis.ORDER_CLOSURE, ToneRegister.FOCUSED),
        )
        assertEquals("v", codec.primaryShown(shown, 7, CopySurfaceStateCodec.VERDICT_PRIORITY)?.variantId)
        assertEquals("w", codec.primaryShown(shown, 7, CopySurfaceStateCodec.EVENING_PRIORITY)?.variantId)
        assertNull(codec.primaryShown(shown, 8, CopySurfaceStateCodec.EVENING_PRIORITY))
        assertEquals("a_b_c_d", codec.safeToken("a:b,c=d"))
    }

    @Test fun exposureAndLearningStayWithinByteBudgets() {
        var log = emptyList<ExposureRecord>()
        for (day in 1..40) for (i in 0 until 12) log = CopyExposureLog.record(log, "widget", listOf("variant_long_id_${day}_$i"), day)
        val encoded = CopyExposureLog.encode(log)
        assertTrue(encoded.toByteArray().size <= 4096)
        assertTrue(CopyExposureLog.recentIds(log, "widget", 40).isNotEmpty())
        assertTrue(CopyExposureLog.recentIds(log, "widget", 100).isEmpty())
        val profile = CopyLearningProfile.EMPTY.recordEveningEcho(
            5, FeedbackAccuracy.SPOT_ON, null, LifeAxis.WORK_FOCUS, CopySpeechForm.QUESTION, ToneRegister.WARM, setOf(CycleTrigger.PHYSICAL),
        )
        val raw = CopyLearningCodec.encode(profile)
        assertTrue(raw.toByteArray().size < CopyLearningCodec.MAX_BYTES)
        assertEquals(profile, CopyLearningCodec.decode(raw))
    }

    @Test fun verdictAlternateIsPerDay() {
        assertTrue(codec.hasUsedAlternate(12, 12))
        assertFalse(codec.hasUsedAlternate(11, 12))
        assertFalse(codec.hasUsedAlternate(CopySurfaceStateCodec.NEVER, 12))
    }

    // ---- LunarJournalCodec structured echo ------------------------------------------------------

    private fun entry(id: String = "e1", note: String = "n", accuracy: String? = null, detail: String? = null) =
        LunarJournalEntry(id, "2025-03-10", 5_000L, 2, 50, 10, JournalMood.CALM, note, 20L, accuracy, detail)

    @Test fun journalEchoRoundTripsAndLegacyDecodesNull() {
        val rated = entry(accuracy = "PARTIAL", detail = "TONE")
        assertEquals(listOf(rated), LunarJournalCodec.decode(LunarJournalCodec.encode(listOf(rated))))
        val legacy = """[{"id":"old","ymd":"2025-01-01","epochMillis":1,"phaseNameIndex":0,"illumPercent":1,"lunarDay":1,"mood":"CALM","note":"x","updatedAtMillis":1}]"""
        val decoded = LunarJournalCodec.decode(legacy).single()
        assertNull(decoded.echoAccuracy)
        assertNull(decoded.echoDetail)
        assertFalse(LunarJournalCodec.encode(listOf(entry())).contains("echo"))
        val bogus = legacy.replace("\"note\"", "\"echoAccuracy\":\"MAYBE\",\"echoDetail\":\"TONE\",\"note\"")
        assertNull(LunarJournalCodec.decode(bogus).single().echoAccuracy)
    }

    @Test fun editingNotePreservesStructuredEcho() {
        val file = File.createTempFile("journal", ".json").apply { deleteOnExit() }
        LunarJournalStore.upsertToFile(file, entry(accuracy = "SPOT_ON", detail = "TOPIC"))
        val edited = LunarJournalStore.upsertToFile(file, entry(note = "edited")).single()
        assertEquals("edited", edited.note)
        assertEquals("SPOT_ON", edited.echoAccuracy)
        assertEquals("TOPIC", edited.echoDetail)
        val rerated = LunarJournalStore.upsertToFile(file, entry(note = "again", accuracy = "DIFFERENT")).single()
        assertEquals("DIFFERENT", rerated.echoAccuracy)
        assertNull(rerated.echoDetail)
        val other = entry(id = "other", note = "z")
        assertEquals(other, other.preserveEchoFields(entry(accuracy = "PARTIAL")))
        file.delete()
    }

    // ---- BiorhythmClassicAnalyzer.isCriticalPoint + DailyPersonalContextBuilder -----------------

    @Test fun criticalPointIsPublicAndShared() {
        assertEquals(0.085f, BiorhythmClassicAnalyzer.CRITICAL_NEAR_ZERO)
        assertTrue(BiorhythmClassicAnalyzer.isCriticalPoint(null, 0.085f, null))
        assertFalse(BiorhythmClassicAnalyzer.isCriticalPoint(null, 0.0851f, null))
        assertTrue(BiorhythmClassicAnalyzer.isCriticalPoint(-0.3f, 0.1f, 0.4f))
        assertFalse(BiorhythmClassicAnalyzer.isCriticalPoint(0.2f, 0.5f, 0.8f))
    }

    private fun snapshot(p: List<Float>, pct: Int, e: List<Float> = listOf(0.3f, 0.5f, 0.7f), epct: Int = 50) = BiorhythmSnapshot(
        daysLived = 9000, physical = p[1], emotional = e[1], intellectual = 0.6f,
        physicalPercent = pct, emotionalPercent = epct, intellectualPercent = 60, averagePercent = 50,
        physicalCurve = p, emotionalCurve = e, intellectualCurve = listOf(0.5f, 0.6f, 0.7f),
    )

    private fun build(snapshot: BiorhythmSnapshot?, mode: String = "MYSTIC", arcana: Int? = 16) =
        DailyPersonalContextBuilder.build(
            personSeed = 1L, birthEpochDay = 7000, localEpochDay = 20000, phaseIndex = 2, lunarDay = 9,
            illumination = 0.5, daysToReturn = 12, biorhythmSnapshot = snapshot, windowKey = "morning",
            perceptionModeKey = mode, voiceKey = "warm", calibrationStateKey = null, dailyArcanaIndex = arcana,
        )

    @Test fun builderEnforcesScienceModeAndCrisisArcana() {
        assertNull(build(null, mode = "SCIENCE").dailyArcanaIndex)
        assertFalse(build(null, mode = "SCIENCE").dailyArcanaIsCrisis)
        for (a in listOf(13, 15, 16)) assertTrue(build(null, arcana = a).dailyArcanaIsCrisis)
        assertFalse(build(null, arcana = 17).dailyArcanaIsCrisis)
        assertEquals(16, build(null).dailyArcanaIndex)
        assertNull(build(null, arcana = null).dailyArcanaIndex)
    }

    @Test fun builderWithoutBiorhythmFallsBackToSkyPhase() {
        val ctx = build(null)
        assertEquals(CycleTrigger.SKY_PHASE, ctx.dominantTrigger)
        assertEquals(EnergyPolarity.STEADY, ctx.polarity)
        assertTrue(ctx.criticalChannels.isEmpty())
        assertEquals(0, ctx.physicalPct)
    }

    @Test fun builderUsesAnalyzerForCriticalsAndPolarity() {
        val critical = build(snapshot(listOf(-0.4f, 0.0f, 0.4f), 0))
        assertEquals(setOf(CycleTrigger.PHYSICAL), critical.criticalChannels)
        assertEquals(CycleTrigger.PHYSICAL, critical.dominantTrigger)
        assertTrue(critical.physicalRising)
        assertEquals(EnergyPolarity.STEADY, critical.polarity)
        val rising = build(snapshot(listOf(0.5f, 0.7f, 0.9f), 70, epct = 60))
        assertTrue(rising.criticalChannels.isEmpty())
        assertEquals(CycleTrigger.PHYSICAL, rising.dominantTrigger)
        assertEquals(EnergyPolarity.RISE, rising.polarity)
        val low = build(snapshot(listOf(-0.7f, -0.8f, -0.9f), -80, e = listOf(-0.5f, -0.6f, -0.7f), epct = -60))
        assertEquals(EnergyPolarity.RESTORE, low.polarity)
        assertFalse(low.physicalRising)
    }
}
