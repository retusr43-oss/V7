package io.github.retusr43oss.widgets.data

import org.json.JSONArray
import org.json.JSONObject

/** Versioned, bounded JSON backup format. Parsing completes before database mutation. */
object ScheduleBackup {
    const val CURRENT_VERSION = 1
    const val MAX_BYTES = 1_000_000

    data class Payload(val lessons: List<LessonEntity>, val profile: ProfileEntity?)

    fun encode(lessons: List<LessonEntity>, profile: ProfileEntity?): String {
        val root = JSONObject().put("format", "widgets-schedule").put("version", CURRENT_VERSION)
        val rows = JSONArray()
        lessons.sortedWith(compareBy<LessonEntity> { it.dayOfWeek }.thenBy { it.position }).forEach { item ->
            rows.put(JSONObject()
                .put("day", item.dayOfWeek)
                .put("position", item.position)
                .put("title", item.title)
                .put("room", item.room)
                .put("start", item.start)
                .put("end", item.end)
                .put("breakAfter", item.breakAfter)
                .put("kind", item.kind))
        }
        root.put("lessons", rows)
        if (profile != null) root.put("profile", JSONObject()
            .put("role", profile.role).put("name", profile.name)
            .put("grade", profile.grade).put("classLetter", profile.classLetter)
            .put("course", profile.course).put("groupName", profile.groupName)
            .put("school", profile.school))
        return root.toString(2)
    }

    fun decode(json: String): Payload {
        require(json.toByteArray(Charsets.UTF_8).size <= MAX_BYTES) { "BACKUP_TOO_LARGE" }
        val root = JSONObject(json)
        require(root.optString("format") == "widgets-schedule") { "UNSUPPORTED_BACKUP_FORMAT" }
        require(root.optInt("version", -1) == CURRENT_VERSION) { "UNSUPPORTED_BACKUP_VERSION" }
        val rows = root.optJSONArray("lessons") ?: error("BACKUP_LESSONS_MISSING")
        require(rows.length() <= 700) { "BACKUP_TOO_MANY_LESSONS" }
        val lessons = buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: error("BACKUP_INVALID_LESSON")
                add(LessonEntity(
                    id = 0,
                    dayOfWeek = row.getInt("day"),
                    position = row.getInt("position"),
                    title = row.getString("title"),
                    room = row.optString("room"),
                    start = row.getString("start"),
                    end = row.getString("end"),
                    breakAfter = row.optInt("breakAfter", 10),
                    kind = row.optString("kind", "LESSON"),
                ))
            }
        }
        val profileJson = root.optJSONObject("profile")
        val profile = profileJson?.let {
            ProfileEntity(
                role = it.optString("role", "SCHOOL"),
                name = it.optString("name"),
                grade = it.optString("grade"),
                classLetter = it.optString("classLetter"),
                course = it.optString("course"),
                groupName = it.optString("groupName"),
                school = it.optString("school"),
            )
        }
        validate(lessons, profile)
        return Payload(lessons, profile)
    }

    private fun validate(lessons: List<LessonEntity>, profile: ProfileEntity?) {
        val schoolMode = profile?.role != "STUDENT"
        val grouped = lessons.groupBy { it.dayOfWeek }
        grouped.forEach { (day, rows) ->
            require(day in 1..7) { "INVALID_WEEKDAY" }
            require(rows.size <= if (schoolMode) 10 else 100) { "BACKUP_DAILY_LIMIT" }
            require(rows.map { it.position }.toSet().size == rows.size) { "BACKUP_DUPLICATE_POSITION" }
            rows.forEach { item ->
                require(item.position in 1..(if (schoolMode) 10 else 100)) { "INVALID_POSITION" }
                require(item.title.isNotBlank() && item.title.length <= 100) { "INVALID_TITLE" }
                require(item.room.length <= 40) { "INVALID_ROOM" }
                require(item.breakAfter in setOf(5, 10, 15)) { "INVALID_BREAK_DURATION" }
                val start = runCatching { java.time.LocalTime.parse(item.start) }.getOrNull() ?: error("INVALID_TIME")
                val end = runCatching { java.time.LocalTime.parse(item.end) }.getOrNull() ?: error("INVALID_TIME")
                require(start < end) { "INVALID_TIME_RANGE" }
            }
            val ordered = rows.sortedBy { java.time.LocalTime.parse(it.start) }
            require(ordered.zipWithNext().none { (a, b) -> java.time.LocalTime.parse(a.end) > java.time.LocalTime.parse(b.start) }) { "BACKUP_TIME_OVERLAP" }
        }
        profile?.let {
            require(it.name.isNotBlank() && it.name.length <= 60) { "INVALID_PROFILE_NAME" }
            require(it.school.length <= 120 && it.classLetter.length <= 8 && it.groupName.length <= 40 && it.course.length <= 10) { "PROFILE_FIELD_TOO_LONG" }
            when (it.role) {
                "SCHOOL" -> require((it.grade.toIntOrNull() ?: 0) in 1..11 && it.classLetter.isNotBlank()) { "INVALID_SCHOOL_PROFILE" }
                "STUDENT" -> require(it.course.isNotBlank()) { "INVALID_STUDENT_PROFILE" }
                else -> error("INVALID_PROFILE_ROLE")
            }
        }
    }
}
