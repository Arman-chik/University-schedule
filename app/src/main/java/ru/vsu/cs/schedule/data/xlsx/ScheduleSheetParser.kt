package ru.vsu.cs.schedule.data.xlsx

import ru.vsu.cs.schedule.domain.model.EducationLevel
import ru.vsu.cs.schedule.domain.model.Lesson
import ru.vsu.cs.schedule.domain.model.LessonWeeks
import ru.vsu.cs.schedule.domain.model.StudyGroup
import java.time.DayOfWeek
import java.time.LocalTime

data class ParsedSheet(
    val groups: List<StudyGroup>,
    val lessons: List<Lesson>,
    val correspondence: List<ru.vsu.cs.schedule.domain.model.CorrespondenceSession> = emptyList(),
    val semesterStart: java.time.LocalDate? = null,
)

/**
 * Разбирает лист расписания ФКН.
 *
 * Как устроен лист:
 *  - строки 1–4 — шапка: курс, «N группа», направление, профиль;
 *  - столбец A — день недели (объединён на весь день),
 *    столбец B — время пары (объединено на 2 строки);
 *  - верхняя строка пары — числитель, нижняя — знаменатель;
 *    если ячейка объединена на обе строки — пара каждую неделю;
 *  - группа может занимать несколько столбцов — это подгруппы.
 */
class ScheduleSheetParser(private val level: EducationLevel) {

    fun parse(grid: SheetGrid): ParsedSheet {
        val groupColumns = findGroups(grid)
        val lessons = mutableListOf<Lesson>()

        var row = FIRST_DATA_ROW
        while (row <= grid.maxRow) {
            val day = parseDay(grid.value(row, DAY_COLUMN))
            val time = grid.raw(row, TIME_COLUMN)?.let(::parseTime)
            if (day == null || time == null) {
                row++
                continue
            }
            val slot = grid.mergeAt(row, TIME_COLUMN) ?: CellRange(row, TIME_COLUMN, row, TIME_COLUMN)
            for ((group, columns) in groupColumns) {
                lessons += parseSlot(grid, group, columns, slot, day, time.first, time.second)
            }
            row = slot.bottom + 1
        }
        return ParsedSheet(groupColumns.map { it.first }, lessons)
    }

    private fun parseSlot(
        grid: SheetGrid,
        group: StudyGroup,
        columns: List<Int>,
        slot: CellRange,
        day: DayOfWeek,
        start: LocalTime,
        end: LocalTime,
    ): List<Lesson> {
        // Для каждого столбца группы: какой текст в какие недели.
        val entries = LinkedHashMap<Pair<LessonWeeks, String>, MutableList<Int>>()
        columns.forEachIndexed { index, col ->
            val top = grid.value(slot.top, col)?.normalize()
            val bottom = if (slot.height > 1) grid.value(slot.top + 1, col)?.normalize() else top
            val cellEntries = when {
                top == null && bottom == null -> emptyList()
                top == bottom -> listOf(LessonWeeks.EVERY_WEEK to top!!)
                else -> listOfNotNull(
                    top?.let { LessonWeeks.NUMERATOR to it },
                    bottom?.let { LessonWeeks.DENOMINATOR to it },
                )
            }
            for (entry in cellEntries) entries.getOrPut(entry) { mutableListOf() } += index
        }

        return entries.flatMap { (entry, indices) ->
            val (weeks, text) = entry
            val subgroups: List<Int?> =
                if (indices.size == columns.size) listOf(null) else indices.map { it + 1 }
            val parsed = LessonTextParser.parse(text)
            subgroups.map { subgroup ->
                Lesson(
                    groupId = group.id,
                    dayOfWeek = day,
                    startTime = start,
                    endTime = end,
                    weeks = weeks,
                    subgroup = subgroup,
                    subject = parsed.subject,
                    teacher = parsed.teacher,
                    room = parsed.room,
                    format = parsed.format,
                    moodleCourseId = parsed.moodleCourseId,
                )
            }
        }
    }

