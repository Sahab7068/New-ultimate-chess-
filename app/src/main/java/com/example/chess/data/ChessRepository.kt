package com.example.chess.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.math.max

class ChessRepository(private val dao: ChessDao) {
    val profileFlow: Flow<PlayerProfileEntity> = dao.observeProfile().map { it ?: PlayerProfileEntity() }
    val matchesFlow: Flow<List<MatchHistoryEntity>> = dao.observeMatches()
    val lessonsFlow: Flow<List<LessonProgressEntity>> = dao.observeLessonProgress()
    val puzzlesFlow: Flow<List<PuzzleProgressEntity>> = dao.observePuzzleProgress()

    suspend fun ensureInitialProfile() {
        if (dao.getProfile() == null) {
            val suffix = (1000..9999).random()
            dao.upsertProfile(
                PlayerProfileEntity(
                    playerCode = "U3CW-$suffix",
                    lastActiveDayEpoch = currentDayEpoch()
                )
            )
        }
    }

    suspend fun updateProfileIdentity(name: String, avatarIndex: Int) {
        val current = dao.getProfile() ?: PlayerProfileEntity()
        dao.upsertProfile(
            current.copy(
                displayName = name.trim().ifEmpty { "Royal Champion" }.take(24),
                avatarIndex = avatarIndex.coerceIn(0, 7)
            )
        )
    }

    /** Returns true if a brand-new harder campaign level was unlocked by this match! */
    suspend fun recordMatchResult(
        whiteName: String,
        blackName: String,
        modeLabel: String,
        resultLabel: String,
        statusCode: String,
        totalMoves: Int,
        pgn: String,
        finalFen: String,
        playerWon: Boolean?,
        ratingDelta: Int,
        playedLevel: Int? = null,
        maxLevel: Int = 8
    ): Boolean {
        dao.insertMatch(
            MatchHistoryEntity(
                whiteName = whiteName,
                blackName = blackName,
                modeLabel = modeLabel,
                resultLabel = resultLabel,
                statusCode = statusCode,
                totalMoves = totalMoves,
                pgn = pgn,
                finalFen = finalFen
            )
        )

        val p = dao.getProfile() ?: PlayerProfileEntity()
        val today = currentDayEpoch()
        val newDailyStreak = when {
            p.lastActiveDayEpoch == today -> p.dailyStreak
            p.lastActiveDayEpoch == today - 1 -> p.dailyStreak + 1
            else -> 1
        }
        val newWinStreak = if (playerWon == true) p.currentWinStreak + 1 else 0
        val newRating = (p.rating + ratingDelta).coerceAtLeast(400)
        val badges = p.unlockedBadgeIdsCsv.split(',').filter { it.isNotBlank() }.toMutableSet()
        if (playerWon == true) badges.add("first_win")
        if (newWinStreak >= 3) badges.add("streak_3")

        var newCurrentLevel = p.currentCampaignLevel.coerceIn(1, maxLevel)
        var newHighestLevel = p.highestUnlockedLevel.coerceIn(1, maxLevel)
        var leveledUp = false
        if (playerWon == true && playedLevel != null && playedLevel >= newCurrentLevel && newCurrentLevel < maxLevel) {
            newCurrentLevel = (playedLevel + 1).coerceAtMost(maxLevel)
            newHighestLevel = max(newHighestLevel, newCurrentLevel)
            leveledUp = true
            if (newHighestLevel >= 5) badges.add("theme_explorer")
        }

        val xpGain = when (playerWon) {
            true -> if (leveledUp) 150 else 100
            null -> 45
            false -> 25
        }
        val starsGain = if (playerWon == true) (if (leveledUp) 3 else 2) else if (playerWon == null) 1 else 0
        val totalStars = p.stars + starsGain
        if (totalStars >= 15) badges.add("star_collector")

        dao.upsertProfile(
            p.copy(
                totalMatches = p.totalMatches + 1,
                wins = p.wins + if (playerWon == true) 1 else 0,
                losses = p.losses + if (playerWon == false) 1 else 0,
                draws = p.draws + if (playerWon == null) 1 else 0,
                rating = newRating,
                highestRating = max(p.highestRating, newRating),
                xpPoints = p.xpPoints + xpGain,
                stars = totalStars,
                currentWinStreak = newWinStreak,
                bestWinStreak = max(p.bestWinStreak, newWinStreak),
                dailyStreak = newDailyStreak,
                lastActiveDayEpoch = today,
                unlockedBadgeIdsCsv = badges.joinToString(","),
                currentCampaignLevel = newCurrentLevel,
                highestUnlockedLevel = newHighestLevel
            )
        )
        return leveledUp
    }

