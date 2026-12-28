package ru.vsu.cs.schedule.domain

import ru.vsu.cs.schedule.domain.model.Lesson
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

/** Состояние пары относительно текущего момента. */
sealed interface LessonStatus {
    data object Past : LessonStatus
    data object Upcoming : LessonStatus
    data class Now(val progress: Float, val minutesLeft: Long) : LessonStatus

    companion object {
        fun of(lesson: Lesson, lessonDate: LocalDate, now: LocalDateTime): LessonStatus {
            val start = lessonDate.atTime(lesson.startTime)
            val end = lessonDate.atTime(lesson.endTime)
            return when {
                !now.isBefore(end) -> Past
                now.isBefore(start) -> Upcoming
                else -> {
                    val total = Duration.between(start, end).seconds.toFloat()
                    val passed = Duration.between(start, now).seconds.toFloat()
                    val left = Duration.between(now, end).toMinutes()
                    Now(progress = (passed / total).coerceIn(0f, 1f), minutesLeft = left)
                }
            }
        }
    }
}
