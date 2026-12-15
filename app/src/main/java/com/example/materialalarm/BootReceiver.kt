package com.example.materialalarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            "android.intent.action.QUICKBOOT_POWERON",
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED -> {
                val alarms = AlarmStorage.load(context)
                alarms.forEach { if (it.enabled) AlarmScheduler.schedule(context, it) }
                ScheduleWidgetScheduler.scheduleNext(context)
                LessonNotifier.scheduleAll(context)
            }
        }
    }
}
