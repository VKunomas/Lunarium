package app.lunarium.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.LunarCalendarMath
import app.lunarium.domain.astronomy.ProfileGender
import app.lunarium.domain.astronomy.VerdictFocusLens
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.i18n.MyMoonK10bCopy
import app.lunarium.ui.i18n.MyMoonK10cCopy
import app.lunarium.ui.theme.LocalMyMoonTextPalette
import app.lunarium.ui.theme.LunariumColors

/**
 * Friend's Forecast form card (name, birthday, 4 lenses, gender chip) plus moonlight calculation shimmer.
 */
@Composable
fun MyMoonLovedOneFormCard(
    recipientName: String,
    dateField: TextFieldValue,
    showError: Boolean,
    isRu: Boolean,
    activeLens: VerdictFocusLens,
    recipientGender: ProfileGender,
    strings: LunariumStrings,
    k10bCopy: MyMoonK10bCopy,
    k10cCopy: MyMoonK10cCopy,
    onNameChange: (String) -> Unit,
    onDateFieldChange: (TextFieldValue) -> Unit,
    onSubmitDate: () -> Unit,
    onOpenPicker: () -> Unit,
    onSelectLens: (VerdictFocusLens) -> Unit,
    onSelectGender: (ProfileGender) -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val palette = LocalMyMoonTextPalette.current
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = palette.primary.copy(alpha = 0.92f),
        unfocusedTextColor = palette.primary.copy(alpha = 0.78f),
        focusedBorderColor = LunariumColors.AccentGold,
        unfocusedBorderColor = palette.innerBorder,
        focusedContainerColor = palette.insetSurface,
        unfocusedContainerColor = palette.insetSurface,
        cursorColor = LunariumColors.AccentGold,
    )

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = recipientName,
            onValueChange = { onNameChange(it.take(40)) },
            label = { Text(k10bCopy.lovedOneNameLabel, color = palette.muted, fontSize = 12.sp) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
            colors = fieldColors, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth(),
        )
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
            OutlinedTextField(
                value = dateField,
                onValueChange = { next ->
                    val formatted = if (isRu) LunarCalendarMath.formatAutoHyphenRuInput(next.text, dateField.text) else next.text.take(10)
                    val updated = if (formatted == next.text) next else {
                        val cursor = if (isRu) LunarCalendarMath.mapFormattedCursor(next.text, next.selection.end, formatted) else next.selection.end.coerceIn(0, formatted.length)
                        TextFieldValue(formatted, TextRange(cursor))
                    }
                    onDateFieldChange(updated)
                },
                placeholder = { Text(strings.birthdayPlaceholder, color = palette.muted, fontSize = 14.sp) },
                singleLine = true, isError = showError,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onSubmitDate() }),
                trailingIcon = { IconButton(onClick = onOpenPicker) { Icon(LunariumIcons.CalendarTab, strings.pickDateCd, tint = palette.muted, modifier = Modifier.size(20.dp)) } },
                colors = fieldColors, shape = RoundedCornerShape(10.dp), modifier = Modifier.weight(1f),
            )
            OutlinedButton(
                onClick = onSubmitDate, shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, LunariumColors.AccentGold.copy(alpha = 0.50f)),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = LunariumColors.AccentGold.copy(alpha = 0.16f), contentColor = LunariumColors.AccentGold),
                contentPadding = PaddingValues(horizontal = 15.dp, vertical = 14.dp),
            ) { Text(strings.birthdayShow, fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
        }
        if (showError) Text(strings.birthdayInvalid, color = Color(0xFFFF8A8A), fontSize = 12.sp)

        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(k10cCopy.friendLensLabel, color = palette.muted, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                VerdictFocusLens.entries.forEach { lens ->
                    val selected = lens == activeLens
                    Box(
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                            .background(if (selected) LunariumColors.AccentGold.copy(alpha = 0.18f) else palette.insetSurface)
                            .border(0.9.dp, if (selected) LunariumColors.AccentGold.copy(alpha = 0.72f) else palette.innerBorder, RoundedCornerShape(10.dp))
                            .clickable(role = Role.Tab) { if (activeLens != lens) { LunariumHaptics.tickLensDetent(view); onSelectLens(lens) } }
                            .padding(horizontal = 4.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = k10cCopy.lensLabels[lens].orEmpty(),
                            color = if (selected) LunariumColors.AccentGold else palette.muted,
                            fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
                            maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text(k10cCopy.friendGenderLabel, color = palette.muted, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ProfileGender.entries.forEach { gender ->
                    val selected = gender == recipientGender
                    Box(
                        modifier = Modifier.widthIn(min = 38.dp).clip(RoundedCornerShape(10.dp))
                            .background(if (selected) LunariumColors.AccentGold.copy(alpha = 0.18f) else palette.insetSurface)
                            .border(0.9.dp, if (selected) LunariumColors.AccentGold.copy(alpha = 0.72f) else palette.innerBorder, RoundedCornerShape(10.dp))
                            .clickable(role = Role.RadioButton) { if (recipientGender != gender) { LunariumHaptics.tickSoftTap(view); onSelectGender(gender) } }
                            .padding(horizontal = 11.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(k10cCopy.genderShortChips[gender].orEmpty(), color = if (selected) LunariumColors.AccentGold else palette.secondary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
internal fun LovedOneMoonShimmerPanel(label: String, reducedMotion: Boolean) {
    val palette = LocalMyMoonTextPalette.current
    val shift = if (reducedMotion) 0.5f else rememberInfiniteTransition(label = "moonShimmer").animateFloat(
        initialValue = -0.35f, targetValue = 1.35f,
        animationSpec = infiniteRepeatable(tween(950, easing = LinearEasing), RepeatMode.Restart),
        label = "shimmerX",
    ).value
    val barBase = palette.insetSurface
    Column(
        modifier = Modifier.fillMaxWidth().background(palette.cardSurface, RoundedCornerShape(16.dp))
            .border(0.8.dp, palette.outerHeroBorder, RoundedCornerShape(16.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(label, color = LunariumColors.AccentGold, fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
        listOf(1.0f, 0.84f, 0.68f).forEach { frac ->
            Box(
                modifier = Modifier.fillMaxWidth(frac).height(11.dp).background(
                    Brush.linearGradient(
                        listOf(barBase, LunariumColors.AccentGold.copy(alpha = 0.30f), barBase),
                        Offset((shift - 0.35f) * 650f, 0f), Offset((shift + 0.35f) * 650f, 0f),
                    ),
                    RoundedCornerShape(6.dp),
                ),
            )
        }
    }
}

@Composable
internal fun LovedOneBackdropStars(modifier: Modifier = Modifier) {
    val palette = LocalMyMoonTextPalette.current
    Canvas(modifier = modifier) {
        var seed = 0x5A3E7B1C9D2F4A81L
        repeat(42) { idx ->
            seed = seed * 6364136223846793005L + 1442695040888963407L
            val x = (((seed ushr 16) and 0xFFFF).toFloat() / 65535f) * size.width
            seed = seed * 6364136223846793005L + 1442695040888963407L
            val y = (((seed ushr 16) and 0xFFFF).toFloat() / 65535f) * size.height
            val color = if (idx % 4 == 0) LunariumColors.AccentGold else palette.secondary
            drawCircle(color.copy(alpha = 0.18f + (idx % 5) * 0.06f), if (idx % 6 == 0) 1.8.dp.toPx() else 1.1.dp.toPx(), Offset(x, y))
        }
    }
}

@Composable
internal fun LovedOneBioMiniBadge(label: String, percent: Int, accent: Color, modifier: Modifier = Modifier) {
    val palette = LocalMyMoonTextPalette.current
    Column(
        modifier = modifier.background(palette.insetSurface, RoundedCornerShape(10.dp))
            .border(0.7.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(10.dp)).padding(horizontal = 8.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, color = palette.muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("${percent.coerceIn(0, 100)}%", color = accent, fontSize = 14.sp, fontWeight = FontWeight.Bold, style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"))
    }
}
