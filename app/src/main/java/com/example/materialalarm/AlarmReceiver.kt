package com.example.materialalarm

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

data class AlarmItem(
    val id: Int,
    val hour: Int,
    val minute: Int,
    val enabled: Boolean,
    val daysMask: Int,
    val label: String = "Будильник",
    val soundUri: String = "",
    val soundTitle: String = "Системный будильник",
    val snoozeMinutes: Int = 5,
    val vibrate: Boolean = true,
    val fadeIn: Boolean = true,
    val skipWeekends: Boolean = false,
    val skipHolidays: Boolean = false
)

data class AppSettings(
    val themeMode: Int = 0,
    val useDynamicColor: Boolean = true,
    val paletteId: String = "violet",
    val customHex: String = "#6750A4",
    val pureBlack: Boolean = false,
    val defaultSnooze: Int = 5,
    val defaultVibrate: Boolean = true,
    val defaultFadeIn: Boolean = true,
    val defaultSkipWeekends: Boolean = false,
    val defaultSkipHolidays: Boolean = false,
    val showAnalogLocal: Boolean = true,
    val showAnalogWorld: Boolean = true,
    val analogStyle: Int = 0,
    val appIcon: String = "default",
    val liquidGlass: Boolean = false,
    val wallpaperType: String = "default",
    val wallpaperUri: String = "",
    val liveWallpaperStyle: Int = 0,
    val snowEnabled: Boolean = false,
    val snowIntensity: Int = 1,
    val clockFontStyle: Int = 0,
    val clockFontSize: Int = 1,
    val use24Hour: Boolean = true,
    val showSeconds: Boolean = true,
    val showDate: Boolean = true,
    val cornerRadius: Int = 28,
    val glassAlpha: Int = 1,
    val snowSpeed: Int = 1,
    val snowSize: Int = 1,
    val mascotEnabled: Boolean = true,
    val mascotCount: Int = 3,
    val mascotUri: String = "",
    val mascotSpeed: Int = 1,
    val autoThemeByTime: Boolean = false,
    val lessonNotifications: Boolean = false,
    val lessonNotifyMinutes: Int = 5
)

object AppSettingsStorage {
    private const val PREF = "app_settings_pref"

    fun load(context: Context): AppSettings {
        val p = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        return AppSettings(
            themeMode = p.getInt("themeMode", 0),
            useDynamicColor = p.getBoolean("useDynamicColor", true),
            paletteId = p.getString("paletteId", "violet") ?: "violet",
            customHex = p.getString("customHex", "#6750A4") ?: "#6750A4",
            pureBlack = p.getBoolean("pureBlack", false),
            defaultSnooze = p.getInt("defaultSnooze", 5),
            defaultVibrate = p.getBoolean("defaultVibrate", true),
            defaultFadeIn = p.getBoolean("defaultFadeIn", true),
            defaultSkipWeekends = p.getBoolean("defaultSkipWeekends", false),
            defaultSkipHolidays = p.getBoolean("defaultSkipHolidays", false),
            showAnalogLocal = p.getBoolean("showAnalogLocal", true),
            showAnalogWorld = p.getBoolean("showAnalogWorld", true),
            analogStyle = p.getInt("analogStyle", 0),
            appIcon = p.getString("appIcon", "default") ?: "default",
            liquidGlass = p.getBoolean("liquidGlass", false),
            wallpaperType = p.getString("wallpaperType", "default") ?: "default",
            wallpaperUri = p.getString("wallpaperUri", "") ?: "",
            liveWallpaperStyle = p.getInt("liveWallpaperStyle", 0),
            snowEnabled = p.getBoolean("snowEnabled", false),
            snowIntensity = p.getInt("snowIntensity", 1),
            clockFontStyle = p.getInt("clockFontStyle", 0),
            clockFontSize = p.getInt("clockFontSize", 1),
            use24Hour = p.getBoolean("use24Hour", true),
            showSeconds = p.getBoolean("showSeconds", true),
            showDate = p.getBoolean("showDate", true),
            cornerRadius = p.getInt("cornerRadius", 28),
            glassAlpha = p.getInt("glassAlpha", 1),
            snowSpeed = p.getInt("snowSpeed", 1),
            snowSize = p.getInt("snowSize", 1),
            mascotEnabled = p.getBoolean("mascotEnabled", true),
            mascotCount = p.getInt("mascotCount", 3),
            mascotUri = p.getString("mascotUri", "") ?: "",
            mascotSpeed = p.getInt("mascotSpeed", 1),
            autoThemeByTime = p.getBoolean("autoThemeByTime", false),
            lessonNotifications = p.getBoolean("lessonNotifications", false),
            lessonNotifyMinutes = p.getInt("lessonNotifyMinutes", 5)
        )
    }

