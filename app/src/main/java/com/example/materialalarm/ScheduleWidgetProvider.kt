package com.example.materialalarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import java.util.Calendar

class ScheduleWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateAll(context)
        ScheduleWidgetScheduler.scheduleNext(context)
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        ScheduleWidgetScheduler.scheduleNext(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        ScheduleWidgetScheduler.cancel(context)
    }

    companion object {
        private val RED = Color.parseColor("#FF3B30")
        private val GRAY = Color.parseColor("#8E8E93")
        private val WHITE = Color.parseColor("#FFFFFF")

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context.applicationContext)
            val ids = manager.getAppWidgetIds(ComponentName(context, ScheduleWidgetProvider::class.java))
            if (ids.isEmpty()) return
            val views = buildViews(context)
            ids.forEach { manager.updateAppWidget(it, views) }
        }

        private fun buildViews(context: Context): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_schedule)
            val state = ScheduleData.currentState()
            val today = state.today
            val activeIndex = state.activeIndex
            val current = state.current
            val next = state.next
            val hasLesson = state.hasLesson

            views.setTextViewText(
                R.id.tv_header,
                if (hasLesson) "УРОК ${activeIndex + 1}" else "РАСПИСАНИЕ"
            )
            views.setTextColor(R.id.tv_header, if (hasLesson) RED else GRAY)

            if (hasLesson && current != null) {
                views.setTextViewText(R.id.tv_subject, current.short)
                views.setTextColor(R.id.tv_subject, WHITE)
                views.setTextViewText(R.id.tv_time, current.time)
                views.setTextColor(R.id.tv_time, GRAY)
                views.setTextViewText(R.id.tv_next_label, "ДАЛЕЕ")
                views.setTextColor(R.id.tv_next_label, GRAY)
                if (next != null) {
                    views.setTextViewText(R.id.tv_next, "${next.short} • ${next.time}")
                    views.setTextColor(R.id.tv_next, WHITE)
                } else {
                    views.setTextViewText(R.id.tv_next, "Уроки закончились")
                    views.setTextColor(R.id.tv_next, GRAY)
                }
            } else {
                views.setTextViewText(
                    R.id.tv_subject,
                    if (today.isNotEmpty()) "Уроки закончились" else "Сегодня уроков нет"
                )
                views.setTextColor(R.id.tv_subject, GRAY)
                views.setTextViewText(R.id.tv_time, "")
                views.setTextViewText(R.id.tv_next_label, "")
                views.setTextViewText(R.id.tv_next, "")
            }

            views.setTextViewText(R.id.tv_list_title, "СЕГОДНЯ")
            views.setTextColor(R.id.tv_list_title, GRAY)

            val rowIds = intArrayOf(
                R.id.tv_row_1, R.id.tv_row_2, R.id.tv_row_3, R.id.tv_row_4,
                R.id.tv_row_5, R.id.tv_row_6, R.id.tv_row_7
            )
            for (i in rowIds.indices) {
                val tvId = rowIds[i]
                if (i < today.size) {
                    val lesson = today[i]
                    views.setTextViewText(tvId, "${i + 1}. ${lesson.short}")
                    views.setTextColor(tvId, if (i == activeIndex && hasLesson) RED else GRAY)
                    views.setViewVisibility(tvId, View.VISIBLE)
                } else if (i == 0 && today.isEmpty()) {
                    views.setTextViewText(tvId, "Нет расписания")
                    views.setTextColor(tvId, GRAY)
                    views.setViewVisibility(tvId, View.VISIBLE)
                } else {
                    views.setViewVisibility(tvId, View.GONE)
                }
            }

            val openIntent = Intent(context, MainActivity::class.java)
            val pi = PendingIntent.getActivity(
                context, 0, openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_schedule_root, pi)

            return views
        }
    }
}

object ScheduleWidgetScheduler {
    private const val REQUEST_CODE = 424242
    private const val ACTION = "com.example.materialalarm.SCHEDULE_WIDGET_UPDATE"

    fun scheduleNext(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val now = Calendar.getInstance()
        val intervalMs = 15 * 60 * 1000L
        var triggerAt = now.timeInMillis + intervalMs
        val boundary = ScheduleData.nextBoundaryMillis(now)
        if (boundary != null && boundary + 5000L < triggerAt) {
            triggerAt = boundary + 5000L
        }
        val pi = pendingIntent(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        } else {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }

    fun cancel(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(pendingIntent(context))
    }

    private fun pendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, ScheduleUpdateReceiver::class.java).apply {
            action = ACTION
        }
        return PendingIntent.getBroadcast(
            context, REQUEST_CODE, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

class ScheduleUpdateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ScheduleWidgetProvider.updateAll(context)
        ScheduleWidgetScheduler.scheduleNext(context)
    }
}
