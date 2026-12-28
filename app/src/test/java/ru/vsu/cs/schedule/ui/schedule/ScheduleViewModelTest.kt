package ru.vsu.cs.schedule.ui.schedule

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import ru.vsu.cs.schedule.TestData
import ru.vsu.cs.schedule.TestData.lesson
import ru.vsu.cs.schedule.domain.AcademicCalendar
import ru.vsu.cs.schedule.domain.BuildWeekUseCase
import ru.vsu.cs.schedule.domain.model.LessonWeeks
import ru.vsu.cs.schedule.domain.model.Schedule
import ru.vsu.cs.schedule.domain.model.ScheduleSnapshot
import ru.vsu.cs.schedule.domain.model.WeekType
import ru.vsu.cs.schedule.domain.repository.ScheduleRepository
import java.io.IOException
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/** Фейковый репозиторий: отдаёт заранее заданный результат вместо сети. */
private class FakeScheduleRepository(var result: Result<ScheduleSnapshot>) : ScheduleRepository {
    var calls = 0
    override suspend fun getSchedule(forceCheck: Boolean): ScheduleSnapshot {
        calls++
        return result.getOrThrow()
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ScheduleViewModelTest {

    // Понедельник 12 октября 2026, 17:00 по Москве — числитель, 7-я неделя.
    private val clock = Clock.fixed(
        ZonedDateTime.of(2026, 10, 12, 17, 0, 0, 0, ZoneId.of("Europe/Moscow")).toInstant(),
        ZoneId.of("Europe/Moscow"),
    )
    private val calendar = AcademicCalendar(LocalDate.of(2026, 9, 1))

    private val schedule = Schedule(
        groups = listOf(TestData.group),
        lessons = listOf(
            lesson(subject = "Мобильная разработка", weeks = LessonWeeks.NUMERATOR),
            lesson(subject = "Только по знаменателям", weeks = LessonWeeks.DENOMINATOR),
        ),
        publishedAt = null,
    )

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun createViewModel(repository: ScheduleRepository, groupId: String = TestData.group.id) =
        ScheduleViewModel(groupId, repository, calendar, BuildWeekUseCase(), clock)

    @Test
    fun `shows current week with numerator lessons`() {
        val repository = FakeScheduleRepository(Result.success(ScheduleSnapshot(schedule, isOffline = false)))

        val state = createViewModel(repository).state.value

        assertFalse(state.isLoading)
        assertEquals(WeekType.NUMERATOR, state.currentWeekType)
        assertEquals(7, state.currentWeekNumber)
        assertEquals(0, state.initialDayIndex) // понедельник
        assertEquals(listOf("Мобильная разработка"), state.days[0].lessons.map { it.subject })
    }

    @Test
    fun `switching to denominator shows next week`() {
        val repository = FakeScheduleRepository(Result.success(ScheduleSnapshot(schedule, isOffline = false)))
        val viewModel = createViewModel(repository)

        viewModel.selectWeekType(WeekType.DENOMINATOR)

        val state = viewModel.state.value
        assertEquals(WeekType.DENOMINATOR, state.shownWeekType)
        assertEquals(LocalDate.of(2026, 10, 19), state.days[0].date)
        assertEquals(listOf("Только по знаменателям"), state.days[0].lessons.map { it.subject })
    }

    @Test
    fun `network error without cache shows error and retry loads again`() {
        val repository = FakeScheduleRepository(Result.failure(IOException("no network")))
        val viewModel = createViewModel(repository)

        assertNotNull(viewModel.state.value.errorMessage)
        assertFalse(viewModel.state.value.hasContent)

        repository.result = Result.success(ScheduleSnapshot(schedule, isOffline = false))
        viewModel.retry()

        assertTrue(viewModel.state.value.hasContent)
        assertEquals(2, repository.calls)
    }

    @Test
    fun `offline snapshot is marked in state`() {
        val repository = FakeScheduleRepository(Result.success(ScheduleSnapshot(schedule, isOffline = true)))

        assertTrue(createViewModel(repository).state.value.isOffline)
    }

    @Test
    fun `unknown group is reported`() {
        val repository = FakeScheduleRepository(Result.success(ScheduleSnapshot(schedule, isOffline = false)))

        val state = createViewModel(repository, groupId = "b-9-99").state.value

        assertTrue(state.groupNotFound)
    }
}
