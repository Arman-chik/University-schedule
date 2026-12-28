package ru.vsu.cs.schedule

import ru.vsu.cs.schedule.domain.model.EducationLevel
import ru.vsu.cs.schedule.domain.model.Lesson
import ru.vsu.cs.schedule.domain.model.LessonFormat
import ru.vsu.cs.schedule.domain.model.LessonWeeks
import ru.vsu.cs.schedule.domain.model.StudyGroup
import java.time.DayOfWeek
import java.time.LocalTime

/** Заготовки для тестов. */
object TestData {

    val group = StudyGroup(
        id = "b-3-6",
        level = EducationLevel.BACHELOR,
        course = 3,
        number = 6,
        direction = "Информационные системы и технологии",
        profile = "ПИвИС",
    )

    fun lesson(
        day: DayOfWeek = DayOfWeek.MONDAY,
        start: String = "16:55",
        end: String = "18:30",
        weeks: LessonWeeks = LessonWeeks.EVERY_WEEK,
        subject: String = "Разработка мобильных приложений",
        groupId: String = group.id,
        subgroup: Int? = null,
    ) = Lesson(
        groupId = groupId,
        dayOfWeek = day,
        startTime = LocalTime.parse(start),
        endTime = LocalTime.parse(end),
        weeks = weeks,
        subgroup = subgroup,
        subject = subject,
        teacher = "асс. Ушаков В.А.",
        room = "297",
        format = LessonFormat.CLASSROOM,
        moodleCourseId = null,
    )
}
