package com.github.elimxim.flashcardsinspace.flashcards.picture

import java.time.ZonedDateTime

data class FlashcardPictureDto(
    val id: Long,
    val side: String,
    val mimeType: String?,
    val pictureSize: Long,
    val width: Int,
    val height: Int,
    val flashcardId: Long,
    val uploadedAt: ZonedDateTime?,
)

data class FlashcardPictureMetadataDto(
    val pictureId: Long,
    val flashcardSide: String,
    val flashcardId: Long,
    val width: Int,
    val height: Int,
)

fun FlashcardPicture.toDto() = FlashcardPictureDto(
    id = id,
    side = side.name,
    mimeType = mimeType,
    pictureSize = pictureSize,
    width = width,
    height = height,
    flashcardId = flashcard.id,
    uploadedAt = uploadedAt,
)
