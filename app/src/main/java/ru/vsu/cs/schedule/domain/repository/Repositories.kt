package ru.vsu.cs.schedule.domain.repository

import ru.vsu.cs.schedule.domain.model.ScheduleSnapshot

interface ScheduleRepository {
    suspend fun getCachedSchedule(): ScheduleSnapshot? = null

    /**
     * Возвращает расписание.
     * Проверяет на Яндекс.Диске, не обновился ли файл, и скачивает его только при изменении.
     * Без сети отдаёт сохранённую копию; если копии нет — бросает исключение.
     *
     * @param forceCheck проверить обновление, даже если в этом запуске уже проверяли.
     */
    suspend fun getSchedule(forceCheck: Boolean = false): ScheduleSnapshot
}

interface SettingsRepository {
    fun getSelectedGroupId(): String?
    fun setSelectedGroupId(groupId: String)
}
