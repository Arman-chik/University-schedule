package ru.vsu.cs.schedule.data.local

import kotlinx.serialization.Serializable
import ru.vsu.cs.schedule.domain.model.EducationLevel
import ru.vsu.cs.schedule.domain.model.Lesson
import ru.vsu.cs.schedule.domain.model.LessonFormat
import ru.vsu.cs.schedule.domain.model.LessonWeeks
import ru.vsu.cs.schedule.domain.model.Schedule
import ru.vsu.cs.schedule.domain.model.StudyGroup
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.OffsetDateTime

/**
 * То, что хранится на устройстве. Отдельные DTO нужны, чтобы доменные модели
 * не зависели от формата хранения (их можно менять независимо).
 */
@Serializable
data class CachedSchedule(
    val md5: String?,
    val modified: String?,
    val groups: List<CachedGroup>,
    val lessons: List<CachedLesson>,
    val semesterStart: String? = null,
    val correspondence: List<ru.vsu.cs.schedule.domain.model.CorrespondenceSession> = emptyList(),
)

@Serializable
data class CachedGroup(
    val id: String,
    val level: String,
    val course: Int,
    val number: Int,
    val direction: String?,
    val profile: String?,
)

@Serializable
data class CachedLesson(
    val groupId: String,
    val day: Int,
    val start: String,
    val end: String,
    val weeks: String,
    val subgroup: Int?,
    val subject: String,
    val teacher: String?,
    val room: String?,
    val format: String,
    val moodleCourseId: Int?,
)

fun CachedSchedule.toDomain(): Schedule = Schedule(
    groups = groups.map {
        StudyGroup(
            id = it.id,
            level = EducationLevel.valueOf(it.level),
            course = it.course,
            number = it.number,
            direction = it.direction,
            profile = it.profile,
        )
    },
    lessons = lessons.map {
        Lesson(
            groupId = it.groupId,
            dayOfWeek = DayOfWeek.of(it.day),
            startTime = LocalTime.parse(it.start),
            endTime = LocalTime.parse(it.end),
            weeks = LessonWeeks.valueOf(it.weeks),
            subgroup = it.subgroup,
            subject = it.subject,
            teacher = it.teacher,
            room = it.room,
            format = LessonFormat.valueOf(it.format),
            moodleCourseId = it.moodleCourseId,
        )
    },
    correspondence = correspondence,
    semesterStart = semesterStart?.let { java.time.LocalDate.parse(it) },
    publishedAt = modified?.let { runCatching { OffsetDateTime.parse(it) }.getOrNull() },
)

fun Schedule.toCached(md5: String?, modified: String?): CachedSchedule = CachedSchedule(
    md5 = md5,
    modified = modified,
    semesterStart = semesterStart?.toString(),
    correspondence = correspondence,
    groups = groups.map {
        CachedGroup(it.id, it.level.name, it.course, it.number, it.direction, it.profile)
    },
    lessons = lessons.map {
        CachedLesson(
            groupId = it.groupId,
            day = it.dayOfWeek.value,
            start = it.startTime.toString(),
            end = it.endTime.toString(),
            weeks = it.weeks.name,
            subgroup = it.subgroup,
            subject = it.subject,
            teacher = it.teacher,
            room = it.room,
            format = it.format.name,
            moodleCourseId = it.moodleCourseId,
        )
    },
)
