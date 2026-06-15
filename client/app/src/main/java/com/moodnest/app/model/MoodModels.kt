package com.moodnest.app.model

data class MoodAnalysis(
    val primaryEmotion: String,
    val intensity: String,
    val probableCauses: List<String>,
    val comfortMessage: String,
    val suggestions: List<String>,
    val summary: String,
)

data class MoodEntry(
    val id: Int,
    val content: String,
    val moodScore: Int,
    val emotionTags: List<String>,
    val createdAt: String,
    val analysis: MoodAnalysis,
)

data class TrendPoint(
    val date: String,
    val averageMoodScore: Float,
)

data class EmotionDistribution(
    val emotion: String,
    val count: Int,
)

data class TrendSummary(
    val dateRangeDays: Int,
    val averageMoodScore: Float,
    val moodChange: Float,
    val dominantEmotion: String,
    val scoreSeries: List<TrendPoint>,
    val emotionDistribution: List<EmotionDistribution>,
)

data class ReminderConfig(
    val hour: Int,
    val minute: Int,
    val enabled: Boolean,
    val label: String,
)

data class AuthUser(
    val id: Int,
    val email: String,
    val displayName: String,
    val createdAt: String,
)

data class AuthSession(
    val accessToken: String,
    val user: AuthUser,
)

data class UserPreferences(
    val trendDays: Int = 7,
    val accessToken: String? = null,
    val currentUser: AuthUser? = null,
    val reminder: ReminderConfig = ReminderConfig(
        hour = 21,
        minute = 0,
        enabled = true,
        label = "记录今天的心情",
    ),
)
