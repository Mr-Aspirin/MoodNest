package com.moodnest.app.ui.state

import com.moodnest.app.model.AuthUser
import com.moodnest.app.model.MoodEntry
import com.moodnest.app.model.ReminderConfig
import com.moodnest.app.model.TrendSummary

enum class MoodNestTab(val title: String) {
    Journal("记录"),
    History("历史"),
    Trends("趋势"),
    Settings("设置"),
}

enum class AuthMode(val title: String) {
    Login("登录"),
    Register("注册"),
}

data class EntryDraft(
    val content: String = "",
    val moodScore: Int = 6,
    val selectedTags: List<String> = emptyList(),
)

data class AuthDraft(
    val displayName: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
)

data class AccountDraft(
    val displayName: String = "",
    val currentPassword: String = "",
    val newPassword: String = "",
)

data class MoodNestUiState(
    val currentUser: AuthUser? = null,
    val accessToken: String? = null,
    val authMode: AuthMode = AuthMode.Login,
    val authDraft: AuthDraft = AuthDraft(),
    val accountDraft: AccountDraft = AccountDraft(),
    val selectedTab: MoodNestTab = MoodNestTab.Journal,
    val draft: EntryDraft = EntryDraft(),
    val entries: List<MoodEntry> = emptyList(),
    val historyEntries: List<MoodEntry> = emptyList(),
    val historyDateFilter: String = "",
    val trendSummary: TrendSummary? = null,
    val reminderConfig: ReminderConfig = ReminderConfig(21, 0, true, "记录今天的心情"),
    val trendDays: Int = 7,
    val isAuthenticating: Boolean = false,
    val isLoading: Boolean = false,
    val isSubmitting: Boolean = false,
    val isDeletingEntry: Boolean = false,
    val isUpdatingAccount: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
) {
    val isAuthenticated: Boolean
        get() = !accessToken.isNullOrBlank() && currentUser != null
}
