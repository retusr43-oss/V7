package io.github.retusr43oss.widgets.data

import android.content.Context
import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalTime
import io.github.retusr43oss.widgets.schedule.ScheduleTemplate

/** Validated local data access. Destructive operations are transactional. */
class WidgetsRepository(context: Context) {
    private val db = WidgetsDatabase.get(context)
    private val lessonDao = db.lessons()
    private val profileDao = db.profile()
    private val subjectDao = db.subjects()

    val lessons: Flow<List<LessonEntity>> = lessonDao.observeAll()
    val profile: Flow<ProfileEntity?> = profileDao.observe()
    val subjects: Flow<List<String>> = subjectDao.observeAll().map { rows -> rows.map { it.name } }

    suspend fun saveLesson(item: LessonEntity, schoolMode: Boolean = true) {
        val normalized = item.copy(title = item.title.trim(), room = item.room.trim(), start = item.start.trim(), end = item.end.trim())
        validateLesson(normalized, schoolMode)
        db.withTransaction {
            val sameDay = lessonDao.byDay(normalized.dayOfWeek).filterNot { it.id == normalized.id }
            require(!sameDay.any { overlaps(it, normalized) }) { "TIME_OVERLAP" }
            if (schoolMode) require(sameDay.size < 10 || normalized.id != 0L) { "DAILY_LIMIT" }
            if (normalized.id == 0L) lessonDao.insert(normalized) else lessonDao.update(normalized)
            subjectDao.insert(SubjectEntity(normalized.title))
            normalizeDay(normalized.dayOfWeek)
        }
    }

    suspend fun removeLesson(item: LessonEntity) {
        db.withTransaction {
            lessonDao.delete(item)
            lessonDao.makePositionsTemporary(item.dayOfWeek)
            lessonDao.byDay(item.dayOfWeek).sortedBy { minutes(it.start) }.forEachIndexed { index, row ->
                lessonDao.update(row.copy(position = index + 1))
            }
        }
    }

    suspend fun addSubject(name: String) {
        val clean = name.trim()
        require(clean.isNotBlank() && clean.length <= 100) { "INVALID_SUBJECT" }
        subjectDao.insert(SubjectEntity(clean))
    }

    suspend fun renameSubject(oldName: String, newName: String) {
        val clean = newName.trim()
        require(clean.isNotBlank() && clean.length <= 100) { "INVALID_SUBJECT" }
        db.withTransaction {
            val changed = subjectDao.rename(oldName, clean)
            require(changed > 0) { "SUBJECT_EXISTS" }
            lessonDao.renameSubject(oldName, clean)
        }
    }

    suspend fun deleteSubject(name: String) { subjectDao.deleteByName(name) }

    suspend fun reorderLesson(lessonId: Long, direction: Int) {
        require(direction == -1 || direction == 1)
        db.withTransaction {
            val all = lessonDao.allOnce()
            val item = all.firstOrNull { it.id == lessonId } ?: return@withTransaction
            val day = all.filter { it.dayOfWeek == item.dayOfWeek }.sortedBy { it.position }.toMutableList()
            val index = day.indexOfFirst { it.id == lessonId }
            val target = index + direction
            if (target !in day.indices) return@withTransaction
            val other = day[target]
            lessonDao.makePositionsTemporary(item.dayOfWeek)
            lessonDao.update(item.copy(position = -2001))
            lessonDao.update(other.copy(position = -2002))
            day[index] = other.copy(position = index + 1)
            day[target] = item.copy(position = target + 1)
            day.forEach { lessonDao.update(it) }
        }
    }

    suspend fun saveProfile(profile: ProfileEntity) {
        require(profile.name.isNotBlank() && profile.name.length <= 60) { "PROFILE_NAME_REQUIRED" }
        require(profile.school.length <= 120 && profile.classLetter.length <= 8 && profile.groupName.length <= 40 && profile.course.length <= 10) { "PROFILE_FIELD_TOO_LONG" }
        when (profile.role) {
            "SCHOOL" -> require((profile.grade.toIntOrNull() ?: 0) in 1..11 && profile.classLetter.isNotBlank()) { "INVALID_SCHOOL_PROFILE" }
            "STUDENT" -> require(profile.course.isNotBlank()) { "INVALID_STUDENT_PROFILE" }
            else -> error("INVALID_PROFILE_ROLE")
        }
        profileDao.save(profile)
    }

