package io.github.retusr43oss.widgets.schedule

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleEngineTest {
    private fun entry(id: String, start: Int, end: Int, day: Int = 1) =
        ScheduleEntry(id, day, "Subject $id", start, end)

    @Test
    fun supportsEveryWeekday() {
        for (weekday in 1..7) {
            val day = TimetableDay(weekday, listOf(entry("a", 480, 520, weekday)))
            assertTrue("weekday $weekday", ScheduleEngine.validateDay(StudyMode.SCHOOL, day).isValid)
        }
    }

    @Test
    fun schoolAllowsTenLessonsButRejectsEleven() {
        val ten = (0 until 10).map { entry("$it", it * 60, it * 60 + 40) }
        val eleven = ten + entry("10", 600, 640)
        assertFalse(ScheduleEngine.validateDay(StudyMode.SCHOOL, TimetableDay(1, ten)).issues.contains(ScheduleIssue.TOO_MANY_SCHOOL_LESSONS))
        assertTrue(ScheduleEngine.validateDay(StudyMode.SCHOOL, TimetableDay(1, eleven)).issues.contains(ScheduleIssue.TOO_MANY_SCHOOL_LESSONS))
        assertFalse(ScheduleEngine.validateDay(StudyMode.STUDENT, TimetableDay(1, eleven)).issues.contains(ScheduleIssue.TOO_MANY_SCHOOL_LESSONS))
    }

    @Test
    fun differentBreaksAreResolvedByTheirOwnPrecedingEntry() {
        val day = TimetableDay(
            weekday = 1,
            entries = listOf(entry("a", 480, 520), entry("b", 530, 570), entry("c", 585, 625)),
            breaks = listOf(BreakRule(1, "a", 10), BreakRule(1, "b", 15)),
        )
        assertEquals(10, ScheduleEngine.upcomingBreak(day, 515)?.durationMinutes)
        assertEquals(15, ScheduleEngine.upcomingBreak(day, 540)?.durationMinutes)
        assertNull(ScheduleEngine.upcomingBreak(day, 700))
    }

    @Test
    fun detectsOverlapsAndInvalidTimeRanges() {
        val day = TimetableDay(1, listOf(entry("a", 480, 540), entry("b", 530, 580), entry("c", 600, 600)))
        val issues = ScheduleEngine.validateDay(StudyMode.SCHOOL, day).issues
        assertTrue(issues.contains(ScheduleIssue.OVERLAPPING_ENTRIES))
        assertTrue(issues.contains(ScheduleIssue.INVALID_TIME_RANGE))
    }

    @Test
    fun breakMustReferToAnEntryOnTheSameDayAndHaveValidDuration() {
        val day = TimetableDay(1, listOf(entry("a", 480, 520)), listOf(BreakRule(2, "missing", 0)))
        val issues = ScheduleEngine.validateDay(StudyMode.SCHOOL, day).issues
        assertTrue(issues.contains(ScheduleIssue.BREAK_REFERENCES_UNKNOWN_ENTRY))
        assertTrue(issues.contains(ScheduleIssue.INVALID_BREAK_DURATION))
    }
}
