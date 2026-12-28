package ru.vsu.cs.schedule.domain.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.OffsetDateTime

/** Числитель или знаменатель — тип учебной недели. */
enum class WeekType { NUMERATOR, DENOMINATOR }

/** В какие недели проходит пара. */
enum class LessonWeeks {
    EVERY_WEEK, NUMERATOR, DENOMINATOR;

    fun matches(weekType: WeekType): Boolean = when (this) {
        EVERY_WEEK -> true
        NUMERATOR -> weekType == WeekType.NUMERATOR
        DENOMINATOR -> weekType == WeekType.DENOMINATOR
    }
}

/** Формат пары — от него зависит цвет карточки. */
enum class LessonFormat { CLASSROOM, ONLINE, PHYSICAL_EDUCATION, MILITARY }

enum class EducationLevel { BACHELOR, MASTER }

data class StudyGroup(
    val id: String,
    val level: EducationLevel,
    val course: Int,
    val number: Int,
    val direction: String?,
    val profile: String?,
) {
    val title: String get() = "$number группа"
    val courseTitle: String
        get() = if (level == EducationLevel.MASTER) "$course курс магистратуры" else "$course курс"
}

data class Lesson(
    val groupId: String,
    val dayOfWeek: DayOfWeek,
    val startTime: LocalTime,
    val endTime: LocalTime,
    val weeks: LessonWeeks,
    /** Номер подгруппы или null, если пара для всей группы. */
    val subgroup: Int?,
    val subject: String,
    val teacher: String?,
    val room: String?,
    val format: LessonFormat,
    val moodleCourseId: Int?,
)


@kotlinx.serialization.Serializable
data class SessionLesson(val dateLabel: String, val time: String, val text: String)

@kotlinx.serialization.Serializable
data class CorrespondenceSession(
    val id: String,
    val course: String,
    val group: String,
    val title: String,
    val profile: String,
    val lessons: List<SessionLesson>,
)

data class Schedule(
    val groups: List<StudyGroup>,
    val lessons: List<Lesson>,
    /** Когда деканат последний раз обновил файл. */
    val publishedAt: OffsetDateTime?,
    val semesterStart: LocalDate? = null,
    val correspondence: List<CorrespondenceSession> = emptyList(),
)

/** Результат загрузки: само расписание и откуда оно взялось. */
data class ScheduleSnapshot(
    val schedule: Schedule,
    /** true — сеть недоступна, показана сохранённая копия. */
    val isOffline: Boolean,
)

data class DaySchedule(
    val date: LocalDate,
    val lessons: List<Lesson>,
)
