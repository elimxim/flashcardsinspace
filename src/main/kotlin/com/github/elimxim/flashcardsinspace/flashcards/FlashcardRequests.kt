package com.github.elimxim.flashcardsinspace.flashcards

import com.github.elimxim.flashcardsinspace.shared.security.normalize
import com.github.elimxim.flashcardsinspace.shared.validation.IsoLocalDate
import com.github.elimxim.flashcardsinspace.shared.validation.NUMBER_PATTERN
import com.github.elimxim.flashcardsinspace.shared.validation.ValidEnum
import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class FlashcardId(
    @field:NotNull
    @field:Pattern(regexp = NUMBER_PATTERN)
    var id: String? = null,
)

class FlashcardCreationRequest(
    @field:Size(max = 512)
    var frontSide: String? = null,
    @field:Size(max = 512)
    var backSide: String? = null,
    @field:NotNull
    @field:NotBlank
    @field:ValidEnum(FlashcardStage::class)
    var stage: String? = null,
    @field:NotNull
    @field:NotBlank
    @field:IsoLocalDate
    var creationDate: String? = null,
    var draft: Boolean? = null,
)

data class ValidFlashcardCreationRequest(
    val frontSide: String? = null,
    val backSide: String? = null,
    val stage: FlashcardStage,
    val creationDate: LocalDate,
    val draft: Boolean = false,
)

fun FlashcardCreationRequest.toValid() = ValidFlashcardCreationRequest(
    frontSide = frontSide,
    backSide = backSide,
    stage = FlashcardStage.valueOf(stage!!),
    creationDate = LocalDate.parse(creationDate!!, DateTimeFormatter.ISO_LOCAL_DATE),
    draft = draft ?: false,
)

fun FlashcardCreationRequest.normalize() = FlashcardCreationRequest(
    frontSide = frontSide?.normalize(),
    backSide = backSide?.normalize(),
    stage = stage?.normalize(),
    creationDate = creationDate?.normalize(),
    draft = draft,
)

data class FlashcardCreationResponse(
    val flashcard: FlashcardDto,
)

class FlashcardBulkCreationRequest(
    @field:NotNull
    @field:Size(min = 1)
    var requests: List<@Valid FlashcardCreationRequest>? = null,
)

class ValidFlashcardBulkCreationRequest(
    val requests: List<ValidFlashcardCreationRequest>
)

fun FlashcardBulkCreationRequest.toValid() = ValidFlashcardBulkCreationRequest(
    requests = requests!!.map { it.toValid() },
)

fun FlashcardBulkCreationRequest.normalize() = FlashcardBulkCreationRequest(
    requests = requests?.map { it.normalize() },
)

data class FlashcardBulkCreationResponse(
    val flashcards: List<FlashcardDto>,
)

class FlashcardContentUpdateRequest(
    @field:Size(max = 512)
    var frontSide: String? = null,
    @field:Size(max = 512)
    var backSide: String? = null,
)

data class ValidFlashcardContentUpdateRequest(
    val frontSide: String? = null,
    val backSide: String? = null,
)

fun FlashcardContentUpdateRequest.toValid() = ValidFlashcardContentUpdateRequest(
    frontSide = frontSide,
    backSide = backSide,
)

fun FlashcardContentUpdateRequest.normalize() = FlashcardContentUpdateRequest(
    frontSide = frontSide?.normalize(),
    backSide = backSide?.normalize(),
)

class FlashcardContentBulkUpdateRequest(
    @field:NotNull
    @field:Size(min = 1)
    var items: List<@Valid Item>? = null,
) {
    class Item(
        @field:NotNull
        @field:Pattern(regexp = NUMBER_PATTERN)
        var id: String? = null,
        @field:NotNull
        @field:Valid
        var contentRequest: FlashcardContentUpdateRequest? = null,
    )
}

data class ValidFlashcardContentBulkUpdateRequest(
    val items: List<Item>,
) {
    data class Item(val id: Long, val contentRequest: ValidFlashcardContentUpdateRequest)
}

fun FlashcardContentBulkUpdateRequest.toValid() = ValidFlashcardContentBulkUpdateRequest(
    items = items!!.map {
        ValidFlashcardContentBulkUpdateRequest.Item(
            id = it.id!!.toLong(),
            contentRequest = it.contentRequest!!.toValid(),
        )
    },
)

