package app.lunarium.ui.components

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UiSizeTierPolicyTest {
    @Test
    fun canonicalTwoTierSizeTokensMatchSpec() {
        assertEquals(36.dp, LUNARIUM_CONTROL_HEIGHT)
        assertEquals(24.dp, LUNARIUM_BADGE_HEIGHT)
        assertEquals(LunariumNavTokens.CircleDiameter, LUNARIUM_CONTROL_HEIGHT)
        assertTrue(
            "Interactive control tier ($LUNARIUM_CONTROL_HEIGHT) must exceed info badge tier ($LUNARIUM_BADGE_HEIGHT)",
            LUNARIUM_CONTROL_HEIGHT > LUNARIUM_BADGE_HEIGHT,
        )
    }
}