    suspend fun markLessonCompleted(lesson: ChessLesson) {
        val alreadyCompleted = dao.getLessonProgress(lesson.id)?.completed == true
        dao.upsertLessonProgress(LessonProgressEntity(lesson.id, true, lesson.rewardStars))
        if (alreadyCompleted) return
        val p = dao.getProfile() ?: PlayerProfileEntity()
        val totalStars = p.stars + lesson.rewardStars
        val badges = p.unlockedBadgeIdsCsv.split(',').filter { it.isNotBlank() }.toMutableSet()
        if (totalStars >= 15) badges.add("star_collector")
        dao.upsertProfile(
            p.copy(
                xpPoints = p.xpPoints + lesson.rewardXp,
                stars = totalStars,
                unlockedBadgeIdsCsv = badges.joinToString(",")
            )
        )
    }

    suspend fun markPuzzleSolved(puzzle: ChessPuzzle, attempts: Int) {
        val alreadySolved = dao.getPuzzleProgress(puzzle.id)?.solved == true
        dao.upsertPuzzleProgress(PuzzleProgressEntity(puzzle.id, true, attempts))
        if (alreadySolved) return
        val p = dao.getProfile() ?: PlayerProfileEntity()
        val totalStars = p.stars + puzzle.rewardStars
        val badges = p.unlockedBadgeIdsCsv.split(',').filter { it.isNotBlank() }.toMutableSet()
        if (totalStars >= 15) badges.add("star_collector")
        dao.upsertProfile(
            p.copy(
                xpPoints = p.xpPoints + puzzle.rewardXp,
                stars = totalStars,
                unlockedBadgeIdsCsv = badges.joinToString(",")
            )
        )
    }

    suspend fun addBonusReward(xp: Int, stars: Int) {
        val p = dao.getProfile() ?: PlayerProfileEntity()
        val totalStars = p.stars + stars
        val badges = p.unlockedBadgeIdsCsv.split(',').filter { it.isNotBlank() }.toMutableSet()
        if (totalStars >= 15) badges.add("star_collector")
        dao.upsertProfile(
            p.copy(
                xpPoints = p.xpPoints + xp,
                stars = totalStars,
                unlockedBadgeIdsCsv = badges.joinToString(",")
            )
        )
    }

    suspend fun claimDailyReward(): Boolean {
        val p = dao.getProfile() ?: PlayerProfileEntity()
        val today = currentDayEpoch()
        if (p.lastDailyRewardDayEpoch == today) return false
        dao.upsertProfile(
            p.copy(
                xpPoints = p.xpPoints + 80,
                stars = p.stars + 2,
                lastDailyRewardDayEpoch = today,
                lastActiveDayEpoch = today
            )
        )
        return true
    }

    suspend fun unlockTheme(theme: BoardThemeSpec): Boolean {
        val p = dao.getProfile() ?: PlayerProfileEntity()
        val unlocked = p.unlockedThemeIdsCsv.split(',').filter { it.isNotBlank() }.toMutableSet()
        if (theme.id in unlocked) return true
        if (p.stars < theme.unlockStars) return false
        unlocked.add(theme.id)
        val badges = p.unlockedBadgeIdsCsv.split(',').filter { it.isNotBlank() }.toMutableSet()
        badges.add("theme_explorer")
        dao.upsertProfile(
            p.copy(
                unlockedThemeIdsCsv = unlocked.joinToString(","),
                unlockedBadgeIdsCsv = badges.joinToString(",")
            )
        )
        return true
    }

    suspend fun syncBadgesFromCounts(completedLessonsCount: Int, solvedPuzzlesCount: Int) {
        val p = dao.getProfile() ?: PlayerProfileEntity()
        val badges = p.unlockedBadgeIdsCsv.split(',').filter { it.isNotBlank() }.toMutableSet()
        if (completedLessonsCount >= 5) badges.add("scholar")
        if (completedLessonsCount >= 12) badges.add("grand_pupil")
        if (solvedPuzzlesCount >= 5) badges.add("puzzle_starter")
        if (solvedPuzzlesCount >= 12) badges.add("tactician")
        if (badges.joinToString(",") != p.unlockedBadgeIdsCsv) {
            dao.upsertProfile(p.copy(unlockedBadgeIdsCsv = badges.joinToString(",")))
        }
    }

    suspend fun deleteMatch(id: Long) = dao.deleteMatch(id)

    fun currentDayEpoch(): Long = System.currentTimeMillis() / 86_400_000L
}
