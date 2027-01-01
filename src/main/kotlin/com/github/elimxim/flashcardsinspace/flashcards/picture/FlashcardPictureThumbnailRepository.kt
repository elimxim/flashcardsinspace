package com.github.elimxim.flashcardsinspace.flashcards.picture

import com.github.elimxim.flashcardsinspace.flashcards.FlashcardSide
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.Repository
import org.springframework.data.repository.query.Param

interface FlashcardPictureThumbnailRepository : Repository<FlashcardPictureThumbnail, Long> {
    fun save(thumbnail: FlashcardPictureThumbnail): FlashcardPictureThumbnail

    fun findByFlashcardIdAndSide(flashcardId: Long, side: FlashcardSide): FlashcardPictureThumbnail?

    @Query(
        """
        SELECT t FROM FlashcardPictureThumbnail t
        WHERE t.flashcard.flashcardSet.id = :setId
          AND t.flashcard.id IN :flashcardIds
          AND t.side = :side
          AND t.flashcard.draft = FALSE
    """
    )
    fun findAllInSet(
        @Param("setId") setId: Long,
        @Param("flashcardIds") flashcardIds: Collection<Long>,
        @Param("side") side: FlashcardSide,
    ): List<FlashcardPictureThumbnail>

    @Modifying
    @Query(
        """
        DELETE FROM flashcard_picture_thumbnail t
        WHERE t.flashcard_id = :flashcardId AND t.side = :side
    """, nativeQuery = true
    )
    fun deleteByFlashcardIdAndSide(@Param("flashcardId") flashcardId: Long, @Param("side") side: String)

    @Modifying
    @Query(
        """
        DELETE FROM flashcard_picture_thumbnail t
        WHERE t.flashcard_id IN (
            SELECT f.id FROM flashcard f WHERE f.flashcard_set_id = :setId
        )
    """, nativeQuery = true
    )
    fun deleteByFlashcardSetId(@Param("setId") setId: Long)

    @Modifying
    @Query(
        """
        DELETE FROM flashcard_picture_thumbnail t
        WHERE t.flashcard_id IN (:flashcardIds)
    """, nativeQuery = true
    )
    fun deleteByFlashcardIdIn(@Param("flashcardIds") flashcardIds: Collection<Long>)
}
