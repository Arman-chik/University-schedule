package ru.vsu.cs.schedule.ui.schedule

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ru.vsu.cs.schedule.domain.LessonStatus
import ru.vsu.cs.schedule.domain.model.Lesson
import ru.vsu.cs.schedule.domain.model.LessonFormat
import ru.vsu.cs.schedule.domain.model.LessonWeeks

import ru.vsu.cs.schedule.ui.theme.LessonMilitaryLight
import ru.vsu.cs.schedule.ui.theme.LessonMilitaryDark

@Composable
fun LessonFormat.accentColor(): Color = when (this) {
    LessonFormat.CLASSROOM -> MaterialTheme.colorScheme.primary
    LessonFormat.ONLINE -> MaterialTheme.colorScheme.secondary
    LessonFormat.PHYSICAL_EDUCATION -> MaterialTheme.colorScheme.tertiary
    LessonFormat.MILITARY -> if (isSystemInDarkTheme()) LessonMilitaryDark else LessonMilitaryLight
}

@Composable
fun LessonCard(lesson: Lesson, status: LessonStatus, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val isNow = status is LessonStatus.Now
    val accent = lesson.format.accentColor()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .alpha(if (status == LessonStatus.Past) 0.65f else 1f),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Колонка времени
        Column(Modifier.width(52.dp).padding(top = 14.dp)) {
            Text(
                lesson.startTime.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (isNow) colors.primary else colors.onSurface,
            )
            Text(
                lesson.endTime.toString(),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (isNow) colors.primaryContainer else colors.surfaceContainerLow,
            modifier = Modifier.weight(1f).fillMaxHeight(),
        ) {
            Row {
                Box(
                    Modifier
                        .width(6.dp)
                        .fillMaxHeight()
                        .background(accent),
                )
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (status is LessonStatus.Now) {
                        Text(
                            "Идёт сейчас · ещё ${status.minutesLeft} мин",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                        LinearProgressIndicator(
                            progress = { status.progress },
                            modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                        )
                    }
                    Text(
                        lesson.subject,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    lesson.teacher?.let {
                        Text(it, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant)
                    }
                    LessonTags(lesson, accent)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LessonTags(lesson: Lesson, accent: Color) {
    val tags = buildList {
        when {
            lesson.format == LessonFormat.ONLINE -> add("Онлайн")
            lesson.room != null && lesson.room.length <= 6 -> add("ауд. ${lesson.room}")
            lesson.room != null -> add(lesson.room)
        }
        lesson.subgroup?.let { add("$it подгруппа") }
        when (lesson.weeks) {
            LessonWeeks.NUMERATOR -> add("по числителям")
            LessonWeeks.DENOMINATOR -> add("по знаменателям")
            LessonWeeks.EVERY_WEEK -> Unit
        }
    }
    if (tags.isEmpty()) return

    FlowRow(
        modifier = Modifier.padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        tags.forEach { tag ->
            Text(
                text = tag,
                style = MaterialTheme.typography.labelMedium,
                color = accent,
                modifier = Modifier
                    .background(accent.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }
    }
}
