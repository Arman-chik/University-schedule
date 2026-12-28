package ru.vsu.cs.schedule.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.vsu.cs.schedule.TestData.lesson
import java.time.LocalDate
import java.time.LocalDateTime

class LessonStatusTest {

    private val date = LocalDate.of(2026, 10, 12)
    private val lesson = lesson(start = "16:55", end = "18:30")

    @Test
    fun `before start is upcoming`() {
        val status = LessonStatus.of(lesson, date, LocalDateTime.of(2026, 10, 12, 16, 0))
        assertEquals(LessonStatus.Upcoming, status)
    }

    @Test
    fun `after end is past`() {
        val status = LessonStatus.of(lesson, date, LocalDateTime.of(2026, 10, 12, 18, 30))
        assertEquals(LessonStatus.Past, status)
    }

    @Test
    fun `in the middle is now with progress and minutes left`() {
        val status = LessonStatus.of(lesson, date, LocalDateTime.of(2026, 10, 12, 17, 30))

        assertTrue(status is LessonStatus.Now)
        status as LessonStatus.Now
        assertEquals(60, status.minutesLeft)
        assertTrue(status.progress in 0.36f..0.38f) // 35 из 95 минут
    }

    @Test
    fun `lesson on another day is not now`() {
        val status = LessonStatus.of(lesson, date.plusDays(1), LocalDateTime.of(2026, 10, 12, 17, 30))
        assertEquals(LessonStatus.Upcoming, status)
    }
}
