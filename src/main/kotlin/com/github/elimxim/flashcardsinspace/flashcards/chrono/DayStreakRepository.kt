package com.github.elimxim.flashcardsinspace.flashcards.chrono

import com.github.elimxim.flashcardsinspace.flashcards.FlashcardSet
import org.springframework.data.jpa.repository.JpaRepository

interface DayStreakRepository : JpaRepository<DayStreak, Long> {
    fun deleteByFlashcardSet(flashcardSet: FlashcardSet)
}
