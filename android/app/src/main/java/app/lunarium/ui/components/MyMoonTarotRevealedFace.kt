package app.lunarium.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.ui.theme.LocalMyMoonTextPalette

/**
 * Gilded Major Arcana revealed card face showing compact Tarot artwork, copy column,
 * and zero-jitter post-flip golden bloom on the top-right Sanctuary expand button.
 */
@Composable
internal fun MyMoonTarotRevealedFace(
    arcanaIndex: Int,
    sectionTitle: String,
    numeral: String,
    name: String,
    insight: String,
    mysticDetail: String?,
    detailCd: String,
    sanctuaryHint: String?,
    sanctuaryGlow: Float,
    reducedMotion: Boolean,
    onOpenDetail: () -> Unit,
) {
    val textPalette = LocalMyMoonTextPalette.current
    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LunarTarotArcanaArt(
            arcanaIndex = arcanaIndex,
            romanNumeral = numeral,
            modifier = Modifier
                .width(100.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(10.dp)),
            compact = true,
        )
        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
            Column(modifier = Modifier.fillMaxSize()) {
                Text(
                    text = sectionTitle.uppercase(),
                    color = Color(0xFFF4D994).copy(alpha = 0.94f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.1.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.Start)
                        .padding(end = 38.dp),
                )
                Spacer(Modifier.height(7.dp))
                Text(
                    text = name,
                    color = textPalette.primary,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 20.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(5.dp))
                Text(
                    text = insight,
                    color = textPalette.secondary.copy(alpha = 0.96f),
                    fontSize = if (mysticDetail != null) 12.sp else 13.sp,
                    fontStyle = FontStyle.Italic,
                    lineHeight = if (mysticDetail != null) 16.sp else 17.5.sp,
                    maxLines = if (mysticDetail != null) 2 else 4,
                    overflow = TextOverflow.Ellipsis,
                )
                if (mysticDetail != null) {
                    Spacer(Modifier.weight(1f, fill = false))
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0x8A2A1A11), RoundedCornerShape(9.dp))
                            .border(0.85.dp, Color(0x70F2D28E), RoundedCornerShape(9.dp))
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = mysticDetail,
                            color = textPalette.primary.copy(alpha = 0.94f),
                            fontSize = 11.sp,
                            lineHeight = 14.5.sp,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.align(Alignment.TopEnd),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (sanctuaryHint != null) {
                    AmbientCueMicroHint(
                        text = sanctuaryHint,
                        alpha = if (reducedMotion) 1f else 0.78f + 0.22f * sanctuaryGlow,
                        onClick = onOpenDetail,
                    )
                }
                Box(modifier = Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.size(32.dp)) {
                        val g = sanctuaryGlow.coerceIn(0f, 1f)
                        if (g <= 0.01f) return@Canvas
                        val haloR = size.minDimension * 0.95f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFFFFE49C).copy(alpha = 0.48f * g), Color.Transparent),
                                center = center,
                                radius = haloR,
                            ),
                            radius = haloR,
                        )
                    }
                    AmbientGoldPulseRing(pulse = sanctuaryGlow, targetDiameter = 32.dp)
                    LunariumExpandCircleButton(contentDescription = detailCd, onClick = onOpenDetail)
                }
            }
        }
    }
}
