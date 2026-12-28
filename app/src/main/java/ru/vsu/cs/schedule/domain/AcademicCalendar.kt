package ru.vsu.cs.schedule.domain

import ru.vsu.cs.schedule.domain.model.WeekType
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/**
 * Считает номер учебной недели и числтель/знаменатель.
 *
 * Неделя, в которую попадает начало семестра, — первая и это числитель,
 * дальше они чередуются (так устроен лист «Календарь» в файле расписания).
 */
class AcademicCalendar(private val semesterStart: LocalDate) {

    fun weekNumber(date: LocalDate): Int {
        val weeks = ChronoUnit.WEEKS.between(mondayOf(semesterStart), mondayOf(date))
        return (weeks + 1).coerceAtLeast(1).toInt()
    }

    fun weekType(date: LocalDate): WeekType =
        if (weekNumber(date) % 2 == 1) WeekType.NUMERATOR else WeekType.DENOMINATOR

    companion object {
        fun mondayOf(date: LocalDate): LocalDate =
            date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }
}
