package ru.vsu.cs.schedule.data.xlsx

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import ru.vsu.cs.schedule.domain.model.EducationLevel
import ru.vsu.cs.schedule.domain.model.LessonWeeks
import java.time.DayOfWeek
import java.time.LocalTime

/** Проверка разбора на маленьком «игрушечном» листе той же структуры, что и настоящий. */
class ScheduleSheetParserTest {

    private val parser = ScheduleSheetParser(EducationLevel.BACHELOR)

    // Шапка: группа 6 — один столбец (C), группа 8 — два столбца-подгруппы (D, E).
    private val header = mapOf(
        "A1" to "День недели", "B1" to "Часы звонков",
        "C1" to "3 курс", "D1" to "3 курс",
        "C2" to "6 группа", "D2" to "8 группа",
        "C3" to "Направление \"ИСиТ\"", "D3" to "Направление \"Программная инженерия\"",
        "C4" to "ПИвИС", "D4" to "профиль \"Информационные системы и сетевые технологии\"",
        "A5" to "Понедельник",
        "B5" to "8:00 - 9:35", "B7" to "9:45 - 11:20",
    )
    private val headerMerges = listOf("A5:A8", "B5:B6", "B7:B8", "D1:E1", "D2:E2")

    private fun parse(cells: Map<String, String>, merges: List<String> = emptyList()) =
        parser.parse(SheetGrid.of(header + cells, headerMerges + merges))

    @Test
    fun `finds groups with course, direction and profile`() {
        val groups = parse(emptyMap()).groups

        assertEquals(listOf("b-3-6", "b-3-8"), groups.map { it.id })
        assertEquals("ИСиТ", groups[0].direction)
        assertEquals("Информационные системы и сетевые технологии", groups[1].profile)
    }

    @Test
    fun `vertically merged cell is every week`() {
        val lessons = parse(
            mapOf("C5" to "Методы оптимизации доц. Михин Е.А. 305П"),
            merges = listOf("C5:C6"),
        ).lessons

        assertEquals(1, lessons.size)
        with(lessons.single()) {
            assertEquals(LessonWeeks.EVERY_WEEK, weeks)
            assertEquals(DayOfWeek.MONDAY, dayOfWeek)
            assertEquals(LocalTime.of(8, 0), startTime)
            assertEquals(LocalTime.of(9, 35), endTime)
        }
    }

    @Test
    fun `top row is numerator and bottom row is denominator`() {
        val lessons = parse(
            mapOf(
                "C7" to "Теория информации ст.преп. Попова Е.В. 297",
                "C8" to "Электродинамика ст.преп. Некипелов Е.А. 305П",
            ),
        ).lessons

        assertEquals(LessonWeeks.NUMERATOR, lessons.first { it.subject == "Теория информации" }.weeks)
        assertEquals(LessonWeeks.DENOMINATOR, lessons.first { it.subject == "Электродинамика" }.weeks)
    }

    @Test
    fun `horizontally merged cell is a lesson for the whole group`() {
        val lessons = parse(
            mapOf("D5" to "Java ст.преп. Гавшин А.Л. 477"),
            merges = listOf("D5:E6"),
        ).lessons.filter { it.groupId == "b-3-8" }

        assertEquals(1, lessons.size)
        assertNull(lessons.single().subgroup)
    }

    @Test
    fun `different cells in group columns are subgroups`() {
        val lessons = parse(
            mapOf(
                "D5" to "Ин.яз. преп. Семенов В.П. 308П",
                "E5" to "Ин.яз. преп. Гафарова М.Х. 309П",
            ),
            merges = listOf("D5:D6", "E5:E6"),
        ).lessons.filter { it.groupId == "b-3-8" }

        assertEquals(listOf(1, 2), lessons.map { it.subgroup })
        assertEquals(listOf("308П", "309П"), lessons.map { it.room })
    }

    @Test
    fun `parses time with and without spaces`() {
        assertEquals(LocalTime.of(11, 30) to LocalTime.of(13, 5), ScheduleSheetParser.parseTime("11:30-13:05"))
        assertEquals(LocalTime.of(8, 0) to LocalTime.of(9, 35), ScheduleSheetParser.parseTime("8:00 - 9:35"))
        assertNull(ScheduleSheetParser.parseTime("Часы звонков"))
    }
}
