package com.example.materialalarm

import java.util.Calendar

object HolidayHelper {
    fun isWeekend(cal: Calendar): Boolean {
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        return dow == Calendar.SATURDAY || dow == Calendar.SUNDAY
    }

    fun isRussianHoliday(cal: Calendar): Boolean {
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return when (m) {
            1 -> d in 1..8
            2 -> d == 23
            3 -> d == 8
            5 -> d == 1 || d == 9
            6 -> d == 12
            11 -> d == 4
            else -> false
        }
    }

    fun shouldSkip(cal: Calendar, skipWeekends: Boolean, skipHolidays: Boolean): Boolean {
        if (skipWeekends && isWeekend(cal)) return true
        if (skipHolidays && isRussianHoliday(cal)) return true
        return false
    }
}
