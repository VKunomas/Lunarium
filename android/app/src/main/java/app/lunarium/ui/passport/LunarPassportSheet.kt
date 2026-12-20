package app.lunarium.ui.passport

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.BirthDateEvaluation
import app.lunarium.ui.components.LunariumModalActionPair
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.i18n.ModalHelpTopic
import app.lunarium.ui.i18n.MyMoonK10Copy
import app.lunarium.ui.i18n.formatShortDate
import app.lunarium.ui.i18n.localeFor
import app.lunarium.ui.moon.MoonDiskCanvas
import app.lunarium.ui.theme.LocalMyMoonTextPalette
import app.lunarium.ui.theme.LunariumColors
import kotlin.math.floor
import kotlin.math.roundToInt

@Composable
fun LunarPassportSheet(
    evaluation: BirthDateEvaluation,
    birthYmd: String,
    profileName: String,
    strings: LunariumStrings,
    copy: MyMoonK10Copy,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scrimInteraction = remember { MutableInteractionSource() }
    val cardInteraction = remember { MutableInteractionSource() }

    var includeBirthDate by remember { mutableStateOf(false) }
    var savedToGallery by remember { mutableStateOf(false) }
    var actionError by remember { mutableStateOf(false) }
    val isRu = strings.lang == AppLanguage.RU

    val formattedBirthDate = remember(evaluation.noonMillis, strings.lang) { formatShortDate(evaluation.noonMillis, strings.lang) }
    val passportData = remember(profileName, birthYmd, formattedBirthDate, evaluation, includeBirthDate) {
        LunarPassportData(profileName, birthYmd, formattedBirthDate, evaluation, includeBirthDate)
    }

    val palette = LocalMyMoonTextPalette.current
    val scrimColor = remember(palette) {
        lerp(Color(0xFF050608), palette.elevatedCardSurface.copy(alpha = 1f), 0.58f).copy(alpha = 0.92f)
    }

    BackHandler(onBack = onDismiss)

    Box(
        modifier = Modifier.fillMaxSize().background(scrimColor)
            .clickable(interactionSource = scrimInteraction, indication = null, onClick = onDismiss),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Surface(
                color = palette.elevatedCardSurface,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, palette.outerHeroBorder),
                modifier = Modifier.fillMaxSize().clickable(interactionSource = cardInteraction, indication = null, onClick = {}),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 16.dp, top = 14.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(copy.passportTitle, color = LunariumColors.AccentGold, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(2.dp))
                            Text(copy.passportSubtitle, color = palette.muted, fontSize = 12.sp, lineHeight = 16.sp)
                        }
                        LunariumModalActionPair(topic = ModalHelpTopic.LUNAR_PASSPORT, lang = strings.lang, onClose = onDismiss)
                    }
                    Column(
                        modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                    ) {
                        PassportPostcardPreview(data = passportData, strings = strings, copy = copy)
                    }
                    HorizontalDivider(color = palette.divider)
                    PassportActionFooter(
                        includeBirthDate = includeBirthDate,
                        savedToGallery = savedToGallery,
                        actionError = actionError,
                        isRu = isRu,
                        copy = copy,
                        onToggleBirthDate = {
                            LunariumHaptics.tickSoftTap(view)
                            includeBirthDate = it; savedToGallery = false; actionError = false
                        },
                        onSaveToGallery = {
                            LunariumHaptics.tickSoftTap(view)
                            val ok = LunarPassportExporter.saveToGallery(context, passportData, strings, copy)
                            savedToGallery = ok; actionError = !ok
                        },
                        onShare = {
                            LunariumHaptics.tickSoftTap(view)
                            actionError = !LunarPassportExporter.exportAndShare(context, passportData, strings, copy)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun PassportActionFooter(
    includeBirthDate: Boolean,
    savedToGallery: Boolean,
    actionError: Boolean,
    isRu: Boolean,
    copy: MyMoonK10Copy,
    onToggleBirthDate: (Boolean) -> Unit,
    onSaveToGallery: () -> Unit,
    onShare: () -> Unit,
) {
    val palette = LocalMyMoonTextPalette.current
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(copy.includeBirthDateLabel, color = palette.primary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(2.dp))
                Text(copy.privacySafeHint, color = palette.muted, fontSize = 11.sp, lineHeight = 15.sp)
            }
            Switch(
                checked = includeBirthDate,
                onCheckedChange = onToggleBirthDate,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = palette.elevatedCardSurface.copy(alpha = 1f),
                    checkedTrackColor = LunariumColors.AccentGold,
                    uncheckedThumbColor = palette.muted,
                    uncheckedTrackColor = palette.insetSurface,
                ),
            )
        }
        if (savedToGallery) {
            Text(
                text = if (isRu) "Сохранено в галерею" else "Saved to gallery",
                color = LunariumColors.AccentGold,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
            )
        } else if (actionError) {
            Text(copy.passportError, color = Color(0xFFFF8A8A), fontSize = 12.sp)
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PassportFooterButton(
                label = if (isRu) "Сохранить" else "Save",
                containerColor = palette.insetSurface,
                borderAlpha = 0.52f,
                onClick = onSaveToGallery,
                modifier = Modifier.weight(1f),
            )
            PassportFooterButton(
                label = if (isRu) "Поделиться" else "Share",
                containerColor = LunariumColors.AccentGold.copy(alpha = 0.18f),
                borderAlpha = 0.72f,
                onClick = onShare,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun PassportFooterButton(
    label: String,
    containerColor: Color,
    borderAlpha: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, LunariumColors.AccentGold.copy(alpha = borderAlpha)),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = containerColor, contentColor = LunariumColors.AccentGold),
        contentPadding = PaddingValues(vertical = 12.dp),
        modifier = modifier,
    ) {
        Text(label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun PassportPostcardPreview(data: LunarPassportData, strings: LunariumStrings, copy: MyMoonK10Copy) {
    val info = data.evaluation.moonInfo
    val safeIdx = info.nameIndex.coerceIn(0, strings.phases.lastIndex)
    val phaseName = strings.phases[safeIdx]
    val illumPct = (info.illum * 100.0).roundToInt().coerceIn(0, 100)
    val lunarDay = floor(info.age).toInt().coerceIn(0, 29) + 1
    val lunarDayText = String.format(localeFor(strings.lang), copy.passportLunarDayTemplate, lunarDay)
    val poeticLine = strings.birthdayLines[info.nameIndex.coerceIn(0, strings.birthdayLines.lastIndex)]

    val palette = LocalMyMoonTextPalette.current
    val cardCanvasColor = remember(palette) {
        lerp(Color(0xFF050608), palette.elevatedCardSurface.copy(alpha = 1f), 0.72f)
    }

    Box(
        modifier = Modifier.fillMaxWidth().background(cardCanvasColor, RoundedCornerShape(18.dp))
            .border(1.dp, LunariumColors.AccentGold.copy(alpha = 0.55f), RoundedCornerShape(18.dp)).padding(6.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
                .border(0.6.dp, LunariumColors.AccentGold.copy(alpha = 0.25f), RoundedCornerShape(13.dp))
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = copy.passportTitle.uppercase(localeFor(strings.lang)),
                color = LunariumColors.AccentGold, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.2.sp,
            )
            Spacer(Modifier.height(2.dp))
            MoonDiskCanvas(
                phase = info.phase, illum = info.illum, diskSize = 128.dp,
                accessibilityLabel = phaseName, interactive = false, animateIdle = false,
            )
            data.profileName.trim().takeIf { it.isNotEmpty() }?.let { name ->
                Text(name, color = LunariumColors.AccentGold, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
            Text(phaseName, color = palette.primary, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            Text("${strings.illum}: $illumPct% · $lunarDayText", color = palette.muted, fontSize = 12.sp, textAlign = TextAlign.Center)
            Text(
                text = poeticLine, color = LunariumColors.AccentGold, fontSize = 13.sp,
                fontStyle = FontStyle.Italic, textAlign = TextAlign.Center, lineHeight = 18.sp,
            )
            if (data.includeBirthDate && data.formattedBirthDate.isNotBlank()) {
                Text("${copy.passportBornLabel}: ${data.formattedBirthDate}", color = palette.secondary, fontSize = 12.sp)
            }
            HorizontalDivider(color = palette.divider, modifier = Modifier.padding(top = 4.dp))
            Text(copy.passportFooter, color = palette.muted.copy(alpha = 0.8f), fontSize = 10.sp)
        }
    }
}
