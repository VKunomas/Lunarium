package app.lunarium.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import app.lunarium.domain.astronomy.*
import app.lunarium.ui.i18n.*
import app.lunarium.ui.theme.LunariumColors

private data class ArcanaPracticeGuidance(val symbolTheme: String, val focusLine: String, val cautionLine: String)

/**
 * Full-screen Major Arcana detail sheet with optional calibration-aware contextual banner.
 */
@Composable
fun MyMoonTarotDetailSheet(
    synthesis: PersonalDailySynthesis,
    copy: MyMoonK10Copy,
    k10bCopy: MyMoonK10bCopy,
    strings: LunariumStrings,
    onDismiss: () -> Unit,
    lang: AppLanguage = strings.lang,
    gender: ProfileGender = ProfileGender.UNSPECIFIED,
    activeCalibration: LunarCalibrationSnapshot? = null,
    guidanceVoice: GuidanceVoice = GuidanceVoice.WARM,
) {
    if (copy.majorArcana.isEmpty()) return
    val isRu = lang == AppLanguage.RU
    val idx = ((synthesis.arcanaIndex % copy.majorArcana.size) + copy.majorArcana.size) % copy.majorArcana.size
    val arcana = copy.majorArcana[idx]
    val mysticDetail = remember(lang, gender, synthesis.arcanaIndex) { MyMoonK10cVerdictCopy.tarotMysticDetail(lang, gender, synthesis.arcanaIndex) }
    val guidance = remember(idx, isRu, gender) { arcanaPracticeGuidance(idx, isRu, gender) }
    val calModel = remember(activeCalibration, synthesis, guidanceVoice, gender) {
        activeCalibration?.let { LunarCalibrationMath.evaluate(it, synthesis, guidanceVoice, gender) }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            modifier = Modifier.fillMaxSize().background(Color(0xEB040712)).drawBehind {
                val c = Offset(size.width * 0.5f, size.height * 0.24f); val r = size.minDimension * 0.72f
                drawCircle(Brush.radialGradient(listOf(LunariumColors.AccentGold.copy(alpha = 0.14f), Color.Transparent), c, r), r, c)
            },
        ) {
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(k10bCopy.tarotSectionTitle, color = LunariumColors.Text, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    LunariumCloseCircleButton(contentDescription = strings.close, onClick = onDismiss)
                }
                Spacer(Modifier.height(6.dp))
                Surface(
                    color = Color(0xD90B1020),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, LunariumColors.AccentGold.copy(alpha = 0.42f)),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    Box(modifier = Modifier.fillMaxSize().padding(8.dp).border(0.7.dp, LunariumColors.Border, RoundedCornerShape(18.dp))) {
                        Column(
                            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            if (calModel != null) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                        .background(LunariumColors.AccentGold.copy(alpha = 0.08f))
                                        .border(0.8.dp, LunariumColors.AccentGold.copy(alpha = 0.42f), RoundedCornerShape(14.dp))
                                        .padding(13.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(MyMoonK10gCopy.tarotCalibrationBannerTitle(lang), color = LunariumColors.AccentGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    Text(MyMoonK10gCopy.tarotCalibrationContext(calModel, lang), color = LunariumColors.Text.copy(alpha = 0.92f), fontSize = 13.sp, lineHeight = 18.5.sp)
                                }
                            }

                            TarotDetailCrest(numeral = arcana.numeral)
                            Text(arcana.name, color = LunariumColors.Text, fontSize = 24.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                            Text(arcana.insight, color = LunariumColors.AccentSilver, fontSize = 15.sp, fontStyle = FontStyle.Italic, lineHeight = 21.sp, textAlign = TextAlign.Center)
                            HorizontalDivider(color = LunariumColors.Border)

                            Column(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0x4D10162A))
                                    .border(0.7.dp, LunariumColors.Border, RoundedCornerShape(14.dp)).padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(if (isRu) "Смысл аркана сегодня" else "Mystical Reading", color = LunariumColors.AccentGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Text(mysticDetail, color = LunariumColors.Text.copy(alpha = 0.92f), fontSize = 14.sp, lineHeight = 20.5.sp)
                            }

                            Column(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0x5512182D))
                                    .border(0.7.dp, LunariumColors.Border, RoundedCornerShape(12.dp)).padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Text(if (isRu) "Ключевой образ" else "Key Symbol Theme", color = LunariumColors.AccentSilver, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                Text(guidance.symbolTheme, color = LunariumColors.Text, fontSize = 13.5.sp, lineHeight = 19.sp)
                            }

                            Column(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0x4D0E1426))
                                    .border(0.7.dp, LunariumColors.Border, RoundedCornerShape(14.dp)).padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(if (isRu) "Практический фокус дня" else "Daily Focus", color = LunariumColors.Text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Text("✓ ${guidance.focusLine}", color = LunariumColors.Text.copy(alpha = 0.90f), fontSize = 13.5.sp, lineHeight = 19.sp)
                                HorizontalDivider(color = LunariumColors.Border.copy(alpha = 0.5f))
                                Text(if (isRu) "Бережное предупреждение" else "Gentle Caution", color = LunariumColors.Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                Text("✕ ${guidance.cautionLine}", color = LunariumColors.AccentSilver.copy(alpha = 0.90f), fontSize = 13.5.sp, lineHeight = 19.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TarotDetailCrest(numeral: String) {
    Box(modifier = Modifier.size(86.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f; val cy = size.height / 2f; val r = size.minDimension * 0.44f
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE59E).copy(alpha = 0.24f), Color.Transparent), Offset(cx, cy), r * 1.25f), r * 1.25f, Offset(cx, cy))
            drawCircle(LunariumColors.AccentGold.copy(alpha = 0.54f), r, Offset(cx, cy), style = Stroke(1.2.dp.toPx()))
            val star = r * 0.92f
            val path = Path().apply {
                moveTo(cx, cy - star); quadraticTo(cx, cy, cx + star, cy)
                quadraticTo(cx, cy, cx, cy + star); quadraticTo(cx, cy, cx - star, cy)
                quadraticTo(cx, cy, cx, cy - star); close()
            }
            drawPath(path, LunariumColors.AccentGold.copy(alpha = 0.14f))
            drawPath(path, LunariumColors.AccentGold.copy(alpha = 0.62f), style = Stroke(1.dp.toPx()))
        }
        Text(numeral, color = LunariumColors.ScrubGold, fontSize = 20.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp, maxLines = 1)
    }
}

private fun arcanaPracticeGuidance(idx: Int, isRu: Boolean, @Suppress("UNUSED_PARAMETER") gender: ProfileGender): ArcanaPracticeGuidance {
    if (!isRu) {
        val themes = listOf(
            "Open Horizon · Fresh curiosity without rigid script", "Focused Craft · Turning ideas into tangible action",
            "Veiled Stillness · Quiet listening beneath surface noise", "Living Warmth · Care, beauty, and unhurried nurture",
            "Clear Pillar · Clean boundaries and calm order", "Trusted Compass · Time-tested values and steady craft",
            "True Alignment · Sincere choice from the heart", "Directed Momentum · Gathering drive into one lane",
            "Quiet Courage · Patience stronger than force", "Inner Lantern · Restorative solitude and clarity",
            "Turning Tide · Nimble timing in shifting currents", "Clean Scales · Fairness and proportional choices",
            "Fresh Angle · Pausing to see the knot differently", "Clean Slate · Releasing what has already ended",
            "Golden Measure · Blending contrast into steady calm", "Candid Mirror · Spotting habits asking for limits",
            "Sudden Light · Honest clarity clearing extra weight", "Distant Beacon · Quiet hope above passing clouds",
            "Deep Tide · Intuition, dreams, and gentle pacing", "Open Sun · Simple joy and generous warmth",
            "Inner Call · Honest renewal and self-forgiveness", "Whole Mosaic · Completing a cycle with gratitude",
        )[idx % 22]
        val group = idx % 4
        val focus = listOf(
            "Give your fullest attention to one meaningful step rather than scattering effort.",
            "Leave 15 unhurried minutes to hear your own intuition before answering.",
            "Let honest simplicity guide your key conversation or decision today.",
            "Protect steady pacing and acknowledge one finished piece before evening.",
        )[group]
        val caution = listOf(
            "Avoid forcing a rushed outcome just to silence uncertainty.",
            "Don't mistake someone else's urgency for your own priority.",
            "Avoid clinging to an old routine that already feels spent.",
            "Don't ignore quiet fatigue when your body asks for a pause.",
        )[group]
        return ArcanaPracticeGuidance(themes, focus, caution)
    }
    val themes = listOf(
        "Чистый горизонт · живое любопытство без жёсткого сценария", "Собранное мастерство · перевод замысла в конкретный шаг",
        "Тишина между строк · глубокое чутьё и внутренняя правда", "Тёплое созидание · забота, вкус к жизни и мягкий рост",
        "Ясная опора · порядок, структура и спокойные границы", "Проверенный путь · верность ценностям и мудрый совет",
        "Согласие сердца · честный выбор без внутреннего спора", "Уверенный курс · единое направление без распыления",
        "Мягкая стойкость · терпение и тепло сильнее нажима", "Внутренний фонарь · короткое уединение возвращает ясность",
        "Поворот течения · гибкость в меняющихся обстоятельствах", "Равновесие чаш · честный баланс решений и поступков",
        "Смена ракурса · пауза открывает неожиданный выход", "Обновление почвы · благодарное прощание с отжившим",
        "Живая мера · спокойное соединение противоположностей", "Честное зеркало · взгляд на привычку, требующую границы",
        "Вспышка ясности · отсечение лишнего ради настоящего", "Дальний свет · тихая надежда и верный ориентир",
        "Полутона и сны · бережное движение по интуиции", "Открытое тепло · ясность и радость простых побед",
        "Зов обновления · честный отклик и внутреннее прощение", "Цельный узор · завершение цикла с чувством благодарности",
    )[idx % 22]
    val group = idx % 4
    val focus = listOf(
        "Выделите один главный шаг дня и позвольте себе пройти его без суеты.",
        "Оставьте 15 минут тишины до важного ответа — первый спокойный отклик верный.",
        "Опирайтесь на простую честность в делах и тёплых разговорах.",
        "Зафиксируйте к вечеру хотя бы один завершённый результат.",
    )[group]
    val caution = listOf(
        "Не подгоняйте события нажимом там, где им нужно созреть.",
        "Не берите на себя чужую спешку в ущерб собственному ритму.",
        "Не держитесь за старую форму, если она уже потеряла смысл.",
        "Не пропускайте мягкий сигнал усталости ради лишней галочки.",
    )[group]
    return ArcanaPracticeGuidance(themes, focus, caution)
}
