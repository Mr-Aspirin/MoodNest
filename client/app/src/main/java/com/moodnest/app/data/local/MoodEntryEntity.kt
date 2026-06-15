package com.moodnest.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cached_mood_entries")
data class MoodEntryEntity(
    @PrimaryKey val id: Int,
    val content: String,
    val moodScore: Int,
    val emotionTags: List<String>,
    val createdAt: String,
    val primaryEmotion: String,
    val intensity: String,
    val probableCauses: List<String>,
    val comfortMessage: String,
    val suggestions: List<String>,
    val summary: String,
)
