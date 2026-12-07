package io.github.retusr43oss.widgets.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ScheduleBackupTest {
    @Test fun roundTripKeepsScheduleAndProfile() {
        val profile = ProfileEntity(role = "SCHOOL", name = "Alex", grade = "7", classLetter = "A")
        val lesson = LessonEntity(dayOfWeek = 1, position = 1, title = "Math", room = "101", start = "08:00", end = "08:45", breakAfter = 10)
        val decoded = ScheduleBackup.decode(ScheduleBackup.encode(listOf(lesson), profile))
        assertEquals("Math", decoded.lessons.single().title)
        assertEquals(10, decoded.lessons.single().breakAfter)
        assertEquals("Alex", decoded.profile?.name)
    }

    @Test fun rejectsUnsupportedSchemaVersion() {
        val invalid = "{\"format\":\"widgets-schedule\",\"version\":99,\"lessons\":[]}"
        assertThrows(IllegalArgumentException::class.java) { ScheduleBackup.decode(invalid) }
    }

    @Test fun acceptsFlexibleStudentCourseAndOptionalGroup() {
        val profile = ProfileEntity(role = "STUDENT", name = "Alex", course = "2 курс", groupName = "")
        val decoded = ScheduleBackup.decode(ScheduleBackup.encode(emptyList(), profile))
        assertEquals("2 курс", decoded.profile?.course)
        assertEquals("", decoded.profile?.groupName)
    }

    @Test fun rejectsMalformedLessonFields() {
        val invalid = """{"format":"widgets-schedule","version":1,"lessons":[{"day":1,"position":1,"title":"","start":"08:00","end":"08:45"}]}"""
        assertThrows(IllegalArgumentException::class.java) { ScheduleBackup.decode(invalid) }
    }

    @Test fun rejectsOverlappingLessonsBeforeImport() {
        val profile = ProfileEntity(role = "SCHOOL", name = "Alex", grade = "7", classLetter = "A")
        val first = LessonEntity(dayOfWeek = 1, position = 1, title = "Math", start = "08:00", end = "08:45")
        val second = LessonEntity(dayOfWeek = 1, position = 2, title = "Physics", start = "08:30", end = "09:15")
        assertThrows(IllegalArgumentException::class.java) { ScheduleBackup.decode(ScheduleBackup.encode(listOf(first, second), profile)) }
    }
}
