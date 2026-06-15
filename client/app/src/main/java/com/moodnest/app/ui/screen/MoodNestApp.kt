package com.moodnest.app.ui.screen

import android.app.TimePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moodnest.app.model.AuthUser
import com.moodnest.app.model.MoodEntry
import com.moodnest.app.model.ReminderConfig
import com.moodnest.app.ui.components.EmotionDistributionChips
import com.moodnest.app.ui.components.MetricPill
import com.moodnest.app.ui.components.ScoreSelector
import com.moodnest.app.ui.components.SectionCard
import com.moodnest.app.ui.components.TagSelector
import com.moodnest.app.ui.components.TrendLineChart
import com.moodnest.app.ui.state.AuthDraft
import com.moodnest.app.ui.state.AuthMode
import com.moodnest.app.ui.state.MoodNestTab
import com.moodnest.app.ui.viewmodel.MoodNestViewModel
import com.moodnest.app.worker.ReminderScheduler
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter

private val defaultTags = listOf("开心", "平静", "焦虑", "疲惫", "委屈", "孤单", "期待", "烦躁")

@Composable
fun MoodNestRoute(viewModel: MoodNestViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(uiState.isAuthenticated, uiState.reminderConfig) {
        if (uiState.isAuthenticated) {
            ReminderScheduler.schedule(context, uiState.reminderConfig)
        } else {
            ReminderScheduler.cancel(context)
        }
    }

    LaunchedEffect(uiState.errorMessage, uiState.infoMessage) {
        val message = uiState.errorMessage ?: uiState.infoMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.consumeMessage()
        }
    }

    if (uiState.isAuthenticated) {
        MoodNestApp(
            uiState = uiState,
            snackbarHostState = snackbarHostState,
            onTabSelected = viewModel::selectTab,
            onContentChanged = viewModel::updateDraftContent,
            onScoreSelected = viewModel::updateDraftScore,
            onTagClick = viewModel::toggleDraftTag,
            onSubmit = viewModel::submitEntry,
            onTrendDaysSelected = viewModel::updateTrendDays,
            onHistoryDateFilterChanged = viewModel::updateHistoryDateFilter,
            onUseTodayHistoryFilter = viewModel::useTodayAsHistoryFilter,
            onClearHistoryDateFilter = viewModel::clearHistoryDateFilter,
            onApplyHistoryDateFilter = viewModel::applyHistoryDateFilter,
            onReminderSaved = viewModel::saveReminder,
            onRefresh = viewModel::refreshAll,
            onLogout = viewModel::logout,
        )
    } else {
        AuthScreen(
            authMode = uiState.authMode,
            authDraft = uiState.authDraft,
            isLoading = uiState.isAuthenticating,
            snackbarHostState = snackbarHostState,
            onModeChange = viewModel::switchAuthMode,
            onDisplayNameChanged = viewModel::updateAuthDisplayName,
            onEmailChanged = viewModel::updateAuthEmail,
            onPasswordChanged = viewModel::updateAuthPassword,
            onSubmit = viewModel::submitAuth,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthScreen(
    authMode: AuthMode,
    authDraft: AuthDraft,
    isLoading: Boolean,
    snackbarHostState: SnackbarHostState,
    onModeChange: (AuthMode) -> Unit,
    onDisplayNameChanged: (String) -> Unit,
    onEmailChanged: (String) -> Unit,
    onPasswordChanged: (String) -> Unit,
    onSubmit: () -> Unit,
) {
    val backgroundBrush = Brush.verticalGradient(
        listOf(
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
            MaterialTheme.colorScheme.background,
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        ),
    )

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundBrush)
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 28.dp),
            contentAlignment = Alignment.Center,
        ) {
            SectionCard(
                title = "心晴 MoodNest",
                subtitle = "记录情绪，也给情绪一个被接住的位置。",
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(AuthMode.Login, AuthMode.Register).forEach { mode ->
                        TextButton(onClick = { onModeChange(mode) }) {
                            Text(if (authMode == mode) "· ${mode.title}" else mode.title)
                        }
                    }
                }
                if (authMode == AuthMode.Register) {
                    OutlinedTextField(
                        value = authDraft.displayName,
                        onValueChange = onDisplayNameChanged,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("你的昵称") },
                        singleLine = true,
                    )
                }
                OutlinedTextField(
                    value = authDraft.email,
                    onValueChange = onEmailChanged,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("邮箱") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = authDraft.password,
                    onValueChange = onPasswordChanged,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("密码") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                )
                Button(
                    onClick = onSubmit,
                    enabled = !isLoading,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (isLoading) "处理中..." else if (authMode == AuthMode.Login) "进入心晴" else "创建账号")
                }
                Text(
                    text = if (authMode == AuthMode.Login) {
                        "登录后，你的记录、趋势和提醒都会按账号独立保存。"
                    } else {
                        "注册后会自动登录，之后可以在同一设备继续使用。"
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MoodNestApp(
    uiState: com.moodnest.app.ui.state.MoodNestUiState,
    snackbarHostState: SnackbarHostState,
    onTabSelected: (MoodNestTab) -> Unit,
    onContentChanged: (String) -> Unit,
    onScoreSelected: (Int) -> Unit,
    onTagClick: (String) -> Unit,
    onSubmit: () -> Unit,
    onTrendDaysSelected: (Int) -> Unit,
    onHistoryDateFilterChanged: (String) -> Unit,
    onUseTodayHistoryFilter: () -> Unit,
    onClearHistoryDateFilter: () -> Unit,
    onApplyHistoryDateFilter: () -> Unit,
    onReminderSaved: (ReminderConfig) -> Unit,
    onRefresh: () -> Unit,
    onLogout: () -> Unit,
) {
    val backgroundBrush = Brush.verticalGradient(
        listOf(
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            MaterialTheme.colorScheme.background,
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.25f),
        ),
    )

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(windowInsets = WindowInsets.navigationBars) {
                val items = listOf(
                    MoodNestTab.Journal to Icons.Outlined.EditNote,
                    MoodNestTab.History to Icons.Outlined.Bookmarks,
                    MoodNestTab.Trends to Icons.Outlined.AutoGraph,
                    MoodNestTab.Reminder to Icons.Outlined.NotificationsActive,
                )
                items.forEach { (tab, icon) ->
                    NavigationBarItem(
                        selected = uiState.selectedTab == tab,
                        onClick = { onTabSelected(tab) },
                        icon = { Icon(icon, contentDescription = tab.title) },
                        label = { Text(tab.title) },
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundBrush)
                .padding(innerPadding),
        ) {
            when (uiState.selectedTab) {
                MoodNestTab.Journal -> JournalScreen(
                    currentUser = uiState.currentUser,
                    draft = uiState.draft,
                    latestEntry = uiState.entries.firstOrNull(),
                    isSubmitting = uiState.isSubmitting,
                    onContentChanged = onContentChanged,
                    onScoreSelected = onScoreSelected,
                    onTagClick = onTagClick,
                    onSubmit = onSubmit,
                    onRefresh = onRefresh,
                    onLogout = onLogout,
                )

                MoodNestTab.History -> HistoryScreen(
                    entries = uiState.historyEntries,
                    historyDateFilter = uiState.historyDateFilter,
                    onHistoryDateFilterChanged = onHistoryDateFilterChanged,
                    onUseTodayHistoryFilter = onUseTodayHistoryFilter,
                    onClearHistoryDateFilter = onClearHistoryDateFilter,
                    onApplyHistoryDateFilter = onApplyHistoryDateFilter,
                )

                MoodNestTab.Trends -> TrendsScreen(
                    trendSummary = uiState.trendSummary,
                    trendDays = uiState.trendDays,
                    onTrendDaysSelected = onTrendDaysSelected,
                )

                MoodNestTab.Reminder -> ReminderScreen(
                    reminderConfig = uiState.reminderConfig,
                    onReminderSaved = onReminderSaved,
                )
            }

            if (uiState.isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
        }
    }
}

@Composable
private fun JournalScreen(
    currentUser: AuthUser?,
    draft: com.moodnest.app.ui.state.EntryDraft,
    latestEntry: MoodEntry?,
    isSubmitting: Boolean,
    onContentChanged: (String) -> Unit,
    onScoreSelected: (Int) -> Unit,
    onTagClick: (String) -> Unit,
    onSubmit: () -> Unit,
    onRefresh: () -> Unit,
    onLogout: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            SectionCard(
                title = "晚上好，${currentUser?.displayName ?: "你"}",
                subtitle = "今天不需要写很多，哪怕只留下一点心情也很好。",
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.PersonOutline, contentDescription = null)
                        Text(
                            text = currentUser?.email ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(onClick = onLogout) {
                        Text("退出")
                    }
                }
            }
        }
        item {
            SectionCard(title = "记录今天", subtitle = "先选分数，再写下让你有感觉的一件事。") {
                Text("心情评分", style = MaterialTheme.typography.titleMedium)
                ScoreSelector(selectedScore = draft.moodScore, onScoreSelected = onScoreSelected)
                Text("情绪标签", style = MaterialTheme.typography.titleMedium)
                TagSelector(tags = defaultTags, selectedTags = draft.selectedTags, onTagClick = onTagClick)
                OutlinedTextField(
                    value = draft.content,
                    onValueChange = onContentChanged,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp),
                    label = { Text("写下今天的感受") },
                    placeholder = { Text("比如：今天忙了一整天，但完成关键任务后终于松了口气。") },
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(onClick = onSubmit, enabled = !isSubmitting) {
                        Text(if (isSubmitting) "提交中..." else "记录并分析")
                    }
                    OutlinedButton(onClick = onRefresh) {
                        Text("刷新")
                    }
                }
            }
        }
        latestEntry?.let { entry ->
            item {
                SectionCard(
                    title = "Mood 的回应",
                    subtitle = entry.analysis.summary,
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MetricPill(label = "主情绪", value = entry.analysis.primaryEmotion)
                        MetricPill(label = "强度", value = entry.analysis.intensity)
                    }
                    Text(
                        text = entry.analysis.comfortMessage,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        text = "建议：${entry.analysis.suggestions.joinToString(" · ")}",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryScreen(
    entries: List<MoodEntry>,
    historyDateFilter: String,
    onHistoryDateFilterChanged: (String) -> Unit,
    onUseTodayHistoryFilter: () -> Unit,
    onClearHistoryDateFilter: () -> Unit,
    onApplyHistoryDateFilter: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            SectionCard(
                title = "情绪回看",
                subtitle = "按天翻看过去的记录和当时 Mood 给你的回应。",
            ) {
                OutlinedTextField(
                    value = historyDateFilter,
                    onValueChange = onHistoryDateFilterChanged,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("日期筛选") },
                    placeholder = { Text("YYYY-MM-DD") },
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TextButton(onClick = onApplyHistoryDateFilter) {
                        Text("查询")
                    }
                    TextButton(onClick = onUseTodayHistoryFilter) {
                        Text("今天")
                    }
                    TextButton(onClick = onClearHistoryDateFilter) {
                        Text("清空")
                    }
                    Text(
                        text = "共 ${entries.size} 条",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        if (entries.isEmpty()) {
            item {
                SectionCard(title = "还没有匹配记录") {
                    Text("试试换个日期，或者先写下今天的第一篇情绪日记。")
                }
            }
        } else {
            items(entries, key = { it.id }) { entry ->
                SectionCard(
                    title = formatDateTime(entry.createdAt),
                    subtitle = "评分 ${entry.moodScore}/10 · ${entry.emotionTags.joinToString(" / ")}",
                ) {
                    Text(entry.content, style = MaterialTheme.typography.bodyLarge)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Mood 看到的是：${entry.analysis.summary}")
                    Text(
                        entry.analysis.comfortMessage,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun TrendsScreen(
    trendSummary: com.moodnest.app.model.TrendSummary?,
    trendDays: Int,
    onTrendDaysSelected: (Int) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            SectionCard(title = "情绪趋势", subtitle = "看看最近这段时间的分数和高频情绪。") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(7, 14, 30).forEach { day ->
                        TextButton(onClick = { onTrendDaysSelected(day) }) {
                            Text(if (day == trendDays) "· ${day}天" else "${day}天")
                        }
                    }
                }
            }
        }
        if (trendSummary == null) {
            item {
                SectionCard(title = "暂无趋势数据") {
                    Text("写下几篇日记后，这里会慢慢出现属于你的情绪走势。")
                }
            }
        } else {
            item {
                SectionCard(title = "评分走势", subtitle = "最近 ${trendSummary.dateRangeDays} 天") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MetricPill("平均分", trendSummary.averageMoodScore.toString())
                        MetricPill("变化", trendSummary.moodChange.toString())
                        MetricPill("主情绪", trendSummary.dominantEmotion)
                    }
                    TrendLineChart(points = trendSummary.scoreSeries)
                }
            }
            item {
                SectionCard(title = "情绪分布", subtitle = "最近最常出现的情绪") {
                    EmotionDistributionChips(distribution = trendSummary.emotionDistribution)
                }
            }
        }
    }
}

@Composable
private fun ReminderScreen(
    reminderConfig: ReminderConfig,
    onReminderSaved: (ReminderConfig) -> Unit,
) {
    val context = LocalContext.current
    var draftReminder by remember(reminderConfig) { mutableStateOf(reminderConfig) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            SectionCard(title = "每日提醒", subtitle = "留一个稳定时刻，提醒自己和情绪重新见面。") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("开启提醒", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "关闭后不会发送本地通知",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = draftReminder.enabled,
                        onCheckedChange = { draftReminder = draftReminder.copy(enabled = it) },
                    )
                }
                OutlinedTextField(
                    value = draftReminder.label,
                    onValueChange = { draftReminder = draftReminder.copy(label = it) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("提醒文案") },
                )
                OutlinedButton(
                    onClick = {
                        TimePickerDialog(
                            context,
                            { _, hour, minute ->
                                draftReminder = draftReminder.copy(hour = hour, minute = minute)
                            },
                            draftReminder.hour,
                            draftReminder.minute,
                            true,
                        ).show()
                    },
                ) {
                    Text("提醒时间 ${draftReminder.hour.toString().padStart(2, '0')}:${draftReminder.minute.toString().padStart(2, '0')}")
                }
                Button(onClick = { onReminderSaved(draftReminder) }) {
                    Text("保存提醒")
                }
            }
        }
    }
}

private fun formatDateTime(value: String): String {
    return runCatching {
        OffsetDateTime.parse(value).format(DateTimeFormatter.ofPattern("MM-dd HH:mm"))
    }.getOrElse { value.replace("T", " ").take(16) }
}
