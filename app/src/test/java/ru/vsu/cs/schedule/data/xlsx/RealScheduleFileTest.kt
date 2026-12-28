package ru.vsu.cs.schedule.data.xlsx

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.vsu.cs.schedule.domain.model.EducationLevel
import ru.vsu.cs.schedule.domain.model.LessonWeeks
import java.time.DayOfWeek
import java.time.LocalTime

/**
 * Разбор настоящего файла расписания ФКН (осень 2026),
 * лежит в app/src/test/resources/schedule_autumn_2026.xlsx.
 */
class RealScheduleFileTest {

    private val parsed by lazy {
        val bytes = javaClass.classLoader!!.getResourceAsStream("schedule_autumn_2026.xlsx")!!.readBytes()
        ScheduleFileParser().parse(bytes)
    }

    @Test
    fun `current bundled schedule covers all published courses and correspondence sessions`() {
        val current = ScheduleFileParser().parse(java.io.File("src/main/assets/schedule.xlsx").readBytes())
        assertEquals((1..6).toSet(), current.groups.filter { it.level == EducationLevel.BACHELOR }.map { it.course }.toSet())
        assertEquals(setOf(1, 2), current.groups.filter { it.level == EducationLevel.MASTER }.map { it.course }.toSet())
        assertEquals(current.groups.size, current.groups.map { it.id }.distinct().size)
        assertEquals(java.time.LocalDate.of(2026, 9, 1), current.semesterStart)
        assertEquals(82, current.groups.size)
        assertTrue(current.lessons.isNotEmpty())
        assertTrue(current.correspondence.isNotEmpty())
        println("Current schedule: ${current.groups.size} groups, ${current.lessons.size} lessons, ${current.correspondence.size} sessions")
    }

    @Test
    fun `finds bachelor and master groups`() {
        val bachelors = parsed.groups.filter { it.level == EducationLevel.BACHELOR }
        val masters = parsed.groups.filter { it.level == EducationLevel.MASTER }

        assertEquals(17, bachelors.count { it.course == 3 })
        assertTrue(masters.isNotEmpty())
    }

    @Test
    fun `third year group 6 has mobile development on monday numerator`() {
        val lesson = parsed.lessons.single {
            it.groupId == "b-3-6" &&
                it.dayOfWeek == DayOfWeek.MONDAY &&
                it.startTime == LocalTime.of(16, 55)
        }

        assertEquals("Разработка мобильных приложений", lesson.subject)
        assertEquals("асс. Ушаков В.А.", lesson.teacher)
        assertEquals("297", lesson.room)
        assertEquals(LessonWeeks.NUMERATOR, lesson.weeks)
    }

    @Test
    fun `stream lecture merged across groups appears in every group`() {
        // «Методы оптимизации» во вторник 11:30 объединены на группы 1–7 третьего курса.
        val groups = parsed.lessons
            .filter {
                it.dayOfWeek == DayOfWeek.TUESDAY &&
                    it.startTime == LocalTime.of(11, 30) &&
                    it.subject == "Методы оптимизации"
            }
            .map { it.groupId }
            .toSet()

        assertTrue(groups.containsAll((1..7).map { "b-3-$it" }))
    }

    @Test
    fun `teacher never stays inside subject name`() {
        // Если парсер не распознал преподавателя, его должность «доц.»/«проф.» осталась бы в названии.
        val titles = Regex("""\b(доц|проф|асс|преп)\.""")
        val broken = parsed.lessons.filter { titles.containsMatchIn(it.subject) }
        assertEquals(emptyList<String>(), broken.map { it.subject })
    }
}
