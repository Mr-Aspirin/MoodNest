package com.moodnest.app.ui.screen

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.automirrored.outlined.TrendingDown
import androidx.compose.material.icons.automirrored.outlined.TrendingFlat
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePickerDialog
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moodnest.app.model.AuthUser
import com.moodnest.app.model.MoodEntry
import com.moodnest.app.model.ReminderConfig
import com.moodnest.app.model.TrendSummary
import com.moodnest.app.ui.components.MetricPill
import com.moodnest.app.ui.components.MoodNestSnackbar
import com.moodnest.app.ui.components.MoodResponseCard
import com.moodnest.app.ui.components.MoodResponseContent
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
import java.time.Instant
import java.time.OffsetDateTime
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.absoluteValue

private val defaultTags = listOf("开心", "平静", "焦虑", "疲惫", "委屈", "孤单", "期待", "烦躁", "释然", "紧张")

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
            snackbarHostState.showSnackbar(MoodNestSnackbarVisuals(message, uiState.errorMessage != null))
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
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                MoodNestSnackbar(
                    data = data,
                    isError = (data.visuals as? MoodNestSnackbarVisuals)?.isError == true,
                )
            }
        },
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
                titleTextStyle = MaterialTheme.typography.headlineSmall,
            ) {
                if (authMode == AuthMode.Register) {
                    MoodNestTextField(
                        value = authDraft.displayName,
                        onValueChange = onDisplayNameChanged,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("昵称") },
                        singleLine = true,
                    )
                }
                MoodNestTextField(
                    value = authDraft.email,
                    onValueChange = onEmailChanged,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("邮箱") },
                    singleLine = true,
                )
                MoodNestTextField(
                    value = authDraft.password,
                    onValueChange = onPasswordChanged,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("密码") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                )
                if (authMode == AuthMode.Register) {
                    MoodNestTextField(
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
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                MoodNestSnackbar(
                    data = data,
                    isError = (data.visuals as? MoodNestSnackbarVisuals)?.isError == true,
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.background,
                ),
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
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp,
                windowInsets = WindowInsets.navigationBars,
            ) {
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
                title = greetingTitleForUser(currentUser),
                titleTextStyle = MaterialTheme.typography.headlineMedium,
            ) {
                Text(
                    text = "现在的状态",
                    style = MaterialTheme.typography.titleMedium,
                )
                ScoreSelector(selectedScore = draft.moodScore, onScoreSelected = onScoreSelected)
                Text(
                    text = "此刻更接近哪些感受",
                    style = MaterialTheme.typography.titleMedium,
                )
                TagSelector(tags = defaultTags, selectedTags = draft.selectedTags, onTagClick = onTagClick)
                MoodNestTextField(
                    value = draft.content,
                    onValueChange = onContentChanged,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(188.dp),
                    label = { Text("写下今天的感受") },
                    placeholder = { Text("写下今天发生的事和你的感受") },
                    minLines = 6,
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
                MoodResponseCard(content = entry.toMoodResponseContent())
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
    var showDatePicker by remember { mutableStateOf(false) }
    val selectedDate = historyDateFilter.toLocalDateOrNull() ?: LocalDate.now()

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                SectionCard(
                    title = "筛选记录",
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        HistoryFilterChip(
                            title = historyDateFilter.takeIf { it.isNotBlank() } ?: "选择日期",
                            icon = Icons.Outlined.CalendarMonth,
                            onClick = { showDatePicker = true },
                        )
                        FilledTonalButton(onClick = onUseTodayHistoryFilter) {
                            Text("今天")
                        }
                        if (historyDateFilter.isNotBlank()) {
                            TextButton(onClick = onClearHistoryDateFilter) {
                                Text("清空")
                            }
                        }
                    }
                    Text(
                        text = "共 ${entries.size} 条",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (entries.isEmpty()) {
                item {
                    SectionCard(title = "这一天还没有留下记录") {}
                }
            } else {
                items(entries, key = { it.id }) { entry ->
                    HistoryEntryCard(
                        entry = entry,
                        isDeletingEntry = isDeletingEntry,
                        onDelete = { pendingDeleteEntry = entry },
                    )
                }
            }
        }

        pendingDeleteEntry?.let { entry ->
            MoodNestDialog(
                onDismissRequest = { pendingDeleteEntry = null },
                title = "删除这条记录？",
                text = "删除后，这条情绪记录和对应分析会一起移除。",
                confirmButton = {
                    Button(
                        onClick = {
                        onDeleteEntry(entry.id)
                        pendingDeleteEntry = null
                    },
                    enabled = !isDeletingEntry,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                ) {
                    Text("确认删除")
                }
                },
            )
        }
    }

    if (showDatePicker) {
        MoodNestDatePickerDialog(
            initialDate = selectedDate,
            onDismissRequest = { showDatePicker = false },
            onConfirm = { date ->
                onHistoryDateFilterChanged(date.toString())
                onApplyHistoryDateFilter()
                showDatePicker = false
            },
        )
    }
}

@Composable
private fun TrendsScreen(
    trendSummary: TrendSummary?,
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
                SectionCard(title = "还没有足够的数据") {}
            }
        } else {
            item {
                TrendInsightCard(trendSummary)
            }
            item {
                SectionCard(title = "评分走势") {
                    TrendLineChart(points = trendSummary.scoreSeries)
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
    var showReminderTimeDialog by remember { mutableStateOf(false) }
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
                title = "账号",
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            modifier = Modifier,
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Outlined.PersonOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = currentUser?.displayName ?: "当前账号",
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Text(
                                text = currentUser?.email ?: "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                PreferenceActionRow(
                    title = "修改昵称",
                    supportingText = currentUser?.displayName ?: "未设置昵称",
                    trailingText = "前往",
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
                OutlinedButton(
                    onClick = onLogout,
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null)
                    Text("退出登录")
                }
            }
        }
        item {
            SectionCard(
                title = "每日提醒",
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("开启提醒", style = MaterialTheme.typography.titleMedium)
                    Switch(
                        checked = draftReminder.enabled,
                        onCheckedChange = { draftReminder = draftReminder.copy(enabled = it) },
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.32f),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (draftReminder.enabled) Icons.Outlined.Notifications else Icons.Outlined.NotificationsNone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = if (notificationsGranted) "通知权限已开启" else "通知权限未开启",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                PreferenceActionRow(
                    title = "提醒时间",
                    supportingText = "每天提醒一次",
                    trailingText = formatTime(draftReminder.hour, draftReminder.minute),
                    onClick = { showReminderTimeDialog = true },
                )
                PreferenceActionRow(
                    title = "提醒文案",
                    supportingText = draftReminder.label,
                    trailingText = "前往",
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
        MoodNestDialog(
            onDismissRequest = { showDisplayNameDialog = false },
            title = "修改昵称",
            content = {
                MoodNestTextField(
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
        )
    }

    if (showPasswordDialog) {
        MoodNestDialog(
            onDismissRequest = { showPasswordDialog = false },
            title = "修改密码",
            content = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    MoodNestTextField(
                        value = currentPasswordInput,
                        onValueChange = { currentPasswordInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("当前密码") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                    )
                    MoodNestTextField(
                        value = newPasswordInput,
                        onValueChange = { newPasswordInput = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("新密码") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                    )
                    MoodNestTextField(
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
        )
    }

    if (showReminderLabelDialog) {
        MoodNestDialog(
            onDismissRequest = { showReminderLabelDialog = false },
            title = "编辑提醒文案",
            content = {
                MoodNestTextField(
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
        )
    }

    if (showReminderTimeDialog) {
        MoodNestTimePickerDialog(
            initialTime = LocalTime.of(draftReminder.hour, draftReminder.minute),
            onDismissRequest = { showReminderTimeDialog = false },
            onConfirm = { time ->
                draftReminder = draftReminder.copy(hour = time.hour, minute = time.minute)
                showReminderTimeDialog = false
            },
        )
    }
}

@Composable
private fun MoodNestTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    singleLine: Boolean = false,
    minLines: Int = 1,
    visualTransformation: androidx.compose.ui.text.input.VisualTransformation =
        androidx.compose.ui.text.input.VisualTransformation.None,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        label = label,
        placeholder = placeholder,
        singleLine = singleLine,
        minLines = minLines,
        visualTransformation = visualTransformation,
        shape = MaterialTheme.shapes.medium,
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.26f),
            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.26f),
            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.24f),
            focusedBorderColor = MaterialTheme.colorScheme.primary,
        ),
    )
}

@Composable
private fun MoodNestDialog(
    onDismissRequest: () -> Unit,
    title: String,
    text: String? = null,
    content: @Composable (() -> Unit)? = null,
    confirmButton: @Composable () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            if (content != null) {
                content()
            } else if (text != null) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = confirmButton,
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text("取消")
            }
        },
        shape = MaterialTheme.shapes.large,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MoodNestDatePickerDialog(
    initialDate: LocalDate,
    onDismissRequest: () -> Unit,
    onConfirm: (LocalDate) -> Unit,
) {
    val initialMillis = initialDate
        .atStartOfDay(ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)

    DatePickerDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            Button(
                onClick = {
                    val millis = datePickerState.selectedDateMillis ?: initialMillis
                    val date = Instant.ofEpochMilli(millis)
                        .atZone(ZoneId.systemDefault())
                        .toLocalDate()
                    onConfirm(date)
                },
            ) {
                Text("确定")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text("取消")
            }
        },
        shape = MaterialTheme.shapes.large,
    ) {
        DatePicker(
            state = datePickerState,
            title = null,
            headline = null,
            showModeToggle = false,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MoodNestTimePickerDialog(
    initialTime: LocalTime,
    onDismissRequest: () -> Unit,
    onConfirm: (LocalTime) -> Unit,
) {
    val timePickerState = rememberTimePickerState(
        initialHour = initialTime.hour,
        initialMinute = initialTime.minute,
        is24Hour = true,
    )

    MoodNestDialog(
        onDismissRequest = onDismissRequest,
        title = "提醒时间",
        content = {
            TimeInput(state = timePickerState)
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(LocalTime.of(timePickerState.hour, timePickerState.minute))
                },
            ) {
                Text("确定")
            }
        }
    )
}

@Composable
private fun HistoryFilterChip(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icon?.let {
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun HistoryEntryCard(
    entry: MoodEntry,
    isDeletingEntry: Boolean,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                modifier = Modifier.size(12.dp),
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.primary,
            ) {}
            Surface(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .size(width = 2.dp, height = 154.dp),
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f),
            ) {}
        }
        SectionCard(
            title = formatDateTime(entry.createdAt),
            subtitle = "心情 ${entry.moodScore}/10",
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = entry.content,
                style = MaterialTheme.typography.bodyLarge,
            )
            MoodResponseCard(
                content = entry.toMoodResponseContent(),
                title = "Mood 的回应",
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(
                    onClick = onDelete,
                    enabled = !isDeletingEntry,
                ) {
                    Text(
                        text = if (isDeletingEntry) "删除中..." else "删除",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun TrendInsightCard(trendSummary: TrendSummary) {
    val (title, detail, icon) = when {
        trendSummary.moodChange >= 1.0f -> Triple(
            "这段时间整体在回升",
            "最近几天的状态比开始时明显更好一些，主情绪更多是 ${trendSummary.dominantEmotion}。",
            Icons.AutoMirrored.Outlined.TrendingUp,
        )
        trendSummary.moodChange <= -1.0f -> Triple(
            "这段时间有些走低",
            "最近几天的状态比开始时低了一些，主情绪更多是 ${trendSummary.dominantEmotion}。",
            Icons.AutoMirrored.Outlined.TrendingDown,
        )
        else -> Triple(
            "这段时间整体比较平稳",
            "最近这段时间起伏不算大，主情绪更多是 ${trendSummary.dominantEmotion}。",
            Icons.AutoMirrored.Outlined.TrendingFlat,
        )
    }
    SectionCard(title = title) {
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.42f),
            shape = MaterialTheme.shapes.medium,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
        }
    }
}

private data class MoodNestSnackbarVisuals(
    override val message: String,
    val isError: Boolean,
) : SnackbarVisuals {
    override val actionLabel: String? = null
    override val withDismissAction: Boolean = false
    override val duration = androidx.compose.material3.SnackbarDuration.Short
}

private fun MoodEntry.toMoodResponseContent(): MoodResponseContent {
    return MoodResponseContent(
        summary = analysis.summary,
        primaryEmotion = analysis.primaryEmotion,
        intensity = analysis.intensity,
        comfortMessage = analysis.comfortMessage,
        suggestions = analysis.suggestions,
    )
}

private fun greetingTitleForUser(currentUser: AuthUser?): String {
    return "晚上好，${currentUser?.displayName ?: "你"}"
}

private fun formatDateTime(value: String): String {
    return runCatching {
        OffsetDateTime.parse(value).format(DateTimeFormatter.ofPattern("MM-dd HH:mm"))
    }.getOrElse { value.replace("T", " ").take(16) }
}

private fun formatTime(hour: Int, minute: Int): String {
    return "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"
}

private fun Float.formatOneDecimal(): String = String.format("%.1f", this)

private fun Float.formatSignedOneDecimal(): String = String.format("%+.1f", this)

private fun String.toLocalDateOrNull(): LocalDate? {
    return runCatching { LocalDate.parse(this) }.getOrNull()
}
