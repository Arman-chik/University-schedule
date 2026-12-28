package ru.vsu.cs.schedule.data.local

import kotlinx.serialization.json.Json
import java.io.File

/**
 * Хранит разобранное расписание в JSON-файле во внутренней памяти приложения,
 * чтобы оно открывалось без интернета.
 */
class ScheduleCache(
    private val file: File,
    private val json: Json,
) {
    fun read(): CachedSchedule? {
        if (!file.exists()) return null
        return runCatching { json.decodeFromString(CachedSchedule.serializer(), file.readText()) }
            .getOrNull() // повреждённый кэш просто игнорируем — скачаем заново
    }

    fun write(schedule: CachedSchedule) {
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeText(json.encodeToString(CachedSchedule.serializer(), schedule))
        if (!tmp.renameTo(file)) {
            file.delete()
            tmp.renameTo(file)
        }
    }
}
