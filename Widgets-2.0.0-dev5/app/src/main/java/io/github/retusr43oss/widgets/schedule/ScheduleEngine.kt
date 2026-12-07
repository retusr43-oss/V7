package io.github.retusr43oss.widgets.schedule

/** Pure schedule rules. Kept independent from Compose, Android and persistence. */
object ScheduleEngine {
    const val SCHOOL_DAY_LIMIT = 10
    const val MIN_BREAK_MINUTES = 1
    const val MAX_BREAK_MINUTES = 120

    fun validateDay(mode: StudyMode, day: TimetableDay): ValidationResult {
        val issues = mutableSetOf<ScheduleIssue>()
        if (day.weekday !in 1..7 || day.entries.any { it.weekday != day.weekday }) {
            issues += ScheduleIssue.INVALID_WEEKDAY
        }
        if (day.entries.any { it.subject.isBlank() }) issues += ScheduleIssue.EMPTY_SUBJECT
        if (day.entries.any { it.startMinute !in 0..1439 || it.endMinute !in 1..1440 || it.startMinute >= it.endMinute }) {
            issues += ScheduleIssue.INVALID_TIME_RANGE
        }
        if (mode == StudyMode.SCHOOL && day.entries.size > SCHOOL_DAY_LIMIT) {
            issues += ScheduleIssue.TOO_MANY_SCHOOL_LESSONS
        }

        val ordered = day.entries.sortedWith(compareBy<ScheduleEntry> { it.startMinute }.thenBy { it.endMinute })
        if (ordered.zipWithNext().any { (first, second) -> first.endMinute > second.startMinute }) {
            issues += ScheduleIssue.OVERLAPPING_ENTRIES
        }

        val ids = day.entries.map { it.id }.toSet()
        if (day.breaks.any { it.weekday != day.weekday || it.afterEntryId !in ids }) {
            issues += ScheduleIssue.BREAK_REFERENCES_UNKNOWN_ENTRY
        }
        if (day.breaks.any { it.durationMinutes !in MIN_BREAK_MINUTES..MAX_BREAK_MINUTES }) {
            issues += ScheduleIssue.INVALID_BREAK_DURATION
        }
        return ValidationResult(issues)
    }

    fun orderedEntries(day: TimetableDay): List<ScheduleEntry> =
        day.entries.sortedWith(compareBy<ScheduleEntry> { it.startMinute }.thenBy { it.sortOrder })

    /** Returns the current or next entry, or null when the day has ended. */
    fun currentOrNext(day: TimetableDay, nowMinute: Int): ScheduleEntry? =
        orderedEntries(day).firstOrNull { it.endMinute > nowMinute }

    /**
     * Finds the break currently leading into the next entry, or following the
     * current entry. Every break is looked up independently by entry ID.
     */
    fun upcomingBreak(day: TimetableDay, nowMinute: Int): BreakRule? {
        val entries = orderedEntries(day)
        if (entries.size < 2) return null
        val nextIndex = entries.indexOfFirst { it.endMinute > nowMinute }
        val afterIndex = when {
            nextIndex < 0 -> return null
            nowMinute < entries[nextIndex].startMinute -> nextIndex - 1
            else -> nextIndex
        }
        if (afterIndex !in 0 until entries.lastIndex) return null
        val previous = entries[afterIndex]
        return day.breaks.firstOrNull {
            it.weekday == day.weekday && it.afterEntryId == previous.id
        }
    }
}
