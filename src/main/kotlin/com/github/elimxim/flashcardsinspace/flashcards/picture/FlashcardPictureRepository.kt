package com.github.elimxim.flashcardsinspace.flashcards.picture

import com.github.elimxim.flashcardsinspace.flashcards.FlashcardSide
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.Repository
import org.springframework.data.repository.query.Param

interface FlashcardPictureRepository : Repository<FlashcardPicture, Long> {
    fun save(picture: FlashcardPicture): FlashcardPicture

    fun delete(picture: FlashcardPicture)

    fun findByIdAndFlashcardId(id: Long, flashcardId: Long): FlashcardPicture?

    fun findByFlashcardIdAndSide(flashcardId: Long, side: FlashcardSide): FlashcardPicture?

    @Query(
        """
        SELECT
            fp.id AS pictureId,
            fp.side AS side,
            fp.flashcard_id AS flashcardId,
            fp.width AS width,
            fp.height AS height
        FROM flashcard_picture fp
        INNER JOIN flashcard f ON fp.flashcard_id = f.id
        WHERE f.flashcard_set_id = :setId AND f.draft = FALSE
    """, nativeQuery = true
    )
    fun findAllMetadata(@Param("setId") setId: Long): List<FlashcardPictureMetadata>

    @Modifying
    @Query(
        """
        DELETE FROM flashcard_picture fp
        WHERE fp.flashcard_id IN (
            SELECT f.id FROM flashcard f WHERE f.flashcard_set_id = :setId
        )
    """, nativeQuery = true
    )
    fun deleteByFlashcardSetId(@Param("setId") setId: Long)

    @Modifying
    @Query(
        """
        DELETE FROM flashcard_picture fp
        WHERE fp.flashcard_id IN (:flashcardIds)
    """, nativeQuery = true
    )
    fun deleteByFlashcardIdIn(@Param("flashcardIds") flashcardIds: Collection<Long>)
}
