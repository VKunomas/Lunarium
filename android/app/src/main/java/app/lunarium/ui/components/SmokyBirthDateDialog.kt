package app.lunarium.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.LunarCalendarMath
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.theme.LunariumColors
import app.lunarium.ui.welcome.HybridBirthDatePicker

private val SMOKY_DIALOG_SURFACE = Color(0xD414131A)
private val SMOKY_TITLE_COLOR = Color(0xFFEBE4D6)
private val SMOKY_MUTED_COLOR = Color(0xFFB5A994)
private val SMOKY_TOP_SHEEN = Color(0x18E8D2A0)
private val SMOKY_BORDER_BRUSH = Brush.verticalGradient(
    listOf(
        LunariumColors.AccentGold.copy(alpha = 0.44f),
        LunariumColors.Border.copy(alpha = 0.42f),
        LunariumColors.AccentGold.copy(alpha = 0.16f),
    ),
)

/**
 * Translucent smoky-glass modal wrapping [HybridBirthDatePicker] to replace stock DatePickerDialog.
 */
@Composable
fun SmokyBirthDateDialog(
    initialYmd: String?,
    lang: AppLanguage,
    title: String = if (lang == AppLanguage.RU) "Дата рождения" else "Birth date",
    onConfirm: (year: Int, month1Based: Int, day: Int) -> Unit,
    onDismiss: () -> Unit,
    theme: SettingsTheme? = null,
) {
    val view = LocalView.current
    val isRu = lang == AppLanguage.RU
    var pendingYmd by remember(initialYmd) { mutableStateOf(initialYmd?.takeIf { parseValidYmd(it) != null }) }
    val validSelection = remember(pendingYmd) { pendingYmd?.let(::parseValidYmd) }
    val canConfirm = validSelection != null
    val surfaceColor = theme?.glass ?: SMOKY_DIALOG_SURFACE
    val titleColor = if (theme != null) LunariumColors.Text else SMOKY_TITLE_COLOR
    val mutedColor = if (theme != null) LunariumColors.Muted else SMOKY_MUTED_COLOR
    val accentColor = theme?.accent ?: LunariumColors.AccentGold
    val borderBrush = if (theme != null) {
        Brush.verticalGradient(listOf(theme.accent.copy(alpha = 0.48f), theme.border, theme.accent.copy(alpha = 0.18f)))
    } else {
        SMOKY_BORDER_BRUSH
    }

    LunariumDimmerDialog(onDismiss = onDismiss, scrimAlpha = 0.68f) { requestDismiss ->
        Surface(
            color = surfaceColor,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, borderBrush),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .clickable(remember { MutableInteractionSource() }, indication = null, onClick = {}),
        ) {
            Box(modifier = Modifier.fillMaxWidth().then(if (theme != null) Modifier.settingsTopGlow(theme.glow) else Modifier)) {
                if (theme == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .background(Brush.verticalGradient(listOf(SMOKY_TOP_SHEEN, Color.Transparent))),
                    )
                }
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = title,
                        color = titleColor,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (theme != null) {
                        Surface(
                            color = theme.cardGlass,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, theme.border),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)) {
                                HybridBirthDatePicker(
                                    initialYmd = initialYmd,
                                    lang = lang,
                                    onValidYmdChange = { ymd -> pendingYmd = ymd },
                                )
                            }
                        }
                    } else {
                        HybridBirthDatePicker(
                            initialYmd = initialYmd,
                            lang = lang,
                            onValidYmdChange = { ymd -> pendingYmd = ymd },
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            onClick = {
                                LunariumHaptics.tickSoftTap(view)
                                requestDismiss()
                            },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            Text(if (isRu) "Отмена" else "Cancel", color = mutedColor, fontSize = 13.5.sp)
                        }
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = {
                                val sel = validSelection ?: return@OutlinedButton
                                LunariumHaptics.tickSoftTap(view)
                                onConfirm(sel.first, sel.second, sel.third)
                                requestDismiss()
                            },
                            enabled = canConfirm,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                accentColor.copy(alpha = if (canConfirm) 0.56f else 0.22f),
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = accentColor.copy(alpha = if (canConfirm) 0.16f else 0.05f),
                                contentColor = accentColor,
                                disabledContentColor = mutedColor.copy(alpha = 0.5f),
                            ),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                        ) {
                            Text(if (isRu) "Готово" else "Done", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

private fun parseValidYmd(raw: String): Triple<Int, Int, Int>? {
    val parts = raw.split('-')
    if (parts.size != 3) return null
    val y = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    val d = parts[2].toIntOrNull() ?: return null
    return if (LunarCalendarMath.birthNoonMillis(y, m, d) != null) Triple(y, m, d) else null
}
