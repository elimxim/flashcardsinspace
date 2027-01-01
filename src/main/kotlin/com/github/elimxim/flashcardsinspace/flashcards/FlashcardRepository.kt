package com.github.elimxim.flashcardsinspace.flashcards

import com.github.elimxim.flashcardsinspace.flashcards.set.FlashcardSet
import com.github.elimxim.flashcardsinspace.flashcards.set.verifyNotArchived
import com.github.elimxim.flashcardsinspace.shared.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.shared.exception.HttpNotFoundException
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.Repository
import java.time.LocalDate

interface FlashcardRepository : Repository<Flashcard, Long> {
    /** Finds drafts too, so use [getInSet] */
    @EntityGraph(attributePaths = ["flashcardSet"])
    fun findByIdAndFlashcardSetId(id: Long, flashcardSetId: Long): Flashcard?

    fun findAllByIdInAndFlashcardSetIdAndDraftFalse(ids: Collection<Long>, flashcardSetId: Long): List<Flashcard>

    @Query("SELECT f.id FROM Flashcard f WHERE f.id IN :ids AND f.flashcardSet.id <> :flashcardSetId")
    fun findIdsInOtherSets(ids: Collection<Long>, flashcardSetId: Long): List<Long>

    fun save(flashcard: Flashcard): Flashcard

    fun saveAll(flashcards: Iterable<Flashcard>): List<Flashcard>

    fun deleteAll(flashcards: Iterable<Flashcard>)

    fun findAllByFlashcardSetIdAndDraftFalse(flashcardSetId: Long, pageable: Pageable): Page<Flashcard>

    fun countByFlashcardSetAndDraftFalse(flashcardSet: FlashcardSet): Int

    fun countByFlashcardSetIdAndStageAndDraftFalse(flashcardSetId: Long, stage: FlashcardStage): Int

    @Query("""
        SELECT f.id AS id, f.frontSide AS frontSide, f.creationDate AS creationDate
        FROM Flashcard f
        WHERE f.flashcardSet.id = :flashcardSetId AND f.stage = :stage AND f.draft = FALSE
    """)
    fun findSortKeysByFlashcardSetIdAndStage(flashcardSetId: Long, stage: FlashcardStage): List<FlashcardSortKey>
}

fun FlashcardRepository.getInSet(setId: Long, id: Long, draftAllowed: Boolean = false): Flashcard {
    val flashcard = findByIdAndFlashcardSetId(id, setId)?.takeIf { draftAllowed || !it.draft }
        ?: throw HttpNotFoundException(ApiErrorCode.FLA404, "Flashcard $id of flashcard set $setId not found")
    flashcard.flashcardSet.verifyNotArchived()
    return flashcard
}

fun FlashcardRepository.getAllInSet(setId: Long, ids: List<Long>): List<Flashcard> {
    val flashcards = findAllByIdInAndFlashcardSetIdAndDraftFalse(ids, setId)
    val missingIds = ids - flashcards.map { it.id }.toSet()
    if (missingIds.isNotEmpty()) {
        throw HttpNotFoundException(ApiErrorCode.FLA404, "Flashcards $missingIds of flashcard set $setId not found")
    }
    return flashcards
}

interface FlashcardSortKey {
    val id: Long
    val frontSide: String?
    val creationDate: LocalDate
}
