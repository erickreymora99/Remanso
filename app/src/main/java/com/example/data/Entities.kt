package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "daily_entries")
data class DailyEntry(
    @PrimaryKey val dateKey: String, // yyyy-MM-dd
    val mood: Int = 5, // Internal numeric scale mapped gently from quadrant when tapped
    val sleepHours: Float = 7.0f,
    val didToday: String = "",
    val trigger: String = "",
    val whatHelped: String = "",
    val dominoSleep: Boolean = false,
    val dominoAction: Boolean = false,
    val dominoThought: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
    // v3 clinical/circadian additions
    val moodQuadrant: String = "", // "inquieto" | "energia" | "pesado" | "sereno"
    val wakeTime: String = "",     // e.g. "07:30"
    val sunlightDone: Boolean = false,
    val melatoninNote: String = "" // optional dose & time to review with a doctor
)

@Entity(tableName = "chat_messages")
data class ChatMessage(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String, // "user" | "model"
    val text: String,
    val mode: String = "escuchar",
    val savedOffline: Boolean = false,
    val showCalmLink: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    // v3 AI-orchestrated inline micro-tool card
    val inlineCardType: String = "" // "" | "BREATHING" | "CIRCADIAN" | "REFRAME" | "MICRO_STEP" | "SUPPORT" | "MUSIC" | "SCREENING"
)

@Entity(tableName = "thought_records")
data class ThoughtRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val thought: String,
    val evidenceFor: String,
    val evidenceAgainst: String,
    val balancedThought: String,
    val patternTag: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "micro_goals")
data class MicroGoal(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val smallerStep: String,
    val category: String = "accion",
    val isDone: Boolean = false,
    val isShownOnWidget: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "screening_results")
data class ScreeningResult(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String, // "PHQ9" | "GAD7"
    val score: Int,
    val answersCsv: String,
    val selfHarmPositive: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_music")
data class SavedMusicItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val artist: String,
    val moodTag: String = "Calma",
    val note: String = "",
    val youtubeUrl: String = "",
    val isSuggested: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "book_items")
data class BookItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val author: String,
    val reason: String = "",
    val status: String = "por_leer",
    val personalNote: String = "",
    val isPublicDomain: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
