package com.moodnest.app.data.repository

import com.moodnest.app.data.local.MoodEntryDao
import com.moodnest.app.data.local.MoodEntryEntity
import com.moodnest.app.data.remote.MoodEntryRequestDto
import com.moodnest.app.data.remote.MoodNestApi
import com.moodnest.app.data.remote.ReminderRequestDto
import com.moodnest.app.model.EmotionDistribution
import com.moodnest.app.model.MoodAnalysis
import com.moodnest.app.model.MoodEntry
import com.moodnest.app.model.ReminderConfig
import com.moodnest.app.model.TrendPoint
import com.moodnest.app.model.TrendSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class MoodRepository(
    private val api: MoodNestApi,
    private val dao: MoodEntryDao,
) {
    val entriesFlow: Flow<List<MoodEntry>> = dao.observeEntries().map { entities ->
        entities.map { entity ->
            MoodEntry(
                id = entity.id,
                content = entity.content,
                moodScore = entity.moodScore,
                emotionTags = entity.emotionTags,
                createdAt = entity.createdAt,
                analysis = MoodAnalysis(
                    primaryEmotion = entity.primaryEmotion,
                    intensity = entity.intensity,
                    probableCauses = entity.probableCauses,
                    comfortMessage = entity.comfortMessage,
                    suggestions = entity.suggestions,
                    summary = entity.summary,
                ),
            )
        }
    }

    suspend fun refreshEntries() {
        val remoteEntries = api.getEntries(limit = 100).items
        dao.clear()
        dao.upsertAll(remoteEntries.map { dto -> dto.toEntity() })
    }

    suspend fun clearLocalCache() {
        dao.clear()
    }

    suspend fun fetchEntries(date: String? = null, limit: Int = 100): List<MoodEntry> {
        return api.getEntries(date = date?.takeIf { it.isNotBlank() }, limit = limit).items.map { dto ->
            dto.toModel()
        }
    }

    suspend fun createEntry(content: String, moodScore: Int, tags: List<String>): MoodEntry {
        val created = api.createEntry(
            MoodEntryRequestDto(
                content = content,
                moodScore = moodScore,
                emotionTags = tags,
            ),
        )
        dao.upsert(created.toEntity())
        return created.toModel()
    }

    suspend fun deleteEntry(entryId: Int) {
        api.deleteEntry(entryId)
        dao.deleteById(entryId)
    }

    suspend fun loadTrendSummary(days: Int): TrendSummary {
        val trend = api.getTrends(days)
        return TrendSummary(
            dateRangeDays = trend.dateRangeDays,
            averageMoodScore = trend.averageMoodScore,
            moodChange = trend.moodChange,
            dominantEmotion = trend.dominantEmotion,
            scoreSeries = trend.scoreSeries.map { TrendPoint(it.date, it.averageMoodScore) },
            emotionDistribution = trend.emotionDistribution.map { EmotionDistribution(it.emotion, it.count) },
        )
    }

    suspend fun fetchReminder(): ReminderConfig {
        val reminder = api.getReminder()
        return ReminderConfig(
            hour = reminder.hour,
            minute = reminder.minute,
            enabled = reminder.enabled,
            label = reminder.label,
        )
    }

    suspend fun updateReminder(reminder: ReminderConfig): ReminderConfig {
        val updated = api.updateReminder(
            ReminderRequestDto(
                hour = reminder.hour,
                minute = reminder.minute,
                enabled = reminder.enabled,
                label = reminder.label,
            ),
        )
        return ReminderConfig(
            hour = updated.hour,
            minute = updated.minute,
            enabled = updated.enabled,
            label = updated.label,
        )
    }
}

private fun com.moodnest.app.data.remote.MoodEntryDto.toEntity(): MoodEntryEntity {
    return MoodEntryEntity(
        id = id,
        content = content,
        moodScore = moodScore,
        emotionTags = emotionTags,
        createdAt = createdAt,
        primaryEmotion = analysis.primaryEmotion,
        intensity = analysis.intensity,
        probableCauses = analysis.probableCauses,
        comfortMessage = analysis.comfortMessage,
        suggestions = analysis.suggestions,
        summary = analysis.summary,
    )
}

private fun com.moodnest.app.data.remote.MoodEntryDto.toModel(): MoodEntry {
    return MoodEntry(
        id = id,
        content = content,
        moodScore = moodScore,
        emotionTags = emotionTags,
        createdAt = createdAt,
        analysis = MoodAnalysis(
            primaryEmotion = analysis.primaryEmotion,
            intensity = analysis.intensity,
            probableCauses = analysis.probableCauses,
            comfortMessage = analysis.comfortMessage,
            suggestions = analysis.suggestions,
            summary = analysis.summary,
        ),
    )
}
