package com.github.elimxim.flashcardsinspace.entity.repository

import com.github.elimxim.flashcardsinspace.entity.Flashcard
import com.github.elimxim.flashcardsinspace.entity.FlashcardSet
import com.github.elimxim.flashcardsinspace.entity.FlashcardStage
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import java.time.LocalDate
import java.util.*

@Repository
interface FlashcardRepository : JpaRepository<Flashcard, Long> {
    @EntityGraph(attributePaths = ["flashcardSet"])
    override fun findById(id: Long): Optional<Flashcard>

    fun findAllByFlashcardSetId(flashcardSetId: Long): List<Flashcard>

    fun findAllByFlashcardSetId(flashcardSetId: Long, pageable: Pageable): Page<Flashcard>

    fun countByFlashcardSet(flashcardSet: FlashcardSet): Int

    fun countByFlashcardSetIdAndStage(flashcardSetId: Long, stage: FlashcardStage): Int

    @Query("""
        SELECT f.id AS id, f.frontSide AS frontSide, f.creationDate AS creationDate
        FROM Flashcard f
        WHERE f.flashcardSet.id = :flashcardSetId AND f.stage = :stage
    """)
    fun findSortKeysByFlashcardSetIdAndStage(flashcardSetId: Long, stage: FlashcardStage): List<FlashcardSortKey>
}

interface FlashcardSortKey {
    val id: Long
    val frontSide: String?
    val creationDate: LocalDate
}
