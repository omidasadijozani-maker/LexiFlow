package com.omid.lexiflow.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface FlashcardDao {
    @Query("SELECT * FROM flashcards ORDER BY deck, term COLLATE NOCASE")
    fun observeAll(): Flow<List<Flashcard>>

    @Query("SELECT * FROM flashcards WHERE dueAt <= :now ORDER BY dueAt ASC LIMIT :limit")
    suspend fun dueCards(now: Long, limit: Int): List<Flashcard>

    @Insert
    suspend fun insert(card: Flashcard)

    @Update
    suspend fun update(card: Flashcard)

    @Delete
    suspend fun delete(card: Flashcard)

    @Query("SELECT COUNT(*) FROM flashcards")
    fun countAll(): Flow<Int>

    @Query("SELECT COUNT(*) FROM flashcards WHERE dueAt <= :now")
    fun countDue(now: Long): Flow<Int>
}
