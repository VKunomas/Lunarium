package app.lunarium.ui.i18n

import app.lunarium.domain.astronomy.LunarFeaturesCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LunariumExploreCopyTest {
    @Test
    fun allFortyEightFeaturesHaveNonBlankRuAndEnCopy() {
        assertEquals(22, LunarFeaturesCatalog.FEATURES.size)
        assertTrue(LunarFeaturesCatalog.ALL.size >= 45)
        assertEquals(48, LunarFeaturesCatalog.ALL.size)
        assertEquals(48, LunarFeaturesCatalog.ALL.map { it.id }.toSet().size)
        for (lang in AppLanguage.entries) {
            val copy = exploreCopyFor(lang)
            assertEquals(if (lang == AppLanguage.RU) "Телескоп" else "Telescope", copy.mapTitle)
            assertEquals(if (lang == AppLanguage.RU) "км" else "km", copy.kmUnit)
            assertTrue(copy.visibleToday.isNotBlank())
            assertTrue(copy.danceTitle.isNotBlank())
            assertTrue(copy.danceExplainer.isNotBlank())
            assertTrue(copy.newMoonEmpty.isNotBlank())
            for (feature in LunarFeaturesCatalog.ALL) {
                assertNotNull("byId missing for ${feature.id}", LunarFeaturesCatalog.byId(feature.id))
                val fc = copy.features[feature.id]
                assertTrue("Missing feature copy for ${feature.id} in $lang", fc != null)
                assertTrue("Blank name for ${feature.id} in $lang", fc!!.name.isNotBlank())
                assertTrue("Blank hint for ${feature.id} in $lang", fc.hint.isNotBlank())
            }
        }
    }
}
