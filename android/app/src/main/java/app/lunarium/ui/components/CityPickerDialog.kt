package app.lunarium.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.OfflineCity
import app.lunarium.domain.astronomy.OfflineCityMath
import app.lunarium.domain.copy.RussianMorphology
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.ModalHelpTopic
import app.lunarium.ui.i18n.astroCopyFor
import app.lunarium.ui.theme.LunariumColors
import java.util.Locale

@Composable
fun CityPickerDialog(
    cities: List<OfflineCity>,
    selectedCityId: String?,
    lang: AppLanguage,
    onSelectCity: (OfflineCity?) -> Unit,
    onDismiss: () -> Unit,
    theme: SettingsTheme? = null,
) {
    val copy = remember(lang) { astroCopyFor(lang) }
    val isRu = lang == AppLanguage.RU
    var query by remember { mutableStateOf("") }
    val filtered = remember(cities, query, isRu) {
        OfflineCityMath.search(cities, query, isRussian = isRu, limit = 60)
    }
    val surfaceColor = theme?.glass ?: LunariumColors.SurfaceElevated
    val borderColor = theme?.border ?: LunariumColors.Border
    val accentColor = theme?.accent ?: LunariumColors.AccentGold
    val fieldBgColor = theme?.trackBg ?: LunariumColors.Bg
    val rowBgColor = theme?.cardGlass ?: Color(0x08FFFFFF)
    val clearColor = theme?.accent ?: LunariumColors.ScrubGold

    LunariumDimmerDialog(onDismiss = onDismiss) { requestDismiss ->
        Surface(
            color = surfaceColor,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.fillMaxWidth().widthIn(max = 440.dp).systemBarsPadding().imePadding().padding(horizontal = 20.dp).heightIn(max = 520.dp),
        ) {
            Column(
                Modifier.fillMaxWidth().then(if (theme != null) Modifier.settingsTopGlow(theme.glow) else Modifier).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(copy.cityPickerTitle, color = LunariumColors.Text, fontSize = 18.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(end = 6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (selectedCityId != null) {
                            TextButton(
                                onClick = { onSelectCity(null); requestDismiss() },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                            ) {
                                Text(copy.clearLabel, color = clearColor, fontSize = 12.sp, maxLines = 1, softWrap = false)
                            }
                        }
                        LunariumModalActionPair(topic = ModalHelpTopic.CITY_PICKER, lang = lang, onClose = requestDismiss)
                    }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(copy.citySearchHint, color = LunariumColors.Muted, fontSize = 13.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = LunariumColors.Text,
                        unfocusedTextColor = LunariumColors.Text,
                        focusedBorderColor = accentColor,
                        unfocusedBorderColor = borderColor,
                        focusedContainerColor = fieldBgColor,
                        unfocusedContainerColor = fieldBgColor,
                        cursorColor = accentColor,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (filtered.isEmpty()) {
                    Box(Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
                        Text(copy.cityNoMatches, color = LunariumColors.Muted, fontSize = 13.sp)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f, fill = false).heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(filtered, key = { it.id }) { city ->
                            val selected = city.id == selectedCityId
                            val altName = if (isRu) city.nameEn else city.nameRu
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) accentColor.copy(alpha = 0.14f) else rowBgColor)
                                    .border(1.dp, if (selected) accentColor else borderColor, RoundedCornerShape(12.dp))
                                    .clickable { onSelectCity(city); requestDismiss() }
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = city.displayName(isRu),
                                        color = if (selected) accentColor else LunariumColors.Text,
                                        fontSize = 14.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    )
                                    Text(
                                        text = "$altName · ${city.timeZoneId}",
                                        color = LunariumColors.Muted,
                                        fontSize = 11.sp,
                                    )
                                }
                                Text(
                                    text = if (isRu) "${RussianMorphology.formatDecimalRu(city.latDeg, 1)}°, ${RussianMorphology.formatDecimalRu(city.lonDeg, 1)}°" else String.format(Locale.US, "%.1f°, %.1f°", city.latDeg, city.lonDeg),
                                    color = LunariumColors.Muted,
                                    fontSize = 11.sp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
