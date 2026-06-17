package com.moodnest.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MoodEntryDao {
    @Query("SELECT * FROM cached_mood_entries ORDER BY createdAt DESC")
    fun observeEntries(): Flow<List<MoodEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<MoodEntryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: MoodEntryEntity)

    @Query("DELETE FROM cached_mood_entries WHERE id = :entryId")
    suspend fun deleteById(entryId: Int)

    @Query("DELETE FROM cached_mood_entries")
    suspend fun clear()
}
