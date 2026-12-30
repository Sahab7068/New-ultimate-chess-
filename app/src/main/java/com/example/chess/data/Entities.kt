package com.example.chess.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val displayName: String = "Royal Champion",
    val playerCode: String = "U3CW-1001",
    val avatarIndex: Int = 0,
    val totalMatches: Int = 0,
    val wins: Int = 0,
    val losses: Int = 0,
    val draws: Int = 0,
    val rating: Int = 1000,
    val highestRating: Int = 1000,
    val xpPoints: Int = 0,
    val stars: Int = 0,
    val currentWinStreak: Int = 0,
    val bestWinStreak: Int = 0,
    val dailyStreak: Int = 1,
    val lastActiveDayEpoch: Long = 0L,
    val unlockedThemeIdsCsv: String = "medieval_courtyard,classic_wooden,winter_kingdom",
    val unlockedBadgeIdsCsv: String = "first_steps",
    val lastDailyRewardDayEpoch: Long = 0L,
    // Progressive automatic campaign level (1 = Beginner ... 8 = Grandmaster)
    val currentCampaignLevel: Int = 1,
    val highestUnlockedLevel: Int = 1
)

@Entity(tableName = "match_history")
data class MatchHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val whiteName: String,
    val blackName: String,
    val modeLabel: String,
    val resultLabel: String,
    val statusCode: String,
    val totalMoves: Int,
    val pgn: String,
    val finalFen: String,
    val playedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "lesson_progress")
data class LessonProgressEntity(
    @PrimaryKey val lessonId: String,
    val completed: Boolean = false,
    val starsEarned: Int = 0,
    val completedAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "puzzle_progress")
data class PuzzleProgressEntity(
    @PrimaryKey val puzzleId: String,
    val solved: Boolean = false,
    val attempts: Int = 0,
    val solvedAtMs: Long = System.currentTimeMillis()
)
