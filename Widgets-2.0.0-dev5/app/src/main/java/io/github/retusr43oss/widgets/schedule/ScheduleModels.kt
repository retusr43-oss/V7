package io.github.retusr43oss.widgets.schedule

/** School and post-secondary terminology share one schedule model. */
enum class StudyMode { SCHOOL, STUDENT }

data class StudyProfile(
    val mode: StudyMode,
    val name: String,
    val gradeOrCourse: String,
    val classLetterOrGroup: String? = null,
    val institution: String? = null,
)

data class ScheduleEntry(
    val id: String,
    /** ISO weekday: Monday = 1 ... Sunday = 7. */
    val weekday: Int,
    val subject: String,
    val startMinute: Int,
    val endMinute: Int,
    val room: String? = null,
    val sortOrder: Int = 0,
)

data class BreakRule(
    val weekday: Int,
    /** The break follows this exact entry; it is not a global duration. */
    val afterEntryId: String,
    val durationMinutes: Int,
)

data class TimetableDay(
    val weekday: Int,
    val entries: List<ScheduleEntry>,
    val breaks: List<BreakRule> = emptyList(),
)

enum class ScheduleIssue {
    INVALID_WEEKDAY,
    EMPTY_SUBJECT,
    INVALID_TIME_RANGE,
    TOO_MANY_SCHOOL_LESSONS,
    OVERLAPPING_ENTRIES,
    INVALID_BREAK_DURATION,
    BREAK_REFERENCES_UNKNOWN_ENTRY,
}

data class ValidationResult(val issues: Set<ScheduleIssue>) {
    val isValid: Boolean get() = issues.isEmpty()
}
