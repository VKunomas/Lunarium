package app.lunarium.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.*
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.*
import app.lunarium.ui.passport.DailyVerdictCardData
import app.lunarium.ui.passport.DailyVerdictCardExporter
import app.lunarium.ui.theme.LunariumColors

/**
 * Calm Luxury 4-lens daily verdict card with matte lens pills, symmetric Do/Don't pair, and repeatable calibration control.
 */
@Composable
fun MyMoonVerdictCard(
    evaluation: BirthDateEvaluation,
    synthesis: PersonalDailySynthesis,
    profileName: String,
    todayMillis: Long,
    pureAstronomy: Boolean,
    strings: LunariumStrings,
    copy: MyMoonK10Copy,
    k10bCopy: MyMoonK10bCopy,
    modifier: Modifier = Modifier,
    lang: AppLanguage = strings.lang,
    initialLens: VerdictFocusLens = VerdictFocusLens.GENERAL,
    gender: ProfileGender = ProfileGender.UNSPECIFIED,
    guidanceVoice: GuidanceVoice = GuidanceVoice.WARM,
    activeCalibration: LunarCalibrationSnapshot? = null,
    onOpenCalibration: () -> Unit = {},
    onResetCalibration: () -> Unit = {},
    onActiveLensChange: (VerdictFocusLens) -> Unit = {},
    onVerdictSummaryReady: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val view = LocalView.current
    var shareError by remember { mutableStateOf(false) }
    var activeLens by remember(initialLens) { mutableStateOf(initialLens) }

    val k10cCopy = remember(lang) { myMoonK10cCopyFor(lang) }
    val lensComp = remember(synthesis, activeLens) { MyMoonLensVerdictMath.computeLensVerdict(synthesis, activeLens, null) }
    val threePart = remember(lang, gender, lensComp, pureAstronomy) { MyMoonK10cVerdictCopy.buildVerdictThreePart(lang, gender, lensComp, pureAstronomy) }
    val calModel = remember(activeCalibration, synthesis, guidanceVoice, gender) {
        activeCalibration?.let { LunarCalibrationMath.evaluate(it, synthesis, guidanceVoice, gender) }
    }

    LaunchedEffect(threePart.waveBody) { onVerdictSummaryReady(threePart.waveBody) }

    val title = if (pureAstronomy) k10bCopy.verdictPureAstroTitle else k10bCopy.verdictCardTitle
    val factorsHint = if (pureAstronomy) k10bCopy.verdictPureAstroFactorsHint else k10bCopy.verdictFactorsHint

    Surface(
        color = Color(0xD80C1020),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(0.95.dp, LunariumColors.Border),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.Top) {
                Column(Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(title, color = LunariumColors.Text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.height(2.dp))
                    Text(factorsHint, color = LunariumColors.Muted, fontSize = 11.5.sp, lineHeight = 15.5.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = Color(0x48121728),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(0.8.dp, LunariumColors.Border),
                    ) {
                        Text(
                            text = "${lensComp.scorePercent}%",
                            color = LunariumColors.AccentSilver,
                            style = TextStyle(fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum"),
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Box(
                        modifier = Modifier.size(32.dp).clip(CircleShape).background(LunariumNavTokens.DarkCircleFill)
                            .border(0.9.dp, LunariumNavTokens.GoldBorder, CircleShape)
                            .clickable(role = Role.Button) {
                                LunariumHaptics.tickSoftTap(view)
                                val cardData = DailyVerdictCardData(profileName, todayMillis, evaluation, synthesis, pureAstronomy, lang, activeLens, gender, null)
                                shareError = !DailyVerdictCardExporter.shareCard(context, cardData, strings, copy, k10bCopy)
                            }
                            .semantics { contentDescription = k10bCopy.shareForecastButton },
                        contentAlignment = Alignment.Center,
                    ) { ThreeNodeShareGlyph(Modifier.size(15.dp)) }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                VerdictFocusLens.entries.forEach { lens ->
                    val selected = lens == activeLens
                    Box(
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                            .background(if (selected) Color(0x56161C30) else Color(0x2E0F1422))
                            .border(0.85.dp, if (selected) LunariumColors.AccentGold.copy(alpha = 0.58f) else LunariumColors.Border.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                            .clickable(role = Role.Tab) {
                                if (activeLens != lens) {
                                    LunariumHaptics.tickLensDetent(view)
                                    activeLens = lens
                                    onActiveLensChange(lens)
                                }
                            }
                            .padding(horizontal = 4.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = k10cCopy.lensLabels[lens].orEmpty(),
                            color = if (selected) LunariumColors.Text else LunariumColors.Muted,
                            fontSize = 11.5.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            VerdictCalibrationStrip(
                lang = lang,
                calModel = calModel,
                onOpenCalibration = { LunariumHaptics.tickSoftTap(view); onOpenCalibration() },
                onResetCalibration = { LunariumHaptics.tickSoftTap(view); onResetCalibration() },
            )

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(color = LunariumColors.Border.copy(alpha = 0.65f))
            Spacer(Modifier.height(12.dp))
            VerdictThreePartSection(threePart = threePart)

            if (shareError) {
                Spacer(Modifier.height(8.dp))
                Text(copy.passportError, color = Color(0xFFFF8A8A), fontSize = 11.5.sp)
            }
        }
    }
}

@Composable
private fun VerdictCalibrationStrip(
    lang: AppLanguage,
    calModel: CalibrationGuidanceModel?,
    onOpenCalibration: () -> Unit,
    onResetCalibration: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x3D12182D))
            .border(0.7.dp, if (calModel != null) LunariumColors.AccentGold.copy(alpha = 0.40f) else LunariumColors.Border.copy(alpha = 0.72f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = MyMoonK10gCopy.recalibrateButton(calModel != null, lang),
                color = if (calModel != null) LunariumColors.AccentGold else LunariumColors.Text,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f).clickable(role = Role.Button, onClick = onOpenCalibration),
            )
            if (calModel != null) {
                Text(
                    text = MyMoonK10gCopy.resetButton(lang),
                    color = LunariumColors.Muted,
                    fontSize = 11.5.sp,
                    modifier = Modifier.clickable(role = Role.Button, onClick = onResetCalibration).padding(start = 10.dp),
                )
            } else {
                Text("→", color = LunariumColors.Muted, fontSize = 13.sp, modifier = Modifier.clickable(role = Role.Button, onClick = onOpenCalibration))
            }
        }
        if (calModel != null) {
            Text("${MyMoonK10gCopy.resonanceSectionTitle(lang)}: ${MyMoonK10gCopy.guidanceResonance(calModel, lang)}", color = LunariumColors.Text.copy(alpha = 0.90f), fontSize = 12.5.sp, lineHeight = 17.5.sp)
            Text("${MyMoonK10gCopy.trapSectionTitle(lang)}: ${MyMoonK10gCopy.guidanceTrap(calModel, lang)}", color = LunariumColors.AccentSilver, fontSize = 12.sp, lineHeight = 17.sp)
            Text("${MyMoonK10gCopy.ifThenSectionTitle(lang)}: ${MyMoonK10gCopy.guidanceIfThen(calModel, lang)}", color = LunariumColors.Muted, fontSize = 12.sp, lineHeight = 17.sp)
        }
    }
}

@Composable
internal fun VerdictThreePartSection(threePart: VerdictThreePartCopy) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth().background(Color(0x4511172A), RoundedCornerShape(12.dp))
                .border(0.7.dp, LunariumColors.Border.copy(alpha = 0.85f), RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(threePart.waveTitle, color = LunariumColors.AccentSilver, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(threePart.waveBody, color = LunariumColors.Text, fontSize = 14.5.sp, fontWeight = FontWeight.Medium, lineHeight = 20.5.sp)
        }
        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0x45101526))
                .border(0.7.dp, LunariumColors.Border.copy(alpha = 0.78f), RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(threePart.blindSpotTitle, color = LunariumColors.AccentSilver, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(threePart.blindSpotBody, color = LunariumColors.Text.copy(alpha = 0.88f), fontSize = 13.sp, lineHeight = 18.5.sp)
        }
        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            VerdictPairCell(threePart.doTitle, threePart.doBody, LunariumColors.Text, LunariumColors.Text.copy(alpha = 0.90f), Modifier.weight(1f).fillMaxHeight())
            VerdictPairCell(threePart.dontTitle, threePart.dontBody, LunariumColors.AccentSilver, LunariumColors.Muted, Modifier.weight(1f).fillMaxHeight())
        }
    }
}

