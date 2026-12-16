package app.lunarium.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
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
import kotlin.math.PI
import kotlin.math.sin

private data class ArcanaGlint(val xFrac: Float, val yFrac: Float, val phaseOffset: Float, val radiusDp: Float, val isGold: Boolean)

private val ARCANA_GLINTS = listOf(
    ArcanaGlint(0.08f, 0.22f, 0.0f, 5.2f, true),
    ArcanaGlint(0.24f, 0.74f, 1.1f, 4.4f, false),
    ArcanaGlint(0.42f, 0.18f, 2.3f, 4.0f, false),
    ArcanaGlint(0.58f, 0.80f, 3.4f, 5.5f, true),
    ArcanaGlint(0.75f, 0.25f, 4.5f, 4.6f, false),
    ArcanaGlint(0.89f, 0.64f, 5.2f, 5.8f, true),
    ArcanaGlint(0.93f, 0.20f, 1.7f, 4.2f, true),
    ArcanaGlint(0.14f, 0.56f, 3.9f, 3.8f, false),
)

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

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val viewportHeight = maxHeight
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = viewportHeight)
                .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MoonWorldFlipCard(
                    strings = strings,
                    facts = facts,
                    reducedMotion = reducedMotion,
                )
                if (tarotCard != null) {
                    TarotArcanaCard(
                        title = tarotCard.first,
                        body = tarotCard.second,
                        reducedMotion = reducedMotion,
                    )
                }
            }
            LunariumSecretsTriggerCard(
                strings = strings,
                onOpen = { secretsExpanded = true },
                modifier = Modifier.padding(top = 10.dp),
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
private fun TarotArcanaCard(title: String, body: String, reducedMotion: Boolean) {
    val shimmerPhase = if (reducedMotion) 0.5f else {
        val transition = rememberInfiniteTransition(label = "arcana_shimmer")
        val anim by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
            label = "arcana_phase",
        )
        anim
    }
    Surface(
        color = LunariumColors.SurfaceGlass,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(listOf(LunariumColors.AccentGold.copy(alpha = 0.28f), LunariumColors.Border)),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(Modifier.fillMaxWidth()) {
            if (!reducedMotion) {
                ArcanaShimmerCanvas(phase = shimmerPhase, modifier = Modifier.matchParentSize())
            }
            Column(modifier = Modifier.padding(18.dp)) {
                Text(title, color = LunariumColors.AccentGold, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Text(body, color = LunariumColors.Text, fontSize = 14.sp, lineHeight = 20.5.sp)
            }
        }
    }
}

@Composable
private fun ArcanaShimmerCanvas(phase: Float, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width; val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val starPath = Path()
        for (g in ARCANA_GLINTS) {
            val wave = (0.5f + 0.5f * sin(phase + g.phaseOffset)).let { it * it }
            val alpha = 0.08f + 0.42f * wave
            val center = Offset(w * g.xFrac, h * g.yFrac)
            val arm = g.radiusDp * density * (0.65f + 0.40f * wave)
            val waist = arm * 0.20f
            val col = if (g.isGold) LunariumColors.AccentGold else Color(0xFFF4F6FB)
            drawCircle(Brush.radialGradient(listOf(col.copy(alpha = alpha * 0.30f), Color.Transparent), center, arm * 2.1f), arm * 2.1f, center)
            starPath.reset()
            starPath.moveTo(center.x, center.y - arm)
            starPath.lineTo(center.x + waist, center.y - waist)
            starPath.lineTo(center.x + arm, center.y)
            starPath.lineTo(center.x + waist, center.y + waist)
            starPath.lineTo(center.x, center.y + arm)
            starPath.lineTo(center.x - waist, center.y + waist)
            starPath.lineTo(center.x - arm, center.y)
            starPath.lineTo(center.x - waist, center.y - waist)
            starPath.close()
            drawPath(starPath, col.copy(alpha = alpha))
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
        Column(modifier = Modifier.padding(14.dp)) {
            content()
        }
    }
}
