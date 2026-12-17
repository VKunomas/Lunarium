package app.lunarium.ui.passport

import app.lunarium.domain.astronomy.LunarCalendarMath
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.myMoonK10CopyFor
import app.lunarium.ui.i18n.stringsFor
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone
import kotlin.math.floor

class LunarPassportPrivacyTest {
    private val utc = TimeZone.getTimeZone("UTC")

    @Test
    fun captionsOmitBirthDateByDefaultInEnglishAndRussian() {
        val birthYmd = "1993-07-20"
        val noon = LunarCalendarMath.parseAndValidateBirthDate(birthYmd, isRussianFormat = false, timeZone = utc)!!
        val eval = LunarCalendarMath.evaluateBirthDate(noon, noon, utc)

        for (lang in listOf(AppLanguage.EN, AppLanguage.RU)) {
            val strings = stringsFor(lang)
            val copy = myMoonK10CopyFor(lang)
            val formatted = if (lang == AppLanguage.RU) "20-07-1993" else "20 July 1993"
            val data = LunarPassportData(
                profileName = "Elena",
                birthYmd = birthYmd,
                formattedBirthDate = formatted,
                evaluation = eval,
                includeBirthDate = false,
            )

            val lines = LunarPassportPrivacy.buildCaptionLines(data, strings, copy)
            val joined = lines.joinToString("\n")
            val expectedPhase = strings.phases[eval.moonInfo.nameIndex]
            val expectedLunarDay = floor(eval.moonInfo.age).toInt().coerceIn(0, 29) + 1

            assertFalse("Birth YMD leaked when includeBirthDate=false", joined.contains(birthYmd))
            assertFalse("Formatted birth date leaked when includeBirthDate=false", joined.contains(formatted))
            assertFalse("Born label leaked when includeBirthDate=false", joined.contains(copy.passportBornLabel))
            assertTrue("Missing phase name $expectedPhase", joined.contains(expectedPhase))
            assertTrue("Missing lunar day $expectedLunarDay", joined.contains(expectedLunarDay.toString()))
            assertTrue("Missing profile name", joined.contains("Elena"))
        }
    }

    @Test
    fun captionsIncludeFormattedBirthDateOnlyWhenExplicitlyEnabled() {
        val birthYmd = "1988-11-04"
        val noon = LunarCalendarMath.parseAndValidateBirthDate(birthYmd, isRussianFormat = false, timeZone = utc)!!
        val eval = LunarCalendarMath.evaluateBirthDate(noon, noon, utc)

        for (lang in listOf(AppLanguage.EN, AppLanguage.RU)) {
            val strings = stringsFor(lang)
            val copy = myMoonK10CopyFor(lang)
            val formatted = if (lang == AppLanguage.RU) "04-11-1988" else "4 November 1988"
            val data = LunarPassportData(
                profileName = "",
                birthYmd = birthYmd,
                formattedBirthDate = formatted,
                evaluation = eval,
                includeBirthDate = true,
            )

            val joined = LunarPassportPrivacy.buildCaptionLines(data, strings, copy).joinToString("\n")
            assertTrue("Missing formatted birth date when enabled", joined.contains(formatted))
            assertTrue("Missing born label when enabled", joined.contains(copy.passportBornLabel))
            assertFalse("Raw ISO YMD should not leak when formatted differs", joined.contains(birthYmd))
        }
    }
}
