package ru.vsu.cs.mobiledevelopmentproject.data.local

import ru.vsu.cs.mobiledevelopmentproject.domain.model.Lesson
import ru.vsu.cs.mobiledevelopmentproject.domain.model.WeekType

object SampleSchedule {
    val groupNumbers = listOf(5, 6)

    fun lessonsFor(groupNumber: Int): List<Lesson> = when (groupNumber) {
        5 -> groupFiveLessons
        6 -> lessons
        else -> emptyList()
    }

    private val groupFiveLessons = listOf(
        Lesson("Пн", "9:45–11:20", "Базы данных", null, WeekType.EVERY, "ауд. 297"),
        Lesson("Пн", "11:30–13:05", "Компьютерные сети", null, WeekType.NUMERATOR, "ауд. 305П"),
        Lesson("Пн", "11:30–13:05", "Веб-разработка", null, WeekType.DENOMINATOR, "Дистанционно"),
        Lesson("Ср", "13:25–15:00", "Программирование", null, WeekType.EVERY, "ауд. 387"),
    )

    val lessons = listOf(
        Lesson("Пн", "13:25–15:00", "Теория информации", "ст.преп. Попова Е.В.", WeekType.NUMERATOR, "ауд. 297"),
        Lesson("Пн", "13:25–15:00", "Электродинамика", "ст.преп. Некипелов Е.А.", WeekType.DENOMINATOR, "ауд. 305П"),
        Lesson("Пн", "15:10–16:45", "Основы разработки Frontend", "асс. Ушаков В.А.", WeekType.NUMERATOR, "ауд. 297"),
        Lesson("Пн", "15:10–16:45", "ТИПиС", "ст.преп. Ермаков М.В.", WeekType.DENOMINATOR, "ауд. 387"),
        Lesson("Пн", "16:55–18:30", "Разработка мобильных приложений", "асс. Ушаков В.А.", WeekType.NUMERATOR, "ауд. 297"),
        Lesson("Пн", "18:40–20:00", "Разработка мобильных приложений", "асс. Ушаков В.А.", WeekType.NUMERATOR, "ауд. 297"),

        Lesson("Вт", "11:30–13:05", "Методы оптимизации", "доц. Дробышев А.А.", WeekType.EVERY, "ауд. 479"),
        Lesson("Вт", "13:25–15:00", "Методы оптимизации", "доц. Михин Е.А.", WeekType.EVERY, "ауд. 305П"),
        Lesson("Вт", "15:10–16:45", "Операционные системы", "доц. Самодуров А.С.", WeekType.NUMERATOR, "ауд. 387"),
        Lesson("Вт", "15:10–16:45", "Физическая культура и спорт", null, WeekType.DENOMINATOR),
        Lesson("Вт", "16:55–18:30", "Физическая культура и спорт", null, WeekType.NUMERATOR),

        Lesson("Ср", "11:30–13:05", "Основы военной подготовки", "Сидоренко Е.В.", WeekType.NUMERATOR, "10 корпус, ауд. 22"),
        Lesson("Ср", "11:30–13:05", "Основы военной подготовки", "доц. Скоробогатова Л.Г.", WeekType.DENOMINATOR, "Дистанционно"),
        Lesson("Ср", "13:25–15:00", "Основы военной подготовки", "Сидоренко Е.В.", WeekType.NUMERATOR, "10 корпус, ауд. 22"),
        Lesson("Ср", "13:25–15:00", "Основы военной подготовки", "доц. Скоробогатова Л.Г.", WeekType.DENOMINATOR, "Дистанционно"),
        Lesson("Ср", "15:10–21:30", "Военная подготовка", null, WeekType.EVERY),

        Lesson("Чт", "13:25–15:00", "Теория информации", "доц. Борисов Д.Н.", WeekType.EVERY, "Дистанционно"),
        Lesson("Чт", "15:10–16:45", "Операционные системы", "проф. Савинков А.Ю.", WeekType.EVERY, "Дистанционно"),
        Lesson("Чт", "16:55–18:30", "Информационные технологии", "доц. Михайлов Е.М.", WeekType.NUMERATOR, "Дистанционно"),

        Lesson("Пт", "11:30–13:05", "Электродинамика", "проф. Запрягаев С.А.", WeekType.EVERY, "Дистанционно"),
        Lesson("Пт", "13:25–15:00", "Теория информационных процессов и систем", "проф. Десятирикова Е.Н.", WeekType.EVERY, "Дистанционно"),
        Lesson("Пт", "15:10–16:45", "Методы и средства проектирования ИС", "ст.преп. Малыхин А.Ю.", WeekType.EVERY, "Дистанционно"),
        Lesson("Пт", "16:55–18:30", "Основы разработки Frontend", "ст.преп. Чекмарев А.И.", WeekType.NUMERATOR, "Дистанционно"),

        Lesson("Сб", "9:45–11:20", "Физическая культура и спорт", null, WeekType.DENOMINATOR),
        Lesson("Сб", "11:30–13:05", "Физическая культура и спорт", null, WeekType.NUMERATOR),
        Lesson("Сб", "11:30–13:05", "Теория информации", "ст.преп. Попова Е.В.", WeekType.DENOMINATOR, "ауд. 385"),
        Lesson("Сб", "13:25–15:00", "Информационные технологии", "асс. Рыжков В.А.", WeekType.DENOMINATOR, "ауд. 314П"),
        Lesson("Сб", "15:10–16:45", "МиСПИС", "асс. Соколов В.А.", WeekType.DENOMINATOR, "ауд. 290"),
    )
}
