package com.example.materialalarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

object LessonNotifier {
    const val ACTION = "com.example.materialalarm.LESSON_NOTIFY"
    const val CHANNEL_ID = "lesson_channel"

    fun scheduleAll(context: Context) {
        val settings = AppSettingsStorage.load(context)
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        for (i in 5000 until 5200) {
            am.cancel(pendingIntent(context, i, "", "", 0))
        }
        if (!settings.lessonNotifications) return

        val schedule = ScheduleStorage.load(context)
        val now = Calendar.getInstance()
        var code = 5000

        for (dayOffset in 0..1) {
            val cal = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, dayOffset)
            }
            val key = ScheduleData.dayKey(cal)
            val lessons = schedule[key] ?: emptyList()
            for (lesson in lessons) {
                val parts = lesson.start.split(":")
                val startCal = Calendar.getInstance().apply {
                    timeInMillis = cal.timeInMillis
                    set(Calendar.HOUR_OF_DAY, parts[0].toInt())
                    set(Calendar.MINUTE, parts[1].toInt())
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val trigger = startCal.timeInMillis - settings.lessonNotifyMinutes * 60_000L
                if (trigger > System.currentTimeMillis()) {
                    val pi = pendingIntent(
                        context, code,
                        lesson.short, lesson.time, settings.lessonNotifyMinutes
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
                        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pi)
                    } else {
                        am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pi)
                    }
                    code++
                    if (code >= 5200) return
                }
            }
        }
    }

    private fun pendingIntent(
        context: Context, code: Int, short: String, time: String, minutes: Int
    ): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION
            putExtra("short", short)
            putExtra("time", time)
            putExtra("minutes", minutes)
        }
        return PendingIntent.getBroadcast(
            context, code, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
