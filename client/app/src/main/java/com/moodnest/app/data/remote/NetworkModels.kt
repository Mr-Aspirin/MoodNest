package com.moodnest.app.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class MoodEntryRequestDto(
    @SerialName("content") val content: String,
    @SerialName("mood_score") val moodScore: Int,
    @SerialName("emotion_tags") val emotionTags: List<String>,
)

@Serializable
data class MoodAnalysisDto(
    @SerialName("primary_emotion") val primaryEmotion: String,
    @SerialName("intensity") val intensity: String,
    @SerialName("probable_causes") val probableCauses: List<String>,
    @SerialName("comfort_message") val comfortMessage: String,
    @SerialName("suggestions") val suggestions: List<String>,
    @SerialName("summary") val summary: String,
)

@Serializable
data class MoodEntryDto(
    @SerialName("id") val id: Int,
    @SerialName("content") val content: String,
    @SerialName("mood_score") val moodScore: Int,
    @SerialName("emotion_tags") val emotionTags: List<String>,
    @SerialName("created_at") val createdAt: String,
    @SerialName("analysis") val analysis: MoodAnalysisDto,
)

@Serializable
data class MoodEntryListDto(
    @SerialName("items") val items: List<MoodEntryDto>,
)

@Serializable
data class TrendPointDto(
    @SerialName("date") val date: String,
    @SerialName("average_mood_score") val averageMoodScore: Float,
)

@Serializable
data class EmotionDistributionDto(
    @SerialName("emotion") val emotion: String,
    @SerialName("count") val count: Int,
)

@Serializable
data class TrendSummaryDto(
    @SerialName("date_range_days") val dateRangeDays: Int,
    @SerialName("average_mood_score") val averageMoodScore: Float,
    @SerialName("mood_change") val moodChange: Float,
    @SerialName("dominant_emotion") val dominantEmotion: String,
    @SerialName("score_series") val scoreSeries: List<TrendPointDto>,
    @SerialName("emotion_distribution") val emotionDistribution: List<EmotionDistributionDto>,
)

@Serializable
data class ReminderRequestDto(
    @SerialName("hour") val hour: Int,
    @SerialName("minute") val minute: Int,
    @SerialName("enabled") val enabled: Boolean,
    @SerialName("label") val label: String,
)

@Serializable
data class ReminderResponseDto(
    @SerialName("id") val id: Int,
    @SerialName("hour") val hour: Int,
    @SerialName("minute") val minute: Int,
    @SerialName("enabled") val enabled: Boolean,
    @SerialName("label") val label: String,
    @SerialName("updated_at") val updatedAt: String,
)

@Serializable
data class RegisterRequestDto(
    @SerialName("email") val email: String,
    @SerialName("password") val password: String,
    @SerialName("display_name") val displayName: String,
)

@Serializable
data class LoginRequestDto(
    @SerialName("email") val email: String,
    @SerialName("password") val password: String,
)

@Serializable
data class UpdateProfileRequestDto(
    @SerialName("display_name") val displayName: String,
    @SerialName("current_password") val currentPassword: String? = null,
    @SerialName("new_password") val newPassword: String? = null,
)

@Serializable
data class AuthUserDto(
    @SerialName("id") val id: Int,
    @SerialName("email") val email: String,
    @SerialName("display_name") val displayName: String,
    @SerialName("created_at") val createdAt: String,
)

@Serializable
data class AuthResponseDto(
    @SerialName("access_token") val accessToken: String,
    @SerialName("token_type") val tokenType: String,
    @SerialName("user") val user: AuthUserDto,
)
