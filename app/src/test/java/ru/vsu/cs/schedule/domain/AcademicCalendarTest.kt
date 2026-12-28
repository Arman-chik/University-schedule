package ru.vsu.cs.schedule.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import ru.vsu.cs.schedule.domain.model.WeekType
import java.time.LocalDate

class AcademicCalendarTest {

    private val calendar = AcademicCalendar(semesterStart = LocalDate.of(2026, 9, 1))

    @Test
    fun `first week of semester is numerator`() {
        assertEquals(1, calendar.weekNumber(LocalDate.of(2026, 9, 1)))
        assertEquals(WeekType.NUMERATOR, calendar.weekType(LocalDate.of(2026, 9, 5)))
    }

    @Test
    fun `second week is denominator`() {
        assertEquals(2, calendar.weekNumber(LocalDate.of(2026, 9, 7)))
        assertEquals(WeekType.DENOMINATOR, calendar.weekType(LocalDate.of(2026, 9, 7)))
    }

    @Test
    fun `whole week has the same type from monday to sunday`() {
        val monday = LocalDate.of(2026, 10, 12)
        (0L..6L).forEach { shift ->
            assertEquals(WeekType.NUMERATOR, calendar.weekType(monday.plusDays(shift)))
        }
    }

    @Test
    fun `matches calendar sheet from the schedule file`() {
        // Значения взяты из листа «Календарь 2026»: жёлтые — числитель, серые — знаменатель.
        assertEquals(7, calendar.weekNumber(LocalDate.of(2026, 10, 12)))
        assertEquals(WeekType.DENOMINATOR, calendar.weekType(LocalDate.of(2026, 11, 2)))
        assertEquals(WeekType.NUMERATOR, calendar.weekType(LocalDate.of(2026, 12, 7)))
        assertEquals(WeekType.DENOMINATOR, calendar.weekType(LocalDate.of(2026, 12, 31)))
    }

    @Test
    fun `date before semester is treated as first week`() {
        assertEquals(1, calendar.weekNumber(LocalDate.of(2026, 8, 20)))
    }
}
