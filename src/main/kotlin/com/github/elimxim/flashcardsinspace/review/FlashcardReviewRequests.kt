package com.github.elimxim.flashcardsinspace.review

import com.fasterxml.jackson.annotation.JsonUnwrapped
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardDto
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardReviewUpdateRequest
import com.github.elimxim.flashcardsinspace.flashcards.ValidFlashcardReviewUpdateRequest
import com.github.elimxim.flashcardsinspace.flashcards.normalize
import com.github.elimxim.flashcardsinspace.flashcards.toValid
import com.github.elimxim.flashcardsinspace.shared.security.normalize
import com.github.elimxim.flashcardsinspace.shared.validation.NUMBER_PATTERN
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size
import jakarta.validation.Valid

class FlashcardSessionUpdateRequest(
    @field:NotNull
    @field:Valid
    var reviewRequest: FlashcardReviewUpdateRequest? = null,
    @field:NotNull
    @field:Valid
    var sessionRequest: ReviewSessionUpdateRequest? = null,
)

data class ValidFlashcardSessionUpdateRequest(
    val reviewRequest: ValidFlashcardReviewUpdateRequest,
    val sessionRequest: ValidReviewSessionUpdateRequest,
)

data class FlashcardSessionUpdateResponse(
    @field:JsonUnwrapped
    val flashcard: FlashcardDto,
    val session: ReviewSessionDto,
)

class FlashcardSessionBulkUpdateRequest(
    @field:NotNull
    @field:Size(min = 1)
    var items: List<@Valid Item>? = null,
    @field:NotNull
    @field:Valid
    var sessionRequest: ReviewSessionUpdateRequest? = null,
) {
    class Item(
        @field:NotNull
        @field:Pattern(regexp = NUMBER_PATTERN)
        var id: String? = null,
        @field:NotNull
        @field:Valid
        var reviewRequest: FlashcardReviewUpdateRequest? = null,
    )
}

data class ValidFlashcardSessionBulkUpdateRequest(
    val items: List<Item>,
    val sessionRequest: ValidReviewSessionUpdateRequest,
) {
    data class Item(val id: Long, val reviewRequest: ValidFlashcardReviewUpdateRequest)
}

data class FlashcardSessionBulkUpdateResponse(
    val flashcards: List<FlashcardDto>,
    val session: ReviewSessionDto,
)

fun FlashcardSessionUpdateRequest.toValid() = ValidFlashcardSessionUpdateRequest(
    reviewRequest = reviewRequest!!.toValid(),
    sessionRequest = sessionRequest!!.toValid(),
)

fun FlashcardSessionBulkUpdateRequest.toValid() = ValidFlashcardSessionBulkUpdateRequest(
    items = items!!.map {
        ValidFlashcardSessionBulkUpdateRequest.Item(
            id = it.id!!.toLong(),
            reviewRequest = it.reviewRequest!!.toValid(),
        )
    },
    sessionRequest = sessionRequest!!.toValid(),
)

fun FlashcardSessionUpdateRequest.normalize() = FlashcardSessionUpdateRequest(
    reviewRequest = reviewRequest?.normalize(),
    sessionRequest = sessionRequest?.normalize(),
)

fun FlashcardSessionBulkUpdateRequest.normalize() = FlashcardSessionBulkUpdateRequest(
    items = items?.map {
        FlashcardSessionBulkUpdateRequest.Item(
            id = it.id?.normalize(),
            reviewRequest = it.reviewRequest?.normalize(),
        )
    },
    sessionRequest = sessionRequest?.normalize(),
)