fun FlashcardContentBulkUpdateRequest.normalize() = FlashcardContentBulkUpdateRequest(
    items = items?.map {
        FlashcardContentBulkUpdateRequest.Item(
            id = it.id?.normalize(),
            contentRequest = it.contentRequest?.normalize(),
        )
    },
)

data class FlashcardContentBulkUpdateResponse(
    val flashcards: List<FlashcardDto>,
)

class FlashcardReviewUpdateRequest(
    @field:NotNull
    @field:NotBlank
    @field:IsoLocalDate
    var reviewDate: String? = null,
    @field:NotNull
    @field:NotBlank
    @field:ValidEnum(FlashcardStage::class)
    var fromStage: String? = null,
    @field:NotNull
    @field:NotBlank
    @field:ValidEnum(FlashcardStage::class)
    var toStage: String? = null,
)

data class ValidFlashcardReviewUpdateRequest(
    val reviewDate: LocalDate,
    val fromStage: FlashcardStage,
    val toStage: FlashcardStage,
)

fun FlashcardReviewUpdateRequest.toValid() = ValidFlashcardReviewUpdateRequest(
    reviewDate = LocalDate.parse(reviewDate!!, DateTimeFormatter.ISO_LOCAL_DATE),
    fromStage = FlashcardStage.valueOf(fromStage!!),
    toStage = FlashcardStage.valueOf(toStage!!),
)

fun FlashcardReviewUpdateRequest.normalize() = FlashcardReviewUpdateRequest(
    reviewDate = reviewDate?.normalize(),
    fromStage = fromStage?.normalize(),
    toStage = toStage?.normalize(),
)

fun ValidFlashcardReviewUpdateRequest.toEntity() = ReviewInfo(
    stage = fromStage,
    reviewDate = reviewDate,
)

class FlashcardLaunchRequest(
    @field:NotNull
    @field:Size(min = 1)
    var ids: List<@Valid FlashcardId>? = null,
)

data class ValidFlashcardLaunchRequest(
    val ids: List<Long>,
)

fun FlashcardLaunchRequest.toValid() = ValidFlashcardLaunchRequest(
    ids = ids!!.map { it.id!!.toLong() }.distinct(),
)

fun FlashcardLaunchRequest.normalize() = FlashcardLaunchRequest(
    ids = ids?.map { FlashcardId(it.id?.normalize()) },
)

data class FlashcardLaunchResponse(
    // every requested flashcard as it is now
    val flashcards: List<FlashcardDto>,
    // the ones this launch actually moved
    val launchedIds: List<Long>,
    val initialized: Boolean,
)

class FlashcardMoveBackRequest(
    @field:NotNull
    @field:Size(min = 1)
    var ids: List<@Valid FlashcardId>? = null,
    @field:NotNull
    @field:NotBlank
    @field:IsoLocalDate
    var reviewDate: String? = null,
)

data class ValidFlashcardMoveBackRequest(
    val ids: List<Long>,
    val reviewDate: LocalDate,
)

fun FlashcardMoveBackRequest.toValid() = ValidFlashcardMoveBackRequest(
    ids = ids!!.map { it.id!!.toLong() }.distinct(),
    reviewDate = LocalDate.parse(reviewDate!!, DateTimeFormatter.ISO_LOCAL_DATE),
)

fun FlashcardMoveBackRequest.normalize() = FlashcardMoveBackRequest(
    ids = ids?.map { FlashcardId(it.id?.normalize()) },
    reviewDate = reviewDate?.normalize(),
)

data class FlashcardMoveBackResponse(
    val flashcards: List<FlashcardDto>,
)

class FlashcardBulkRemovalRequest(
    @field:NotNull
    @field:Size(min = 1)
    var ids: List<@Valid FlashcardId>? = null,
)

data class ValidFlashcardBulkRemovalRequest(
    val ids: List<Long>,
)

fun FlashcardBulkRemovalRequest.toValid() = ValidFlashcardBulkRemovalRequest(
    ids = ids!!.map { it.id!!.toLong() }.distinct(),
)

fun FlashcardBulkRemovalRequest.normalize() = FlashcardBulkRemovalRequest(
    ids = ids?.map { FlashcardId(it.id?.normalize()) },
)
