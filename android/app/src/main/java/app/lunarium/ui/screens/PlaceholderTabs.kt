package app.lunarium.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.ui.components.LunariumIcons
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
    val deck = remember(facts) { facts.indices.shuffled() }
    var step by remember(facts) { mutableIntStateOf(0) }
    val safeDeckPos = ((step % deck.size) + deck.size) % deck.size
    val factIdx = deck[safeDeckPos]

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(strings.worldTitle, color = LunariumColors.Text, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
        Text(strings.worldSub, color = LunariumColors.Muted, fontSize = 13.sp)
        GlassCard(onClick = { step++ }) {
            Text(strings.factTitle, color = LunariumColors.AccentGold, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(12.dp))
            Crossfade(
                targetState = factIdx,
                animationSpec = if (reducedMotion) snap() else tween(360),
                label = "factCrossfade",
            ) { idx ->
                Text(
                    text = facts[idx],
                    color = LunariumColors.Text,
                    fontSize = 18.sp,
                    lineHeight = 27.sp,
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(
                    onClick = { step-- },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(LunariumColors.SurfaceElevated)
                        .border(1.dp, LunariumColors.Border, CircleShape),
                ) {
                    Icon(LunariumIcons.ChevronLeft, contentDescription = strings.prevDayCd, tint = LunariumColors.Text, modifier = Modifier.size(18.dp))
                }
                Text(
                    text = "${safeDeckPos + 1} / ${deck.size}",
                    color = LunariumColors.Muted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
                IconButton(
                    onClick = { step++ },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(LunariumColors.SurfaceElevated)
                        .border(1.dp, LunariumColors.Border, CircleShape),
                ) {
                    Icon(LunariumIcons.ChevronRight, contentDescription = strings.nextDayCd, tint = LunariumColors.Text, modifier = Modifier.size(18.dp))
                }
            }
        }
        strings.worldCards.forEach { (title, body) ->
            GlassCard {
                Text(title, color = LunariumColors.AccentBlue, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text(body, color = LunariumColors.Text, fontSize = 14.sp, lineHeight = 20.sp)
            }
        }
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
        Column(modifier = Modifier.padding(18.dp)) {
            content()
        }
    }
}
