package app.lunarium.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import app.lunarium.notifications.LunarAlarmScheduler
import app.lunarium.notifications.LunarReminderPrefs
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.theme.LunariumColors
import kotlinx.coroutines.delay

internal fun shouldShowNotificationPermissionPrompt(
    sdkInt: Int,
    birthYmd: String?,
    showWelcome: Boolean,
    permissionGranted: Boolean,
    alreadyPrompted: Boolean,
): Boolean =
    sdkInt >= Build.VERSION_CODES.TIRAMISU &&
        !birthYmd.isNullOrBlank() &&
        !showWelcome &&
        !permissionGranted &&
        !alreadyPrompted

@Composable
internal fun PostBirthNotificationPermissionGate(
    context: Context,
    lang: AppLanguage,
    birthYmd: String?,
    showWelcome: Boolean,
    suppressForModal: Boolean,
) {
    var showDialog by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) LunarAlarmScheduler.reschedule(context)
    }

    LaunchedEffect(birthYmd, showWelcome, suppressForModal) {
        if (suppressForModal) return@LaunchedEffect
        val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        val shouldShow = shouldShowNotificationPermissionPrompt(
            sdkInt = Build.VERSION.SDK_INT,
            birthYmd = birthYmd,
            showWelcome = showWelcome,
            permissionGranted = granted,
            alreadyPrompted = LunarReminderPrefs.wasNotificationPermissionPrompted(context),
        )
        if (!shouldShow) return@LaunchedEffect
        delay(380L)
        val stillGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (shouldShowNotificationPermissionPrompt(
                sdkInt = Build.VERSION.SDK_INT,
                birthYmd = birthYmd,
                showWelcome = showWelcome,
                permissionGranted = stillGranted,
                alreadyPrompted = LunarReminderPrefs.wasNotificationPermissionPrompted(context),
            )
        ) {
            showDialog = true
        }
    }

    if (showDialog) {
        NotificationPermissionPromptDialog(
            lang = lang,
            onConfirm = {
                LunarReminderPrefs.markNotificationPermissionPrompted(context)
                showDialog = false
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
            onDecline = {
                LunarReminderPrefs.markNotificationPermissionPrompted(context)
                showDialog = false
            },
        )
    }
}

@Composable
internal fun NotificationPermissionPromptDialog(
    lang: AppLanguage,
    onConfirm: () -> Unit,
    onDecline: () -> Unit,
) {
    val isRu = lang == AppLanguage.RU
    val title = if (isRu) "Мягкие лунные напоминания" else "Gentle lunar reminders"
    val body = if (isRu) {
        "Теперь, когда указана дата рождения, Лунариум может бережно напоминать вам о полнолунии, новолунии, затмениях и вашем личном лунном ритме. Вы сможете изменить это в любой момент в настройках."
    } else {
        "Now that your birth date is set, Lunarium can softly notify you about full moons, new moons, eclipses, and your personal lunar rhythm. You can adjust this anytime in Settings."
    }
    val confirmLabel = if (isRu) "Включить" else "Allow"
    val declineLabel = if (isRu) "Не сейчас" else "Not now"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x99060911))
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onDecline),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = LunariumColors.SurfaceElevated,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, LunariumColors.Border),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .clickable(remember { MutableInteractionSource() }, indication = null, onClick = {}),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = title,
                    color = LunariumColors.Text,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = body,
                    color = LunariumColors.AccentSilver,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onDecline,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(declineLabel, color = LunariumColors.Muted, fontSize = 13.sp)
                    }
                    OutlinedButton(
                        onClick = onConfirm,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, LunariumColors.AccentGold.copy(alpha = 0.72f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = LunariumColors.AccentGold.copy(alpha = 0.16f),
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 7.dp),
                    ) {
                        Text(confirmLabel, color = LunariumColors.AccentGold, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
