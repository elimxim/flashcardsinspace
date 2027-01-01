package com.github.elimxim.flashcardsinspace.flashcards.audio

import com.github.elimxim.flashcardsinspace.flashcards.FlashcardSide
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.Repository
import org.springframework.data.repository.query.Param

interface FlashcardAudioRepository : Repository<FlashcardAudio, Long> {
    fun save(audio: FlashcardAudio): FlashcardAudio

    fun delete(audio: FlashcardAudio)

    fun findByIdAndFlashcardId(id: Long, flashcardId: Long): FlashcardAudio?

    fun findByFlashcardIdAndSide(flashcardId: Long, side: FlashcardSide): FlashcardAudio?

    @Query(
        """
        SELECT
            fa.id AS audioId,
            fa.side AS side,
            fa.flashcard_id AS flashcardId
        FROM flashcard_audio fa
        INNER JOIN flashcard f ON fa.flashcard_id = f.id
        WHERE f.flashcard_set_id = :setId AND f.draft = FALSE
    """, nativeQuery = true
    )
    fun findAllMetadata(@Param("setId") setId: Long): List<FlashcardAudioMetadata>

    @Modifying
    @Query(
        """
        DELETE FROM flashcard_audio fa
        WHERE fa.flashcard_id IN (
            SELECT f.id FROM flashcard f WHERE f.flashcard_set_id = :setId
        )
    """, nativeQuery = true
    )
    fun deleteByFlashcardSetId(@Param("setId") setId: Long)

    @Modifying
    @Query(
        """
        DELETE FROM flashcard_audio fa
        WHERE fa.flashcard_id IN (:flashcardIds)
    """, nativeQuery = true
    )
    fun deleteByFlashcardIdIn(@Param("flashcardIds") flashcardIds: Collection<Long>)
}
