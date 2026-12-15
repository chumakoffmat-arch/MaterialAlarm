package com.example.materialalarm

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class ClockWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val openPi = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        for (id in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_clock)
            views.setOnClickPendingIntent(R.id.widget_root, openPi)
            appWidgetManager.updateAppWidget(id, views)
        }
    }
}

class AlarmWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val openPi = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val summary = WidgetUpdater.nextAlarmSummary(context)
        for (id in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_alarm)
            views.setTextViewText(R.id.tv_next_alarm, summary)
            views.setOnClickPendingIntent(R.id.widget_root, openPi)
            appWidgetManager.updateAppWidget(id, views)
        }
    }
}

object WidgetUpdater {
    fun updateAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context.applicationContext)
        val clockIds = manager.getAppWidgetIds(ComponentName(context, ClockWidgetProvider::class.java))
        val alarmIds = manager.getAppWidgetIds(ComponentName(context, AlarmWidgetProvider::class.java))
        if (clockIds.isNotEmpty()) {
            ClockWidgetProvider().onUpdate(context, manager, clockIds)
        }
        if (alarmIds.isNotEmpty()) {
            AlarmWidgetProvider().onUpdate(context, manager, alarmIds)
        }
    }

    fun nextAlarmSummary(context: Context): String {
        val alarms = AlarmStorage.load(context).filter { it.enabled }
        if (alarms.isEmpty()) return "Нет активных будильников"

        val now = System.currentTimeMillis()
        var best: AlarmItem? = null
        var bestTime = Long.MAX_VALUE
        for (a in alarms) {
            val t = AlarmScheduler.nextTriggerTime(a.hour, a.minute, a.daysMask, a.skipWeekends, a.skipHolidays)
            if (t in now until bestTime) {
                bestTime = t
                best = a
            }
        }
        val alarm = best ?: return "Нет активных будильников"
        val cal = Calendar.getInstance().apply { timeInMillis = bestTime }
        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        return "Следующий: ${fmt.format(cal.time)} • ${alarm.label}"
    }

    fun requestPinWidget(context: Context, providerClass: Class<*>) {
        val manager = AppWidgetManager.getInstance(context)
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O &&
            manager.isRequestPinAppWidgetSupported
        ) {
            manager.requestPinAppWidget(ComponentName(context, providerClass), null, null)
        }
    }
}
