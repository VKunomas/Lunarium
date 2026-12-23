package app.lunarium.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.lunarium.domain.astronomy.MoonCalculator
import app.lunarium.ui.components.LunariumSecretsOverlayState
import app.lunarium.ui.components.LunariumSecretsTriggerCard
import app.lunarium.ui.components.MoonWorldFlipCard
import app.lunarium.ui.components.MoonWorldMythCard
import app.lunarium.ui.components.MoonWorldTelescopeBridgeCard
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.i18n.MoonFactsRepository
import app.lunarium.ui.sky.excludeFromSkyTaps
import app.lunarium.ui.sky.isSystemReducedMotion
import app.lunarium.ui.theme.LunariumColors

@Composable
fun MoonWorldPlaceholderTab(
    strings: LunariumStrings,
    @Suppress("UNUSED_PARAMETER") pureAstronomy: Boolean = false,
    modifier: Modifier = Modifier,
    onSecretsOverlayChange: (Boolean) -> Unit = {},
    onOpenTelescopeFeature: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val reducedMotion = remember(context) { isSystemReducedMotion(context) }
    val facts = remember(context, strings.lang) {
        MoonFactsRepository.loadFacts(context, strings.lang, strings.facts)
    }
    val nowMillis = remember { System.currentTimeMillis() }
    val phaseIndex = remember(nowMillis / 60_000L) {
        MoonCalculator.info(nowMillis).nameIndex
    }

    val isSecretsBlocking = LunariumSecretsOverlayState.isBlocking
    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = (1f - LunariumSecretsOverlayState.progress).coerceIn(0f, 1f) }
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(Modifier.fillMaxWidth().excludeFromSkyTaps("mw_flip")) {
                MoonWorldFlipCard(
                    strings = strings,
                    facts = facts,
                    reducedMotion = reducedMotion,
                )
            }
            Box(Modifier.fillMaxWidth().excludeFromSkyTaps("mw_myth")) {
                MoonWorldMythCard(
                    lang = strings.lang,
                    epochMillis = nowMillis,
                    phaseIndex = phaseIndex,
                )
            }
            Box(Modifier.fillMaxWidth().excludeFromSkyTaps("mw_tele")) {
                MoonWorldTelescopeBridgeCard(
                    lang = strings.lang,
                    epochMillis = nowMillis,
                    onOpenTelescopeFeature = onOpenTelescopeFeature,
                )
            }
            Box(Modifier.fillMaxWidth().excludeFromSkyTaps("mw_secrets")) {
                LunariumSecretsTriggerCard(
                    strings = strings,
                    onOpen = { onSecretsOverlayChange(true) },
                )
            }
        }
        if (isSecretsBlocking) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                awaitPointerEvent().changes.forEach { it.consume() }
                            }
                        }
                    },
            )
        }
    }
}

@Composable
internal fun GlassCard(
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    content: @Composable () -> Unit,
) {
    val cardId = remember { Any() }
    val baseMod = Modifier.fillMaxWidth().excludeFromSkyTaps(cardId).clip(RoundedCornerShape(16.dp))
    val mod = if (onClick != null) baseMod.clickable(role = Role.Button, onClick = onClick) else baseMod
    Surface(
        color = LunariumColors.SurfaceGlass,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, LunariumColors.Border),
        modifier = mod,
    ) {
        Column(modifier = Modifier.padding(contentPadding)) {
            content()
        }
    }
}
