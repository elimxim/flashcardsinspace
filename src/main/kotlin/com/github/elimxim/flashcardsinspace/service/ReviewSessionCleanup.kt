package com.github.elimxim.flashcardsinspace.service

import com.github.elimxim.flashcardsinspace.entity.repository.ReviewSessionRepository
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardSet
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardSetCleanup
import org.springframework.stereotype.Component

@Component
class ReviewSessionCleanup(
    private val reviewSessionRepository: ReviewSessionRepository,
) : FlashcardSetCleanup {

    override fun onArchive(flashcardSet: FlashcardSet) {
        // sessions stay with the set
    }

    override fun onDelete(flashcardSet: FlashcardSet) {
        reviewSessionRepository.deleteByFlashcardSet(flashcardSet)
    }
}
