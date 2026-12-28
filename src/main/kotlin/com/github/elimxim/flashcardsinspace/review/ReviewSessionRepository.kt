package com.github.elimxim.flashcardsinspace.review

import com.github.elimxim.flashcardsinspace.flashcards.set.FlashcardSet
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.Repository
import java.util.*

interface ReviewSessionRepository : Repository<ReviewSession, Long> {
    @Query("""
        SELECT parent
        FROM ReviewSession parent
        WHERE parent.flashcardSet.id = :flashcardSetId
          AND parent.type = ReviewSessionType.QUIZ
          AND parent.startedAt >= CURRENT_TIMESTAMP - :depthDays DAY
          AND NOT EXISTS (
              SELECT 1
              FROM ReviewSession child
              WHERE child.flashcardSet.id = :flashcardSetId
                AND child.type = ReviewSessionType.QUIZ
                AND child.startedAt > parent.startedAt
                AND child.parentSessionId = parent.id
          )
        ORDER BY parent.startedAt DESC
        LIMIT 1
    """)
    fun findLatestQuizSessionWithoutChildren(flashcardSetId: Long, depthDays: Int): Optional<ReviewSession>

    @EntityGraph(attributePaths = ["flashcardSet", "reviewDay"])
    fun findByIdAndFlashcardSetId(id: Long, flashcardSetId: Long): ReviewSession?

    fun save(session: ReviewSession): ReviewSession

    fun findFirstByParentSessionIdAndFinishedAtIsNullOrderByIdDesc(parentSessionId: Long): ReviewSession?

    fun deleteByFlashcardSet(flashcardSet: FlashcardSet)
}
