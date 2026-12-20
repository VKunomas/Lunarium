package app.lunarium.ui.screens

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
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
    chromeAlpha: Float,
    strings: LunariumStrings,
    modifier: Modifier = Modifier,
) {
    var lastActiveStage by remember { mutableStateOf(BirthGlideStage.HOLD) }
    if (stage != BirthGlideStage.NONE) lastActiveStage = stage
    val masterAlpha by animateFloatAsState(if (stage != BirthGlideStage.NONE) 1f else 0f, tween(420, easing = PLANETARIUM_DIMMER_EASING), label = "birthTitleMaster")
    if (stage == BirthGlideStage.NONE && masterAlpha <= 0.001f) return
    val holdAlpha by animateFloatAsState(if (lastActiveStage == BirthGlideStage.HOLD) 1f else 0f, tween(320), label = "birthTitleHold")
    val glidingAlpha by animateFloatAsState(if (lastActiveStage == BirthGlideStage.GLIDING) 1f else 0f, tween(320), label = "birthTitleGliding")
    val awakenFade = 1f - (chromeAlpha / 0.40f).coerceIn(0f, 1f)
    val isRu = strings.lang == AppLanguage.RU
    val subtitle = remember(birthYmd, strings) {
        val noon = PersonalResonanceMath.birthNoonMillis(birthYmd) ?: return@remember null
        val info = MoonCalculator.info(noon)
        val dateStr = formatNaturalDayMonth(noon, strings.lang, TimeZone.getTimeZone("UTC"))
        val phaseStr = strings.phases.getOrElse(info.nameIndex) { "" }
        if (phaseStr.isNotEmpty()) "$dateStr · $phaseStr" else dateStr
    }
    Box(modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
        if (holdAlpha > 0.001f) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.graphicsLayer { alpha = masterAlpha * holdAlpha }) {
                Text(if (isRu) "Луна Вашего дня рождения" else "Your Birth Moon", color = LunariumColors.AccentGold.copy(alpha = 0.90f), fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, textAlign = TextAlign.Center)
                if (subtitle != null) Text(subtitle, color = LunariumColors.AccentSilver.copy(alpha = 0.72f), fontSize = 12.sp, fontWeight = FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            }
        }
        val returningAlpha = masterAlpha * glidingAlpha * awakenFade
        if (returningAlpha > 0.001f) {
            Text(if (isRu) "Возвращаемся в сегодня…" else "Returning to today…", color = LunariumColors.AccentGold.copy(alpha = 0.78f), fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, textAlign = TextAlign.Center, modifier = Modifier.graphicsLayer { alpha = returningAlpha })
        }
    }
}

@Composable
internal fun BirthMoonReturnPill(
    stage: BirthGlideStage,
    holdProgress: Float,
    pillVisible: Boolean,
    lang: AppLanguage,
    onReturnNow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val pillAlpha by animateFloatAsState(if (stage == BirthGlideStage.HOLD && pillVisible) 1f else 0f, tween(420, easing = PLANETARIUM_DIMMER_EASING), label = "birthPillFade")
    if (stage != BirthGlideStage.HOLD && pillAlpha <= 0.001f) return
    val isRu = lang == AppLanguage.RU
    val path = remember { Path() }; val segPath = remember { Path() }; val measure = remember { PathMeasure() }
    val pillShape = RoundedCornerShape(999.dp)
    Box(
        modifier = modifier
            .graphicsLayer { alpha = pillAlpha }
            .clip(pillShape)
            .background(Color(0x2E101422))
            .border(0.65.dp, LunariumColors.AccentGold.copy(alpha = 0.16f), pillShape)
            .clickable(enabled = stage == BirthGlideStage.HOLD && pillVisible, role = Role.Button, onClick = onReturnNow)
            .drawWithContent {
                drawContent()
                val strokePx = 1.1.dp.toPx(); val inset = strokePx * 0.5f
                if (size.width > strokePx && size.height > strokePx) {
                    val r = (size.height - strokePx) * 0.5f
                    path.reset()
                    path.addRoundRect(RoundRect(inset, inset, size.width - inset, size.height - inset, CornerRadius(r, r)), Path.Direction.Clockwise)
                    measure.setPath(path, forceClosed = true); segPath.reset()
                    if (measure.length > 0f && measure.getSegment(0f, measure.length * holdProgress.coerceIn(0f, 1f), segPath, true)) {
                        drawPath(segPath, LunariumColors.AccentGold.copy(alpha = 0.54f), style = Stroke(width = strokePx, cap = StrokeCap.Round))
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            if (isRu) "Вернуться в сегодняшний день" else "Return to today",
            color = LunariumColors.AccentGold.copy(alpha = 0.80f),
            fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
        )
    }
}
