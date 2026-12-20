package app.lunarium.ui.components

import app.lunarium.domain.astronomy.OfflineCity
import app.lunarium.domain.astronomy.ProfileGender
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.MyMoonK10gCopy
import app.lunarium.ui.i18n.myMoonK10cCopyFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonalProfileSummaryTest {

    private val moscow = OfflineCity("moscow", 55.7558, 37.6173, "Europe/Moscow", "Москва", "Moscow")

    @Test
    fun `complete 4-field profile returns name and city without language code`() {
        assertFalse(isPersonalProfileIncomplete("  Анна  ", "1994-05-12", moscow, ProfileGender.FEMALE))
        assertEquals(
            "Анна · Москва",
            buildPersonalSectionSummary("  Анна  ", "1994-05-12", moscow, ProfileGender.FEMALE, AppLanguage.RU),
        )
        assertEquals(
            "Anna · Moscow",
            buildPersonalSectionSummary("Anna", "1994-05-12", moscow, ProfileGender.FEMALE, AppLanguage.EN),
        )
    }

    @Test
    fun `completion badge returns null at 4 of 4 and compact X of 4 otherwise`() {
        assertNull(buildPersonalCompletionBadge(4, 4, AppLanguage.RU))
        assertNull(buildPersonalCompletionBadge(4, 4, AppLanguage.EN))
        assertEquals("Заполнено 3/4", buildPersonalCompletionBadge(3, 4, AppLanguage.RU))
        assertEquals("3/4 filled", buildPersonalCompletionBadge(3, 4, AppLanguage.EN))
        assertEquals("Заполнено 0/4", buildPersonalCompletionBadge(0, 4, AppLanguage.RU))
        assertEquals("0/4 filled", buildPersonalCompletionBadge(0, 4, AppLanguage.EN))
    }

    @Test
    fun `single missing field including blank name drives incomplete flag and targeted cue`() {
        assertTrue(isPersonalProfileIncomplete("   ", "1994-05-12", moscow, ProfileGender.FEMALE))
        assertEquals(
            "Укажите имя для личных подсказок",
            buildPersonalSectionSummary(" ", "1994-05-12", moscow, ProfileGender.FEMALE, AppLanguage.RU),
        )
        assertEquals(
            "Add your name for personal cues",
            buildPersonalSectionSummary("", "1994-05-12", moscow, ProfileGender.FEMALE, AppLanguage.EN),
        )

        assertTrue(isPersonalProfileIncomplete("Анна", null, moscow, ProfileGender.FEMALE))
        assertEquals(
            "Укажите дату рождения для личных подсказок",
            buildPersonalSectionSummary("Анна", "", moscow, ProfileGender.FEMALE, AppLanguage.RU),
        )
        assertEquals(
            "Add your birth date for personal cues",
            buildPersonalSectionSummary("Anna", null, moscow, ProfileGender.FEMALE, AppLanguage.EN),
        )

        assertTrue(isPersonalProfileIncomplete("Анна", "1994-05-12", null, ProfileGender.FEMALE))
        assertEquals(
            "Укажите город для точного неба",
            buildPersonalSectionSummary("Анна", "1994-05-12", null, ProfileGender.FEMALE, AppLanguage.RU),
        )
        assertEquals(
            "Select a city for exact sky times",
            buildPersonalSectionSummary("Anna", "1994-05-12", null, ProfileGender.FEMALE, AppLanguage.EN),
        )

        assertTrue(isPersonalProfileIncomplete("Анна", "1994-05-12", moscow, ProfileGender.UNSPECIFIED))
        assertEquals(
            "Укажите пол для точного обращения",
            buildPersonalSectionSummary("Анна", "1994-05-12", moscow, ProfileGender.UNSPECIFIED, AppLanguage.RU),
        )
        assertEquals(
            "Set profile form for accurate phrasing",
            buildPersonalSectionSummary("Anna", "1994-05-12", moscow, ProfileGender.UNSPECIFIED, AppLanguage.EN),
        )
    }

    @Test
    fun `multiple missing fields follow strict priority birth date then name then city then gender`() {
        // Missing all 4 -> birth date wins
        assertEquals(
            "Укажите дату рождения для личных подсказок",
            buildPersonalSectionSummary("", null, null, ProfileGender.UNSPECIFIED, AppLanguage.RU),
        )
        assertEquals(
            "Add your birth date for personal cues",
            buildPersonalSectionSummary("", null, null, ProfileGender.UNSPECIFIED, AppLanguage.EN),
        )
        // Missing birth date + city -> birth date wins
        assertEquals(
            "Укажите дату рождения для личных подсказок",
            buildPersonalSectionSummary("Анна", null, null, ProfileGender.FEMALE, AppLanguage.RU),
        )
        // Has birth date, missing name + city + gender -> name wins
        assertEquals(
            "Укажите имя для личных подсказок",
            buildPersonalSectionSummary("", "1994-05-12", null, ProfileGender.UNSPECIFIED, AppLanguage.RU),
        )
        assertEquals(
            "Add your name for personal cues",
            buildPersonalSectionSummary("", "1994-05-12", moscow, ProfileGender.UNSPECIFIED, AppLanguage.EN),
        )
        // Has birth date + name, missing city + gender -> city wins
        assertEquals(
            "Укажите город для точного неба",
            buildPersonalSectionSummary("Анна", "1994-05-12", null, ProfileGender.UNSPECIFIED, AppLanguage.RU),
        )
        assertEquals(
            "Select a city for exact sky times",
            buildPersonalSectionSummary("Anna", "1994-05-12", null, ProfileGender.UNSPECIFIED, AppLanguage.EN),
        )
    }

    @Test
    fun `copy updates match guidance tone and verdict focus helper`() {
        assertEquals("Интонация советов", MyMoonK10gCopy.voiceSectionTitle(AppLanguage.RU))
        assertEquals("Guidance tone", MyMoonK10gCopy.voiceSectionTitle(AppLanguage.EN))
        assertTrue(myMoonK10cCopyFor(AppLanguage.RU).defaultLensHelperCaption.isNotBlank())
        assertTrue(myMoonK10cCopyFor(AppLanguage.EN).defaultLensHelperCaption.isNotBlank())
    }
}
