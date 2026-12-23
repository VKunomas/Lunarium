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
import app.lunarium.data.CopyCoreStore
import app.lunarium.data.CopyInstallSalt
import app.lunarium.data.LunarCalibrationStore
import app.lunarium.data.UserProfilePrefs
import app.lunarium.data.UserProfileState
import app.lunarium.domain.astronomy.IntradayLunarWindow
import app.lunarium.domain.astronomy.LunarCalendarMath
import app.lunarium.domain.astronomy.LunarReminderCategory
import app.lunarium.domain.astronomy.LunarReminderConfig
import app.lunarium.domain.astronomy.MyMoonBiorhythmMath
import app.lunarium.domain.astronomy.PerceptionMode
import app.lunarium.domain.astronomy.PersonalResonanceMath
import app.lunarium.domain.astronomy.PersonalTarotMath
import app.lunarium.domain.copy.CopyDay
import app.lunarium.domain.copy.CopySeed
import app.lunarium.domain.copy.CopySurface
import app.lunarium.domain.copy.DailyPersonalContextBuilder
import app.lunarium.ui.i18n.AppLanguage
import app.lunarium.ui.i18n.LunariumNotificationCopy
import app.lunarium.ui.i18n.PushAstronomyFacts
import app.lunarium.ui.i18n.PushCopyEngine
import app.lunarium.ui.i18n.PushCopySelection
import app.lunarium.ui.i18n.PushEventKind
import app.lunarium.ui.i18n.formatDateTime
import app.lunarium.ui.i18n.notificationCopyFor
import app.lunarium.widget.LunariumWidgetUpdater
import java.util.Calendar
import java.util.TimeZone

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

        // Single source of truth for Science / Rhythm / Mystic framing.
        val profile = UserProfilePrefs.load(context)
        val perceptionMode = profile.perceptionMode
        val config = LunarReminderPrefs.loadConfig(context)
        val nowMillis = System.currentTimeMillis()
        val today = CopyDay.localEpochDay(nowMillis, TimeZone.getDefault())
        val store = CopyCoreStore(context)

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

        val selection = selectCopy(
            context = context,
            store = store,
            profile = profile,
            perceptionMode = perceptionMode,
            category = category,
            eventEpochMillis = eventEpochMillis,
            config = config,
            copy = copy,
            lang = lang,
            nowMillis = nowMillis,
            today = today,
        )

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(context, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(context)
        }
        val notification = builder
            .setSmallIcon(R.drawable.ic_stat_moon)
            .setContentTitle(selection.title)
            .setContentText(selection.body)
            .setStyle(Notification.BigTextStyle().bigText(selection.body))
            .setContentIntent(contentPi)
            .setAutoCancel(true)
            .build()

        manager.notify(notifId, notification)
        store.recordExposure(
            surface = selection.surface,
            variantId = selection.bodyId,
            form = selection.form,
            axis = selection.axis,
            tone = selection.tone,
            today = today,
        )
        selection.bridgeSelection?.let { bridge ->
            store.recordExposure(
                surface = CopySurface.ARCANA_BRIDGE,
                variantId = bridge.id,
                form = bridge.form,
                axis = bridge.axis,
                tone = bridge.tone,
                today = today,
            )
        }
    }

    @Suppress("LongParameterList")
    private fun selectCopy(
        context: Context,
        store: CopyCoreStore,
        profile: UserProfileState,
        perceptionMode: PerceptionMode,
        category: LunarReminderCategory,
        eventEpochMillis: Long,
        config: LunarReminderConfig,
        copy: LunariumNotificationCopy,
        lang: AppLanguage,
        nowMillis: Long,
        today: Int,
    ): PushCopySelection {
        val installSalt = CopyInstallSalt.get(context)
        val birthEpochDay = CopyDay.civilEpochDay(profile.birthYmd)
        val personSeed = CopySeed.personSeed(birthEpochDay, installSalt)
        val counts14d = store.recent14dCounts(today)
        val learning = store.loadLearningProfile()
        val excludeIds = store.todayUsedIds(today)
        val todayUsedForms = store.todayUsedForms(today)

        val eventKind = PushEventKind.fromCategory(category)
        if (eventKind != null) {
            val surface = CopySurface.PUSH_EVENT
            return PushCopyEngine.selectEventPush(
                kind = eventKind,
                personSeed = personSeed,
                localEpochDay = today,
                mode = perceptionMode,
                lang = lang,
                whenText = formatDateTime(eventEpochMillis, lang),
                leadText = copy.formatLead(config.normalizedLeadHours, lang),
                recentIds = store.recentIds(surface, today),
                avoidForms = store.avoidForms(surface, today),
                excludeIds = excludeIds,
                excludeForms = todayUsedForms,
                learning = learning,
                recentForms14d = counts14d.forms,
                recentAxes14d = counts14d.axes,
                total14d = counts14d.total,
            )
        }

        val surface = if (category == LunarReminderCategory.DAILY_IMPULSE_SECOND) {
            CopySurface.PUSH_PM
        } else {
            CopySurface.PUSH_AM
        }
        val birthNoonMillis = profile.birthYmd?.let {
            LunarCalendarMath.parseAndValidateBirthDate(it, isRussianFormat = false)
        }
        val astro = PushAstronomyFacts.fromEpochMillis(nowMillis)
        val resonance = PersonalResonanceMath.computeSnapshot(profile.birthYmd, nowMillis)
        val biorhythm = birthNoonMillis?.let {
            MyMoonBiorhythmMath.compute(it, nowMillis, curveDays = 3)
        }
        val localHour = Calendar.getInstance().apply { timeInMillis = nowMillis }.get(Calendar.HOUR_OF_DAY)
        val window = IntradayLunarWindow.forHour(localHour)
        val calibrationKey = runCatching {
            LunarCalibrationStore(context).loadToday(formatLocalYmd(nowMillis))?.stateTag?.key
        }.getOrNull()
        val arcanaIndex = if (perceptionMode == PerceptionMode.MYSTIC && birthNoonMillis != null) {
            PersonalTarotMath.computeDailySynthesis(birthNoonMillis, nowMillis).arcanaIndex
        } else {
            null
        }
        val dailyContext = DailyPersonalContextBuilder.build(
            personSeed = personSeed,
            birthEpochDay = birthEpochDay,
            localEpochDay = today,
            phaseIndex = astro.phaseIndex,
            lunarDay = astro.lunarDay,
            illumination = astro.illumPercent / 100.0,
            daysToReturn = resonance?.daysUntilNextReturn,
            biorhythmSnapshot = biorhythm,
            windowKey = window.key,
            perceptionModeKey = perceptionMode.name,
            voiceKey = profile.guidanceVoice.key,
            calibrationStateKey = calibrationKey,
            dailyArcanaIndex = arcanaIndex,
            learning = learning,
        )
        return PushCopyEngine.selectDailyPush(
            surface = surface,
            context = dailyContext,
            mode = perceptionMode,
            lang = lang,
            astro = astro,
            recentIds = store.recentIds(surface, today),
            avoidForms = store.avoidForms(surface, today),
            excludeIds = excludeIds,
            excludeForms = todayUsedForms,
            learning = learning,
            recentForms14d = counts14d.forms,
            recentAxes14d = counts14d.axes,
            total14d = counts14d.total,
            bridgeRecentIds = store.recentIds(CopySurface.ARCANA_BRIDGE, today),
            bridgeAvoidForms = store.avoidForms(CopySurface.ARCANA_BRIDGE, today) + todayUsedForms,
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