    fun save(context: Context, s: AppSettings) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
            .putInt("themeMode", s.themeMode)
            .putBoolean("useDynamicColor", s.useDynamicColor)
            .putString("paletteId", s.paletteId)
            .putString("customHex", s.customHex)
            .putBoolean("pureBlack", s.pureBlack)
            .putInt("defaultSnooze", s.defaultSnooze)
            .putBoolean("defaultVibrate", s.defaultVibrate)
            .putBoolean("defaultFadeIn", s.defaultFadeIn)
            .putBoolean("defaultSkipWeekends", s.defaultSkipWeekends)
            .putBoolean("defaultSkipHolidays", s.defaultSkipHolidays)
            .putBoolean("showAnalogLocal", s.showAnalogLocal)
            .putBoolean("showAnalogWorld", s.showAnalogWorld)
            .putInt("analogStyle", s.analogStyle)
            .putString("appIcon", s.appIcon)
            .putBoolean("liquidGlass", s.liquidGlass)
            .putString("wallpaperType", s.wallpaperType)
            .putString("wallpaperUri", s.wallpaperUri)
            .putInt("liveWallpaperStyle", s.liveWallpaperStyle)
            .putBoolean("snowEnabled", s.snowEnabled)
            .putInt("snowIntensity", s.snowIntensity)
            .putInt("clockFontStyle", s.clockFontStyle)
            .putInt("clockFontSize", s.clockFontSize)
            .putBoolean("use24Hour", s.use24Hour)
            .putBoolean("showSeconds", s.showSeconds)
            .putBoolean("showDate", s.showDate)
            .putInt("cornerRadius", s.cornerRadius)
            .putInt("glassAlpha", s.glassAlpha)
            .putInt("snowSpeed", s.snowSpeed)
            .putInt("snowSize", s.snowSize)
            .putBoolean("mascotEnabled", s.mascotEnabled)
            .putInt("mascotCount", s.mascotCount)
            .putString("mascotUri", s.mascotUri)
            .putInt("mascotSpeed", s.mascotSpeed)
            .putBoolean("autoThemeByTime", s.autoThemeByTime)
            .putBoolean("lessonNotifications", s.lessonNotifications)
            .putInt("lessonNotifyMinutes", s.lessonNotifyMinutes)
            .apply()
    }
}

object AlarmStorage {
    private const val PREF = "alarms_pref"
    private const val KEY = "alarms_json"

