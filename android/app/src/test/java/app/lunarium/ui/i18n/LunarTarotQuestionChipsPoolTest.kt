package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.CalibrationStateTag
import app.lunarium.domain.astronomy.MyMoonBiorhythmMath
import app.lunarium.domain.astronomy.TarotLunarWave
import app.lunarium.domain.astronomy.TarotSpreadKind
import app.lunarium.domain.copy.CopyDay
import app.lunarium.domain.copy.CopySeed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LunarTarotQuestionChipsPoolTest {
    private fun allEntriesRu(): List<TarotQuestionChipItem> = buildList {
        LunarTarotQuestionChipPoolsRu.calibration.values.forEach { addAll(it) }
        LunarTarotQuestionChipPoolsRu.bioLow.values.forEach { addAll(it) }
        LunarTarotQuestionChipPoolsRu.bioHigh.values.forEach { addAll(it) }
        LunarTarotQuestionChipPoolsRu.lunarWave.values.forEach { addAll(it) }
        LunarTarotQuestionChipPoolsRu.spread.values.forEach { addAll(it) }
    }

    private fun allEntriesEn(): List<TarotQuestionChipItem> = buildList {
        LunarTarotQuestionChipPoolsEn.calibration.values.forEach { addAll(it) }
        LunarTarotQuestionChipPoolsEn.bioLow.values.forEach { addAll(it) }
        LunarTarotQuestionChipPoolsEn.bioHigh.values.forEach { addAll(it) }
        LunarTarotQuestionChipPoolsEn.lunarWave.values.forEach { addAll(it) }
        LunarTarotQuestionChipPoolsEn.spread.values.forEach { addAll(it) }
    }

    @Test
    fun poolCountsKeysParityLengthAndForkAlignmentMatchSpec() {
        val ru = allEntriesRu()
        val en = allEntriesEn()

        assertEquals(7, LunarTarotQuestionChipPoolsRu.calibration.size)
        assertEquals(7, LunarTarotQuestionChipPoolsEn.calibration.size)
        CalibrationStateTag.entries.forEach { tag ->
            assertEquals(15, LunarTarotQuestionChipPoolsRu.calibration[tag]?.size)
            assertEquals(15, LunarTarotQuestionChipPoolsEn.calibration[tag]?.size)
        }
        listOf("phys", "emo", "intel").forEach { axis ->
            assertEquals(15, LunarTarotQuestionChipPoolsRu.bioLow[axis]?.size)
            assertEquals(15, LunarTarotQuestionChipPoolsEn.bioLow[axis]?.size)
            assertEquals(15, LunarTarotQuestionChipPoolsRu.bioHigh[axis]?.size)
            assertEquals(15, LunarTarotQuestionChipPoolsEn.bioHigh[axis]?.size)
        }
        TarotLunarWave.entries.forEach { wave ->
            assertEquals(15, LunarTarotQuestionChipPoolsRu.lunarWave[wave]?.size)
            assertEquals(15, LunarTarotQuestionChipPoolsEn.lunarWave[wave]?.size)
        }
        TarotSpreadKind.entries.forEach { spread ->
            assertEquals(15, LunarTarotQuestionChipPoolsRu.spread[spread]?.size)
            assertEquals(15, LunarTarotQuestionChipPoolsEn.spread[spread]?.size)
        }

        assertEquals(345, ru.size)
        assertEquals(345, en.size)
        assertEquals(ru.map { it.key }.toSet(), en.map { it.key }.toSet())
        assertEquals(345, ru.map { it.key }.distinct().size)
        assertEquals(345, ru.map { it.text }.distinct().size)
        assertEquals(345, en.map { it.text }.distinct().size)

        val badPunct = listOf("..", ".,", ",.", "?.", "!.", ";;", "::", ". (")
        for (item in ru + en) {
            assertTrue("Blank/missing ? for ${item.key}: ${item.text}", item.text.isNotBlank() && item.text.endsWith("?"))
            assertTrue("Too long (${item.text.length} > 44) for ${item.key}: ${item.text}", item.text.length <= 44)
            assertTrue("Double punctuation in ${item.key}: ${item.text}", badPunct.none { item.text.contains(it) })
        }

        // Fork alignment: spr_fork_0 = price of both paths; spr_fork_2 = gain/loss of option A.
        val ruFork = LunarTarotQuestionChipPoolsRu.spread.getValue(TarotSpreadKind.FORK_IN_PATH).associateBy { it.key }
        val enFork = LunarTarotQuestionChipPoolsEn.spread.getValue(TarotSpreadKind.FORK_IN_PATH).associateBy { it.key }
        val ru0 = ruFork.getValue("spr_fork_0").text.lowercase()
        val en0 = enFork.getValue("spr_fork_0").text.lowercase()
        assertTrue("RU spr_fork_0 should ask price of both paths: $ru0", ru0.contains("цен") && (ru0.contains("путей") || ru0.contains("обоих") || ru0.contains("каждого")))
        assertTrue("EN spr_fork_0 should ask cost of both paths: $en0", (en0.contains("cost") || en0.contains("price")) && (en0.contains("each") || en0.contains("both")))

        val ru2 = ruFork.getValue("spr_fork_2").text.lowercase()
        val en2 = enFork.getValue("spr_fork_2").text.lowercase()
        assertTrue("RU spr_fork_2 should ask gain/loss on option A: $ru2", ru2.contains("получ") && ru2.contains("потер") && ru2.contains("а"))
        assertTrue("EN spr_fork_2 should ask gain/loss on option A: $en2", en2.contains("gain") && en2.contains("lose") && (en2.contains("option a") || en2.contains("path a")))
    }

    @Test
    fun allPoolsContainZeroBannedClichesContractionsOrGenderStereotypes() {
        val bannedRu = listOf(
            "энергии вселенной", "ресурсное состояние", "поток изобилия", "вибрации", "карма",
            "вселенная подсказывает", "трансформация пространства", "синергия", "прислушайтесь к себе",
            "подсвечивает", "точка опоры", "точку опоры", "для трекинга", "приглашает к",
            "приглашая", "бережно", "бережный", "скрытое трение", "фокус внимания",
            "женск", "мужск", "чутьё", "чутье", "материнск", "настоящий мужчина", "я устал", "я устала",
            "я сделал", "я сделала", "слабый пол", "затык", "засор в трубе", "залп по стене",
        )
        val bannedEn = listOf(
            "universe energy", "cosmic energy", "vibrations", "karma", "abundance flow",
            "synergy", "listen to yourself", "universe tells", "space transformation",
            "high vibe", "aligned with the universe", "gentle reminder", "sacred space",
            "hidden friction", "focus of attention", "resource state", "anchor point",
            "highlights", "invites you to", "feminine", "masculine", "real man",
            "emotional woman", "lady", "guys", "girls", "bro",
            "over-index", "line item", "half-open tabs", "small tails", "bottleneck",
        )
        val ukSpelling = Regex("\\b(armour|judgement|favour|colour|neighbour|behaviour|honour|centre|grey)\\b", RegexOption.IGNORE_CASE)
        val contraction = Regex("\\b(i'm|don't|can't|won't|it's|isn't|aren't|doesn't|didn't|you're|we're|they're|that's|what's)\\b", RegexOption.IGNORE_CASE)

        val ruLower = allEntriesRu().joinToString("\n") { it.text }.lowercase()
        val enAll = allEntriesEn().joinToString("\n") { it.text }
        val enLower = enAll.lowercase()
        val ruHits = bannedRu.filter { ruLower.contains(it) }
        val enHits = bannedEn.filter { enLower.contains(it) }
        assertTrue("RU banned terms found: $ruHits", ruHits.isEmpty())
        assertTrue("EN banned terms found: $enHits", enHits.isEmpty())
        assertTrue("UK spelling found in EN chips: ${ukSpelling.find(enAll)?.value}", ukSpelling.find(enAll) == null)
        assertTrue("Contraction found in EN chips: ${contraction.find(enAll)?.value}", contraction.find(enAll) == null)
    }

    @Test
    fun thirtyDayCycleAntiRepeatCovers15LiveAnd14SpreadChipsWithoutRepeats() {
        val personSeed = CopySeed.personSeed(CopyDay.civilEpochDay("1993-02-18"), 0L)
        val baseDay = CopyDay.civilEpochDay("2026-04-01")!!

        for (lang in AppLanguage.entries) {
            val lastSeen = LinkedHashMap<String, Int>()
            var prevLive: String? = null
            var prevSpread: Set<String> = emptySet()
            val liveFirst15 = mutableSetOf<String>()
            val spreadFirst7 = mutableSetOf<String>()

            for (offset in 0 until 30) {
                val day = baseDay + offset
                val activeRecent = lastSeen.filterValues { day - it < 30 }.keys.toSet()
                val items = spreadQuestionChipsWithKeys(
                    spread = TarotSpreadKind.SMALL_CROSS,
                    lunarWave = TarotLunarWave.WAXING_BUILDING,
                    physicalPct = 55,
                    emotionalPct = 55,
                    intellectualPct = 55,
                    calibrationState = "stuck",
                    lang = lang,
                    personSeed = personSeed,
                    localEpochDay = day,
                    recentChipKeys = activeRecent,
                    lastSeenDay = lastSeen,
                )
                assertEquals(3, items.size)
                assertEquals(3, items.map { it.key }.distinct().size)
                assertEquals(3, items.map { it.text }.distinct().size)

                val liveKey = items[0].key
                val spreadKeys = setOf(items[1].key, items[2].key)
                if (prevLive != null) assertNotEquals("Live chip repeated back-to-back on day $offset ($lang)", prevLive, liveKey)
                assertTrue(
                    "Spread chips overlapped back-to-back on day $offset ($lang): $prevSpread vs $spreadKeys",
                    spreadKeys.intersect(prevSpread).isEmpty(),
                )
                if (offset < 15) liveFirst15 += liveKey
                if (offset < 7) spreadFirst7 += spreadKeys

                items.forEach { lastSeen[it.key] = day }
                prevLive = liveKey
                prevSpread = spreadKeys
            }
            assertEquals("Expected 15 distinct live chips in first 15 days ($lang)", 15, liveFirst15.size)
            assertEquals("Expected 14 distinct spread chips in first 7 days ($lang)", 14, spreadFirst7.size)
        }
    }

    @Test
    fun coupleDivergenceCoversAdjacentBirthDaysNullWithSaltAndNullVsEpoch() {
        val baseDay = CopyDay.civilEpochDay("2026-05-01")!!
        val birthBase = CopyDay.civilEpochDay("1990-06-15")!!
        val pairs = listOf(
            "gap_1d" to (CopySeed.personSeed(birthBase, 0L) to CopySeed.personSeed(birthBase + 1, 0L)),
            "gap_2d" to (CopySeed.personSeed(birthBase, 0L) to CopySeed.personSeed(birthBase + 2, 0L)),
            "null_vs_null_salts" to (CopySeed.personSeed(null, 101L) to CopySeed.personSeed(null, 202L)),
            "null_vs_1970_01_01" to (CopySeed.personSeed(null, 101L) to CopySeed.personSeed(0, 0L)),
        )
        for (lang in AppLanguage.entries) {
            for ((label, seeds) in pairs) {
                var differentDays = 0
                for (d in 0 until 100) {
                    val a = spreadQuestionChipsWithKeys(
                        TarotSpreadKind.SMALL_CROSS, TarotLunarWave.FULL_ILLUMINATION,
                        0, 0, 0, null, lang, seeds.first, baseDay + d,
                    ).map { it.key }
                    val b = spreadQuestionChipsWithKeys(
                        TarotSpreadKind.SMALL_CROSS, TarotLunarWave.FULL_ILLUMINATION,
                        0, 0, 0, null, lang, seeds.second, baseDay + d,
                    ).map { it.key }
                    if (a != b) differentDays++
                }
                assertTrue("Low chip divergence for $label ($lang): $differentDays/100", differentDays >= 95)
            }
        }
    }

    @Test
    fun bucketPrioritySelectsCalibrationThenLowBioThenHighBioThenWave() {
        val personSeed = CopySeed.personSeed(CopyDay.civilEpochDay("1991-04-12"), 0L)
        val day = CopyDay.civilEpochDay("2026-03-15")!!
        for (lang in AppLanguage.entries) {
            val calItem = spreadQuestionChipsWithKeys(TarotSpreadKind.POINT_OF_CLARITY, TarotLunarWave.NEW_SEEDING, -90, 80, 0, "stuck", lang, personSeed, day)[0]
            val lowItem = spreadQuestionChipsWithKeys(TarotSpreadKind.POINT_OF_CLARITY, TarotLunarWave.NEW_SEEDING, -90, 80, 0, null, lang, personSeed, day)[0]
            val hiItem = spreadQuestionChipsWithKeys(TarotSpreadKind.POINT_OF_CLARITY, TarotLunarWave.NEW_SEEDING, 0, 90, 0, null, lang, personSeed, day)[0]
            val waveItem = spreadQuestionChipsWithKeys(TarotSpreadKind.POINT_OF_CLARITY, TarotLunarWave.NEW_SEEDING, 0, 0, 0, null, lang, personSeed, day)[0]
            assertTrue(calItem.key.startsWith("cal_stuck_"))
            assertTrue(lowItem.key.startsWith("bio_lo_phys_"))
            assertTrue(hiItem.key.startsWith("bio_hi_emo_"))
            assertTrue(waveItem.key.startsWith("wave_new_"))
        }
    }

    @Test
    fun signedScaleBoundariesMatchSpec() {
        val personSeed = CopySeed.personSeed(CopyDay.civilEpochDay("1991-04-12"), 0L)
        val day = CopyDay.civilEpochDay("2026-03-15")!!
        val cases = listOf(
            Triple(-85, 0, 0) to "bio_lo_phys_",
            Triple(-84, 84, 0) to "wave_new_",
            Triple(0, 85, 0) to "bio_hi_emo_",
            Triple(-100, 90, 0) to "bio_lo_phys_",
            Triple(-85, 95, 0) to "bio_hi_emo_",
            Triple(-100, 100, 0) to "bio_lo_phys_",
            Triple(0, 0, 0) to "wave_new_",
            Triple(100, 100, 100) to "bio_hi_",
        )
        for ((vals, expectedPrefix) in cases) {
            val key = spreadQuestionChipsWithKeys(
                TarotSpreadKind.POINT_OF_CLARITY,
                TarotLunarWave.NEW_SEEDING,
                vals.first,
                vals.second,
                vals.third,
                null,
                AppLanguage.RU,
                personSeed,
                day,
            )[0].key
            assertTrue("Expected prefix $expectedPrefix for $vals, got $key", key.startsWith(expectedPrefix))
        }
    }

    @Test
    fun realYearBiorhythmMathTriggersEveryPoolOverTenPercent() {
        val birthDay = CopyDay.civilEpochDay("1992-07-04")!!
        val startDay = CopyDay.civilEpochDay("2026-01-01")!!
        val personSeed = CopySeed.personSeed(birthDay, 0L)
        val msPerDay = 86_400_000L
        val birthNoonMs = birthDay * msPerDay + msPerDay / 2L
        val totalDays = 365
        var lowDays = 0
        var highDays = 0
        var waveDays = 0

        for (offset in 0 until totalDays) {
            val day = startDay + offset
            val snap = MyMoonBiorhythmMath.compute(birthNoonMs, day * msPerDay + msPerDay / 2L, curveDays = 0)
            val key = spreadQuestionChipsWithKeys(
                TarotSpreadKind.SMALL_CROSS,
                TarotLunarWave.entries[offset % TarotLunarWave.entries.size],
                snap.physicalPercent,
                snap.emotionalPercent,
                snap.intellectualPercent,
                null,
                AppLanguage.RU,
                personSeed,
                day,
            )[0].key
            when {
                key.startsWith("bio_lo_") -> lowDays++
                key.startsWith("bio_hi_") -> highDays++
                key.startsWith("wave_") -> waveDays++
                else -> error("Unexpected live chip key: $key")
            }
        }
        val minRequired = totalDays / 10
        val counts = "low=$lowDays/$totalDays high=$highDays/$totalDays wave=$waveDays/$totalDays"
        assertTrue("bioLow <= 10% ($counts)", lowDays > minRequired)
        assertTrue("bioHigh <= 10% ($counts)", highDays > minRequired)
        assertTrue("lunarWave <= 10% ($counts)", waveDays > minRequired)
    }
}
