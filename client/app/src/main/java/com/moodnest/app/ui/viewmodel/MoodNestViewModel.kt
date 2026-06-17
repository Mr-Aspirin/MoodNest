package com.moodnest.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moodnest.app.data.repository.AuthRepository
import com.moodnest.app.data.repository.MoodRepository
import com.moodnest.app.data.repository.PreferenceRepository
import com.moodnest.app.model.ReminderConfig
import com.moodnest.app.ui.state.AuthDraft
import com.moodnest.app.ui.state.AuthMode
import com.moodnest.app.ui.state.AccountDraft
import com.moodnest.app.ui.state.EntryDraft
import com.moodnest.app.ui.state.MoodNestTab
import com.moodnest.app.ui.state.MoodNestUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import retrofit2.HttpException
import java.time.LocalDate

class MoodNestViewModel(
    private val authRepository: AuthRepository,
    private val moodRepository: MoodRepository,
    private val preferenceRepository: PreferenceRepository,
    private val onSessionTokenChanged: (String?) -> Unit,
) : ViewModel() {
    private val _uiState = MutableStateFlow(MoodNestUiState())
    val uiState: StateFlow<MoodNestUiState> = _uiState.asStateFlow()

    private val tagsLimit = 4
    private var hasRefreshedForSession = false

    init {
        observeLocalData()
    }

    fun selectTab(tab: MoodNestTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun switchAuthMode(mode: AuthMode) {
        _uiState.update {
            it.copy(
                authMode = mode,
                authDraft = if (mode == AuthMode.Login) {
                    it.authDraft.copy(displayName = "")
                } else {
                    it.authDraft
                },
                errorMessage = null,
            )
        }
    }

    fun updateAuthDisplayName(value: String) {
        _uiState.update { it.copy(authDraft = it.authDraft.copy(displayName = value)) }
    }

    fun updateAuthEmail(value: String) {
        _uiState.update { it.copy(authDraft = it.authDraft.copy(email = value.trim())) }
    }

    fun updateAuthPassword(value: String) {
        _uiState.update { it.copy(authDraft = it.authDraft.copy(password = value)) }
    }

    fun updateAuthConfirmPassword(value: String) {
        _uiState.update { it.copy(authDraft = it.authDraft.copy(confirmPassword = value)) }
    }

    fun updateAccountDisplayName(value: String) {
        _uiState.update { it.copy(accountDraft = it.accountDraft.copy(displayName = value)) }
    }

    fun updateCurrentPassword(value: String) {
        _uiState.update { it.copy(accountDraft = it.accountDraft.copy(currentPassword = value)) }
    }

    fun updateNewPassword(value: String) {
        _uiState.update { it.copy(accountDraft = it.accountDraft.copy(newPassword = value)) }
    }

    fun submitAuth() {
        val state = _uiState.value
        val email = state.authDraft.email.trim()
        val password = state.authDraft.password
        val displayName = state.authDraft.displayName.trim()
        val validationMessage = state.authDraft.validationMessage(state.authMode)
        if (validationMessage != null) {
            _uiState.update { it.copy(errorMessage = validationMessage) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isAuthenticating = true, errorMessage = null) }
            runCatching {
                when (state.authMode) {
                    AuthMode.Login -> authRepository.login(email, password)
                    AuthMode.Register -> authRepository.register(displayName, email, password)
                }
            }.onSuccess { session ->
                onSessionTokenChanged(session.accessToken)
                hasRefreshedForSession = false
                _uiState.update {
                    it.copy(
                        isAuthenticating = false,
                        authDraft = AuthDraft(),
                        currentUser = session.user,
                        accessToken = session.accessToken,
                        infoMessage = if (state.authMode == AuthMode.Login) "登录成功。" else "注册成功，欢迎来到心晴。",
                    )
                }
                refreshAll()
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isAuthenticating = false,
                        errorMessage = error.readableMessage(state.authMode.failureMessage()),
                    )
                }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            runCatching {
                authRepository.logout()
                moodRepository.clearLocalCache()
            }
            onSessionTokenChanged(null)
            hasRefreshedForSession = false
            _uiState.update {
                MoodNestUiState(
                    authMode = AuthMode.Login,
                    infoMessage = "已退出登录。",
                )
            }
        }
    }

    fun updateDraftContent(content: String) {
        _uiState.update { state ->
            state.copy(draft = state.draft.copy(content = content))
        }
    }

    fun updateDraftScore(score: Int) {
        _uiState.update { state ->
            state.copy(draft = state.draft.copy(moodScore = score))
        }
    }

    fun toggleDraftTag(tag: String) {
        _uiState.update { state ->
            val current = state.draft.selectedTags
            val next = when {
                current.contains(tag) -> current - tag
                current.size >= tagsLimit -> current
                else -> current + tag
            }
            state.copy(draft = state.draft.copy(selectedTags = next))
        }
    }

    fun updateTrendDays(days: Int) {
        viewModelScope.launch {
            preferenceRepository.updateTrendDays(days)
            loadTrends(days)
        }
    }

    fun updateHistoryDateFilter(value: String) {
        _uiState.update { it.copy(historyDateFilter = value.trim()) }
    }

    fun useTodayAsHistoryFilter() {
        val today = LocalDate.now().toString()
        _uiState.update { it.copy(historyDateFilter = today) }
        refreshHistoryForDate(today)
    }

    fun clearHistoryDateFilter() {
        _uiState.update { it.copy(historyDateFilter = "") }
        refreshHistoryForDate(null)
    }

    fun applyHistoryDateFilter() {
        refreshHistoryForDate(_uiState.value.historyDateFilter)
    }

    fun submitEntry() {
        val state = _uiState.value
        if (state.draft.content.isBlank()) {
            _uiState.update { it.copy(errorMessage = "先写下一点今天的感受吧。") }
            return
        }
        if (state.draft.selectedTags.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "请至少选择一个情绪标签。") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorMessage = null) }
            runCatching {
                moodRepository.createEntry(
                    content = state.draft.content.trim(),
                    moodScore = state.draft.moodScore,
                    tags = state.draft.selectedTags,
                )
            }.onSuccess {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        draft = EntryDraft(),
                        infoMessage = "已记录今天的心情，也收到了 Mood 的回应。",
                        selectedTab = MoodNestTab.Journal,
                    )
                }
                refreshHistoryForDate(_uiState.value.historyDateFilter.ifBlank { null })
                loadTrends(_uiState.value.trendDays)
            }.onFailure { error ->
                _uiState.update {
                    it.copy(isSubmitting = false, errorMessage = error.message ?: "提交失败，请稍后再试。")
                }
            }
        }
    }

    fun saveReminder(reminder: ReminderConfig) {
        viewModelScope.launch {
            runCatching {
                val remoteReminder = moodRepository.updateReminder(reminder)
                preferenceRepository.updateReminder(remoteReminder)
            }.onSuccess {
                _uiState.update { it.copy(infoMessage = "提醒时间已更新。") }
            }.onFailure { error ->
                _uiState.update { it.copy(errorMessage = error.message ?: "提醒保存失败。") }
            }
        }
    }

    fun deleteHistoryEntry(entryId: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isDeletingEntry = true, errorMessage = null) }
            runCatching {
                moodRepository.deleteEntry(entryId)
            }.onSuccess {
                _uiState.update { it.copy(isDeletingEntry = false, infoMessage = "记录已删除。") }
                refreshHistoryForDate(_uiState.value.historyDateFilter.ifBlank { null })
                loadTrends(_uiState.value.trendDays)
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isDeletingEntry = false,
                        errorMessage = error.readableMessage("删除记录失败。"),
                    )
                }
            }
        }
    }

    fun updateAccountProfile() {
        val state = _uiState.value
        val displayName = state.accountDraft.displayName.trim()
        val currentPassword = state.accountDraft.currentPassword
        val newPassword = state.accountDraft.newPassword

        if (displayName.isBlank()) {
            _uiState.update { it.copy(errorMessage = "昵称不能为空。") }
            return
        }
        val wantsPasswordChange = currentPassword.isNotBlank() || newPassword.isNotBlank()
        if (wantsPasswordChange && (currentPassword.isBlank() || newPassword.isBlank())) {
            _uiState.update { it.copy(errorMessage = "修改密码时，请同时填写当前密码和新密码。") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingAccount = true, errorMessage = null) }
            runCatching {
                authRepository.updateProfile(
                    displayName = displayName,
                    currentPassword = currentPassword,
                    newPassword = newPassword,
                )
            }.onSuccess { user ->
                _uiState.update {
                    it.copy(
                        currentUser = user,
                        accountDraft = AccountDraft(displayName = user.displayName),
                        isUpdatingAccount = false,
                        infoMessage = if (wantsPasswordChange) "账号信息和密码已更新。" else "昵称已更新。",
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isUpdatingAccount = false,
                        errorMessage = error.readableMessage("账号信息更新失败。"),
                    )
                }
            }
        }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(errorMessage = null, infoMessage = null) }
    }

    fun refreshAll() {
        if (!_uiState.value.isAuthenticated) {
            _uiState.update { it.copy(isLoading = false) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                moodRepository.refreshEntries()
                val reminder = moodRepository.fetchReminder()
                preferenceRepository.updateReminder(reminder)
                val historyEntries = moodRepository.fetchEntries(
                    date = _uiState.value.historyDateFilter.ifBlank { null },
                    limit = 100,
                )
                _uiState.update { it.copy(historyEntries = historyEntries) }
                loadTrends(_uiState.value.trendDays)
            }.onFailure { error ->
                handleRepositoryFailure(error, "同步数据失败，请确认服务端已启动。")
            }
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    private fun refreshHistoryForDate(date: String?) {
        if (!_uiState.value.isAuthenticated) {
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            runCatching {
                val historyEntries = moodRepository.fetchEntries(date = date?.ifBlank { null }, limit = 100)
                _uiState.update { it.copy(historyEntries = historyEntries) }
            }.onFailure { error ->
                handleRepositoryFailure(error, "历史记录加载失败。")
            }
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    private fun observeLocalData() {
        viewModelScope.launch {
            moodRepository.entriesFlow.collect { entries ->
                _uiState.update { state ->
                    val nextHistoryEntries = if (state.historyEntries.isEmpty() && state.historyDateFilter.isBlank()) {
                        entries
                    } else {
                        state.historyEntries
                    }
                    state.copy(entries = entries, historyEntries = nextHistoryEntries)
                }
            }
        }
        viewModelScope.launch {
            preferenceRepository.preferencesFlow.collect { preferences ->
                onSessionTokenChanged(preferences.accessToken)
                _uiState.update { state ->
                    state.copy(
                        trendDays = preferences.trendDays,
                        reminderConfig = preferences.reminder,
                        accessToken = preferences.accessToken,
                        currentUser = preferences.currentUser,
                        accountDraft = state.accountDraft.copy(
                            displayName = preferences.currentUser?.displayName ?: state.accountDraft.displayName,
                        ),
                    )
                }
                if (preferences.accessToken.isNullOrBlank() || preferences.currentUser == null) {
                    hasRefreshedForSession = false
                    _uiState.update {
                        it.copy(
                            entries = emptyList(),
                            historyEntries = emptyList(),
                            trendSummary = null,
                            isLoading = false,
                        )
                    }
                } else if (!hasRefreshedForSession) {
                    hasRefreshedForSession = true
                    refreshAll()
                }
            }
        }
    }

    private suspend fun loadTrends(days: Int) {
        runCatching {
            moodRepository.loadTrendSummary(days)
        }.onSuccess { summary ->
            _uiState.update { it.copy(trendSummary = summary) }
        }.onFailure { error ->
            handleRepositoryFailure(error, "趋势加载失败。")
        }
    }

    private fun handleRepositoryFailure(error: Throwable, fallbackMessage: String) {
        if (error is HttpException && error.code() == 401) {
            expireSession(error.readableMessage("登录状态已失效，请重新登录。"))
            return
        }
        _uiState.update { it.copy(errorMessage = error.readableMessage(fallbackMessage)) }
    }

    private fun expireSession(message: String) {
        viewModelScope.launch {
            runCatching {
                authRepository.logout()
                moodRepository.clearLocalCache()
            }
            onSessionTokenChanged(null)
            hasRefreshedForSession = false
            _uiState.update {
                MoodNestUiState(
                    authMode = AuthMode.Login,
                    errorMessage = message,
                )
            }
        }
    }
}

private val apiErrorJson = Json { ignoreUnknownKeys = true }

private fun Throwable.readableMessage(fallback: String): String {
    if (this is HttpException) {
        extractHttpErrorDetail()?.let { return it }
    }
    return message?.takeIf { it.isNotBlank() } ?: fallback
}

private fun HttpException.extractHttpErrorDetail(): String? {
    val body = response()?.errorBody()?.string()?.takeIf { it.isNotBlank() } ?: return null
    val detail = runCatching {
        apiErrorJson.parseToJsonElement(body).jsonObject["detail"]
    }.getOrNull() ?: return null
    return detail.toReadableApiMessage()
}

private fun JsonElement?.toReadableApiMessage(): String? = when (this) {
    is JsonPrimitive -> contentOrNull
    is JsonObject -> this["msg"]?.jsonPrimitive?.contentOrNull
    is JsonArray -> firstNotNullOfOrNull { item -> item.toReadableApiMessage() }
    else -> null
}?.takeIf { it.isNotBlank() }

private fun AuthMode.failureMessage(): String {
    return if (this == AuthMode.Login) "登录失败，请稍后再试。" else "注册失败，请稍后再试。"
}

private fun AuthDraft.validationMessage(mode: AuthMode): String? {
    val trimmedEmail = email.trim()
    val trimmedDisplayName = displayName.trim()

    if (mode == AuthMode.Register && trimmedDisplayName.isBlank()) {
        return "请输入昵称。"
    }
    if (trimmedEmail.isBlank()) {
        return "请输入邮箱地址。"
    }
    if (!trimmedEmail.isValidEmail()) {
        return "请输入正确的邮箱地址。"
    }
    if (password.isBlank()) {
        return "请输入密码。"
    }
    if (password.length < 6) {
        return "密码至少需要 6 位。"
    }
    if (mode == AuthMode.Register && trimmedDisplayName.length > 100) {
        return "昵称最多不能超过 100 个字符。"
    }
    if (mode == AuthMode.Register) {
        if (confirmPassword.isBlank()) {
            return "请再次输入密码。"
        }
        if (password != confirmPassword) {
            return "两次输入的密码不一致。"
        }
    }
    return null
}

private fun String.isValidEmail(): Boolean {
    return android.util.Patterns.EMAIL_ADDRESS.matcher(this).matches()
}
