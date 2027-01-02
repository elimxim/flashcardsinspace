package com.github.elimxim.flashcardsinspace.flashcards.set

import com.github.elimxim.flashcardsinspace.shared.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.shared.exception.HttpNotFoundException
import com.github.elimxim.flashcardsinspace.user.User
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import java.util.*

@Repository
interface FlashcardSetRepository : JpaRepository<FlashcardSet, Long> {
    @EntityGraph(attributePaths = ["language", "user"])
    override fun findById(id: Long): Optional<FlashcardSet>

    @EntityGraph(attributePaths = ["language"])
    fun findAllByUserAndStatusIn(user: User, status: List<FlashcardSetStatus>): List<FlashcardSet>

    @Query("""
        SELECT fs.id AS id, COUNT(f) AS flashcardCount
        FROM FlashcardSet fs
        LEFT JOIN fs.flashcards f ON f.draft = FALSE
        WHERE fs.user = :user AND fs.status IN :status
        GROUP BY fs.id
    """)
    fun countFlashcardsByUserAndStatusIn(user: User, status: List<FlashcardSetStatus>): List<FlashcardCount>
}

fun FlashcardSetRepository.getSet(id: Long): FlashcardSet = findById(id).orElseThrow {
    HttpNotFoundException(ApiErrorCode.FSE404, "Flashcard set with id $id not found")
}
