package app.lunarium.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.domain.astronomy.TarotDeckCatalog
import app.lunarium.ui.theme.LunariumColors

private val EngravingBgTop = Color(0xFF21150F)
private val EngravingBgMid = Color(0xFF3A271C)
private val BrightTarotGold = Color(0xFFF2D590)

/**
 * Router composable rendering gilded Major Arcana WebP artwork (0..21) with 180° turned rotation,
 * Roman numeral pill, warm espresso-brown harmony glaze, and bright gold hairline border.
 * Falls back to a minimal antique-gold frame with centered Roman numeral when artwork is absent.
 */
@Composable
fun LunarTarotArcanaArt(
    arcanaIndex: Int,
    romanNumeral: String,
    modifier: Modifier = Modifier,
    isTurned: Boolean = false,
    accentGold: Color = BrightTarotGold,
    compact: Boolean = false,
) {
    val idx = arcanaIndex.mod(TarotDeckCatalog.MAJOR_ARCANA_COUNT)
    val art = rememberTarotArtwork(LunarTarotArtworkCache.majorAssetPath(idx), if (compact) 220 else 440)
    val gold = if (accentGold == LunariumColors.AccentGold) BrightTarotGold else accentGold
    Box(modifier = modifier.background(Brush.verticalGradient(listOf(EngravingBgTop, EngravingBgMid, EngravingBgTop)))) {
        if (art != null) {
            Image(
                bitmap = art, contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().graphicsLayer { rotationZ = if (isTurned) 180f else 0f },
            )
            // Warm espresso glaze harmonizing artwork with My Moon leather cards.
            Box(
                modifier = Modifier.fillMaxSize().background(
                    Brush.verticalGradient(listOf(Color(0x284A2D19), Color(0x165C3A20), Color(0x2E362013))),
                ),
            )
            if (isTurned) Box(modifier = Modifier.fillMaxSize().background(Color(0x302A1910)))
            Canvas(modifier = Modifier.fillMaxSize()) {
                val pad = if (compact) 2.5.dp.toPx() else 4.dp.toPx()
                val corner = (if (compact) 7f else 12f).dp.toPx()
                drawRoundRect(
                    color = gold.copy(alpha = 0.82f), topLeft = Offset(pad, pad),
                    size = Size(size.width - pad * 2f, size.height - pad * 2f), cornerRadius = CornerRadius(corner, corner),
                    style = Stroke(width = (if (compact) 0.95f else 1.3f).dp.toPx()),
                )
                drawTarotCornerTicks(
                    inset = pad + (if (compact) 2.5f else 4f).dp.toPx(),
                    tickLen = (if (compact) 6f else 10f).dp.toPx(),
                    color = Color(0xFFFFEAB0).copy(alpha = 0.88f),
                    strokeWidth = (if (compact) 0.9f else 1.2f).dp.toPx(),
                )
            }
            Box(
                modifier = Modifier.align(Alignment.TopCenter).padding(top = if (compact) 4.dp else 8.dp)
                    .clip(RoundedCornerShape(999.dp)).background(Color(0xD424160F))
                    .border(0.85.dp, gold.copy(alpha = 0.80f), RoundedCornerShape(999.dp))
                    .padding(horizontal = if (compact) 6.dp else 9.dp, vertical = if (compact) 1.5.dp else 2.5.dp),
            ) {
                Text(
                    text = romanNumeral, color = Color(0xFFFFEAB0),
                    fontSize = if (compact) 8.5.sp else 10.5.sp, fontWeight = FontWeight.SemiBold,
                    letterSpacing = if (compact) 0.8.sp else 1.4.sp,
                )
            }
        } else {
            if (isTurned) Box(modifier = Modifier.fillMaxSize().background(Color(0x302A1910)))
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width; val h = size.height
                if (w <= 2f || h <= 2f) return@Canvas
                val outerPad = if (compact) 3.5.dp.toPx() else 6.dp.toPx()
                val innerPad = outerPad + (if (compact) 3f else 5f).dp.toPx()
                val corner = (if (compact) 7f else 13f).dp.toPx()
                drawRoundRect(
                    color = gold.copy(alpha = 0.84f), topLeft = Offset(outerPad, outerPad),
                    size = Size(w - outerPad * 2f, h - outerPad * 2f), cornerRadius = CornerRadius(corner, corner),
                    style = Stroke(width = (if (compact) 0.95f else 1.25f).dp.toPx()),
                )
                drawRoundRect(
                    color = gold.copy(alpha = 0.34f), topLeft = Offset(innerPad, innerPad),
                    size = Size(w - innerPad * 2f, h - innerPad * 2f), cornerRadius = CornerRadius((corner - 2f).coerceAtLeast(4f), (corner - 2f).coerceAtLeast(4f)),
                    style = Stroke(width = (if (compact) 0.6f else 0.85f).dp.toPx()),
                )
                drawTarotCornerTicks(
                    inset = outerPad + (if (compact) 3f else 4.5f).dp.toPx(),
                    tickLen = (if (compact) 6f else 10f).dp.toPx(),
                    color = Color(0xFFFFEAB0).copy(alpha = 0.88f),
                    strokeWidth = (if (compact) 0.9f else 1.2f).dp.toPx(),
                )
            }
            Text(
                text = romanNumeral,
                color = Color(0xFFFFEAB0),
                fontSize = if (compact) 16.sp else 26.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = if (compact) 1.5.sp else 2.5.sp,
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}
