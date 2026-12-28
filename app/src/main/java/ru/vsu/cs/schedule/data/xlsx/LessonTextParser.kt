package ru.vsu.cs.schedule.data.xlsx

import ru.vsu.cs.schedule.domain.model.LessonFormat

/** Разобранный текст ячейки. */
data class LessonText(
    val subject: String,
    val teacher: String?,
    val room: String?,
    val format: LessonFormat,
    val moodleCourseId: Int?,
)

/**
 * Разбирает текст ячейки вида
 * «Методы оптимизации (id=30764) доц. Михин Е.А. 305П»
 * на предмет, преподавателя, аудиторию и id курса в Moodle.
 */
object LessonTextParser {

    private val MOODLE_ID = Regex("""\(id=(\d+)\)""")
    private val DISTANCE = Regex("""\(ДО\)""")
    private val TEACHER = Regex(
        """(доц\.|ст\.\s?преп\.|проф\.|асс\.|преп\.)\s*""" +
            """([А-ЯЁ][а-яё]+(?:-[А-ЯЁ][а-яё]+)?\s+[А-ЯЁ]\.\s?(?:[А-ЯЁ]\.)?)""",
    )
    private val WHITESPACE = Regex("""\s+""")

    fun parse(rawText: String): LessonText {
        var text = rawText.replace(WHITESPACE, " ").trim()

        val moodleId = MOODLE_ID.find(text)?.groupValues?.get(1)?.toIntOrNull()
        text = text.replace(MOODLE_ID, " ")

        val isDistance = DISTANCE.containsMatchIn(text)
        text = text.replace(DISTANCE, " ").replace(WHITESPACE, " ").trim()

        val teacherMatch = TEACHER.find(text)
        val subject: String
        val teacher: String?
        val room: String?
        if (teacherMatch != null) {
            subject = text.substring(0, teacherMatch.range.first).cleanEdges()
            val title = teacherMatch.groupValues[1].replace(" ", "")
            teacher = "$title ${teacherMatch.groupValues[2].trim()}"
            room = text.substring(teacherMatch.range.last + 1).cleanEdges().ifEmpty { null }
        } else {
            // Без преподавателя: «Русский язык для иностранцев, главный корпус, 439» —
            // всё после первой запятой считаем местом проведения.
            val comma = text.indexOf(',')
            subject = (if (comma > 0) text.substring(0, comma) else text).cleanEdges()
            teacher = null
            room = if (comma > 0) text.substring(comma + 1).cleanEdges().ifEmpty { null } else null
        }

        return LessonText(
            subject = subject.ifEmpty { text },
            teacher = teacher,
            room = room,
            format = detectFormat(subject, isDistance),
            moodleCourseId = moodleId,
        )
    }

    private fun detectFormat(subject: String, isDistance: Boolean): LessonFormat {
        val lower = subject.lowercase()
        return when {
            "физическая культура" in lower -> LessonFormat.PHYSICAL_EDUCATION
            "военн" in lower || lower == "вуц" || lower == "овп" -> LessonFormat.MILITARY
            isDistance -> LessonFormat.ONLINE
            else -> LessonFormat.CLASSROOM
        }
    }

    private fun String.cleanEdges(): String = trim().trim(',', ' ', ';')
}
