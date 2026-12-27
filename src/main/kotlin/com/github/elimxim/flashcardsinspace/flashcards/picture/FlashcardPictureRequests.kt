package com.github.elimxim.flashcardsinspace.flashcards.picture

import com.github.elimxim.flashcardsinspace.flashcards.FlashcardId
import com.github.elimxim.flashcardsinspace.shared.security.normalize
import jakarta.validation.Valid
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size

class FlashcardPictureThumbnailsRequest(
    @field:NotNull
    @field:Size(min = 1, max = MAX_THUMBNAILS_PER_REQUEST)
    var ids: List<@Valid FlashcardId>? = null,
)

const val MAX_THUMBNAILS_PER_REQUEST = 100

data class ValidFlashcardPictureThumbnailsRequest(
    val ids: List<Long>,
)

fun FlashcardPictureThumbnailsRequest.toValid() = ValidFlashcardPictureThumbnailsRequest(
    ids = ids!!.map { it.id!!.toLong() }.distinct(),
)

fun FlashcardPictureThumbnailsRequest.normalize() = FlashcardPictureThumbnailsRequest(
    ids = ids?.map { FlashcardId(it.id?.normalize()) },
)
