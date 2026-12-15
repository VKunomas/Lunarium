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
import app.lunarium.domain.astronomy.LunarReminderCategory
import app.lunarium.ui.i18n.LunariumNotificationCopy
import app.lunarium.ui.i18n.notificationCopyFor
import app.lunarium.widget.LunariumWidgetUpdater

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
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_TAB, "MOON")
        }
        val contentPi = PendingIntent.getActivity(
            context,
            NOTIF_ID,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(context, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(context)
        }
        val notification = builder
            .setSmallIcon(R.drawable.ic_stat_moon)
            .setContentTitle(copy.notificationTitle(category))
            .setContentText(copy.notificationBody(category, eventEpochMillis, config.normalizedLeadHours, lang))
            .setContentIntent(contentPi)
            .setAutoCancel(true)
            .build()

        manager.notify(NOTIF_ID, notification)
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
        private const val ACTION_QUICKBOOT_POWERON = "android.intent.action.QUICKBOOT_POWERON"
    }
}
