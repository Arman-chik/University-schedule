package ru.vsu.cs.schedule.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import ru.vsu.cs.schedule.data.local.CachedSchedule
import ru.vsu.cs.schedule.data.local.ScheduleCache
import ru.vsu.cs.schedule.data.local.toCached
import ru.vsu.cs.schedule.data.local.toDomain
import ru.vsu.cs.schedule.data.remote.YandexDiskApi
import ru.vsu.cs.schedule.data.xlsx.ScheduleFileParser
import ru.vsu.cs.schedule.domain.model.Schedule
import ru.vsu.cs.schedule.domain.model.ScheduleSnapshot
import ru.vsu.cs.schedule.domain.repository.ScheduleRepository
import java.io.IOException
import java.time.LocalDate
import java.util.concurrent.TimeUnit
import kotlin.coroutines.cancellation.CancellationException

/**
 * Источник правды для расписания.
 *
 * 1. Запрашивает у Яндекс.Диска метаданные файла (дёшево, ~1 КБ).
 * 2. Если md5 совпадает с сохранённым — файл не менялся, отдаём кэш.
 * 3. Иначе скачивает xlsx, разбирает и сохраняет.
 * Без сети — отдаёт кэш с пометкой isOffline.
 */
class ScheduleRepositoryImpl(
    private val api: YandexDiskApi,
    private val parser: ScheduleFileParser,
    private val cache: ScheduleCache,
    private val ioDispatcher: CoroutineDispatcher,
    private val bundledFile: () -> ByteArray,
) : ScheduleRepository {

    private val mutex = Mutex()
    @Volatile private var memory: Pair<CachedSchedule, Schedule>? = null
    private var lastChecked = 0L
    private var lastOffline = false

    private fun bundledSchedule(): CachedSchedule {
        val parsed = parser.parse(bundledFile())
        return Schedule(parsed.groups, parsed.lessons, null, parsed.semesterStart ?: LocalDate.of(2026, 9, 1), parsed.correspondence)
            .toCached("02f62b266fd2b3c676ac3562a79efa94", "2026-10-30T20:04:07+03:00")
    }

    override suspend fun getCachedSchedule(): ScheduleSnapshot = withContext(ioDispatcher) {
        val existing = memory ?: mutex.withLock { loadSaved() }
        ScheduleSnapshot(existing.second, isOffline = true)
    }

    private fun loadSaved(): Pair<CachedSchedule, Schedule> =
        memory ?: (cache.read() ?: bundledSchedule()).let { it to it.toDomain() }
            .also { memory = it }

    override suspend fun getSchedule(forceCheck: Boolean): ScheduleSnapshot =
        withContext(ioDispatcher) {
            mutex.withLock {
                val saved = loadSaved()

                if (!forceCheck && lastChecked != 0L &&
                    System.nanoTime() - lastChecked < TimeUnit.MINUTES.toNanos(10)) {
                    return@withLock ScheduleSnapshot(saved.second, isOffline = lastOffline)
                }

                try {
                    val fresh = fetchIfChanged(saved.first)
                    lastChecked = System.nanoTime()
                    lastOffline = false
                    val result = fresh ?: saved
                    memory = result
                    ScheduleSnapshot(result.second, isOffline = false)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    lastChecked = System.nanoTime()
                    lastOffline = true
                    ScheduleSnapshot(saved.second, isOffline = true)
                }
            }
        }

    /** @return новое расписание или null, если файл не изменился. */
    private suspend fun fetchIfChanged(saved: CachedSchedule?): Pair<CachedSchedule, Schedule>? {
        val page = api.officialPage().use { it.string() }
        val key = Regex("https://(?:disk\\.yandex\\.ru|yadi\\.sk)/i/[A-Za-z0-9_-]+")
            .find(page)?.value ?: throw IOException("На сайте ФКН отсутствует ссылка на расписание")
        val meta = api.getPublicResource(key)
        if (saved != null && meta.md5 != null && meta.md5 == saved.md5) return null

        val url = meta.fileUrl ?: throw IOException("Яндекс.Диск не вернул ссылку на файл")
        val bytes = api.download(url).use { it.bytes() }

        val parsed = parser.parse(bytes)
        if (parsed.groups.isEmpty() || parsed.lessons.isEmpty()) throw IOException("Файл расписания пуст")
        val schedule = Schedule(parsed.groups, parsed.lessons, publishedAt = null,
            semesterStart = parsed.semesterStart ?: semesterStart(meta.name), correspondence = parsed.correspondence)
        val cached = schedule.toCached(md5 = meta.md5, modified = meta.modified)
        cache.write(cached)
        return cached to cached.toDomain()
    }

    private fun semesterStart(name: String): LocalDate {
        val year = Regex("20[0-9]{2}").find(name)?.value?.toInt()
            ?: throw IOException("Не указан учебный год")
        return if (name.contains("весен", ignoreCase = true)) {
            throw IOException("В новом файле отсутствует календарь весеннего семестра")
        } else {
            LocalDate.of(year, 9, 1)
        }
    }
}
