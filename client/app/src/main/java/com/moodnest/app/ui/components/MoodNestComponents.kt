package com.moodnest.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.moodnest.app.model.EmotionDistribution
import com.moodnest.app.model.TrendPoint
import kotlin.math.roundToInt

data class MoodResponseContent(
    val summary: String,
    val primaryEmotion: String,
    val intensity: String,
    val comfortMessage: String,
    val suggestions: List<String>,
)

@Composable
fun SectionCard(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    titleTextStyle: TextStyle = MaterialTheme.typography.titleLarge,
    content: @Composable ColumnScope.() -> Unit,
) {
    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp),
        shape = MaterialTheme.shapes.large,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = {
                Text(
                    text = title,
                    style = titleTextStyle,
                )
                subtitle?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                content()
            },
        )
    }
}

@Composable
fun TagSelector(
    tags: List<String>,
    selectedTags: List<String>,
    onTagClick: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        tags.chunked(5).forEach { rowTags ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rowTags.forEach { tag ->
                    Box(modifier = Modifier.weight(1f)) {
                        FilterChip(
                            modifier = Modifier.fillMaxWidth(),
                            selected = selectedTags.contains(tag),
                            onClick = { onTagClick(tag) },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                                selectedBorderColor = MaterialTheme.colorScheme.secondaryContainer,
                                enabled = true,
                                selected = selectedTags.contains(tag),
                            ),
                            label = { Text(tag) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ScoreSelector(
    selectedScore: Int,
    onScoreSelected: (Int) -> Unit,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "1",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "$selectedScore / 10",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = "10",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Slider(
            value = selectedScore.toFloat(),
            onValueChange = { value -> onScoreSelected(value.roundToInt().coerceIn(1, 10)) },
            valueRange = 1f..10f,
            steps = 8,
        )
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            shape = MaterialTheme.shapes.medium,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = moodScoreLabel(selectedScore),
                    style = MaterialTheme.typography.labelMedium,
                )
                Text(
                    text = moodScoreDescription(selectedScore),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
fun EmotionDistributionChips(distribution: List<EmotionDistribution>) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        distribution.forEach { item ->
            AssistChip(
                onClick = {},
                label = { Text("${item.emotion} ${item.count}") },
            )
        }
    }
}

@Composable
fun TrendLineChart(
    points: List<TrendPoint>,
    modifier: Modifier = Modifier,
) {
    if (points.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(160.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.medium),
            contentAlignment = Alignment.Center,
        ) {
            Text("还没有足够的数据来画趋势图")
        }
        return
    }

    val chartColor = MaterialTheme.colorScheme.primary
    val fillColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
    val outlineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Canvas(
            modifier = modifier
                .fillMaxWidth()
                .height(180.dp),
        ) {
            val maxScore = 10f
            val minScore = 1f
            val stepX = if (points.size == 1) size.width else size.width / (points.size - 1)
            val chartHeight = size.height - 20.dp.toPx()
            val coordinates = points.mapIndexed { index, point ->
                val normalized = (point.averageMoodScore - minScore) / (maxScore - minScore)
                Offset(
                    x = stepX * index,
                    y = chartHeight - (normalized * chartHeight) + 10.dp.toPx(),
                )
            }

            for (i in 0 until 4) {
                val y = 10.dp.toPx() + i * (chartHeight / 3)
                drawLine(
                    color = outlineColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx(),
                )
            }

            val path = androidx.compose.ui.graphics.Path().apply {
                moveTo(coordinates.first().x, coordinates.first().y)
                coordinates.drop(1).forEach { point ->
                    lineTo(point.x, point.y)
                }
            }
            val fillPath = androidx.compose.ui.graphics.Path().apply {
                addPath(path)
                lineTo(coordinates.last().x, size.height)
                lineTo(coordinates.first().x, size.height)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(listOf(fillColor, Color.Transparent)),
            )
            drawPath(
                path = path,
                color = chartColor,
                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
            )
            coordinates.forEach { point ->
                drawCircle(color = chartColor, radius = 5.dp.toPx(), center = point)
                drawCircle(color = Color.White, radius = 2.dp.toPx(), center = point)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            val labels = points.mapIndexedNotNull { index, point ->
                val show = when {
                    points.size <= 5 -> true
                    index == 0 || index == points.lastIndex -> true
                    points.size <= 8 -> index % 2 == 0
                    else -> index % 3 == 0
                }
                if (show) point.date.takeLast(5) else null
            }
            labels.forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun MetricPill(label: String, value: String) {
    Row(
        modifier = Modifier
            .background(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.shapes.medium)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(MaterialTheme.colorScheme.primary, CircleShape),
        )
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
fun MoodResponseCard(
    content: MoodResponseContent,
    modifier: Modifier = Modifier,
    title: String = "Mood 的回应",
) {
    SectionCard(
        title = title,
        modifier = modifier,
    ) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            shape = MaterialTheme.shapes.medium,
        ) {
            Text(
                text = content.summary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MetricPill(label = "主情绪", value = content.primaryEmotion)
            MetricPill(label = "强度", value = content.intensity)
        }
        Text(
            text = content.comfortMessage,
            style = MaterialTheme.typography.bodyLarge,
        )
        if (content.suggestions.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "可以试试",
                    style = MaterialTheme.typography.titleMedium,
                )
                content.suggestions.take(3).forEach { suggestion ->
                    Text(
                        text = "• $suggestion",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
fun MoodNestSnackbar(
    data: SnackbarData,
    isError: Boolean,
    modifier: Modifier = Modifier,
) {
    Snackbar(
        modifier = modifier,
        containerColor = if (isError) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        },
        contentColor = if (isError) {
            MaterialTheme.colorScheme.onErrorContainer
        } else {
            MaterialTheme.colorScheme.onSecondaryContainer
        },
        shape = MaterialTheme.shapes.medium,
    ) {
        Text(
            text = data.visuals.message,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
fun PreferenceActionRow(
    title: String,
    supportingText: String,
    modifier: Modifier = Modifier,
    trailingText: String? = null,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)),
    ) {
        ListItem(
            modifier = Modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
            headlineContent = {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                )
            },
            supportingContent = {
                Text(
                    text = supportingText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            trailingContent = {
                trailingText?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            },
        )
    }
}

private fun moodScoreLabel(score: Int): String {
    return when (score) {
        in 1..2 -> "有点难熬"
        in 3..4 -> "状态偏低"
        in 5..6 -> "还算平稳"
        in 7..8 -> "状态不错"
        else -> "感觉很好"
    }
}

private fun moodScoreDescription(score: Int): String {
    return when (score) {
        in 1..2 -> "今天有点难熬，先允许自己慢一点。"
        in 3..4 -> "状态偏低，适合先照顾好情绪和精力。"
        in 5..6 -> "整体还算平稳，可以写下最在意的一件事。"
        in 7..8 -> "状态不错，也许有一些让你安心或满足的片段。"
        else -> "今天有不少亮色，记下来会更容易延续这份好心情。"
    }
}
