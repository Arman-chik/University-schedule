package ru.vsu.cs.schedule.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.vsu.cs.schedule.TestData.lesson
import ru.vsu.cs.schedule.domain.model.LessonWeeks
import ru.vsu.cs.schedule.domain.model.WeekType
import java.time.DayOfWeek
import java.time.LocalDate

class BuildWeekUseCaseTest {

    private val buildWeek = BuildWeekUseCase()
    private val monday = LocalDate.of(2026, 10, 12)

    @Test
    fun `week has six days with correct dates`() {
        val days = buildWeek(emptyList(), "b-3-6", WeekType.NUMERATOR, monday)

        assertEquals(6, days.size)
        assertEquals(monday, days.first().date)
        assertEquals(LocalDate.of(2026, 10, 17), days.last().date)
        assertTrue(days.all { it.lessons.isEmpty() })
    }

    @Test
    fun `numerator week hides denominator lessons`() {
        val lessons = listOf(
            lesson(subject = "Каждую неделю", weeks = LessonWeeks.EVERY_WEEK),
            lesson(subject = "Числитель", weeks = LessonWeeks.NUMERATOR),
            lesson(subject = "Знаменатель", weeks = LessonWeeks.DENOMINATOR),
        )

        val numerator = buildWeek(lessons, "b-3-6", WeekType.NUMERATOR, monday)[0].lessons
        val denominator = buildWeek(lessons, "b-3-6", WeekType.DENOMINATOR, monday)[0].lessons

        assertEquals(listOf("Каждую неделю", "Числитель"), numerator.map { it.subject })
        assertEquals(listOf("Каждую неделю", "Знаменатель"), denominator.map { it.subject })
    }

    @Test
    fun `lessons are sorted by time and put into their day`() {
        val lessons = listOf(
            lesson(day = DayOfWeek.TUESDAY, start = "13:25", end = "15:00", subject = "Вторая"),
            lesson(day = DayOfWeek.TUESDAY, start = "11:30", end = "13:05", subject = "Первая"),
            lesson(day = DayOfWeek.SATURDAY, subject = "Суббота"),
        )

        val days = buildWeek(lessons, "b-3-6", WeekType.NUMERATOR, monday)

        assertEquals(listOf("Первая", "Вторая"), days[1].lessons.map { it.subject })
        assertEquals(listOf("Суббота"), days[5].lessons.map { it.subject })
    }

    @Test
    fun `lessons of other groups are ignored`() {
        val lessons = listOf(lesson(groupId = "b-3-6"), lesson(groupId = "b-3-7"))

        val days = buildWeek(lessons, "b-3-6", WeekType.NUMERATOR, monday)

        assertEquals(1, days[0].lessons.size)
    }
}
