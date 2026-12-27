package com.github.elimxim.flashcardsinspace.flashcards.chrono

import com.github.elimxim.flashcardsinspace.flashcards.chrono.streak.DayStreak
import java.time.LocalDate

data class ChronodayDto(
    val id: Long,
    val chronodate: LocalDate,
    val seqNumber: Int?,
    val status: String,
    val stages: List<String>,
)

data class DayStreakDto(
    val streak: Int,
    val lastDate: LocalDate,
)

fun DayStreak.toDto() = DayStreakDto(
    streak = streak,
    lastDate = lastDay.chronodate,
)
