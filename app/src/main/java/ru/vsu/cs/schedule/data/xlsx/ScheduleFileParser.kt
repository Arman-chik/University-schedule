package ru.vsu.cs.schedule.data.xlsx

import ru.vsu.cs.schedule.domain.model.EducationLevel
import ru.vsu.cs.schedule.domain.model.Lesson
import ru.vsu.cs.schedule.domain.model.StudyGroup
import ru.vsu.cs.schedule.domain.model.CorrespondenceSession
import ru.vsu.cs.schedule.domain.model.SessionLesson
import java.time.LocalDate

/** Превращает скачанный xlsx в список групп и пар (бакалавриат + магистратура). */
class ScheduleFileParser(private val reader: XlsxReader = XlsxReader()) {

    fun parse(bytes: ByteArray): ParsedSheet {
        val sheets = reader.readSheets(bytes) { name -> levelOf(name) != null || "заоч" in name.lowercase() || name.startsWith("Календарь", true) }
        if (sheets.isEmpty()) throw XlsxFormatException("В файле не найден лист с расписанием")

        val groups = mutableListOf<StudyGroup>()
        val lessons = mutableListOf<Lesson>()
        val correspondence = mutableListOf<CorrespondenceSession>()
        var semesterStart: LocalDate? = null
        for ((name, grid) in sheets) {
            if (name.startsWith("Календарь", true)) {
                semesterStart = parseSemesterStart(name, grid)
                continue
            }
            val level = levelOf(name)
            if (level == null) {
                correspondence += parseCorrespondence(grid)
                continue
            }
            val parsed = ScheduleSheetParser(level).parse(grid)
            groups += parsed.groups
            lessons += parsed.lessons
        }
        return ParsedSheet(groups, lessons, correspondence, semesterStart)
    }

    private fun parseSemesterStart(name: String, grid: SheetGrid): LocalDate? {
        val year = Regex("20[0-9]{2}").find(name)?.value?.toInt() ?: return null
        val months = listOf("январь", "февраль", "март", "апрель", "май", "июнь", "июль", "август", "сентябрь", "октябрь", "ноябрь", "декабрь")
        for (row in 1 until grid.maxRow) {
            for (column in 1..minOf(grid.maxCol, 7)) {
                val month = months.indexOf(grid.raw(row, column)?.trim()?.lowercase()) + 1
                if (month == 0) continue
                for (dayRow in row + 1..minOf(grid.maxRow, row + 6)) {
                    val days = (1..minOf(grid.maxCol, 7)).mapNotNull { grid.raw(dayRow, it)?.toDoubleOrNull()?.toInt() }
                    if (days.isNotEmpty()) return LocalDate.of(year, month, days.first())
                }
            }
        }
        return null
    }

    private fun parseCorrespondence(grid: SheetGrid): List<CorrespondenceSession> {
        return (3..grid.maxCol).mapNotNull { column ->
            val group = grid.raw(2, column)?.takeIf { it.contains("группа", ignoreCase = true) }
                ?: return@mapNotNull null
            val session = grid.value(3, column) ?: return@mapNotNull null
            val timeColumn = (column - 1 downTo 2).firstOrNull {
                grid.value(1, it)?.contains("Часы звонков", ignoreCase = true) == true
            } ?: return@mapNotNull null
            val lessons = mutableListOf<SessionLesson>()
            for (row in 5..grid.maxRow) {
                val time = grid.raw(row, timeColumn) ?: continue
                if (ScheduleSheetParser.parseTime(time) == null) continue
                val date = grid.value(row, timeColumn - 1) ?: continue
                val end = grid.mergeAt(row, timeColumn)?.bottom ?: row
                val texts = (row..end).mapNotNull { grid.value(it, column)?.trim() }.distinct()
                for (text in texts) lessons += SessionLesson(date, time, text)
            }
            CorrespondenceSession(
                id = "session-$column", course = grid.value(1, column).orEmpty(),
                group = group, title = session, profile = grid.value(4, column).orEmpty(),
                lessons = lessons,
            )
        }.filter { it.lessons.isNotEmpty() }
    }

    private fun levelOf(sheetName: String): EducationLevel? {
        val name = sheetName.lowercase()
        if (!name.startsWith("расписание") || "заоч" in name) return null
        return when {
            "маг" in name -> EducationLevel.MASTER
            "бак" in name || "спец" in name -> EducationLevel.BACHELOR
            else -> null
        }
    }
}
