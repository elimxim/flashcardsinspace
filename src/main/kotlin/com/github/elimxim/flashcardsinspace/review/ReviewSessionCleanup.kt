package com.github.elimxim.flashcardsinspace.review

import com.github.elimxim.flashcardsinspace.flashcards.set.FlashcardSet
import com.github.elimxim.flashcardsinspace.flashcards.set.FlashcardSetCleanup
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
