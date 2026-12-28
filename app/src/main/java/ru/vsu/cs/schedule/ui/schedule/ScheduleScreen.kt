package ru.vsu.cs.schedule.ui.schedule

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.vsu.cs.schedule.R
import ru.vsu.cs.schedule.domain.LessonStatus
import ru.vsu.cs.schedule.domain.model.DaySchedule
import ru.vsu.cs.schedule.domain.model.WeekType
import ru.vsu.cs.schedule.ui.common.LoadingState
import ru.vsu.cs.schedule.ui.common.MessageState
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val RU = Locale.forLanguageTag("ru")
private val DAY_MONTH = DateTimeFormatter.ofPattern("d MMMM", RU)
private val WEEKDAY_FULL = DateTimeFormatter.ofPattern("EEEE, d MMMM", RU)
private val SHORT_DAYS = listOf("ПН", "ВТ", "СР", "ЧТ", "ПТ", "СБ")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleScreen(
    viewModel: ScheduleViewModel,
    onChangeGroup: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(state.group?.title ?: "Расписание", fontWeight = FontWeight.SemiBold)
                        state.group?.let { group ->
                            Text(
                                listOfNotNull(group.courseTitle, group.profile).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                },
                actions = {
                    androidx.compose.material3.TextButton(onClick = viewModel::refresh) { Text("Обновить") }
                    IconButton(onClick = onChangeGroup) {
                        Icon(painterResource(R.drawable.ic_swap), contentDescription = "Сменить группу")
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when {
                state.hasContent -> ScheduleContent(state, viewModel)
                state.isLoading -> LoadingState("Проверяем, не обновилось ли расписание…")
                state.groupNotFound -> MessageState(
                    emoji = "🔎",
                    title = "Группа не найдена",
                    subtitle = "Похоже, в новом файле расписания её нет. Выберите группу заново.",
                    actionText = "Выбрать группу",
                    onAction = onChangeGroup,
                )
                else -> MessageState(
                    emoji = "📡",
                    title = "Не получилось загрузить",
                    subtitle = state.errorMessage,
                    actionText = "Повторить",
                    onAction = viewModel::retry,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScheduleContent(state: ScheduleUiState, viewModel: ScheduleViewModel) {
    val pagerState = rememberPagerState(initialPage = state.initialDayIndex) { state.days.size }
    val scope = rememberCoroutineScope()

    // «Сейчас» обновляется раз в 30 секунд, чтобы подсветка текущей пары двигалась.
    val now by produceState(LocalDateTime.now(java.time.ZoneId.of("Europe/Moscow"))) {
        while (true) {
            delay(30_000)
            value = LocalDateTime.now(java.time.ZoneId.of("Europe/Moscow"))
        }
    }

    Column(Modifier.fillMaxSize()) {
        WeekHeader(state, onWeekSelected = viewModel::selectWeekType)
        if (state.isOffline) OfflineBanner()
        DayTabs(
            days = state.days,
            today = state.today,
            selectedIndex = pagerState.currentPage,
            onSelect = { index -> scope.launch { pagerState.animateScrollToPage(index) } },
        )
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = viewModel::refresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                DayPage(
                    day = state.days[page],
                    now = now,
                    footer = state.publishedAt?.let { "Файл расписания обновлён ${it.format(DAY_MONTH)}" },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WeekHeader(state: ScheduleUiState, onWeekSelected: (WeekType) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(colors.primaryContainer, colors.secondaryContainer)))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column {
            Text(
                state.today.format(WEEKDAY_FULL).replaceFirstChar { it.uppercase() },
                style = MaterialTheme.typography.titleLarge,
                color = colors.onPrimaryContainer,
                fontWeight = FontWeight.Bold,
            )
            Text(
                "Идёт ${state.currentWeekNumber}-я неделя · ${state.currentWeekType.label()}",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onPrimaryContainer.copy(alpha = 0.85f),
            )
        }
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            WeekType.entries.forEachIndexed { index, type ->
                val isCurrent = type == state.currentWeekType
                SegmentedButton(
                    selected = type == state.shownWeekType,
                    onClick = { onWeekSelected(type) },
                    shape = SegmentedButtonDefaults.itemShape(index, WeekType.entries.size),
                    icon = {},
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = colors.surface,
                        activeContentColor = colors.primary,
                        inactiveContainerColor = colors.onPrimaryContainer.copy(alpha = 0.08f),
                        inactiveContentColor = colors.onPrimaryContainer,
                        activeBorderColor = colors.surface,
                        inactiveBorderColor = colors.onPrimaryContainer.copy(alpha = 0.4f),
                    ),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(type.label().replaceFirstChar { it.uppercase() })
                        Text(
                            if (isCurrent) "эта неделя" else "следующая",
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DayTabs(
    days: List<DaySchedule>,
    today: LocalDate,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        days.forEachIndexed { index, day ->
            val selected = index == selectedIndex
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (selected) colors.primary else colors.surfaceContainerLow)
                    .clickable { onSelect(index) }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val content = if (selected) colors.onPrimary else colors.onSurface
                Text(SHORT_DAYS[index], style = MaterialTheme.typography.labelMedium, color = content.copy(alpha = 0.8f))
                Text(
                    day.date.dayOfMonth.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = content,
                )
                // Точка под сегодняшним днём; бледная, если в этот день нет пар.
                Box(
                    Modifier
                        .padding(top = 2.dp)
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                day.date == today -> if (selected) colors.onPrimary else colors.primary
                                else -> Color.Transparent
                            },
                        ),
                )
            }
        }
    }
}

@Composable
private fun DayPage(day: DaySchedule, now: LocalDateTime, footer: String?) {
    if (day.lessons.isEmpty()) {
        // Обёртка в LazyColumn, чтобы на пустом дне тоже работал «потяни, чтобы обновить».
        LazyColumn(Modifier.fillMaxSize()) {
            item {
                Box(Modifier.fillMaxWidth().height(420.dp)) {
                    MessageState(emoji = "☕", title = "Пар нет", subtitle = "На выбранный день занятий нет")
                }
            }
            if (footer != null) item { Text(footer, Modifier.fillMaxWidth(), textAlign = TextAlign.Center) }
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        itemsIndexed(day.lessons) { _, lesson ->
            LessonCard(lesson = lesson, status = LessonStatus.of(lesson, day.date, now))
        }
        if (footer != null) {
            item {
                Spacer(Modifier.height(8.dp))
                Text(
                    footer,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun OfflineBanner() {
    Text(
        "Не удалось проверить обновление. Показана сохранённая версия.",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onTertiaryContainer,
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.tertiaryContainer)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    )
}

private fun WeekType.label(): String = when (this) {
    WeekType.NUMERATOR -> "числитель"
    WeekType.DENOMINATOR -> "знаменатель"
}
