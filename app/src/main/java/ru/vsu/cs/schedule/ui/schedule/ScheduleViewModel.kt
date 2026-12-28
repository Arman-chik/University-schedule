package ru.vsu.cs.schedule.ui.schedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.vsu.cs.schedule.domain.AcademicCalendar
import ru.vsu.cs.schedule.domain.BuildWeekUseCase
import ru.vsu.cs.schedule.domain.model.DaySchedule
import ru.vsu.cs.schedule.domain.model.Lesson
import ru.vsu.cs.schedule.domain.model.ScheduleSnapshot
import ru.vsu.cs.schedule.domain.model.StudyGroup
import ru.vsu.cs.schedule.domain.model.WeekType
import ru.vsu.cs.schedule.domain.repository.ScheduleRepository
import ru.vsu.cs.schedule.ui.common.toUserMessage
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.OffsetDateTime
import kotlin.coroutines.cancellation.CancellationException

data class ScheduleUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val groupNotFound: Boolean = false,
    val group: StudyGroup? = null,
    val today: LocalDate,
    /** Тип текущей недели — «сейчас числитель». */
    val currentWeekType: WeekType,
    val currentWeekNumber: Int,
    /** Какую неделю показываем: эту (0) или следующую (1). */
    val shownWeekOffset: Int = 0,
    val shownWeekType: WeekType = currentWeekType,
    val days: List<DaySchedule> = emptyList(),
    /** День, который открыть при запуске (0 = понедельник). */
    val initialDayIndex: Int = 0,
    val publishedAt: OffsetDateTime? = null,
    val isOffline: Boolean = false,
) {
    val hasContent: Boolean get() = group != null && days.isNotEmpty()
}

class ScheduleViewModel(
    private val groupId: String,
    private val repository: ScheduleRepository,
    private val calendar: AcademicCalendar,
    private val buildWeek: BuildWeekUseCase,
    private val clock: Clock,
) : ViewModel() {

    /** В воскресенье сразу показываем следующую неделю. */
    private val referenceDate: LocalDate = LocalDate.now(clock).let {
        if (it.dayOfWeek == DayOfWeek.SUNDAY) it.plusDays(1) else it
    }
    private val currentWeekStart = AcademicCalendar.mondayOf(referenceDate)

    private val _state = MutableStateFlow(
        ScheduleUiState(
            today = LocalDate.now(clock),
            currentWeekType = calendar.weekType(referenceDate),
            currentWeekNumber = calendar.weekNumber(referenceDate),
            initialDayIndex = referenceDate.dayOfWeek.value - 1,
        ),
    )
    val state: StateFlow<ScheduleUiState> = _state.asStateFlow()

    private var lessons: List<Lesson> = emptyList()
    private var activeCalendar = calendar

    init {
        load(forceCheck = false)
    }

    fun retry() = load(forceCheck = true)

    fun refresh() {
        _state.update { it.copy(isRefreshing = true) }
        load(forceCheck = true)
    }

    /** Переключатель «Числитель / Знаменатель». */
    fun selectWeekType(weekType: WeekType) {
        val offset = if (weekType == _state.value.currentWeekType) 0 else 1
        _state.update { it.copy(shownWeekOffset = offset) }
        rebuildDays()
    }

    private fun load(forceCheck: Boolean) {
        if (!_state.value.hasContent) _state.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                if (!_state.value.hasContent) repository.getCachedSchedule()?.let(::showSchedule)
                showSchedule(repository.getSchedule(forceCheck))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(isLoading = false, isRefreshing = false, errorMessage = e.toUserMessage())
                }
            }
        }
    }

    private fun showSchedule(snapshot: ScheduleSnapshot) {
        activeCalendar = snapshot.schedule.semesterStart?.let(::AcademicCalendar) ?: calendar
        val group = snapshot.schedule.groups.find { it.id == groupId }
        lessons = snapshot.schedule.lessons.filter { it.groupId == groupId }
        _state.update {
            it.copy(
                isLoading = false,
                isRefreshing = false,
                errorMessage = null,
                group = group,
                currentWeekType = activeCalendar.weekType(referenceDate),
                currentWeekNumber = activeCalendar.weekNumber(referenceDate),
                groupNotFound = group == null,
                publishedAt = snapshot.schedule.publishedAt,
                isOffline = snapshot.isOffline,
            )
        }
        rebuildDays()
    }

    private fun rebuildDays() {
        val offset = _state.value.shownWeekOffset
        val weekStart = currentWeekStart.plusWeeks(offset.toLong())
        val weekType = activeCalendar.weekType(weekStart)
        val days = buildWeek(lessons, groupId, weekType, weekStart)
        _state.update { it.copy(shownWeekType = weekType, days = days) }
    }
}
