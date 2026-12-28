package com.github.elimxim.flashcardsinspace.flashcards.chrono

import org.springframework.data.repository.Repository

interface ChronodayRepository : Repository<Chronoday, Long> {
    fun findByIdAndFlashcardSetId(id: Long, flashcardSetId: Long): Chronoday?
}
