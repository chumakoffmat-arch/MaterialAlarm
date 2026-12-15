package com.example.materialalarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import java.util.Calendar

class ScheduleWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val views = buildViews(context)
        appWidgetIds.forEach { id -> appWidgetManager.updateAppWidget(id, views) }
        ScheduleWidgetScheduler.scheduleNext(context)
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        updateAll(context)
        ScheduleWidgetScheduler.scheduleNext(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        ScheduleWidgetScheduler.cancel(context)
    }

    companion object {
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context.applicationContext)
            val ids = manager.getAppWidgetIds(ComponentName(context, ScheduleWidgetProvider::class.java))
            if (ids.isEmpty()) return
            val views = buildViews(context)
            ids.forEach { manager.updateAppWidget(it, views) }
        }

        private fun buildViews(context: Context): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_schedule)
            val style = ScheduleWidgetStyleStorage.load(context)
            val dim = dimColor(style.textColor, 0.62f)

            val state = ScheduleData.currentState(context)
            val today = state.today
            val activeIndex = state.activeIndex
            val current = state.current
            val next = state.next
            val hasLesson = state.hasLesson

            // Фон
            if (style.imageUri.isNotBlank()) {
                val bmp = loadWidgetBitmap(context, style.imageUri)
                if (bmp != null) {
                    views.setViewVisibility(R.id.iv_widget_bg, View.VISIBLE)
                    views.setImageViewBitmap(R.id.iv_widget_bg, bmp)
                    val overlayAlpha = when (style.overlayLevel) {
                        0 -> 0x40
                        2 -> 0xCC
                        else -> 0x8C
                    }
                    views.setInt(R.id.widget_content, "setBackgroundColor", Color.argb(overlayAlpha, 0, 0, 0))
                } else {
                    views.setViewVisibility(R.id.iv_widget_bg, View.GONE)
                    views.setInt(R.id.widget_content, "setBackgroundColor", style.backgroundColor)
                }
            } else {
                views.setViewVisibility(R.id.iv_widget_bg, View.GONE)
                views.setInt(R.id.widget_content, "setBackgroundColor", style.backgroundColor)
            }

            // Круг с номером урока
            val density = context.resources.displayMetrics.density
            val circleSize = (42 * density).toInt().coerceAtLeast(24)
            views.setImageViewBitmap(R.id.iv_circle, createCircleBitmap(circleSize, style.accentColor))
            views.setTextColor(R.id.tv_circle, style.accentColor)

            views.setTextViewText(R.id.tv_room, "")
            views.setTextColor(R.id.tv_room, dim)
            views.setTextColor(R.id.tv_next_label, dim)

            if (hasLesson && current != null) {
                views.setTextViewText(R.id.tv_header, "УРОК ${activeIndex + 1}")
                views.setTextColor(R.id.tv_header, style.accentColor)
                views.setTextViewText(R.id.tv_subject, "${current.icon} ${current.short}")
                views.setTextColor(R.id.tv_subject, style.textColor)
                views.setTextViewText(R.id.tv_circle, "${activeIndex + 1}")
                if (next != null) {
                    views.setTextViewText(R.id.tv_next, "${next.icon} ${next.short}")
                    views.setTextColor(R.id.tv_next, style.textColor)
                } else {
                    views.setTextViewText(R.id.tv_next, "Уроки закончились")
                    views.setTextColor(R.id.tv_next, dim)
                }
            } else {
                views.setTextViewText(R.id.tv_header, "РАСПИСАНИЕ")
                views.setTextColor(R.id.tv_header, dim)
                views.setTextViewText(
                    R.id.tv_subject,
                    if (today.isNotEmpty()) "Уроки закончились" else "Сегодня уроков нет"
                )
                views.setTextColor(R.id.tv_subject, dim)
                views.setTextViewText(R.id.tv_circle, "—")
                views.setTextViewText(R.id.tv_next, "")
            }

            val rowIds = intArrayOf(
                R.id.tv_row_1, R.id.tv_row_2, R.id.tv_row_3, R.id.tv_row_4,
                R.id.tv_row_5, R.id.tv_row_6, R.id.tv_row_7
            )
            for (i in rowIds.indices) {
                val tvId = rowIds[i]
                if (i < today.size) {
                    val lesson = today[i]
                    views.setTextViewText(tvId, "${i + 1}. ${lesson.short}")
                    val isActive = i == activeIndex && hasLesson
                    views.setTextColor(tvId, if (isActive) style.accentColor else dim)
                    views.setViewVisibility(tvId, View.VISIBLE)
                } else if (i == 0 && today.isEmpty()) {
                    views.setTextViewText(tvId, "Нет расписания")
                    views.setTextColor(tvId, dim)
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

        private fun createCircleBitmap(sizePx: Int, color: Int): Bitmap {
            val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = sizePx * 0.075f
            paint.color = color
            val radius = sizePx / 2f - paint.strokeWidth / 2f
            canvas.drawCircle(sizePx / 2f, sizePx / 2f, radius, paint)
            return bmp
        }

        private fun loadWidgetBitmap(context: Context, uriStr: String): Bitmap? {
            return try {
                val uri = Uri.parse(uriStr)
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                }
                if (opts.outWidth <= 0 || opts.outHeight <= 0) return null
                var sample = 1
                val maxDim = 500
                while (opts.outWidth / sample > maxDim || opts.outHeight / sample > maxDim) sample *= 2
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, decodeOpts)
                }
            } catch (_: Exception) {
                null
            }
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
        val boundary = ScheduleData.nextBoundaryMillis(context, now)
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