    /** Находит группы в шапке и столбцы, которые им принадлежат. */
    private fun findGroups(grid: SheetGrid): List<Pair<StudyGroup, List<Int>>> {
        val result = mutableListOf<Pair<StudyGroup, MutableList<Int>>>()
        var currentCourse: Int? = null

        for (col in FIRST_GROUP_COLUMN..grid.maxCol) {
            grid.value(COURSE_ROW, col)?.let { text ->
                COURSE_REGEX.find(text)?.groupValues?.get(1)?.toIntOrNull()?.let { currentCourse = it }
            }
            val groupNumber = grid.raw(GROUP_ROW, col)
                ?.let { GROUP_REGEX.find(it)?.groupValues?.get(1)?.toIntOrNull() }
            val course = currentCourse

            if (groupNumber != null && course != null) {
                val group = StudyGroup(
                    id = groupId(level, course, groupNumber),
                    level = level,
                    course = course,
                    number = groupNumber,
                    direction = grid.value(DIRECTION_ROW, col)?.let(::cleanHeader),
                    profile = grid.value(PROFILE_ROW, col)?.let(::cleanHeader),
                )
                result += group to mutableListOf(col)
            } else if (result.isNotEmpty()) {
                // Подгруппа должна находиться внутри объединённого заголовка своей группы.
                val previous = result.last()
                val header = grid.mergeAt(GROUP_ROW, col)
                if (header != null && header.left == previous.second.first()) previous.second += col
            }
        }
        return result.distinctBy { it.first.id }
    }

    companion object {
        private const val COURSE_ROW = 1
        private const val GROUP_ROW = 2
        private const val DIRECTION_ROW = 3
        private const val PROFILE_ROW = 4
        private const val FIRST_DATA_ROW = 5
        private const val DAY_COLUMN = 1
        private const val TIME_COLUMN = 2
        private const val FIRST_GROUP_COLUMN = 3

        private val COURSE_REGEX = Regex("""(\d+)\s*курс""")
        private val GROUP_REGEX = Regex("""(\d+)\s*группа""")
        private val TIME_REGEX = Regex("""(\d{1,2}):(\d{2})\s*[-–—]\s*(\d{1,2}):(\d{2})""")
        private val WHITESPACE = Regex("""\s+""")

        fun groupId(level: EducationLevel, course: Int, number: Int): String {
            val prefix = if (level == EducationLevel.MASTER) "m" else "b"
            return "$prefix-$course-$number"
        }

        fun parseTime(text: String): Pair<LocalTime, LocalTime>? {
            val m = TIME_REGEX.find(text) ?: return null
            val (h1, m1, h2, m2) = m.destructured
            return LocalTime.of(h1.toInt(), m1.toInt()) to LocalTime.of(h2.toInt(), m2.toInt())
        }

        fun parseDay(text: String?): DayOfWeek? {
            val t = text?.trim()?.lowercase() ?: return null
            return when {
                t.startsWith("пон") -> DayOfWeek.MONDAY
                t.startsWith("вт") -> DayOfWeek.TUESDAY
                t.startsWith("ср") -> DayOfWeek.WEDNESDAY
                t.startsWith("чет") -> DayOfWeek.THURSDAY
                t.startsWith("пят") -> DayOfWeek.FRIDAY
                t.startsWith("суб") -> DayOfWeek.SATURDAY
                else -> null
            }
        }

        /** «профиль "Программная инженерия"» -> «Программная инженерия» */
        private fun cleanHeader(text: String): String =
            text.replace(WHITESPACE, " ").trim()
                .removePrefix("Направление ").removePrefix("направление ")
                .removePrefix("профиль ").removePrefix("программа ")
                .trim().trim('"', ' ')

        private fun String.normalize(): String? = replace(WHITESPACE, " ").trim().ifEmpty { null }
    }
}
