package com.example.materialalarm

import java.util.Calendar

data class Lesson(
    val name: String,
    val short: String,
    val time: String,
    val start: String,
    val end: String,
    val symbol: String,
    val room: String = "",
    val icon: String = "📘"
)

object ScheduleData {
    val defaultSchedule: Map<Int, List<Lesson>> = mapOf(
        1 to listOf(
            Lesson("Разговоры о важном", "Разговоры", "08:00–08:30", "08:00", "08:30", "text.book.closed.fill", "4", "🇷🇺"),
            Lesson("Русский язык", "Рус. яз.", "09:00–09:45", "09:00", "09:45", "textformat", "4", "📕"),
            Lesson("Алгебра", "Алгебра", "09:55–10:40", "09:55", "10:40", "function", "25", "📐"),
            Lesson("Физика", "Физика", "11:00–11:45", "11:00", "11:45", "atom", "27", "⚛️"),
            Lesson("Английский язык", "Англ. яз.", "12:05–12:50", "12:05", "12:50", "character.book.closed.fill", "26", "🇬🇧"),
            Lesson("География", "География", "13:00–13:45", "13:00", "13:45", "globe.europe.africa.fill", "18", "🌍"),
            Lesson("Химия", "Химия", "13:55–14:40", "13:55", "14:40", "testtube.2", "28", "🧪")
        ),
        2 to listOf(
            Lesson("Геометрия", "Геометрия", "08:00–08:45", "08:00", "08:45", "function", "25", "📐"),
            Lesson("Геометрия", "Геометрия", "08:55–09:40", "08:55", "09:40", "function", "25", "📐"),
            Lesson("Русский язык", "Рус. яз.", "09:50–10:35", "09:50", "10:35", "textformat", "4", "📕"),
            Lesson("Английский язык", "Англ. яз.", "10:55–11:40", "10:55", "11:40", "character.book.closed.fill", "26", "🇬🇧"),
            Lesson("Физика", "Физика", "12:00–12:45", "12:00", "12:45", "atom", "27", "⚛️"),
            Lesson("История", "История", "12:55–13:40", "12:55", "13:40", "building.columns.fill", "8", "🏛️"),
            Lesson("Информатика", "Информ.", "13:50–14:35", "13:50", "14:35", "desktopcomputer", "23", "💻")
        ),
        3 to listOf(
            Lesson("Алгебра", "Алгебра", "08:00–08:45", "08:00", "08:45", "function", "25", "📐"),
            Lesson("История", "История", "08:55–09:40", "08:55", "09:40", "building.columns.fill", "8", "🏛️"),
            Lesson("Физкультура", "Физ-ра", "09:50–10:35", "09:50", "10:35", "figure.run", "Спортзал", "🏃"),
            Lesson("Труд", "Труд", "10:55–11:40", "10:55", "11:40", "hammer.fill", "12", "🔨"),
            Lesson("Биология", "Биология", "12:00–12:45", "12:00", "12:45", "leaf.fill", "18", "🌿"),
            Lesson("Вероятность и статистика", "Вероятность", "12:55–13:40", "12:55", "13:40", "chart.bar.fill", "25", "📊"),
            Lesson("Музыка", "Музыка", "13:50–14:35", "13:50", "14:35", "music.note", "6", "🎵")
        ),
        4 to listOf(
            Lesson("Россия — мои горизонты", "Мои горизонты", "08:00–08:45", "08:00", "08:45", "globe.europe.africa.fill", "4", "🧭"),
            Lesson("Геометрия", "Геометрия", "08:55–09:40", "08:55", "09:40", "function", "25", "📐"),
            Lesson("Русский язык", "Рус. яз.", "09:50–10:35", "09:50", "10:35", "textformat", "4", "📕"),
            Lesson("Литература", "Литература", "10:55–11:40", "10:55", "11:40", "book.fill", "4", "📖"),
            Lesson("География", "География", "12:00–12:45", "12:00", "12:45", "globe.europe.africa.fill", "18", "🌍"),
            Lesson("Физкультура", "Физ-ра", "12:55–13:40", "12:55", "13:40", "figure.run", "Спортзал", "🏃"),
            Lesson("Биология", "Биология", "13:50–14:35", "13:50", "14:35", "leaf.fill", "18", "🌿")
        ),
        5 to listOf(
            Lesson("Химия", "Химия", "08:00–08:45", "08:00", "08:45", "testtube.2", "28", "🧪"),
            Lesson("Английский язык", "Англ. яз.", "08:55–09:40", "08:55", "09:40", "character.book.closed.fill", "26", "🇬🇧"),
            Lesson("История", "История", "09:50–10:35", "09:50", "10:35", "building.columns.fill", "8", "🏛️"),
            Lesson("Литература", "Литература", "10:55–11:40", "10:55", "11:40", "book.fill", "4", "📖"),
            Lesson("Алгебра", "Алгебра", "12:00–12:45", "12:00", "12:45", "function", "25", "📐"),
            Lesson("Алгебра", "Алгебра", "12:55–13:40", "12:55", "13:40", "function", "25", "📐"),
            Lesson("ОБЗР", "ОБЗР", "13:50–14:35", "13:50", "14:35", "cross.case.fill", "4", "🛡️")
        ),
        6 to emptyList(),
        0 to emptyList()
    )

    fun dayKey(cal: Calendar): Int {
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        return if (dow == Calendar.SUNDAY) 0 else dow - 1
    }

    fun toMinutes(t: String): Int {
        val p = t.split(":")
        return p[0].toInt() * 60 + p[1].toInt()
    }

    data class LessonState(
        val today: List<Lesson>,
        val activeIndex: Int,
        val current: Lesson?,
        val next: Lesson?,
        val hasLesson: Boolean
    )

    fun currentState(context: android.content.Context, cal: Calendar = Calendar.getInstance()): LessonState {
        val key = dayKey(cal)
        val today = ScheduleStorage.load(context)[key] ?: emptyList()
        val minutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        var activeIndex = today.indexOfFirst { minutes >= toMinutes(it.start) && minutes < toMinutes(it.end) }
        if (activeIndex == -1) {
            activeIndex = today.indexOfFirst { minutes < toMinutes(it.start) }
        }
        val hasLesson = activeIndex != -1
        val current = if (hasLesson) today[activeIndex] else null
        val next = if (hasLesson && activeIndex + 1 < today.size) today[activeIndex + 1] else null
        return LessonState(today, activeIndex, current, next, hasLesson)
    }

    fun nextBoundaryMillis(context: android.content.Context, cal: Calendar = Calendar.getInstance()): Long? {
        val key = dayKey(cal)
        val today = ScheduleStorage.load(context)[key] ?: emptyList()
        val nowMs = cal.timeInMillis
        var best: Long? = null
        for (lesson in today) {
            val startParts = lesson.start.split(":")
            val endParts = lesson.end.split(":")
            val startCal = Calendar.getInstance().apply {
                timeInMillis = nowMs
                set(Calendar.HOUR_OF_DAY, startParts[0].toInt())
                set(Calendar.MINUTE, startParts[1].toInt())
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val endCal = Calendar.getInstance().apply {
                timeInMillis = nowMs
                set(Calendar.HOUR_OF_DAY, endParts[0].toInt())
                set(Calendar.MINUTE, endParts[1].toInt())
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            listOf(startCal.timeInMillis, endCal.timeInMillis).forEach { t ->
                if (t > nowMs && (best == null || t < best!!)) best = t
            }
        }
        return best
    }
}
