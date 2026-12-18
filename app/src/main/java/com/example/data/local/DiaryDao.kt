package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DiaryDao {
    @Query("SELECT * FROM diaries ORDER BY sortOrder ASC, createdAtMillis ASC")
    fun observeDiaries(): Flow<List<DiaryEntity>>

    @Query("SELECT * FROM diaries ORDER BY sortOrder ASC, createdAtMillis ASC")
    suspend fun getAllDiariesSync(): List<DiaryEntity>

    @Query("SELECT * FROM diaries WHERE id = :diaryId LIMIT 1")
    suspend fun getDiaryById(diaryId: String): DiaryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDiary(diary: DiaryEntity)

    @Query("DELETE FROM diaries WHERE id = :diaryId")
    suspend fun deleteDiaryById(diaryId: String)

    @Query("SELECT * FROM diary_entries WHERE diaryId = :diaryId ORDER BY dateKey ASC")
    fun observeEntriesForDiary(diaryId: String): Flow<List<DiaryEntryEntity>>

    @Query("SELECT * FROM diary_entries ORDER BY dateKey DESC")
    fun observeAllEntries(): Flow<List<DiaryEntryEntity>>

    @Query("SELECT * FROM diary_entries ORDER BY dateKey DESC")
    suspend fun getAllEntriesSync(): List<DiaryEntryEntity>

    @Query("SELECT * FROM diary_entries WHERE diaryId = :diaryId AND dateKey = :dateKey LIMIT 1")
    suspend fun getEntryByDate(diaryId: String, dateKey: String): DiaryEntryEntity?

    @Query("SELECT * FROM diary_entries WHERE id = :entryId LIMIT 1")
    suspend fun getEntryById(entryId: String): DiaryEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntry(entry: DiaryEntryEntity)

    @Query("DELETE FROM diary_entries WHERE id = :entryId")
    suspend fun deleteEntryById(entryId: String)

    @Query(
        "SELECT * FROM diary_entries WHERE dateKey LIKE :monthDaySuffix AND dateKey < :todayKey ORDER BY dateKey DESC"
    )
    fun observeThisDayInPastYears(
        monthDaySuffix: String,
        todayKey: String
    ): Flow<List<DiaryEntryEntity>>
}
