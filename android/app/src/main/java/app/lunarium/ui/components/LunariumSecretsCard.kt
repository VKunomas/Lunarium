package app.lunarium.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.lunarium.ui.haptics.LunariumHaptics
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunariumStrings
import app.lunarium.ui.theme.LunariumColors

private val SILVER_COPY = Color(0xFFD2D8E4)

@Composable
fun LunariumSecretsCard(strings: LunariumStrings, modifier: Modifier = Modifier) {
    val view = LocalView.current
    val isRu = strings.lang == AppLanguage.RU
    var expanded by remember { mutableStateOf(false) }

    val title = if (isRu) "Секреты Лунариума" else "Secrets of Lunarium"
    val subtitle = if (isRu) "Пасхалки, жесты и виджеты" else "Easter eggs, gestures & widgets"
    val tipsHeader = if (isRu) "Знаете ли вы?" else "Did you know?"
    val mysteryHeader = if (isRu) "Полка тайн" else "Mystery Shelf"

    val tips = remember(isRu) {
        if (isRu) {
            listOf(
                "Проведите по Луне влево или вправо на главном экране — она плавно пройдёт сквозь дни и фазы.",
                "По небу пролетает Спутник-1 со своим радиопульсом, а яркие метеоры оставляют лёгкий тактильный отклик.",
                "Три значка обсерватории вверху Календаря открывают живое Звёздное небо, Телескоп кратеров и Танец Луны.",
                "Вынесите Луну на рабочий стол: удержите пустое место на экране телефона → Виджеты → Лунариум.",
            )
        } else {
            listOf(
                "Scrub the Moon left or right on the main screen to glide smoothly through days and phases.",
                "Sputnik-1 glides across the sky with its radio pulse, and bright meteors leave a gentle tactile ripple.",
                "The 3 observatory icons at the top of Calendar open the live Starry Sky Dome, crater Telescope, and Moon Dance.",
                "Put the Moon on your home screen: long-press an empty spot → Widgets → Lunarium.",
            )
        }
    }

    val riddles = remember(isRu) {
        if (isRu) {
            listOf(
                "Загляните в Лунариум глубокой тихой ночью — небесная сцена отвечает внимательным путникам иначе.",
                "Откройте Луну своего рождения в «Моей Луне» и задержите взгляд на небе, когда над ним плывёт Спутник.",
            )
        } else {
            listOf(
                "Visit Lunarium during the quiet late-night hours — the sky answers patient stargazers a little differently.",
                "Discover your birth Moon in My Moon, and keep watching the sky when Sputnik drifts overhead.",
            )
        }
    }

    Surface(
        color = LunariumColors.SurfaceGlass,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, LunariumColors.Border),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button) {
                LunariumHaptics.tickSoftTap(view)
                expanded = !expanded
            },
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, color = LunariumColors.AccentGold, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(2.dp))
                    Text(subtitle, color = LunariumColors.Muted, fontSize = 12.sp)
                }
                Text(
                    text = if (expanded) "−" else "+",
                    color = LunariumColors.AccentGold,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(start = 12.dp),
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Column(modifier = Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tipsHeader, color = LunariumColors.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    tips.forEach { tip ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("◎", color = SILVER_COPY, fontSize = 12.sp)
                            Text(tip, color = SILVER_COPY, fontSize = 13.sp, lineHeight = 19.sp)
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(mysteryHeader, color = LunariumColors.AccentGold, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    riddles.forEach { riddle ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("✦", color = LunariumColors.AccentGold, fontSize = 12.sp)
                            Text(riddle, color = LunariumColors.Text, fontSize = 13.sp, lineHeight = 19.sp)
                        }
                    }
                }
            }
        }
    }
}
