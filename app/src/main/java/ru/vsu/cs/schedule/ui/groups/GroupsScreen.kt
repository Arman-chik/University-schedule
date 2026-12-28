package ru.vsu.cs.schedule.ui.groups

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.ui.platform.LocalUriHandler
import ru.vsu.cs.schedule.domain.model.CorrespondenceSession
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.vsu.cs.schedule.domain.model.StudyGroup
import ru.vsu.cs.schedule.ui.common.LoadingState
import ru.vsu.cs.schedule.ui.common.MessageState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupsScreen(
    viewModel: GroupsViewModel,
    onGroupSelected: (String) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Column { Text("Выберите группу"); Text("ФКН ВГУ", style = MaterialTheme.typography.labelLarge) } },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when {
                state.isLoading -> LoadingState("Загружаем расписание ФКН…")
                state.errorMessage != null -> MessageState(
                    emoji = "📡",
                    title = "Не получилось загрузить",
                    subtitle = state.errorMessage,
                    actionText = "Повторить",
                    onAction = viewModel::load,
                )
                else -> GroupsContent(
                    state = state,
                    onTabClick = viewModel::selectTab,
                    onGroupClick = { id ->
                        viewModel.selectGroup(id)
                        onGroupSelected(id)
                    },
                )
            }
        }
    }
}

@Composable
private fun GroupsContent(
    state: GroupsUiState,
    onTabClick: (String) -> Unit,
    onGroupClick: (String) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val tabState = rememberLazyListState()
    LaunchedEffect(state.selectedTabKey) {
        val index = state.tabs.indexOfFirst { it.key == state.selectedTabKey }
        if (index >= 0) tabState.animateScrollToItem(index)
    }
    var showSessions by rememberSaveable { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current
    val filtered = state.groups.filter { group ->
        listOf(group.title, group.profile.orEmpty(), group.direction.orEmpty()).any {
            it.contains(query.trim(), ignoreCase = true)
        }
    }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            FilterChip(selected = !showSessions, onClick = { showSessions = false }, label = { Text("Очное") })
            FilterChip(selected = showSessions, onClick = { showSessions = true }, label = { Text("Заочное") })
            TextButton(onClick = { uriHandler.openUri("https://www.cs.vsu.ru/rasp/") }) { Text("Источник") }
        }
        if (state.isOffline) Text("Показана сохранённая копия", Modifier.padding(horizontal = 16.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (showSessions) {
            CorrespondenceContent(state.correspondence)
            return@Column
        }
        LazyRow(
            state = tabState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(state.tabs, key = { it.key }) { tab ->
                FilterChip(
                    selected = tab.key == state.selectedTabKey,
                    onClick = { onTabClick(tab.key) },
                    label = { Text(tab.label) },
                )
            }
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Поиск группы или направления") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        )
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (filtered.isEmpty()) item { Text("Группы не найдены") }
            items(filtered, key = { it.id }) { group ->
                GroupCard(
                    group = group,
                    isSelected = group.id == state.selectedGroupId,
                    onClick = { onGroupClick(group.id) },
                )
            }
        }
    }
}

@Composable
private fun CorrespondenceContent(sessions: List<CorrespondenceSession>) {
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    val selected = sessions.find { it.id == selectedId }
    if (selected == null) {
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (sessions.isEmpty()) item { Text("Заочные сессии в опубликованном файле не найдены") }
            items(sessions, key = { it.id }) { session ->
                Surface(onClick = { selectedId = session.id }, shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(listOf(session.group, session.course).filter { it.isNotBlank() }.joinToString(" · "),
                            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(session.title, color = MaterialTheme.colorScheme.primary)
                        Text(session.profile, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    } else {
        androidx.activity.compose.BackHandler { selectedId = null }
        Column(Modifier.fillMaxSize()) {
            TextButton(onClick = { selectedId = null }) { Text("← Все сессии") }
            Text(selected.title, Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.titleLarge)
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                selected.lessons.groupBy { it.dateLabel }.forEach { (date, lessons) ->
                    item { Text(date, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary) }
                    items(lessons) { lesson ->
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Text(lesson.time, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                Text(lesson.text)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupCard(group: StudyGroup, isSelected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) colors.primaryContainer else colors.surfaceContainerLow,
        border = if (isSelected) BorderStroke(2.dp, colors.primary) else null,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(colors.secondaryContainer, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = group.number.toString(),
                    color = colors.onSecondaryContainer,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            }
            Column(Modifier.weight(1f)) {
                Text(group.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                val details = listOfNotNull(group.profile, group.direction).distinct()
                if (details.isNotEmpty()) {
                    Text(
                        text = details.joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (isSelected) {
                Text("✓", color = colors.primary, style = MaterialTheme.typography.titleLarge)
            }
        }
    }
}
