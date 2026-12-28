package ru.vsu.cs.schedule.ui.groups

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.vsu.cs.schedule.domain.model.EducationLevel
import ru.vsu.cs.schedule.domain.model.StudyGroup
import ru.vsu.cs.schedule.domain.model.ScheduleSnapshot
import ru.vsu.cs.schedule.domain.repository.ScheduleRepository
import ru.vsu.cs.schedule.domain.repository.SettingsRepository
import ru.vsu.cs.schedule.ui.common.toUserMessage
import kotlin.coroutines.cancellation.CancellationException

/** Вкладка-фильтр «3 курс» / «1 курс маг.». */
data class CourseTab(val key: String, val label: String)

data class GroupsUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val tabs: List<CourseTab> = emptyList(),
    val selectedTabKey: String? = null,
    val groups: List<StudyGroup> = emptyList(),
    val selectedGroupId: String? = null,
    val correspondence: List<ru.vsu.cs.schedule.domain.model.CorrespondenceSession> = emptyList(),
    val isOffline: Boolean = false,
)

class GroupsViewModel(
    private val repository: ScheduleRepository,
    private val settings: SettingsRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(GroupsUiState(selectedGroupId = settings.getSelectedGroupId()))
    val state: StateFlow<GroupsUiState> = _state.asStateFlow()

    private var allGroups: List<StudyGroup> = emptyList()

    init {
        load()
    }

    fun load() {
        if (allGroups.isEmpty()) _state.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                repository.getCachedSchedule()?.let(::showSchedule)
                showSchedule(repository.getSchedule())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (allGroups.isEmpty()) _state.update { it.copy(isLoading = false, errorMessage = e.toUserMessage()) }
            }
        }
    }

    private fun showSchedule(snapshot: ScheduleSnapshot) {
        allGroups = snapshot.schedule.groups.sortedWith(
            compareBy<StudyGroup>({ it.level }, { it.course }, { it.number }),
        )
        val tabs = allGroups.map(::tabOf).distinct()
        val selectedGroup = allGroups.find { it.id == _state.value.selectedGroupId }
        val tabKey = _state.value.selectedTabKey?.takeIf { key -> tabs.any { it.key == key } }
            ?: selectedGroup?.let { tabOf(it).key } ?: tabs.firstOrNull()?.key
        _state.update {
            it.copy(
                isLoading = false,
                tabs = tabs,
                correspondence = snapshot.schedule.correspondence,
                isOffline = snapshot.isOffline,
                selectedTabKey = tabKey,
                groups = groupsFor(tabKey),
            )
        }
    }

    fun selectTab(key: String) {
        _state.update { it.copy(selectedTabKey = key, groups = groupsFor(key)) }
    }

    fun selectGroup(groupId: String) {
        settings.setSelectedGroupId(groupId)
        _state.update { it.copy(selectedGroupId = groupId) }
    }

    private fun groupsFor(tabKey: String?): List<StudyGroup> =
        allGroups.filter { tabOf(it).key == tabKey }

    private fun tabOf(group: StudyGroup): CourseTab = when (group.level) {
        EducationLevel.BACHELOR -> CourseTab("b${group.course}", "${group.course} курс")
        EducationLevel.MASTER -> CourseTab("m${group.course}", "${group.course} курс маг.")
    }
}