@Composable
private fun VerdictPairCell(title: String, body: String, titleColor: Color, bodyColor: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.background(Color(0x45101628), RoundedCornerShape(12.dp))
            .border(0.7.dp, LunariumColors.Border.copy(alpha = 0.80f), RoundedCornerShape(12.dp))
            .padding(horizontal = 11.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Text(title, color = titleColor, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(body, color = bodyColor, fontSize = 12.5.sp, lineHeight = 17.5.sp)
    }
}

@Composable
private fun ThreeNodeShareGlyph(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width; val h = size.height; val col = LunariumColors.AccentGold
        val nodeR = size.minDimension * 0.135f; val strokeW = size.minDimension * 0.105f
        val left = Offset(w * 0.24f, h * 0.50f); val topRight = Offset(w * 0.74f, h * 0.22f); val bottomRight = Offset(w * 0.74f, h * 0.78f)
        drawLine(col, left, topRight, strokeWidth = strokeW, cap = StrokeCap.Round)
        drawLine(col, left, bottomRight, strokeWidth = strokeW, cap = StrokeCap.Round)
        drawCircle(col, radius = nodeR, center = left)
        drawCircle(col, radius = nodeR, center = topRight)
        drawCircle(col, radius = nodeR, center = bottomRight)
    }
}
