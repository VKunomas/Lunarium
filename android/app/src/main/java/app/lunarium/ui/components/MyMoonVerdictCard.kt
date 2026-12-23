package app.lunarium.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.graphics.Color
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
import app.lunarium.data.CopyCoreStore
import app.lunarium.data.TagWindowCounts
import app.lunarium.domain.astronomy.*
import app.lunarium.domain.copy.CopySurface
import app.lunarium.domain.copy.DailyPersonalContext
import app.lunarium.domain.copy.VerdictFeedback
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.*
import app.lunarium.ui.passport.DailyVerdictCardData
import app.lunarium.ui.passport.DailyVerdictCardExporter
import app.lunarium.ui.theme.DarkLeatherTextPalette
import app.lunarium.ui.theme.LocalMyMoonTextPalette
import app.lunarium.ui.theme.LunariumColors
import app.lunarium.ui.theme.MyMoonLeatherCard
import app.lunarium.widget.LunariumWidgetUpdater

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
    dailyContext: DailyPersonalContext? = null,
    copyCoreStore: CopyCoreStore? = null,
    perceptionMode: PerceptionMode = if (pureAstronomy) PerceptionMode.SCIENCE else PerceptionMode.RHYTHM,
) {
    val context = LocalContext.current
    val view = LocalView.current
    var shareError by remember { mutableStateOf(false) }
    var activeLens by remember(initialLens) { mutableStateOf(initialLens) }
    val localEpochDay = dailyContext?.localEpochDay
    var selectedFeedback by remember(localEpochDay) { mutableStateOf<VerdictFeedback?>(null) }
    var alternateAngle by remember(localEpochDay, copyCoreStore) {
        mutableStateOf(localEpochDay != null && copyCoreStore?.hasUsedAlternateVerdictToday(localEpochDay) == true)
    }

    val k10cCopy = remember(lang) { myMoonK10cCopyFor(lang) }
    val lensComp = remember(synthesis, activeLens) { MyMoonLensVerdictMath.computeLensVerdict(synthesis, activeLens, null) }
    val baseThreePart = remember(lang, gender, lensComp, pureAstronomy) { MyMoonK10cVerdictCopy.buildVerdictThreePart(lang, gender, lensComp, pureAstronomy) }
    val directed = remember(dailyContext, perceptionMode, lang, alternateAngle, copyCoreStore) {
        dailyContext?.let { ctx ->
            val counts = copyCoreStore?.recent14dCounts(ctx.localEpochDay) ?: TagWindowCounts.EMPTY
            MyMoonK10cVerdictCopy.selectVerdictDirected(
                context = ctx, lang = lang, mode = perceptionMode, alternateAngle = alternateAngle,
                recentIds = copyCoreStore?.recentIdsExcludingToday(CopySurface.VERDICT, ctx.localEpochDay).orEmpty(),
                avoidForms = copyCoreStore?.avoidForms(CopySurface.VERDICT, ctx.localEpochDay).orEmpty(),
                learning = copyCoreStore?.loadLearningProfile(),
                recentForms14d = counts.forms, recentAxes14d = counts.axes, total14d = counts.total,
            )
        }
    }
    val threePart = remember(baseThreePart, directed, lensComp.tone, lang) {
        mergeDirectedVerdict(baseThreePart, directed, lensComp.tone, lang)
    }
    val calModel = remember(activeCalibration, synthesis, guidanceVoice, gender) {
        activeCalibration?.let { LunarCalibrationMath.evaluate(it, synthesis, guidanceVoice, gender) }
    }

    LaunchedEffect(localEpochDay, directed?.variantIds?.firstOrNull()) {
        val ctx = dailyContext ?: return@LaunchedEffect
        val sel = directed ?: return@LaunchedEffect
        val vid = sel.variantIds.firstOrNull() ?: return@LaunchedEffect
        copyCoreStore?.recordExposure(CopySurface.VERDICT, vid, sel.form, sel.axis, sel.tone, ctx.localEpochDay)
    }
    LaunchedEffect(threePart.waveBody) { onVerdictSummaryReady(threePart.waveBody) }

    val title = if (pureAstronomy) k10bCopy.verdictPureAstroTitle else k10bCopy.verdictCardTitle
    val factorsHint = if (pureAstronomy) k10bCopy.verdictPureAstroFactorsHint else k10bCopy.verdictFactorsHint
    val toneKey = lensComp.tone.name
    val tonePillText = if (pureAstronomy) {
        k10bCopy.verdictPureAstroTonePills[toneKey] ?: k10bCopy.verdictScoreLabel
    } else {
        k10bCopy.verdictTonePills[toneKey] ?: k10bCopy.verdictHeadlines[toneKey].orEmpty()
    }
    val textPalette = DarkLeatherTextPalette

    MyMoonLeatherCard(
        cornerRadius = 18.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Text(
                    title, color = textPalette.sectionHeaderGold, fontSize = 16.sp, lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 10.dp),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = textPalette.badgeBg,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(0.8.dp, textPalette.sectionHeaderGold.copy(alpha = 0.34f)),
                        modifier = Modifier.height(LUNARIUM_BADGE_HEIGHT),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 10.dp),
                        ) {
                            Text(
                                text = tonePillText,
                                color = textPalette.badgeText,
                                style = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Box(
                        modifier = Modifier.size(LUNARIUM_CONTROL_HEIGHT).clip(CircleShape).background(textPalette.elevatedCardSurface)
                            .border(1.dp, LunariumNavTokens.GoldBorder, CircleShape)
                            .clickable(role = Role.Button) {
                                LunariumHaptics.tickSoftTap(view)
                                val cardData = DailyVerdictCardData(profileName, todayMillis, evaluation, synthesis, pureAstronomy, lang, activeLens, gender, null)
                                val ok = DailyVerdictCardExporter.shareCard(context, cardData, strings, copy, k10bCopy)
                                shareError = !ok
                                if (ok && localEpochDay != null) copyCoreStore?.recordWeakPositive(localEpochDay, CopySurface.VERDICT)
                            }
                            .semantics { contentDescription = k10bCopy.shareForecastButton },
                        contentAlignment = Alignment.Center,
                    ) { ThreeNodeShareGlyph(Modifier.size(16.5.dp)) }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(factorsHint, color = textPalette.muted, fontSize = 11.5.sp, lineHeight = 15.5.sp, modifier = Modifier.fillMaxWidth())

            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                VerdictFocusLens.entries.forEach { lens ->
                    val selected = lens == activeLens
                    Box(
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                            .background(if (selected) textPalette.badgeBg else textPalette.insetSurface)
                            .border(0.85.dp, if (selected) LunariumColors.AccentGold.copy(alpha = 0.58f) else textPalette.innerBorder, RoundedCornerShape(10.dp))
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
                            color = if (selected) textPalette.primary else textPalette.muted,
                            fontSize = 11.5.sp,
                            lineHeight = 13.5.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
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
            HorizontalDivider(color = textPalette.divider)
            Spacer(Modifier.height(12.dp))
            VerdictThreePartSection(threePart = threePart)

            val bridge = if (perceptionMode == PerceptionMode.MYSTIC) directed?.arcanaBridge else null
            if (!bridge.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                VerdictArcanaBridgeBlock(text = bridge, lang = lang)
            }
            if (dailyContext != null && copyCoreStore != null) {
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = textPalette.divider.copy(alpha = 0.65f))
                Spacer(Modifier.height(6.dp))
                VerdictFeedbackFooter(
                    lang = lang,
                    selectedFeedback = selectedFeedback,
                    canUseAnotherAngle = !copyCoreStore.hasUsedAlternateVerdictToday(dailyContext.localEpochDay),
                    alternateUsed = alternateAngle,
                    onFeedback = { fb ->
                        selectedFeedback = fb
                        copyCoreStore.recordVerdictFeedback(dailyContext.localEpochDay, fb, activeCycleTriggers(dailyContext))
                        LunariumWidgetUpdater.updateAll(context)
                    },
                    onAnotherAngle = {
                        if (!copyCoreStore.hasUsedAlternateVerdictToday(dailyContext.localEpochDay)) {
                            copyCoreStore.markAlternateVerdictToday(dailyContext.localEpochDay)
                            alternateAngle = true
                        }
                    },
                )
            }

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
    val textPalette = LocalMyMoonTextPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(textPalette.insetSurface)
            .border(0.7.dp, if (calModel != null) LunariumColors.AccentGold.copy(alpha = 0.45f) else textPalette.innerBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = MyMoonK10gCopy.recalibrateButton(calModel != null, lang),
                color = if (calModel != null) LunariumColors.AccentGold else textPalette.primary,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f).padding(end = 8.dp).clickable(role = Role.Button, onClick = onOpenCalibration),
            )
            if (calModel != null) {
                Text(
                    text = MyMoonK10gCopy.resetButton(lang),
                    color = textPalette.muted,
                    fontSize = 11.5.sp,
                    modifier = Modifier.clickable(role = Role.Button, onClick = onResetCalibration).padding(start = 10.dp),
                )
            } else {
                LunariumExpandCircleButton(
                    contentDescription = MyMoonK10gCopy.recalibrateButton(false, lang),
                    onClick = onOpenCalibration,
                )
            }
        }
        if (calModel != null) {
            Text("${MyMoonK10gCopy.resonanceSectionTitle(lang)}: ${MyMoonK10gCopy.guidanceResonance(calModel, lang)}", color = textPalette.primary.copy(alpha = 0.90f), fontSize = 12.5.sp, lineHeight = 17.5.sp)
            Text("${MyMoonK10gCopy.trapSectionTitle(lang)}: ${MyMoonK10gCopy.guidanceTrap(calModel, lang)}", color = textPalette.secondary, fontSize = 12.sp, lineHeight = 17.sp)
            Text("${MyMoonK10gCopy.ifThenSectionTitle(lang)}: ${MyMoonK10gCopy.guidanceIfThen(calModel, lang)}", color = textPalette.muted, fontSize = 12.sp, lineHeight = 17.sp)
        }
    }
}