    fun load(context: Context): List<AlarmItem> {
        val raw = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .getString(KEY, "[]") ?: "[]"
        val arr = JSONArray(raw)
        val list = mutableListOf<AlarmItem>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(
                AlarmItem(
                    id = o.getInt("id"),
                    hour = o.getInt("hour"),
                    minute = o.getInt("minute"),
                    enabled = o.getBoolean("enabled"),
                    daysMask = o.optInt("daysMask", 0),
                    label = o.optString("label", "Будильник"),
                    soundUri = o.optString("soundUri", ""),
                    soundTitle = o.optString("soundTitle", "Системный будильник"),
                    snoozeMinutes = o.optInt("snoozeMinutes", 5),
                    vibrate = o.optBoolean("vibrate", true),
                    fadeIn = o.optBoolean("fadeIn", true),
                    skipWeekends = o.optBoolean("skipWeekends", false),
                    skipHolidays = o.optBoolean("skipHolidays", false)
                )
            )
        }
        return list
    }

    fun save(context: Context, alarms: List<AlarmItem>) {
        val arr = JSONArray()
        alarms.forEach {
            arr.put(JSONObject().apply {
                put("id", it.id)
                put("hour", it.hour)
                put("minute", it.minute)
                put("enabled", it.enabled)
                put("daysMask", it.daysMask)
                put("label", it.label)
                put("soundUri", it.soundUri)
                put("soundTitle", it.soundTitle)
                put("snoozeMinutes", it.snoozeMinutes)
                put("vibrate", it.vibrate)
                put("fadeIn", it.fadeIn)
                put("skipWeekends", it.skipWeekends)
                put("skipHolidays", it.skipHolidays)
            })
        }
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, arr.toString())
            .apply()
    }
}

object AlarmScheduler {
    fun schedule(context: Context, alarm: AlarmItem) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = pendingIntent(context, alarm)

        if (!alarm.enabled) {
            am.cancel(pi)
            return
        }

        val triggerAt = nextTriggerTime(
            alarm.hour,
            alarm.minute,
            alarm.daysMask,
            alarm.skipWeekends,
            alarm.skipHolidays
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        } else {
            val showPi = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            am.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, showPi), pi)
        }
    }

    fun scheduleSnooze(context: Context, alarm: AlarmItem, minutes: Int) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = pendingIntent(context, alarm)
        val triggerAt = System.currentTimeMillis() + minutes * 60_000L
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        } else {
            val showPi = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            am.setAlarmClock(AlarmManager.AlarmClockInfo(triggerAt, showPi), pi)
        }
    }

    fun cancel(context: Context, alarm: AlarmItem) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(pendingIntent(context, alarm))
    }

    private fun pendingIntent(context: Context, alarm: AlarmItem): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_RING
            putExtra("id", alarm.id)
            putExtra("hour", alarm.hour)
            putExtra("minute", alarm.minute)
            putExtra("daysMask", alarm.daysMask)
            putExtra("label", alarm.label)
            putExtra("soundUri", alarm.soundUri)
            putExtra("soundTitle", alarm.soundTitle)
            putExtra("snoozeMinutes", alarm.snoozeMinutes)
            putExtra("vibrate", alarm.vibrate)
            putExtra("fadeIn", alarm.fadeIn)
            putExtra("skipWeekends", alarm.skipWeekends)
            putExtra("skipHolidays", alarm.skipHolidays)
        }
        return PendingIntent.getBroadcast(
            context,
            alarm.id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun nextTriggerTime(
        hour: Int,
        minute: Int,
        daysMask: Int,
        skipWeekends: Boolean,
        skipHolidays: Boolean
    ): Long {
        val now = Calendar.getInstance()
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= now.timeInMillis) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        repeat(366) {
            val dow = cal.get(Calendar.DAY_OF_WEEK)
            val bit = if (dow == Calendar.SUNDAY) 6 else dow - 2
            val dayAllowed = daysMask == 0 || (daysMask and (1 shl bit)) != 0
            if (dayAllowed && !HolidayHelper.shouldSkip(cal, skipWeekends, skipHolidays)) {
                return cal.timeInMillis
            }
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }
}

object AlarmSoundController {
    private var mediaPlayer: MediaPlayer? = null
    private var fallbackRingtone: android.media.Ringtone? = null
    private var synthThread: Thread? = null
    @Volatile private var synthRunning = false
    private val fadeHandler = Handler(Looper.getMainLooper())
    private var fadeRunnable: Runnable? = null

