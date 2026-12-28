package ru.vsu.cs.schedule.di

import android.content.Context
import kotlinx.coroutines.Dispatchers
import ru.vsu.cs.schedule.data.ScheduleRepositoryImpl
import ru.vsu.cs.schedule.data.local.PrefsSettingsRepository
import ru.vsu.cs.schedule.data.local.ScheduleCache
import ru.vsu.cs.schedule.data.remote.NetworkModule
import ru.vsu.cs.schedule.data.xlsx.ScheduleFileParser
import ru.vsu.cs.schedule.domain.AcademicCalendar
import ru.vsu.cs.schedule.domain.BuildWeekUseCase
import ru.vsu.cs.schedule.domain.repository.ScheduleRepository
import ru.vsu.cs.schedule.domain.repository.SettingsRepository
import java.io.File
import java.time.Clock
import java.time.LocalDate

/**
 * Ручное внедрение зависимостей: все объекты создаются в одном месте,
 * а экраны получают их через конструкторы ViewModel.
 * (К финалу это можно заменить на Hilt — интерфейсы останутся теми же.)
 */
class AppContainer(context: Context) {

    val clock: Clock = Clock.system(java.time.ZoneId.of("Europe/Moscow"))

    val calendar = AcademicCalendar(semesterStart = SEMESTER_START)

    val buildWeek = BuildWeekUseCase()

    val settingsRepository: SettingsRepository = PrefsSettingsRepository(context)

    val scheduleRepository: ScheduleRepository = ScheduleRepositoryImpl(
        api = NetworkModule.createYandexDiskApi(enableLogging = false),
        parser = ScheduleFileParser(),
        cache = ScheduleCache(File(context.filesDir, "schedule.json"), NetworkModule.json),
        ioDispatcher = Dispatchers.IO,
        bundledFile = { context.assets.open("schedule.xlsx").use { it.readBytes() } },
    )

    companion object {
        /** Ссылка со страницы https://www.cs.vsu.ru/rasp/ (осенний семестр 2026–2027). */
        const val SCHEDULE_PUBLIC_KEY = "https://disk.yandex.ru/i/cNAnuN26XGzFGA"

        /** Первая учебная неделя (числитель) — по листу «Календарь» в файле. */
        val SEMESTER_START: LocalDate = LocalDate.of(2026, 9, 1)
    }
}
