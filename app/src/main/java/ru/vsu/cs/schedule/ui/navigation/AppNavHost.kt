package ru.vsu.cs.schedule.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import kotlinx.serialization.Serializable
import ru.vsu.cs.schedule.di.AppContainer
import ru.vsu.cs.schedule.ui.groups.GroupsScreen
import ru.vsu.cs.schedule.ui.groups.GroupsViewModel
import ru.vsu.cs.schedule.ui.schedule.ScheduleScreen
import ru.vsu.cs.schedule.ui.schedule.ScheduleViewModel

/** Экраны приложения (типобезопасные маршруты Navigation Compose). */
@Serializable
data object GroupsRoute

@Serializable
data class ScheduleRoute(val groupId: String)

@Composable
fun AppNavHost(container: AppContainer) {
    val navController = rememberNavController()
    // Если группа уже выбрана — сразу открываем её расписание.
    val startDestination: Any = remember {
        container.settingsRepository.getSelectedGroupId()?.let(::ScheduleRoute) ?: GroupsRoute
    }

    NavHost(navController = navController, startDestination = startDestination) {
        composable<GroupsRoute> {
            val viewModel: GroupsViewModel = viewModel(
                factory = viewModelFactory {
                    initializer {
                        GroupsViewModel(container.scheduleRepository, container.settingsRepository)
                    }
                },
            )
            GroupsScreen(
                viewModel = viewModel,
                onGroupSelected = { groupId ->
                    navController.navigate(ScheduleRoute(groupId)) {
                        popUpTo(navController.graph.id) { inclusive = true }
                    }
                },
            )
        }

        composable<ScheduleRoute> { backStackEntry ->
            val route = backStackEntry.toRoute<ScheduleRoute>()
            val viewModel: ScheduleViewModel = viewModel(
                factory = viewModelFactory {
                    initializer {
                        ScheduleViewModel(
                            groupId = route.groupId,
                            repository = container.scheduleRepository,
                            calendar = container.calendar,
                            buildWeek = container.buildWeek,
                            clock = container.clock,
                        )
                    }
                },
            )
            ScheduleScreen(
                viewModel = viewModel,
                onChangeGroup = { navController.navigate(GroupsRoute) },
            )
        }
    }
}
