package app.lunarium.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.ui.i18n.MyMoonK10Copy
import app.lunarium.ui.screens.GlassCard
import app.lunarium.ui.theme.LunariumColors

/**
 * Muted locked preview badges shown in My Moon before a birth date is entered.
 */
@Composable
fun MyMoonEmptyPreview(
    pureAstronomy: Boolean,
    copy: MyMoonK10Copy,
    modifier: Modifier = Modifier,
) {
    val badges = if (pureAstronomy) {
        listOf(copy.biorhythmBadge, copy.passportBadge)
    } else {
        listOf(copy.horoscopeBadge, copy.tarotBadge, copy.biorhythmBadge, copy.passportBadge)
    }

    Box(modifier = modifier.fillMaxWidth()) {
        GlassCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                badges.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        pair.forEach { label ->
                            LockedPreviewBadge(
                                label = label,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = copy.emptyUnlockHint,
                color = LunariumColors.Muted,
                fontSize = 12.sp,
                lineHeight = 17.sp,
            )
        }
    }
}

@Composable
private fun LockedPreviewBadge(
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = Color(0x3D121728),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, LunariumColors.Border.copy(alpha = 0.70f)),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Canvas(modifier = Modifier.size(13.dp)) {
                val stroke = 1.2.dp.toPx()
                val shackle = Path().apply {
                    moveTo(size.width * 0.30f, size.height * 0.46f)
                    lineTo(size.width * 0.30f, size.height * 0.30f)
                    cubicTo(
                        size.width * 0.30f, size.height * 0.12f,
                        size.width * 0.70f, size.height * 0.12f,
                        size.width * 0.70f, size.height * 0.30f,
                    )
                    lineTo(size.width * 0.70f, size.height * 0.46f)
                }
                val tint = LunariumColors.Muted.copy(alpha = 0.72f)
                drawPath(shackle, tint, style = Stroke(width = stroke, cap = StrokeCap.Round))
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(size.width * 0.19f, size.height * 0.46f),
                    size = Size(size.width * 0.62f, size.height * 0.42f),
                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                    style = Stroke(width = stroke),
                )
            }
            Text(
                text = label,
                color = LunariumColors.Muted.copy(alpha = 0.88f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
