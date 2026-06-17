package com.moodnest.app.ui.screen

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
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
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moodnest.app.model.AuthUser
import com.moodnest.app.model.MoodEntry
import com.moodnest.app.model.ReminderConfig
import com.moodnest.app.ui.components.EmotionDistributionChips
import com.moodnest.app.ui.components.MetricPill
import com.moodnest.app.ui.components.PreferenceActionRow
import com.moodnest.app.ui.components.ScoreSelector
import com.moodnest.app.ui.components.SectionCard
import com.moodnest.app.ui.components.TagSelector
import com.moodnest.app.ui.components.TrendLineChart
import com.moodnest.app.ui.state.AccountDraft
import com.moodnest.app.ui.state.AuthDraft
import com.moodnest.app.ui.state.AuthMode
import com.moodnest.app.ui.state.MoodNestTab
import com.moodnest.app.ui.viewmodel.MoodNestViewModel
import com.moodnest.app.worker.ReminderScheduler
import java.time.OffsetDateTime
import java.time.LocalDate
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
            onDeleteHistoryEntry = viewModel::deleteHistoryEntry,
            onAccountDisplayNameChanged = viewModel::updateAccountDisplayName,
            onCurrentPasswordChanged = viewModel::updateCurrentPassword,
            onNewPasswordChanged = viewModel::updateNewPassword,
            onAccountUpdate = viewModel::updateAccountProfile,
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
            onConfirmPasswordChanged = viewModel::updateAuthConfirmPassword,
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
    onConfirmPasswordChanged: (String) -> Unit,
    onSubmit: () -> Unit,
) {
    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            SectionCard(
                title = "心晴 MoodNest",
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (authMode == AuthMode.Register) {
                    OutlinedTextField(
                        value = authDraft.displayName,
                        onValueChange = onDisplayNameChanged,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("昵称") },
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
                if (authMode == AuthMode.Register) {
                    OutlinedTextField(
                        value = authDraft.confirmPassword,
                        onValueChange = onConfirmPasswordChanged,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("确认密码") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Button(
                        onClick = {
                            if (authMode == AuthMode.Login) {
                                onSubmit()
                            } else {
                                onModeChange(AuthMode.Login)
                            }
                        },
                        enabled = !isLoading,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            when {
                                isLoading && authMode == AuthMode.Login -> "处理中..."
                                authMode == AuthMode.Login -> "进入心晴"
                                else -> "去登录"
                            },
                        )
                    }
                    FilledTonalButton(
                        onClick = {
                            if (authMode == AuthMode.Register) {
                                onSubmit()
                            } else {
                                onModeChange(AuthMode.Register)
                            }
                        },
                        enabled = !isLoading,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            when {
                                isLoading && authMode == AuthMode.Register -> "处理中..."
                                authMode == AuthMode.Register -> "提交注册"
                                else -> "注册"
                            },
                        )
                    }
                }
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
    onDeleteHistoryEntry: (Int) -> Unit,
    onAccountDisplayNameChanged: (String) -> Unit,
    onCurrentPasswordChanged: (String) -> Unit,
    onNewPasswordChanged: (String) -> Unit,
    onAccountUpdate: () -> Unit,
    onReminderSaved: (ReminderConfig) -> Unit,
    onRefresh: () -> Unit,
    onLogout: () -> Unit,
) {
    val title = when (uiState.selectedTab) {
        MoodNestTab.Journal -> "记录今天"
        MoodNestTab.History -> "情绪回看"
        MoodNestTab.Trends -> "情绪趋势"
        MoodNestTab.Settings -> "设置"
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(title) },
                actions = {
                    if (uiState.selectedTab != MoodNestTab.Settings) {
                        IconButton(
                            onClick = onRefresh,
                            enabled = !uiState.isLoading,
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = "刷新")
                        }
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar(windowInsets = WindowInsets.navigationBars) {
                val items = listOf(
                    MoodNestTab.Journal to Icons.Outlined.EditNote,
                    MoodNestTab.History to Icons.Outlined.Bookmarks,
                    MoodNestTab.Trends to Icons.Outlined.AutoGraph,
                    MoodNestTab.Settings to Icons.Outlined.Settings,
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
                .background(MaterialTheme.colorScheme.background)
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
                )

                MoodNestTab.History -> HistoryScreen(
                    entries = uiState.historyEntries,
                    historyDateFilter = uiState.historyDateFilter,
                    isDeletingEntry = uiState.isDeletingEntry,
                    onHistoryDateFilterChanged = onHistoryDateFilterChanged,
                    onUseTodayHistoryFilter = onUseTodayHistoryFilter,
                    onClearHistoryDateFilter = onClearHistoryDateFilter,
                    onApplyHistoryDateFilter = onApplyHistoryDateFilter,
                    onDeleteEntry = onDeleteHistoryEntry,
                )

                MoodNestTab.Trends -> TrendsScreen(
                    trendSummary = uiState.trendSummary,
                    trendDays = uiState.trendDays,
                    onTrendDaysSelected = onTrendDaysSelected,
                )

                MoodNestTab.Settings -> SettingsScreen(
                    currentUser = uiState.currentUser,
                    accountDraft = uiState.accountDraft,
                    isUpdatingAccount = uiState.isUpdatingAccount,
                    reminderConfig = uiState.reminderConfig,
                    onAccountDisplayNameChanged = onAccountDisplayNameChanged,
                    onCurrentPasswordChanged = onCurrentPasswordChanged,
                    onNewPasswordChanged = onNewPasswordChanged,
                    onAccountUpdate = onAccountUpdate,
                    onReminderSaved = onReminderSaved,
                    onLogout = onLogout,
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
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            SectionCard(
                title = greetingForUser(currentUser),
                titleTextStyle = MaterialTheme.typography.headlineSmall,
            ) {
                ScoreSelector(selectedScore = draft.moodScore, onScoreSelected = onScoreSelected)
                Text("给此刻的感受贴上标签", style = MaterialTheme.typography.titleMedium)
                TagSelector(tags = defaultTags, selectedTags = draft.selectedTags, onTagClick = onTagClick)
                OutlinedTextField(
                    value = draft.content,
                    onValueChange = onContentChanged,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    label = { Text("写下今天的感受") },
                    placeholder = { Text("写下今天发生的事和你的感受") },
                )
                Button(
                    onClick = onSubmit,
                    enabled = !isSubmitting,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (isSubmitting) "分析中..." else "记录并查看 Mood 的回应")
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
                        style = MaterialTheme.typography.bodyMedium,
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
    isDeletingEntry: Boolean,
    onHistoryDateFilterChanged: (String) -> Unit,
    onUseTodayHistoryFilter: () -> Unit,
    onClearHistoryDateFilter: () -> Unit,
    onApplyHistoryDateFilter: () -> Unit,
    onDeleteEntry: (Int) -> Unit,
) {
    var pendingDeleteEntry by remember { mutableStateOf<MoodEntry?>(null) }
    val context = LocalContext.current

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                SectionCard(
                    title = "按日期查看",
                    subtitle = historyDateFilter.takeIf { it.isNotBlank() },
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = {
                                val initialDate = historyDateFilter.toLocalDateOrNull() ?: LocalDate.now()
                                DatePickerDialog(
                                    context,
                                    { _, year, month, dayOfMonth ->
                                        val selectedDate = LocalDate.of(year, month + 1, dayOfMonth).toString()
                                        onHistoryDateFilterChanged(selectedDate)
                                        onApplyHistoryDateFilter()
                                    },
                                    initialDate.year,
                                    initialDate.monthValue - 1,
                                    initialDate.dayOfMonth,
                                ).show()
                            },
                        ) {
                            Text(if (historyDateFilter.isBlank()) "选择日期" else "重新选择")
                        }
                        FilledTonalButton(onClick = onUseTodayHistoryFilter) {
                            Text("今天")
                        }
                        TextButton(onClick = onClearHistoryDateFilter) {
                            Text("清空")
                        }
                    }
                    Text(
                        text = "共 ${entries.size} 条记录",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (entries.isEmpty()) {
                item {
                    SectionCard(title = "暂无记录") {}
                }
            } else {
                items(entries, key = { it.id }) { entry ->
                    SectionCard(
                        title = formatDateTime(entry.createdAt),
                        subtitle = "评分 ${entry.moodScore}/10 · ${entry.emotionTags.joinToString(" / ")}",
                    ) {
                        Text(entry.content, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = "Mood 看到的是：${entry.analysis.summary}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            entry.analysis.comfortMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            TextButton(
                                onClick = { pendingDeleteEntry = entry },
                                enabled = !isDeletingEntry,
                            ) {
                                Text(if (isDeletingEntry) "删除中..." else "删除记录")
                            }
                        }
                    }
                }
            }
        }

        pendingDeleteEntry?.let { entry ->
            AlertDialog(
                onDismissRequest = { pendingDeleteEntry = null },
                title = { Text("删除这条记录？") },
                text = { Text("删除后将无法恢复，这条情绪记录和对应分析也会一起删除。") },
                confirmButton = {
                    Button(
                        onClick = {
                            onDeleteEntry(entry.id)
                            pendingDeleteEntry = null
                        },
                        enabled = !isDeletingEntry,
                    ) {
                        Text("确认删除")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingDeleteEntry = null }) {
                        Text("取消")
                    }
                },
            )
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
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
            item {
                SectionCard(
                    title = "查看周期",
                ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf(7, 14, 30).forEachIndexed { index, day ->
                        SegmentedButton(
                            selected = day == trendDays,
                            onClick = { onTrendDaysSelected(day) },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = 3),
                        ) {
                            Text("${day}天")
                        }
                    }
                }
            }
        }
        if (trendSummary == null) {
            item {
                SectionCard(title = "暂无趋势数据") {}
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
                SectionCard(title = "情绪分布") {
                    EmotionDistributionChips(distribution = trendSummary.emotionDistribution)
                }
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    currentUser: AuthUser?,
    accountDraft: AccountDraft,
    isUpdatingAccount: Boolean,
    reminderConfig: ReminderConfig,
    onAccountDisplayNameChanged: (String) -> Unit,
    onCurrentPasswordChanged: (String) -> Unit,
    onNewPasswordChanged: (String) -> Unit,
    onAccountUpdate: () -> Unit,
    onReminderSaved: (ReminderConfig) -> Unit,
    onLogout: () -> Unit,
) {
    val context = LocalContext.current
    var draftReminder by remember(reminderConfig) { mutableStateOf(reminderConfig) }
    var showDisplayNameDialog by remember { mutableStateOf(false) }
    var showPasswordDialog by remember { mutableStateOf(false) }
    var showReminderLabelDialog by remember { mutableStateOf(false) }
    var draftDisplayName by remember(currentUser?.displayName) { mutableStateOf(currentUser?.displayName.orEmpty()) }
    var currentPasswordInput by remember { mutableStateOf("") }
    var newPasswordInput by remember { mutableStateOf("") }
    var confirmPasswordInput by remember { mutableStateOf("") }
    var reminderLabelInput by remember(reminderConfig.label) { mutableStateOf(reminderConfig.label) }
    val notificationsGranted =
        android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            SectionCard(
                title = "账号管理",
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.PersonOutline, contentDescription = null)
                    Column {
                        Text(
                            text = currentUser?.displayName ?: "当前账号",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = currentUser?.email ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                PreferenceActionRow(
                    title = "修改昵称",
                    supportingText = currentUser?.displayName ?: "未设置昵称",
                    trailingText = "编辑",
                    onClick = {
                        draftDisplayName = currentUser?.displayName ?: accountDraft.displayName
                        showDisplayNameDialog = true
                    },
                )
                PreferenceActionRow(
                    title = "修改密码",
                    supportingText = "更新登录密码",
                    trailingText = "前往",
                    onClick = {
                        currentPasswordInput = ""
                        newPasswordInput = ""
                        confirmPasswordInput = ""
                        showPasswordDialog = true
                    },
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onLogout) {
                        Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null)
                        Text("退出登录")
                    }
                }
            }
        }
        item {
            SectionCard(
                title = "提醒设置",
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text("开启提醒", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (draftReminder.enabled) "已开启每日提醒" else "当前已关闭提醒",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = draftReminder.enabled,
                        onCheckedChange = { draftReminder = draftReminder.copy(enabled = it) },
                    )
                }
                PreferenceActionRow(
                    title = "提醒时间",
                    supportingText = "每天提醒一次",
                    trailingText = formatTime(draftReminder.hour, draftReminder.minute),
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
                )
                PreferenceActionRow(
                    title = "提醒文案",
                    supportingText = draftReminder.label,
                    trailingText = "编辑",
                    onClick = {
                        reminderLabelInput = draftReminder.label
                        showReminderLabelDialog = true
                    },
                )
                if (!notificationsGranted) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        shape = MaterialTheme.shapes.large,
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = "当前未开启通知权限，提醒到点后不会弹出通知。",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            OutlinedButton(
                                onClick = {
                                    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                    }
                                    context.startActivity(intent)
                                },
                            ) {
                                Text("打开系统通知设置")
                            }
                        }
                    }
                }
                Button(
                    onClick = { onReminderSaved(draftReminder) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("保存提醒设置")
                }
            }
        }
    }

    if (showDisplayNameDialog) {
        AlertDialog(
            onDismissRequest = { showDisplayNameDialog = false },
            title = { Text("修改昵称") },
            text = {
                OutlinedTextField(
                    value = draftDisplayName,
                    onValueChange = { draftDisplayName = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("新的昵称") },
                    singleLine = true,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAccountDisplayNameChanged(draftDisplayName)
                        onCurrentPasswordChanged("")
                        onNewPasswordChanged("")
                        onAccountUpdate()
                        showDisplayNameDialog = false
                    },
                    enabled = draftDisplayName.isNotBlank() && !isUpdatingAccount,
                ) {
                    Text(if (isUpdatingAccount) "保存中..." else "保存")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDisplayNameDialog = false }) {
                    Text("取消")
                }
            },
        )
    }

    if (showPasswordDialog) {
        AlertDialog(
            onDismissRequest = { showPasswordDialog = false },
            title = { Text("修改密码") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = currentPasswordInput,
                        onValueChange = { currentPasswordInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("当前密码") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                    )
                    OutlinedTextField(
                        value = newPasswordInput,
                        onValueChange = { newPasswordInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("新密码") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                    )
                    OutlinedTextField(
                        value = confirmPasswordInput,
                        onValueChange = { confirmPasswordInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("确认新密码") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                    )
                    val passwordHint = when {
                        confirmPasswordInput.isNotEmpty() && confirmPasswordInput != newPasswordInput -> "两次输入的新密码不一致。"
                        newPasswordInput.isNotEmpty() && newPasswordInput.length < 6 -> "新密码至少需要 6 位。"
                        else -> "修改密码时需要先输入当前密码。"
                    }
                    Text(
                        text = passwordHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            confirmButton = {
                val canSubmit = currentPasswordInput.isNotBlank() &&
                    newPasswordInput.length >= 6 &&
                    newPasswordInput == confirmPasswordInput &&
                    !isUpdatingAccount
                Button(
                    onClick = {
                        onAccountDisplayNameChanged(currentUser?.displayName ?: accountDraft.displayName)
                        onCurrentPasswordChanged(currentPasswordInput)
                        onNewPasswordChanged(newPasswordInput)
                        onAccountUpdate()
                        showPasswordDialog = false
                    },
                    enabled = canSubmit,
                ) {
                    Text(if (isUpdatingAccount) "提交中..." else "更新密码")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPasswordDialog = false }) {
                    Text("取消")
                }
            },
        )
    }

    if (showReminderLabelDialog) {
        AlertDialog(
            onDismissRequest = { showReminderLabelDialog = false },
            title = { Text("编辑提醒文案") },
            text = {
                OutlinedTextField(
                    value = reminderLabelInput,
                    onValueChange = { reminderLabelInput = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("提醒文案") },
                    placeholder = { Text("记录今天的心情") },
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        draftReminder = draftReminder.copy(label = reminderLabelInput.ifBlank { "记录今天的心情" })
                        showReminderLabelDialog = false
                    },
                ) {
                    Text("保存")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReminderLabelDialog = false }) {
                    Text("取消")
                }
            },
        )
    }
}

private fun greetingForUser(currentUser: AuthUser?): String {
    return "晚上好，${currentUser?.displayName ?: "你"}。今天想先从哪里说起？"
}

private fun formatDateTime(value: String): String {
    return runCatching {
        OffsetDateTime.parse(value).format(DateTimeFormatter.ofPattern("MM-dd HH:mm"))
    }.getOrElse { value.replace("T", " ").take(16) }
}

private fun formatTime(hour: Int, minute: Int): String {
    return "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"
}

private fun String.toLocalDateOrNull(): LocalDate? {
    return runCatching { LocalDate.parse(this) }.getOrNull()
}
