package app.lunarium.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.ui.components.LunariumSecretsTriggerCard
import app.lunarium.ui.components.LunariumSecretsUpwardOverlay
import app.lunarium.ui.components.MoonWorldFlipCard
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.i18n.MoonFactsRepository
import app.lunarium.ui.sky.isSystemReducedMotion
import app.lunarium.ui.theme.LunariumColors

@Composable
fun MoonWorldPlaceholderTab(strings: LunariumStrings, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val reducedMotion = remember(context) { isSystemReducedMotion(context) }
    val facts = remember(context, strings.lang) {
        MoonFactsRepository.loadFacts(context, strings.lang, strings.facts)
    }
    val tarotCard = strings.worldCards.firstOrNull { (title, _) ->
        title.contains("Таро", ignoreCase = true) || title.contains("Tarot", ignoreCase = true)
    }
    var secretsExpanded by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MoonWorldFlipCard(
                strings = strings,
                facts = facts,
                reducedMotion = reducedMotion,
            )
            if (tarotCard != null) {
                GlassCard {
                    Text(tarotCard.first, color = LunariumColors.AccentGold, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Text(tarotCard.second, color = LunariumColors.Text, fontSize = 14.sp, lineHeight = 20.sp)
                }
            }
            LunariumSecretsTriggerCard(
                strings = strings,
                onOpen = { secretsExpanded = true },
            )
        }
        LunariumSecretsUpwardOverlay(
            visible = secretsExpanded,
            strings = strings,
            onDismiss = { secretsExpanded = false },
        )
    }
}

@Composable
internal fun GlassCard(onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    val baseMod = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
    val mod = if (onClick != null) baseMod.clickable(role = Role.Button, onClick = onClick) else baseMod
    Surface(
        color = LunariumColors.SurfaceGlass,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, LunariumColors.Border),
        modifier = mod,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            content()
        }
    }
}