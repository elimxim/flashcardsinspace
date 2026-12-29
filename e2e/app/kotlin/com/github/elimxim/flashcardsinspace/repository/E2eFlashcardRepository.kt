package com.github.elimxim.flashcardsinspace.repository

import com.github.elimxim.flashcardsinspace.flashcards.Flashcard
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardStage
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.Repository
import org.springframework.transaction.annotation.Transactional

interface E2eFlashcardRepository : Repository<Flashcard, Long> {
    @Transactional
    @Modifying
    @Query("""
        UPDATE Flashcard f
        SET f.creationDate = f.creationDate - :days DAY,
            f.lastReviewDate = f.lastReviewDate - :days DAY
        WHERE f.flashcardSet.id = :flashcardSetId
    """)
    fun moveToPast(flashcardSetId: Long, days: Int)

    @Transactional
    @Modifying
    @Query("UPDATE Flashcard f SET f.stage = :stage WHERE f.flashcardSet.id = :flashcardSetId AND f.id IN :ids")
    fun moveToStage(flashcardSetId: Long, ids: List<Long>, stage: FlashcardStage)
}
