package app.lunarium.notifications

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import app.lunarium.MainActivity
import app.lunarium.R
import app.lunarium.data.UserProfilePrefs
import app.lunarium.domain.astronomy.IntradayLunarWindow
import app.lunarium.domain.astronomy.LunarReminderCategory
import app.lunarium.domain.astronomy.MoonCalculator
import app.lunarium.ui.i18n.LunariumNotificationCopy
import app.lunarium.ui.i18n.MyMoonK10gCopy
import app.lunarium.ui.i18n.myMoonK10bCopyFor
import app.lunarium.ui.i18n.notificationCopyFor
import app.lunarium.widget.LunariumWidgetUpdater
import java.util.Calendar

class LunarAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        when (action) {
            LunarAlarmScheduler.ACTION_LUNAR_REMINDER -> handleAlarm(context, intent)
            Intent.ACTION_BOOT_COMPLETED,
            ACTION_QUICKBOOT_POWERON,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            -> {
                LunarAlarmScheduler.reschedule(context)
                LunariumWidgetUpdater.updateAll(context)
            }
        }
    }

    private fun handleAlarm(context: Context, intent: Intent) {
        val eventKey = intent.getStringExtra(LunarAlarmScheduler.EXTRA_EVENT_KEY)
        val catName = intent.getStringExtra(LunarAlarmScheduler.EXTRA_CATEGORY)
        val eventEpoch = intent.getLongExtra(LunarAlarmScheduler.EXTRA_EVENT_EPOCH, 0L)
        val category = LunarReminderCategory.entries.firstOrNull { it.name == catName }

        if (eventKey != null && category != null && eventEpoch > 0L) {
            val lastKey = LunarReminderPrefs.getLastFiredEventKey(context)
            if (lastKey != eventKey) {
                postNotification(context, category, eventEpoch)
                LunarReminderPrefs.setLastFiredEventKey(context, eventKey)
            }
        }
        LunariumWidgetUpdater.updateAll(context)
        LunarAlarmScheduler.reschedule(context)
    }

    private fun postNotification(
        context: Context,
        category: LunarReminderCategory,
        eventEpochMillis: Long,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val lang = LunarReminderPrefs.readLanguage(context)
        val copy = notificationCopyFor(lang)
        ensureChannel(manager, copy)

        val config = LunarReminderPrefs.loadConfig(context)
        val openTab = when (category) {
            LunarReminderCategory.LUNAR_RETURN,
            LunarReminderCategory.DAILY_PERSONAL,
            LunarReminderCategory.DAILY_IMPULSE_SECOND,
            -> "MY_MOON"
            else -> "MOON"
        }
        val notifId = when (category) {
            LunarReminderCategory.DAILY_IMPULSE_SECOND -> NOTIF_ID_SECOND_IMPULSE
            LunarReminderCategory.LUNAR_RETURN,
            LunarReminderCategory.DAILY_PERSONAL,
            -> NOTIF_ID_PERSONAL
            else -> NOTIF_ID
        }
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_TAB, openTab)
        }
        val contentPi = PendingIntent.getActivity(
            context,
            notifId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(context, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(context)
        }
        val (title, body) = resolveTitleAndBody(context, category, eventEpochMillis, config, copy, lang)
        val notification = builder
            .setSmallIcon(R.drawable.ic_stat_moon)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setContentIntent(contentPi)
            .setAutoCancel(true)
            .build()

        manager.notify(notifId, notification)
    }

    private fun resolveTitleAndBody(
        context: Context,
        category: LunarReminderCategory,
        eventEpochMillis: Long,
        config: app.lunarium.domain.astronomy.LunarReminderConfig,
        copy: LunariumNotificationCopy,
        lang: app.lunarium.ui.i18n.AppLanguage,
    ): Pair<String, String> {
        if (category == LunarReminderCategory.DAILY_PERSONAL ||
            category == LunarReminderCategory.DAILY_IMPULSE_SECOND
        ) {
            val profile = UserProfilePrefs.load(context)
            val nowMillis = System.currentTimeMillis()
            val localHour = Calendar.getInstance().apply { timeInMillis = nowMillis }.get(Calendar.HOUR_OF_DAY)
            val window = IntradayLunarWindow.forHour(localHour)
            val phaseIndex = MoonCalculator.info(nowMillis).nameIndex
            val k10bCopy = myMoonK10bCopyFor(lang)
            val title = if (profile.pureAstronomy) {
                k10bCopy.dailyVerdictPushPureTitle
            } else {
                "${copy.notificationTitle(category)} · ${MyMoonK10gCopy.windowTitle(window, lang)}"
            }
            val body = MyMoonK10gCopy.dailyImpulseText(
                voice = profile.guidanceVoice,
                window = window,
                phaseIndex = phaseIndex,
                pureAstronomy = profile.pureAstronomy,
                gender = profile.gender,
                lang = lang,
            )
            if (body.isNotBlank()) {
                return title to body
            }
        }
        return copy.notificationTitle(category) to copy.notificationBody(
            category = category,
            eventEpochMillis = eventEpochMillis,
            leadHours = config.normalizedLeadHours,
            lang = lang,
            pureAstronomy = config.pureAstronomy,
        )
    }

    private fun ensureChannel(manager: NotificationManager, copy: LunariumNotificationCopy) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                copy.channelName,
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = copy.channelDesc
            }
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_ID = "lunar_events"
        private const val NOTIF_ID = 4202
        private const val NOTIF_ID_PERSONAL = 4203
        private const val NOTIF_ID_SECOND_IMPULSE = 4204
        private const val ACTION_QUICKBOOT_POWERON = "android.intent.action.QUICKBOOT_POWERON"
    }
}
