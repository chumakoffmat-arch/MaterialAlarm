package com.example.materialalarm

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale

data class AlarmItem(
    val id: Int,
    val hour: Int,
    val minute: Int,
    val enabled: Boolean,
    val daysMask: Int,
    val label: String = "Будильник"
)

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
                    label = o.optString("label", "Будильник")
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

        val triggerAt = nextTriggerTime(alarm.hour, alarm.minute, alarm.daysMask)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        } else {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }

    fun scheduleSnooze(context: Context, alarm: AlarmItem, minutes: Int = 5) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = pendingIntent(context, alarm)
        val triggerAt = System.currentTimeMillis() + minutes * 60_000L
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        } else {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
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
        }
        return PendingIntent.getBroadcast(
            context,
            alarm.id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun nextTriggerTime(hour: Int, minute: Int, daysMask: Int): Long {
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
        if (daysMask == 0) return cal.timeInMillis

        repeat(8) {
            val dow = cal.get(Calendar.DAY_OF_WEEK)
            val bit = if (dow == Calendar.SUNDAY) 6 else dow - 2
            if ((daysMask and (1 shl bit)) != 0) {
                return cal.timeInMillis
            }
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }
}

object AlarmSoundController {
    private var ringtone: Ringtone? = null

    fun start(context: Context) {
        stop(context)

        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        ringtone = RingtoneManager.getRingtone(context.applicationContext, uri).apply {
            audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            play()
        }

        val vibrator = getVibrator(context)
        vibrator.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 800, 500), 0))
    }

    fun stop(context: Context) {
        ringtone?.stop()
        ringtone = null
        getVibrator(context).cancel()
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
        val hour = intent.getIntExtra("hour", 7)
        val minute = intent.getIntExtra("minute", 0)
        val daysMask = intent.getIntExtra("daysMask", 0)
        val label = intent.getStringExtra("label") ?: "Будильник"
        val id = intent.getIntExtra("id", 0)

        val alarm = AlarmItem(id, hour, minute, true, daysMask, label)

        when (intent.action) {
            ACTION_STOP -> {
                AlarmSoundController.stop(context)
                NotificationManagerCompat.from(context).cancel(NOTIF_ID)
            }

            ACTION_SNOOZE -> {
                AlarmSoundController.stop(context)
                NotificationManagerCompat.from(context).cancel(NOTIF_ID)
                AlarmScheduler.scheduleSnooze(context, alarm, 5)
            }

            ACTION_RING -> {
                AlarmSoundController.start(context)
                showNotification(context, alarm)
                launchRingActivity(context, alarm)
                AlarmScheduler.schedule(context, alarm)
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
            .addAction(0, "Отложить 5 мин", snoozePi)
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
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
