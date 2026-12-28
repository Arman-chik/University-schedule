package ru.vsu.cs.schedule.data.xlsx

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import ru.vsu.cs.schedule.domain.model.LessonFormat

class LessonTextParserTest {

    @Test
    fun `parses full cell with moodle id, teacher and room`() {
        val result = LessonTextParser.parse("Методы оптимизации (id=30764) доц. Михин Е.А. 305П")

        assertEquals("Методы оптимизации", result.subject)
        assertEquals("доц. Михин Е.А.", result.teacher)
        assertEquals("305П", result.room)
        assertEquals(30764, result.moodleCourseId)
        assertEquals(LessonFormat.CLASSROOM, result.format)
    }

    @Test
    fun `distance lesson is online and has no room`() {
        val result = LessonTextParser.parse("Операционные системы (id=11316) проф. Савинков А.Ю. (ДО) ")

        assertEquals("Операционные системы", result.subject)
        assertEquals("проф. Савинков А.Ю.", result.teacher)
        assertNull(result.room)
        assertEquals(LessonFormat.ONLINE, result.format)
    }

    @Test
    fun `senior lecturer title without space is recognised`() {
        val result = LessonTextParser.parse("Теория информации (id=6563) ст.преп. Попова Е.В. 297")

        assertEquals("ст.преп. Попова Е.В.", result.teacher)
        assertEquals("297", result.room)
    }

    @Test
    fun `double surname and extra spaces`() {
        val result = LessonTextParser.parse("Философия   доц. Авакян-Форер А.Г.  (ДО)")

        assertEquals("Философия", result.subject)
        assertEquals("доц. Авакян-Форер А.Г.", result.teacher)
        assertEquals(LessonFormat.ONLINE, result.format)
    }

    @Test
    fun `physical education has its own format`() {
        val result = LessonTextParser.parse("Физическая культура и спорт")

        assertEquals("Физическая культура и спорт", result.subject)
        assertNull(result.teacher)
        assertEquals(LessonFormat.PHYSICAL_EDUCATION, result.format)
    }

    @Test
    fun `military training with location after comma`() {
        val result = LessonTextParser.parse(
            "Основы военной подготовки, 10 корпус, ул. Никитинская 14Б,  (id=29849) Сидоренко Е.В. , ауд. 22",
        )

        assertEquals("Основы военной подготовки", result.subject)
        assertEquals(LessonFormat.MILITARY, result.format)
        assertEquals(29849, result.moodleCourseId)
    }

    @Test
    fun `lesson without teacher keeps place as room`() {
        val result = LessonTextParser.parse("Русский язык для иностранцев, главый корпус, 439")

        assertEquals("Русский язык для иностранцев", result.subject)
        assertEquals("главый корпус, 439", result.room)
    }
}