    fun start(context: Context, soundUri: String, vibrate: Boolean, fadeIn: Boolean) {
        stop(context)
        val appCtx = context.applicationContext

        if (soundUri != "silent") {
            if (soundUri == "synth") {
                startSynth()
            } else {
                val ok = startMediaPlayer(appCtx, soundUri, fadeIn)
                if (!ok) {
                    val ok2 = startSystemRingtone(appCtx, soundUri)
                    if (!ok2) {
                        // Если системный звук не открылся — играем встроенный синтез
                        startSynth()
                    }
                }
            }
        }

        if (vibrate) {
            val vibrator = getVibrator(appCtx)
            vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 800, 500), 0))
        }
    }

    private fun startMediaPlayer(context: Context, soundUri: String, fadeIn: Boolean): Boolean {
        val candidates = mutableListOf<Uri>()
        if (soundUri.isNotBlank()) {
            runCatching { Uri.parse(soundUri) }.getOrNull()?.let { candidates.add(it) }
        }
        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)?.let { candidates.add(it) }
        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)?.let { candidates.add(it) }
        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)?.let { candidates.add(it) }

        for (uri in candidates) {
            try {
                val mp = MediaPlayer()
                mp.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                mp.setDataSource(context, uri)
                mp.isLooping = true
                mp.prepare()
                val startVol = if (fadeIn) 0.35f else 1f
                mp.setVolume(startVol, startVol)
                mp.start()
                mediaPlayer = mp

                if (fadeIn) {
                    val startTime = System.currentTimeMillis()
                    val runnable = object : Runnable {
                        override fun run() {
                            val p = mediaPlayer ?: return
                            val elapsed = (System.currentTimeMillis() - startTime) / 1000f
                            // нарастаем за 6 секунд вместо 15
                            val vol = (0.35f + (elapsed / 6f) * 0.65f).coerceAtMost(1f)
                            try { p.setVolume(vol, vol) } catch (_: Exception) {}
                            if (vol < 1f) fadeHandler.postDelayed(this, 200)
                        }
                    }
                    fadeRunnable = runnable
                    fadeHandler.post(runnable)
                }
                return true
            } catch (_: Exception) {
                // пробуем следующий URI
            }
        }
        return false
    }

    private fun startSystemRingtone(context: Context, soundUri: String): Boolean {
        val candidates = mutableListOf<Uri>()
        if (soundUri.isNotBlank()) {
            runCatching { Uri.parse(soundUri) }.getOrNull()?.let { candidates.add(it) }
        }
        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)?.let { candidates.add(it) }
        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)?.let { candidates.add(it) }

        for (uri in candidates) {
            try {
                val rt = RingtoneManager.getRingtone(context, uri) ?: continue
                rt.audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    rt.isLooping = true
                }
                rt.play()
                fallbackRingtone = rt
                return true
            } catch (_: Exception) {
            }
        }
        return false
    }

    private fun startSynth() {
        synthRunning = true
        val sampleRate = 22050
        val bufferSize = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(4096)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(bufferSize)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        synthThread = Thread {
            try {
                track.play()
                val freqs = doubleArrayOf(880.0, 1108.73, 1318.51, 0.0)
                val noteSamples = sampleRate * 220 / 1000
                val silenceSamples = sampleRate * 180 / 1000
                val chunk = ShortArray(512)
                var phase = 0.0
                while (synthRunning) {
                    for (f in freqs) {
                        if (!synthRunning) break
                        val count = if (f == 0.0) silenceSamples else noteSamples
                        var written = 0
                        while (written < count && synthRunning) {
                            val n = minOf(chunk.size, count - written)
                            for (i in 0 until n) {
                                val env = if (f == 0.0) 0.0 else {
                                    val pos = (written + i).toDouble() / count
                                    if (pos < 0.08) pos / 0.08
                                    else if (pos > 0.85) (1.0 - pos) / 0.15
                                    else 1.0
                                }
                                val sample = if (f == 0.0) 0.0 else sin(phase) * env * 0.45
                                chunk[i] = (sample * Short.MAX_VALUE).toInt().toShort()
                                phase += 2.0 * PI * f / sampleRate
                            }
                            track.write(chunk, 0, n)
                            written += n
                        }
                    }
                }
            } catch (_: Exception) {
            } finally {
                try { track.stop() } catch (_: Exception) {}
                try { track.release() } catch (_: Exception) {}
            }
        }.apply {
            isDaemon = true
            start()
        }
    }

    fun stop(context: Context) {
        fadeRunnable?.let { fadeHandler.removeCallbacks(it) }
        fadeRunnable = null
        try { mediaPlayer?.stop() } catch (_: Exception) {}
        try { mediaPlayer?.release() } catch (_: Exception) {}
        mediaPlayer = null

        try { fallbackRingtone?.stop() } catch (_: Exception) {}
        fallbackRingtone = null

        synthRunning = false
        synthThread?.interrupt()
        synthThread = null

        getVibrator(context.applicationContext).cancel()
        RingActivity.finishIfOpen()
    }

    private fun getVibrator(context: Context): Vibrator {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }
}

class AlarmReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_RING = "com.example.materialalarm.RING_ALARM"
        const val ACTION_STOP = "com.example.materialalarm.STOP_ALARM"
        const val ACTION_SNOOZE = "com.example.materialalarm.SNOOZE_ALARM"
        const val CHANNEL_ID = "alarm_channel"
        private const val NOTIF_ID = 1001
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == LessonNotifier.ACTION) {
            val short = intent.getStringExtra("short") ?: "Урок"
            val time = intent.getStringExtra("time") ?: ""
            val minutes = intent.getIntExtra("minutes", 5)
            showLessonNotification(context, short, time, minutes)
            return
        }
        if (TimerAlarmHandler.handle(context, intent)) return

        val hour = intent.getIntExtra("hour", 7)
        val minute = intent.getIntExtra("minute", 0)
        val daysMask = intent.getIntExtra("daysMask", 0)
        val label = intent.getStringExtra("label") ?: "Будильник"
        val id = intent.getIntExtra("id", 0)
        val soundUri = intent.getStringExtra("soundUri") ?: ""
        val soundTitle = intent.getStringExtra("soundTitle") ?: "Системный будильник"
        val snoozeMinutes = intent.getIntExtra("snoozeMinutes", 5)
        val vibrate = intent.getBooleanExtra("vibrate", true)
        val fadeIn = intent.getBooleanExtra("fadeIn", true)
        val skipWeekends = intent.getBooleanExtra("skipWeekends", false)
        val skipHolidays = intent.getBooleanExtra("skipHolidays", false)

        val alarm = AlarmItem(
            id = id,
            hour = hour,
            minute = minute,
            enabled = true,
            daysMask = daysMask,
            label = label,
            soundUri = soundUri,
            soundTitle = soundTitle,
            snoozeMinutes = snoozeMinutes,
            vibrate = vibrate,
            fadeIn = fadeIn,
            skipWeekends = skipWeekends,
            skipHolidays = skipHolidays
        )

        when (intent.action) {
            ACTION_STOP -> {
                AlarmSoundController.stop(context)
                NotificationManagerCompat.from(context).cancel(NOTIF_ID)
                WidgetUpdater.updateAll(context)
                TrackerStorage.add(
                    context,
                    TrackerEvent(System.currentTimeMillis(), "stop", id, label, hour, minute)
                )
            }

            ACTION_SNOOZE -> {
                AlarmSoundController.stop(context)
                NotificationManagerCompat.from(context).cancel(NOTIF_ID)
                AlarmScheduler.scheduleSnooze(context, alarm, snoozeMinutes)
                WidgetUpdater.updateAll(context)
                TrackerStorage.add(
                    context,
                    TrackerEvent(System.currentTimeMillis(), "snooze", id, label, hour, minute)
                )
            }

            ACTION_RING -> {
                AlarmSoundController.start(context, soundUri, vibrate, fadeIn)
                showNotification(context, alarm)
                launchRingActivity(context, alarm)
                AlarmScheduler.schedule(context, alarm)
                WidgetUpdater.updateAll(context)
                TrackerStorage.add(
                    context,
                    TrackerEvent(System.currentTimeMillis(), "ring", id, label, hour, minute)
                )
            }
        }
    }

    private fun launchRingActivity(context: Context, alarm: AlarmItem) {
        val ringIntent = Intent(context, RingActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
            putExtra("hour", alarm.hour)
            putExtra("minute", alarm.minute)
            putExtra("label", alarm.label)
            putExtra("id", alarm.id)
            putExtra("daysMask", alarm.daysMask)
            putExtra("soundUri", alarm.soundUri)
            putExtra("soundTitle", alarm.soundTitle)
            putExtra("snoozeMinutes", alarm.snoozeMinutes)
            putExtra("vibrate", alarm.vibrate)
            putExtra("fadeIn", alarm.fadeIn)
            putExtra("skipWeekends", alarm.skipWeekends)
            putExtra("skipHolidays", alarm.skipHolidays)
        }
        try {
            context.startActivity(ringIntent)
        } catch (_: Exception) {
        }
    }

    private fun showNotification(context: Context, alarm: AlarmItem) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Будильники",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Срабатывание будильника"
                setSound(null, null)
                enableVibration(true)
            }
            nm.createNotificationChannel(channel)
        }

        val fullScreenIntent = Intent(context, RingActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra("hour", alarm.hour)
            putExtra("minute", alarm.minute)
            putExtra("label", alarm.label)
            putExtra("id", alarm.id)
            putExtra("daysMask", alarm.daysMask)
            putExtra("soundUri", alarm.soundUri)
            putExtra("soundTitle", alarm.soundTitle)
            putExtra("snoozeMinutes", alarm.snoozeMinutes)
            putExtra("vibrate", alarm.vibrate)
            putExtra("fadeIn", alarm.fadeIn)
            putExtra("skipWeekends", alarm.skipWeekends)
            putExtra("skipHolidays", alarm.skipHolidays)
        }
        val fullScreenPi = PendingIntent.getActivity(
            context,
            1,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopPi = broadcastPi(context, ACTION_STOP, alarm, 2)
        val snoozePi = broadcastPi(context, ACTION_SNOOZE, alarm, 3)

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(alarm.label)
            .setContentText(
                String.format(Locale.getDefault(), "%02d:%02d — пора вставать", alarm.hour, alarm.minute)
            )
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(fullScreenPi, true)
            .addAction(0, "Отложить ${alarm.snoozeMinutes} мин", snoozePi)
            .addAction(0, "Выключить", stopPi)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIF_ID, notification)
    }

    private fun broadcastPi(
        context: Context,
        action: String,
        alarm: AlarmItem,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            this.action = action
            putExtra("id", alarm.id)
            putExtra("hour", alarm.hour)
            putExtra("minute", alarm.minute)
            putExtra("daysMask", alarm.daysMask)
            putExtra("label", alarm.label)
            putExtra("soundUri", alarm.soundUri)
            putExtra("soundTitle", alarm.soundTitle)
            putExtra("snoozeMinutes", alarm.snoozeMinutes)
            putExtra("vibrate", alarm.vibrate)
            putExtra("fadeIn", alarm.fadeIn)
            putExtra("skipWeekends", alarm.skipWeekends)
            putExtra("skipHolidays", alarm.skipHolidays)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun showLessonNotification(context: Context, short: String, time: String, minutes: Int) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                LessonNotifier.CHANNEL_ID,
                "Уроки",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Напоминания о начале уроков"
                enableVibration(true)
            }
            nm.createNotificationChannel(ch)
        }
        val openIntent = Intent(context, MainActivity::class.java)
        val openPi = PendingIntent.getActivity(
            context, 7000, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(context, LessonNotifier.CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Скоро урок")
            .setContentText("Через $minutes мин: $short • $time")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openPi)
            .build()
        NotificationManagerCompat.from(context).notify(7001 + (short.hashCode() and 0xFF), notif)
    }
}
