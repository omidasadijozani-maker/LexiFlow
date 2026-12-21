package com.omid.lexiflow.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "flashcards")
data class Flashcard(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val deck: String = "General",
    val term: String,
    val meaning: String = "",
    val definition: String = "",
    val example: String = "",
    val languageFrom: String = "English",
    val languageTo: String = "Persian",
    val tags: String = "",
    val box: Int = 1,
    val dueAt: Long = System.currentTimeMillis(),
    val intervalDays: Int = 0,
    val ease: Double = 2.5,
    val repetitions: Int = 0,
    val lapses: Int = 0
)
