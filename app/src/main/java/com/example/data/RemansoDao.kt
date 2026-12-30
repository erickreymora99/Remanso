package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RemansoDao {
    // Daily entries
    @Query("SELECT * FROM daily_entries ORDER BY dateKey DESC")
    fun observeDailyEntries(): Flow<List<DailyEntry>>

    @Query("SELECT * FROM daily_entries WHERE dateKey = :dateKey LIMIT 1")
    fun observeEntryByDate(dateKey: String): Flow<DailyEntry?>

    @Query("SELECT * FROM daily_entries WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getEntryByDate(dateKey: String): DailyEntry?

    @Query("SELECT * FROM daily_entries ORDER BY dateKey DESC")
    suspend fun getAllEntriesOnce(): List<DailyEntry>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntry(entry: DailyEntry)

    @Query("DELETE FROM daily_entries")
    suspend fun clearDailyEntries()

    // Chat messages
    @Query("SELECT * FROM chat_messages ORDER BY createdAt ASC, id ASC")
    fun observeMessages(): Flow<List<ChatMessage>>

    @Query("SELECT * FROM chat_messages ORDER BY createdAt ASC, id ASC")
    suspend fun getAllMessagesOnce(): List<ChatMessage>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessage): Long

    @Query("UPDATE chat_messages SET text = :text, savedOffline = :savedOffline, showCalmLink = :showCalmLink, inlineCardType = :inlineCardType WHERE id = :id")
    suspend fun updateMessage(id: Long, text: String, savedOffline: Boolean, showCalmLink: Boolean, inlineCardType: String = "")

    @Query("DELETE FROM chat_messages")
    suspend fun clearMessages()

    // Thought records
    @Query("SELECT * FROM thought_records ORDER BY createdAt DESC")
    fun observeThoughts(): Flow<List<ThoughtRecord>>

    @Query("SELECT * FROM thought_records ORDER BY createdAt DESC")
    suspend fun getAllThoughtsOnce(): List<ThoughtRecord>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertThought(record: ThoughtRecord)

    @Query("DELETE FROM thought_records WHERE id = :id")
    suspend fun deleteThoughtById(id: Long)

    @Query("DELETE FROM thought_records")
    suspend fun clearThoughts()

    // Micro goals
    @Query("SELECT * FROM micro_goals ORDER BY isDone ASC, createdAt ASC")
    fun observeGoals(): Flow<List<MicroGoal>>

    @Query("SELECT * FROM micro_goals ORDER BY isDone ASC, createdAt ASC")
    suspend fun getAllGoalsOnce(): List<MicroGoal>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGoal(goal: MicroGoal): Long

    @Update
    suspend fun updateGoal(goal: MicroGoal)

    @Query("DELETE FROM micro_goals WHERE id = :id")
    suspend fun deleteGoalById(id: Long)

    @Query("DELETE FROM micro_goals")
    suspend fun clearGoals()

    // Screenings (PHQ-9 / GAD-7)
    @Query("SELECT * FROM screening_results ORDER BY createdAt DESC")
    fun observeScreenings(): Flow<List<ScreeningResult>>

    @Query("SELECT * FROM screening_results ORDER BY createdAt DESC")
    suspend fun getAllScreeningsOnce(): List<ScreeningResult>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScreening(result: ScreeningResult)

    @Query("DELETE FROM screening_results")
    suspend fun clearScreenings()

    // Personal Music List (YouTube Music links & favorites)
    @Query("SELECT * FROM saved_music ORDER BY createdAt DESC")
    fun observeMusic(): Flow<List<SavedMusicItem>>

    @Query("SELECT * FROM saved_music ORDER BY createdAt DESC")
    suspend fun getAllMusicOnce(): List<SavedMusicItem>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMusic(item: SavedMusicItem): Long

    @Query("DELETE FROM saved_music WHERE id = :id")
    suspend fun deleteMusicById(id: Long)

    @Query("DELETE FROM saved_music")
    suspend fun clearMusic()

    // Reading Shelf (books to read / reading / read)
    @Query("SELECT * FROM book_items ORDER BY CASE status WHEN 'leyendo' THEN 0 WHEN 'por_leer' THEN 1 ELSE 2 END, createdAt DESC")
    fun observeBooks(): Flow<List<BookItem>>

    @Query("SELECT * FROM book_items ORDER BY createdAt DESC")
    suspend fun getAllBooksOnce(): List<BookItem>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBook(item: BookItem): Long

    @Update
    suspend fun updateBook(item: BookItem)

    @Query("DELETE FROM book_items WHERE id = :id")
    suspend fun deleteBookById(id: Long)

    @Query("DELETE FROM book_items")
    suspend fun clearBooks()
}
