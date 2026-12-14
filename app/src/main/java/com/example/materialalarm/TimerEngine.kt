package com.example.materialalarm

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import kotlin.math.max

data class TimerData(
    val isRunning: Boolean = false,
    val endTimeMs: Long = 0L,
    val pausedMs: Long = 0L,
    val totalMs: Long = 0L
)

object TimerScheduler {
    const val ACTION_TIMER_FINISHED = "com.example.materialalarm.TIMER_FINISHED"
    const val ACTION_TIMER_STOP = "com.example.materialalarm.TIMER_STOP"

    fun scheduleTimer(context: Context, triggerAt: Long) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = pendingIntent(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        } else {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }

    fun cancelTimer(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(pendingIntent(context))
    }

    private fun pendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_TIMER_FINISHED
        }
        return PendingIntent.getBroadcast(
            context,
            9999,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

object TimerNotifier {
    const val CHANNEL_ID = "timer_running_channel"
    const val NOTIF_ID = 2002

    fun showRunning(context: Context, endTimeMs: Long) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                "Активный таймер",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Обратный отсчёт таймера"
                setSound(null, null)
            }
            nm.createNotificationChannel(ch)
        }

        val stopIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = TimerScheduler.ACTION_TIMER_STOP
        }
        val stopPi = PendingIntent.getBroadcast(
            context,
            9998,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val openIntent = Intent(context, MainActivity::class.java)
        val openPi = PendingIntent.getActivity(
            context,
            9997,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Таймер запущен")
            .setContentText("Идёт обратный отсчёт")
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setWhen(endTimeMs)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openPi)
            .addAction(0, "Остановить", stopPi)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIF_ID, notif)
    }

    fun cancel(context: Context) {
        NotificationManagerCompat.from(context).cancel(NOTIF_ID)
    }
}

object TimerState {
    private const val PREF = "timer_state_pref"

    fun load(context: Context): TimerData {
        val p = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        return TimerData(
            isRunning = p.getBoolean("isRunning", false),
            endTimeMs = p.getLong("endTimeMs", 0L),
            pausedMs = p.getLong("pausedMs", 0L),
            totalMs = p.getLong("totalMs", 0L)
        )
    }

    fun save(context: Context, d: TimerData) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
            .putBoolean("isRunning", d.isRunning)
            .putLong("endTimeMs", d.endTimeMs)
            .putLong("pausedMs", d.pausedMs)
            .putLong("totalMs", d.totalMs)
            .apply()
    }

    fun start(context: Context, totalMs: Long, remainingMs: Long) {
        val endTime = System.currentTimeMillis() + remainingMs
        save(
            context,
            TimerData(
                isRunning = true,
                endTimeMs = endTime,
                pausedMs = remainingMs,
                totalMs = max(totalMs, remainingMs)
            )
        )
        TimerScheduler.scheduleTimer(context, endTime)
        TimerNotifier.showRunning(context, endTime)
    }

    fun pause(context: Context) {
        val cur = load(context)
        val rem = max(0L, cur.endTimeMs - System.currentTimeMillis())
        save(
            context,
            TimerData(
                isRunning = false,
                endTimeMs = 0L,
                pausedMs = rem,
                totalMs = cur.totalMs
            )
        )
        TimerScheduler.cancelTimer(context)
        TimerNotifier.cancel(context)
    }

    fun clear(context: Context) {
        save(context, TimerData())
        TimerScheduler.cancelTimer(context)
        TimerNotifier.cancel(context)
    }
}

object TimerAlarmHandler {
    fun handle(context: Context, intent: Intent): Boolean {
        when (intent.action) {
            TimerScheduler.ACTION_TIMER_STOP -> {
                TimerState.clear(context)
                AlarmSoundController.stop(context)
                TimerNotifier.cancel(context)
                NotificationManagerCompat.from(context).cancel(1001)
                return true
            }

            TimerScheduler.ACTION_TIMER_FINISHED -> {
                TimerState.clear(context)
                TimerNotifier.cancel(context)
                AlarmSoundController.start(context, "synth", vibrate = true, fadeIn = true)

                val ringIntent = Intent(context, RingActivity::class.java).apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP
                    )
                    putExtra("isTimer", true)
                    putExtra("hour", -1)
                    putExtra("minute", -1)
                    putExtra("label", "Таймер")
                    putExtra("snoozeMinutes", 0)
                    putExtra("vibrate", true)
                    putExtra("fadeIn", true)
                }

                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val ch = NotificationChannel(
                        "alarm_channel",
                        "Будильники",
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        setSound(null, null)
                        enableVibration(true)
                    }
                    nm.createNotificationChannel(ch)
                }

                val fullScreenPi = PendingIntent.getActivity(
                    context,
                    1,
                    ringIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val stopIntent = Intent(context, AlarmReceiver::class.java).apply {
                    action = TimerScheduler.ACTION_TIMER_STOP
                }
                val stopPi = PendingIntent.getBroadcast(
                    context,
                    2,
                    stopIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val notif = NotificationCompat.Builder(context, "alarm_channel")
                    .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                    .setContentTitle("Таймер")
                    .setContentText("Время вышло!")
                    .setPriority(NotificationCompat.PRIORITY_MAX)
                    .setCategory(NotificationCompat.CATEGORY_ALARM)
                    .setOngoing(true)
                    .setAutoCancel(false)
                    .setFullScreenIntent(fullScreenPi, true)
                    .addAction(0, "Выключить", stopPi)
                    .build()

                NotificationManagerCompat.from(context).notify(1001, notif)

                try {
                    context.startActivity(ringIntent)
                } catch (_: Exception) {}

                return true
            }
        }
        return false
    }
}