@Composable
internal fun VerdictThreePartSection(threePart: VerdictThreePartCopy) {
    val textPalette = LocalMyMoonTextPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth().background(textPalette.insetSurface, RoundedCornerShape(12.dp))
                .border(0.7.dp, textPalette.innerBorder, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(threePart.waveTitle, color = textPalette.secondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(threePart.waveBody, color = textPalette.primary, fontSize = 14.5.sp, fontWeight = FontWeight.Medium, lineHeight = 20.5.sp)
        }
        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(textPalette.insetSurface)
                .border(0.7.dp, textPalette.innerBorder, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(threePart.blindSpotTitle, color = textPalette.secondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Text(threePart.blindSpotBody, color = textPalette.primary.copy(alpha = 0.88f), fontSize = 13.sp, lineHeight = 18.5.sp)
        }
        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            VerdictPairCell(threePart.doTitle, threePart.doBody, textPalette.primary, textPalette.primary.copy(alpha = 0.90f), Modifier.weight(1f).fillMaxHeight())
            VerdictPairCell(threePart.dontTitle, threePart.dontBody, textPalette.secondary, textPalette.muted, Modifier.weight(1f).fillMaxHeight())
        }
    }
}

@Composable
private fun VerdictPairCell(title: String, body: String, titleColor: Color, bodyColor: Color, modifier: Modifier = Modifier) {
    val textPalette = LocalMyMoonTextPalette.current
    Column(
        modifier = modifier.background(textPalette.insetSurface, RoundedCornerShape(12.dp))
            .border(0.7.dp, textPalette.innerBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 11.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Text(title, color = titleColor, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(body, color = bodyColor, fontSize = 12.5.sp, lineHeight = 17.5.sp)
    }
}
