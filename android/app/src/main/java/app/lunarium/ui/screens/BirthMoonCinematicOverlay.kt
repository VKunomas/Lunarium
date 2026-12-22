package app.lunarium.ui.screens

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.MoonCalculator
import app.lunarium.domain.astronomy.PersonalResonanceMath
import app.lunarium.ui.i18n.*
import app.lunarium.ui.theme.LunariumColors
import java.util.TimeZone

internal enum class BirthGlideStage { NONE, HOLD, GLIDING }

private val PLANETARIUM_DIMMER_EASING = CubicBezierEasing(0.25f, 0.1f, 0.25f, 1.0f)

internal fun Modifier.blockTouchesWhen(blocked: Boolean): Modifier =
    if (!blocked) this else pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                event.changes.forEach { it.consume() }
            }
        }
    }

@Composable
internal fun BirthMoonTopTitle(
    stage: BirthGlideStage,
    birthYmd: String?,
    glideProgress: Float,
    strings: LunariumStrings,
    modifier: Modifier = Modifier,
) {
    val active = stage != BirthGlideStage.NONE
    val masterAlpha by animateFloatAsState(if (active) 1f else 0f, tween(280, easing = PLANETARIUM_DIMMER_EASING), label = "birthTitleMaster")
    val glideFade = if (stage == BirthGlideStage.GLIDING) {
        val u = ((glideProgress - 0.28f) / 0.18f).coerceIn(0f, 1f)
        1f - u * u * (3f - 2f * u)
    } else 1f
    val alpha = masterAlpha * glideFade
    if (!active && masterAlpha <= 0.001f) return
    if (stage == BirthGlideStage.GLIDING && glideFade <= 0.001f) return
    val isRu = strings.lang == AppLanguage.RU
    val subtitle = remember(birthYmd, strings) {
        val noon = PersonalResonanceMath.birthNoonMillis(birthYmd) ?: return@remember null
        val info = MoonCalculator.info(noon)
        val dateStr = formatNaturalDayMonth(noon, strings.lang, TimeZone.getTimeZone("UTC"))
        val phaseStr = strings.phases.getOrElse(info.nameIndex) { "" }
        if (phaseStr.isNotEmpty()) "$dateStr · $phaseStr" else dateStr
    }
    Box(modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.graphicsLayer { this.alpha = alpha }) {
            Text(if (isRu) "Луна Вашего дня рождения" else "Your Birth Moon", color = LunariumColors.AccentGold.copy(alpha = 0.90f), fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, textAlign = TextAlign.Center)
            if (subtitle != null) Text(subtitle, color = LunariumColors.AccentSilver.copy(alpha = 0.72f), fontSize = 12.sp, fontWeight = FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        }
    }
}
