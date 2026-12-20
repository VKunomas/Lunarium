package app.lunarium.ui.components

import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.*
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.*
import app.lunarium.ui.moon.MoonDiskCanvas
import app.lunarium.ui.passport.DailyVerdictCardData
import app.lunarium.ui.passport.DailyVerdictCardExporter
import app.lunarium.ui.theme.LocalMyMoonTextPalette
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.delay
import java.util.Calendar

private const val LOVED_ONE_MS_PER_DAY = 86_400_000L

/**
 * Full-screen dark starry glass modal for a friend's daily lunar forecast; never touches UserProfilePrefs.
 */
@Composable
fun MyMoonLovedOneForecastSheet(
    pureAstronomy: Boolean,
    strings: LunariumStrings,
    copy: MyMoonK10Copy,
    k10bCopy: MyMoonK10bCopy,
    onDismiss: () -> Unit,
    lang: AppLanguage = strings.lang,
    defaultLens: VerdictFocusLens = VerdictFocusLens.GENERAL,
    reducedMotion: Boolean = false,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val focusManager = LocalFocusManager.current
    val isRu = lang == AppLanguage.RU
    val k10cCopy = remember(lang) { myMoonK10cCopyFor(lang) }
    val todayMillis = remember { System.currentTimeMillis() }

    var recipientName by remember { mutableStateOf("") }
    var dateField by remember { mutableStateOf(TextFieldValue("")) }
    var activeLens by remember(defaultLens) { mutableStateOf(defaultLens) }
    var recipientGender by remember { mutableStateOf(ProfileGender.UNSPECIFIED) }
    var evaluation by remember { mutableStateOf<BirthDateEvaluation?>(null) }
    var calcGeneration by remember { mutableIntStateOf(0) }
    var isCalculating by remember { mutableStateOf(false) }
    var showError by remember { mutableStateOf(false) }
    var savedToGallery by remember { mutableStateOf(false) }
    var actionError by remember { mutableStateOf(false) }

    val synthesis = remember(evaluation?.noonMillis, todayMillis / LOVED_ONE_MS_PER_DAY) {
        evaluation?.let { PersonalTarotMath.computeDailySynthesis(it.noonMillis, todayMillis) }
    }

    LaunchedEffect(calcGeneration) {
        if (calcGeneration > 0 && evaluation != null) {
            isCalculating = true
            delay(if (reducedMotion) 250L else 1200L)
            isCalculating = false
            LunariumHaptics.playBirthdayReveal(view, reducedMotion)
        }
    }

    fun applyEvaluation(eval: BirthDateEvaluation) {
        LunariumHaptics.tickSoftTap(view)
        evaluation = eval; showError = false; savedToGallery = false; actionError = false
        calcGeneration += 1
        val formatted = formatBirthInputDate(eval.year, eval.month1Based, eval.day, lang)
        dateField = TextFieldValue(formatted, TextRange(formatted.length))
    }

    fun submitDate(raw: String) {
        val noon = LunarCalendarMath.parseAndValidateBirthDate(raw, isRussianFormat = isRu)
        if (noon == null) { showError = true; return }
        applyEvaluation(LunarCalendarMath.evaluateBirthDate(noon, todayMillis))
        focusManager.clearFocus()
    }

    fun openPicker() {
        val cal = Calendar.getInstance()
        val initY = evaluation?.year ?: 1995
        val initM0 = (evaluation?.month1Based ?: (cal.get(Calendar.MONTH) + 1)) - 1
        val initD = evaluation?.day ?: cal.get(Calendar.DAY_OF_MONTH)
        DatePickerDialog(context, { _, y, m0, d ->
            LunarCalendarMath.birthNoonMillis(y, m0 + 1, d)?.let { applyEvaluation(LunarCalendarMath.evaluateBirthDate(it, todayMillis)) }
        }, initY, initM0, initD).apply {
            datePicker.minDate = Calendar.getInstance().apply { set(1900, Calendar.JANUARY, 1, 0, 0, 0) }.timeInMillis
            datePicker.maxDate = Calendar.getInstance().apply { set(2100, Calendar.DECEMBER, 31, 23, 59, 59) }.timeInMillis
        }.show()
    }

    val palette = LocalMyMoonTextPalette.current
    val scrimColor = remember(palette) {
        lerp(Color(0xFF050608), palette.elevatedCardSurface.copy(alpha = 1f), 0.58f).copy(alpha = 0.92f)
    }

    BackHandler(onBack = onDismiss)

    Box(Modifier.fillMaxSize().background(scrimColor).clickable(remember { MutableInteractionSource() }, null, onClick = onDismiss)) {
        LovedOneBackdropStars(Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp)) {
            Surface(
                color = palette.elevatedCardSurface, shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, palette.outerHeroBorder),
                modifier = Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, null, onClick = {}),
            ) {
                Column(Modifier.fillMaxSize()) {
                    Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 16.dp, top = 14.dp, bottom = 10.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(k10bCopy.lovedOneTitle, color = LunariumColors.AccentGold, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(2.dp))
                            Text(k10bCopy.lovedOneSubtitle, color = palette.muted, fontSize = 12.sp, lineHeight = 16.sp)
                        }
                        LunariumModalActionPair(topic = ModalHelpTopic.LOVED_ONE_FORECAST, lang = lang, onClose = onDismiss)
                    }

                    Column(
                        modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        MyMoonLovedOneFormCard(
                            recipientName, dateField, showError, isRu, activeLens, recipientGender,
                            strings, k10bCopy, k10cCopy,
                            onNameChange = { recipientName = it; savedToGallery = false; actionError = false },
                            onDateFieldChange = { dateField = it; showError = false },
                            onSubmitDate = { submitDate(dateField.text) },
                            onOpenPicker = ::openPicker,
                            onSelectLens = { activeLens = it; savedToGallery = false; actionError = false },
                            onSelectGender = { recipientGender = it; savedToGallery = false; actionError = false },
                        )

                        if (isCalculating) {
                            HorizontalDivider(color = palette.divider)
                            LovedOneMoonShimmerPanel(k10cCopy.friendCalculatingShimmer, reducedMotion)
                        }

                        val eval = evaluation; val syn = synthesis
                        AnimatedVisibility(!isCalculating && eval != null && syn != null, enter = fadeIn(tween(if (reducedMotion) 120 else 360))) {
                            if (eval != null && syn != null) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    HorizontalDivider(color = palette.divider)
                                    LovedOneEvaluatedBody(eval, syn, recipientName, activeLens, recipientGender, pureAstronomy, lang, strings, copy, k10bCopy, k10cCopy)
                                }
                            }
                        }
                    }

                    val eval = evaluation; val syn = synthesis
                    HorizontalDivider(color = palette.divider)
                    LovedOneActionFooter(
                        enabled = !isCalculating && eval != null && syn != null,
                        savedToGallery = savedToGallery, actionError = actionError, copy = copy, k10bCopy = k10bCopy,
                        onSave = {
                            if (eval != null && syn != null) {
                                LunariumHaptics.tickSoftTap(view)
                                val data = DailyVerdictCardData(recipientName, todayMillis, eval, syn, pureAstronomy, lang = lang, lens = activeLens, gender = recipientGender)
                                val ok = DailyVerdictCardExporter.saveToGallery(context, data, strings, copy, k10bCopy)
                                savedToGallery = ok; actionError = !ok
                            }
                        },
                        onShare = {
                            if (eval != null && syn != null) {
                                LunariumHaptics.tickSoftTap(view)
                                val data = DailyVerdictCardData(recipientName, todayMillis, eval, syn, pureAstronomy, lang = lang, lens = activeLens, gender = recipientGender)
                                actionError = !DailyVerdictCardExporter.shareCard(context, data, strings, copy, k10bCopy)
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun LovedOneEvaluatedBody(
    eval: BirthDateEvaluation, synthesis: PersonalDailySynthesis, recipientName: String,
    activeLens: VerdictFocusLens, recipientGender: ProfileGender, pureAstronomy: Boolean,
    lang: AppLanguage, strings: LunariumStrings, copy: MyMoonK10Copy, k10bCopy: MyMoonK10bCopy, k10cCopy: MyMoonK10cCopy,
) {
    val palette = LocalMyMoonTextPalette.current
    val phaseName = strings.phases[eval.moonInfo.nameIndex.coerceIn(0, strings.phases.lastIndex)]
    recipientName.trim().takeIf { it.isNotEmpty() }?.let {
        Text("${k10bCopy.lovedOneForPrefix} $it", color = LunariumColors.AccentGold, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
    Row(
        modifier = Modifier.fillMaxWidth().background(palette.cardSurface, RoundedCornerShape(14.dp))
            .border(0.7.dp, palette.outerCardBorder, RoundedCornerShape(14.dp)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        MoonDiskCanvas(eval.moonInfo.phase, eval.moonInfo.illum, diskSize = 86.dp, accessibilityLabel = phaseName, interactive = false, animateIdle = false)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(formatShortDate(eval.noonMillis, lang), color = palette.muted, fontSize = 11.5.sp)
            Text(phaseName, color = palette.primary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text("${strings.illum}: ${formatPercent(eval.moonInfo.illum)}", color = palette.secondary, fontSize = 12.sp)
        }
    }

    val lensComp = remember(synthesis, activeLens) { MyMoonLensVerdictMath.computeLensVerdict(synthesis, activeLens) }
    val threePart = remember(lang, recipientGender, lensComp, pureAstronomy) {
        MyMoonK10cVerdictCopy.buildVerdictThreePart(lang, recipientGender, lensComp, pureAstronomy)
    }
    Column(
        modifier = Modifier.fillMaxWidth().background(palette.cardSurface, RoundedCornerShape(14.dp))
            .border(0.8.dp, palette.outerHeroBorder, RoundedCornerShape(14.dp)).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text(k10cCopy.lensLabels[activeLens].orEmpty(), color = LunariumColors.AccentGold, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            Text("${lensComp.scorePercent}%", color = LunariumColors.AccentGold, fontSize = 15.sp, fontWeight = FontWeight.Bold, style = TextStyle(fontFeatureSettings = "tnum"))
        }
        VerdictThreePartSection(threePart = threePart)
    }

    val bio = synthesis.biorhythm
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        LovedOneBioMiniBadge(copy.physicalLabel, bio.physicalPercent, LunariumColors.AccentGold, Modifier.weight(1f))
        LovedOneBioMiniBadge(copy.emotionalLabel, bio.emotionalPercent, Color(0xFF8FB8DE), Modifier.weight(1f))
        LovedOneBioMiniBadge(copy.intellectualLabel, bio.intellectualPercent, Color(0xFFB8A9E8), Modifier.weight(1f))
    }

    if (!pureAstronomy && copy.majorArcana.isNotEmpty()) {
        val arcana = copy.majorArcana[synthesis.arcanaIndex % copy.majorArcana.size]
        Column(
            modifier = Modifier.fillMaxWidth().background(palette.cardSurface, RoundedCornerShape(12.dp))
                .border(0.6.dp, palette.outerCardBorder, RoundedCornerShape(12.dp)).padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text("${k10bCopy.tarotSectionTitle}: ${arcana.numeral} · ${arcana.name}", color = LunariumColors.AccentGold, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(arcana.insight, color = palette.secondary, fontSize = 12.sp, fontStyle = FontStyle.Italic, lineHeight = 17.sp)
        }
    }
}

@Composable
private fun LovedOneActionFooter(
    enabled: Boolean, savedToGallery: Boolean, actionError: Boolean, copy: MyMoonK10Copy, k10bCopy: MyMoonK10bCopy,
    onSave: () -> Unit, onShare: () -> Unit,
) {
    val palette = LocalMyMoonTextPalette.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (savedToGallery) Text(k10bCopy.savedToGalleryHint, color = LunariumColors.AccentGold, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        else if (actionError) Text(copy.passportError, color = Color(0xFFFF8A8A), fontSize = 12.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = onSave, enabled = enabled, shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, LunariumColors.AccentGold.copy(alpha = if (enabled) 0.52f else 0.22f)),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = palette.insetSurface, contentColor = LunariumColors.AccentGold, disabledContentColor = palette.muted.copy(alpha = 0.5f)),
                contentPadding = PaddingValues(vertical = 12.dp), modifier = Modifier.weight(1f),
            ) { Text(k10bCopy.saveForecastButton, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            OutlinedButton(
                onClick = onShare, enabled = enabled, shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, LunariumColors.AccentGold.copy(alpha = if (enabled) 0.72f else 0.25f)),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = LunariumColors.AccentGold.copy(alpha = if (enabled) 0.18f else 0.06f), contentColor = LunariumColors.AccentGold, disabledContentColor = palette.muted.copy(alpha = 0.5f)),
                contentPadding = PaddingValues(vertical = 12.dp), modifier = Modifier.weight(1f),
            ) { Text(k10bCopy.shareForecastButton, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) }
        }
    }
}
