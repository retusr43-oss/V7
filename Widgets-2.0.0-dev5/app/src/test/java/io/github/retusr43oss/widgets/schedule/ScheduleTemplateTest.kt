package io.github.retusr43oss.widgets.schedule

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ScheduleTemplateTest {
    @Test fun createsSequentialSchoolLessonsWithBreaks() {
        val rows = ScheduleTemplate.generate(2, 3, "08:00", 45, 10, true)
        assertEquals(listOf("08:00" to "08:45", "08:55" to "09:40", "09:50" to "10:35"), rows.map { it.start to it.end })
        assertEquals(listOf("Урок 1", "Урок 2", "Урок 3"), rows.map { it.title })
        assertEquals(listOf(1, 2, 3), rows.map { it.position })
    }

    @Test fun createsStudentPairs() {
        val rows = ScheduleTemplate.generate(5, 2, "09:00", 80, 15, false)
        assertEquals("CLASS", rows.first().kind)
        assertEquals("Пара 2", rows.last().title)
        assertEquals("10:35", rows.last().start)
    }

    @Test fun rejectsUnsupportedTemplateValues() {
        assertThrows(IllegalArgumentException::class.java) { ScheduleTemplate.generate(0, 2, "08:00", 45, 10, true) }
        assertThrows(IllegalArgumentException::class.java) { ScheduleTemplate.generate(1, 11, "08:00", 45, 10, true) }
        assertThrows(IllegalArgumentException::class.java) { ScheduleTemplate.generate(1, 2, "08:00", 42, 10, true) }
        assertThrows(IllegalArgumentException::class.java) { ScheduleTemplate.generate(1, 2, "23:30", 45, 10, true) }
        assertThrows(IllegalArgumentException::class.java) { ScheduleTemplate.generate(1, 2, "23:00", 50, 15, true) }
    }
}
