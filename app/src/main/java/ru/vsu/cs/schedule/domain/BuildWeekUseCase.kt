package ru.vsu.cs.schedule.domain

import ru.vsu.cs.schedule.domain.model.DaySchedule
import ru.vsu.cs.schedule.domain.model.Lesson
import ru.vsu.cs.schedule.domain.model.WeekType
import java.time.DayOfWeek
import java.time.LocalDate

/**
 * Собирает неделю (пн–сб) для группы: оставляет только пары нужного типа недели
 * и сортирует их по времени.
 */
class BuildWeekUseCase {

    operator fun invoke(
        lessons: List<Lesson>,
        groupId: String,
        weekType: WeekType,
        weekStart: LocalDate,
    ): List<DaySchedule> {
        val byDay = lessons
            .asSequence()
            .filter { it.groupId == groupId && it.weeks.matches(weekType) }
            .sortedWith(compareBy<Lesson>({ it.startTime }, { it.subgroup ?: 0 }))
            .groupBy { it.dayOfWeek }

        return STUDY_DAYS.mapIndexed { index, day ->
            DaySchedule(
                date = weekStart.plusDays(index.toLong()),
                lessons = byDay[day].orEmpty(),
            )
        }
    }

    companion object {
        val STUDY_DAYS = listOf(
            DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY,
        )
    }
}
