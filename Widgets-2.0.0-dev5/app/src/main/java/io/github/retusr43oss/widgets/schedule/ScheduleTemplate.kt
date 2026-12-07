package io.github.retusr43oss.widgets.schedule

import io.github.retusr43oss.widgets.data.LessonEntity
import java.time.LocalTime

/** Pure schedule-template generator; persistence and empty-day checks stay in the repository. */
object ScheduleTemplate {
    fun generate(
        day: Int,
        count: Int,
        start: String,
        durationMinutes: Int,
        breakMinutes: Int,
        schoolMode: Boolean,
    ): List<LessonEntity> {
        require(day in 1..7) { "INVALID_TEMPLATE" }
        require(count in 1..10) { "INVALID_TEMPLATE" }
        require(durationMinutes in setOf(40, 45, 50, 80)) { "INVALID_TEMPLATE" }
        require(breakMinutes in setOf(5, 10, 15)) { "INVALID_TEMPLATE" }
        var cursor = runCatching { LocalTime.parse(start) }.getOrElse { error("INVALID_TEMPLATE_TIME") }
        return (1..count).map { index ->
            val end = cursor.plusMinutes(durationMinutes.toLong())
            require(end.isAfter(cursor)) { "INVALID_TEMPLATE_TIME" }
            LessonEntity(
                dayOfWeek = day,
                position = index,
                title = if (schoolMode) "Урок $index" else "Пара $index",
                room = "",
                start = cursor.toString().take(5),
                end = end.toString().take(5),
                breakAfter = breakMinutes,
                kind = if (schoolMode) "LESSON" else "CLASS",
            ).also {
                val nextStart = end.plusMinutes(breakMinutes.toLong())
                if (index < count) require(nextStart.isAfter(end)) { "INVALID_TEMPLATE_TIME" }
                cursor = nextStart
            }
        }
    }
}
