package app.lunarium.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import app.lunarium.domain.astronomy.LunarReminderMath
import app.lunarium.domain.astronomy.ScheduledLunarReminder

/**
 * Coalesced single-alarm offline scheduler via [AlarmManager.setAndAllowWhileIdle].
 * Never requests `SCHEDULE_EXACT_ALARM` or `USE_EXACT_ALARM`.
 */
object LunarAlarmScheduler {
    const val ACTION_LUNAR_REMINDER = "app.lunarium.action.LUNAR_REMINDER"
    const val EXTRA_CATEGORY = "lunar_category"
    const val EXTRA_EVENT_KEY = "lunar_event_key"
    const val EXTRA_EVENT_EPOCH = "lunar_event_epoch"
    private const val REQUEST_CODE = 4201

    fun previewNext(
        context: Context,
        nowMillis: Long = System.currentTimeMillis(),
    ): ScheduledLunarReminder? =
        LunarReminderMath.nextReminder(nowMillis, LunarReminderPrefs.loadConfig(context))

    fun reschedule(
        context: Context,
        nowMillis: Long = System.currentTimeMillis(),
    ): ScheduledLunarReminder? {
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return null
        val next = previewNext(appContext, nowMillis)
        if (next == null) {
            cancelExisting(appContext, alarmManager)
            return null
        }

        val intent = Intent(appContext, LunarAlarmReceiver::class.java).apply {
            action = ACTION_LUNAR_REMINDER
            putExtra(EXTRA_CATEGORY, next.category.name)
            putExtra(EXTRA_EVENT_KEY, next.eventKey)
            putExtra(EXTRA_EVENT_EPOCH, next.eventEpochMillis)
        }
        val pi = PendingIntent.getBroadcast(
            appContext,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.triggerAtMillis, pi)
        return next
    }

    private fun cancelExisting(context: Context, alarmManager: AlarmManager) {
        val intent = Intent(context, LunarAlarmReceiver::class.java).apply {
            action = ACTION_LUNAR_REMINDER
        }
        val existing = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (existing != null) {
            alarmManager.cancel(existing)
            existing.cancel()
        }
    }
}
