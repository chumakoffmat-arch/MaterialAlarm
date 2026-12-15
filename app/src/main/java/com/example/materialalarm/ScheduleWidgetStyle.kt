package com.example.materialalarm

import android.content.Context
import android.graphics.Color

data class ScheduleWidgetStyle(
    val backgroundColor: Int = Color.BLACK,
    val textColor: Int = Color.WHITE,
    val accentColor: Int = Color.parseColor("#FF3B30"),
    val overlayLevel: Int = 1,
    val imageUri: String = ""
)

object ScheduleWidgetStyleStorage {
    private const val PREF = "schedule_widget_style_pref"

    fun load(context: Context): ScheduleWidgetStyle {
        val p = context.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        return ScheduleWidgetStyle(
            backgroundColor = p.getInt("bg", Color.BLACK),
            textColor = p.getInt("text", Color.WHITE),
            accentColor = p.getInt("accent", Color.parseColor("#FF3B30")),
            overlayLevel = p.getInt("overlay", 1),
            imageUri = p.getString("imageUri", "") ?: ""
        )
    }

    fun save(context: Context, s: ScheduleWidgetStyle) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit()
            .putInt("bg", s.backgroundColor)
            .putInt("text", s.textColor)
            .putInt("accent", s.accentColor)
            .putInt("overlay", s.overlayLevel)
            .putString("imageUri", s.imageUri)
            .apply()
    }

    fun reset(context: Context) {
        context.getSharedPreferences(PREF, Context.MODE_PRIVATE).edit().clear().apply()
    }
}

fun dimColor(color: Int, factor: Float): Int {
    val r = Color.red(color)
    val g = Color.green(color)
    val b = Color.blue(color)
    val alpha = (255 * factor).toInt().coerceIn(0, 255)
    return Color.argb(alpha, r, g, b)
}

fun parseHexToInt(input: String, fallback: Int): Int {
    val clean = input.trim().removePrefix("#")
    if (clean.length != 6) return fallback
    return try {
        (0xFF000000L or clean.toLong(16)).toInt()
    } catch (_: Exception) {
        fallback
    }
}

fun intToHex(color: Int): String = String.format("#%06X", 0xFFFFFF and color)
