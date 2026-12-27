package com.github.elimxim.flashcardsinspace.flashcards.audio

import java.time.ZonedDateTime

data class FlashcardAudioDto(
    val id: Long,
    val side: String,
    val mimeType: String?,
    val audioSize: Long,
    val flashcardId: Long,
    val uploadedAt: ZonedDateTime?,
)

data class FlashcardAudioMetadataDto(
    val audioId: Long,
    val flashcardSide: String,
    val flashcardId: Long,
)

fun FlashcardAudio.toDto() = FlashcardAudioDto(
    id = id,
    side = side.name,
    mimeType = mimeType,
    audioSize = audioSize,
    flashcardId = flashcard.id,
    uploadedAt = uploadedAt,
)