    /** Creates a sequential draft schedule only for an empty day. */
    suspend fun applyTimeTemplate(day: Int, count: Int, start: String, durationMinutes: Int, breakMinutes: Int, schoolMode: Boolean) {
        val rows = ScheduleTemplate.generate(day, count, start, durationMinutes, breakMinutes, schoolMode)
        db.withTransaction {
            require(lessonDao.byDay(day).isEmpty()) { "TARGET_DAY_NOT_EMPTY" }
            rows.forEach { validateLesson(it, schoolMode) }
            lessonDao.insertAll(rows)
            subjectDao.insertAll(rows.map { SubjectEntity(it.title) })
        }
    }

    /** Never overwrites a non-empty destination day. */
    suspend fun copyDay(from: Int, to: Int) {
        require(from in 1..7 && to in 1..7 && from != to)
        db.withTransaction {
            val source = lessonDao.byDay(from)
            require(source.isNotEmpty()) { "SOURCE_DAY_EMPTY" }
            require(lessonDao.byDay(to).isEmpty()) { "TARGET_DAY_NOT_EMPTY" }
            lessonDao.insertAll(source.map { it.copy(id = 0, dayOfWeek = to) })
        }
    }

    suspend fun exportBackup(): String = db.withTransaction { ScheduleBackup.encode(lessonDao.allOnce(), profileDao.current()) }

    suspend fun importBackup(json: String) {
        val payload = ScheduleBackup.decode(json)
        replaceAll(payload.lessons, payload.profile)
    }

    suspend fun replaceAll(lessons: List<LessonEntity>, profile: ProfileEntity?) {
        require(lessons.size <= 700) { "BACKUP_TOO_MANY_LESSONS" }
        val grouped = lessons.groupBy { it.dayOfWeek }
        grouped.forEach { (day, rows) ->
            require(day in 1..7)
            require(rows.size <= if (profile?.role == "STUDENT") 100 else 10) { "BACKUP_DAILY_LIMIT" }
            val schoolMode = profile?.role != "STUDENT"
            require(rows.map { it.position }.toSet().size == rows.size) { "BACKUP_DUPLICATE_POSITION" }
            rows.forEach { validateLesson(it, schoolMode = schoolMode) }
            val ordered = rows.sortedBy { minutes(it.start) }
            require(ordered.zipWithNext().none { (a, b) -> minutes(a.end) > minutes(b.start) }) { "BACKUP_TIME_OVERLAP" }
        }
        db.withTransaction {
            lessonDao.clearAll()
            lessonDao.insertAll(lessons.map { it.copy(id = 0) })
            subjectDao.clear()
            subjectDao.insertAll(lessons.map { SubjectEntity(it.title.trim()) }.distinctBy { it.name.lowercase() })
            profileDao.clear()
            profile?.let { profileDao.save(it.copy(id = 1)) }
        }
    }

    private fun validateLesson(item: LessonEntity, schoolMode: Boolean) {
        require(item.dayOfWeek in 1..7) { "INVALID_WEEKDAY" }
        require(item.position in 1..(if (schoolMode) 10 else 100)) { "INVALID_POSITION" }
        require(item.title.isNotBlank() && item.title.length <= 100) { "INVALID_TITLE" }
        require(item.room.length <= 40) { "INVALID_ROOM" }
        require(item.breakAfter in setOf(5, 10, 15)) { "INVALID_BREAK_DURATION" }
        require(validTime(item.start) && validTime(item.end)) { "INVALID_TIME" }
        require(minutes(item.end) > minutes(item.start)) { "INVALID_TIME_RANGE" }
    }

    private suspend fun normalizeDay(day: Int) {
        lessonDao.makePositionsTemporary(day)
        lessonDao.byDay(day).sortedBy { minutes(it.start) }.forEachIndexed { index, row ->
            lessonDao.update(row.copy(position = index + 1))
        }
    }

    private fun overlaps(a: LessonEntity, b: LessonEntity): Boolean =
        minutes(b.start) < minutes(a.end) && minutes(b.end) > minutes(a.start)

    private fun validTime(value: String) = runCatching { LocalTime.parse(value) }.isSuccess
    private fun minutes(value: String) = LocalTime.parse(value).toSecondOfDay() / 60
}
