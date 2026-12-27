package com.github.elimxim.flashcardsinspace.review

import com.fasterxml.jackson.annotation.JsonSubTypes
import com.fasterxml.jackson.annotation.JsonTypeInfo
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardId
import com.github.elimxim.flashcardsinspace.shared.security.normalize
import com.github.elimxim.flashcardsinspace.shared.validation.NUMBER_PATTERN
import com.github.elimxim.flashcardsinspace.shared.validation.ValidEnum
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Pattern
import jakarta.validation.Valid

data class ReviewSessionCreateRequest(
    @field:NotNull
    @field:NotBlank
    @field:ValidEnum(ReviewSessionType::class)
    var type: String? = null,
    @field:NotNull
    @field:NotBlank
    @field:Pattern(regexp = NUMBER_PATTERN)
    var chronodayId: String? = null,
    @field:Valid
    var metadata: ReviewSessionMetadataRequest? = null,
)

data class ValidReviewSessionCreateRequest(
    val type: ReviewSessionType,
    val chronodayId: Long,
    val metadata: ValidReviewSessionMetadata?,
)

data class ReviewSessionUpdateRequest(
    @field:NotNull
    @field:NotBlank
    @field:Pattern(regexp = NUMBER_PATTERN)
    var elapsedTime: String? = null,
    var flashcardIds: List<@Valid FlashcardId>? = null,
    @field:Pattern(regexp = "^(true|false)$")
    var finished: String? = null,
    @field:Valid
    var metadata: ReviewSessionMetadataRequest? = null,
)

data class ValidReviewSessionUpdateRequest(
    val elapsedTime: Long,
    val flashcardIds: Set<Long>,
    val finished: Boolean,
    val metadata: ValidReviewSessionMetadata?,
)

@JsonTypeInfo(
    use = JsonTypeInfo.Id.NAME,
    include = JsonTypeInfo.As.PROPERTY,
    property = "type",
)
@JsonSubTypes(
    JsonSubTypes.Type(value = QuizMetadataRequest::class, name = "QUIZ"),
    JsonSubTypes.Type(value = SelectedMetadataRequest::class, name = "SELECTED"),
)
sealed interface ReviewSessionMetadataRequest

class QuizMetadataRequest(
    var stages: List<String>? = null,
    var currRoundFlashcardIds: List<@Pattern(regexp = NUMBER_PATTERN) String>? = null,
    var nextRoundFlashcardIds: List<@Pattern(regexp = NUMBER_PATTERN) String>? = null,
    @field:Pattern(regexp = "^\\d{1,9}$")
    var overallCorrectCount: String? = null,
    @field:Pattern(regexp = "^\\d{1,9}$")
    var overallIncorrectCount: String? = null,
    @field:Pattern(regexp = NUMBER_PATTERN)
    var elapsedTotalTime: String? = null,
) : ReviewSessionMetadataRequest

class SelectedMetadataRequest(
    var selectedFlashcardIds: List<@Pattern(regexp = NUMBER_PATTERN) String>? = null,
) : ReviewSessionMetadataRequest

sealed interface ValidReviewSessionMetadata

data class ValidQuizMetadata(
    val stages: Set<String> = emptySet(),
    val currRoundFlashcardIds: Set<Long> = emptySet(),
    val nextRoundFlashcardIds: Set<Long> = emptySet(),
    val overallCorrectCount: Int? = null,
    val overallIncorrectCount: Int? = null,
    val elapsedTotalTime: Long? = null,
) : ValidReviewSessionMetadata

data class ValidSelectedMetadata(
    val selectedFlashcardIds: Set<Long> = emptySet(),
) : ValidReviewSessionMetadata

fun ReviewSessionCreateRequest.toValid() = ValidReviewSessionCreateRequest(
    type = ReviewSessionType.valueOf(type!!),
    chronodayId = chronodayId!!.toLong(),
    metadata = metadata?.toValid(),
)

fun ReviewSessionUpdateRequest.toValid() = ValidReviewSessionUpdateRequest(
    elapsedTime = elapsedTime!!.toLong(),
    flashcardIds = flashcardIds?.map { it.id!!.toLong() }?.toSet() ?: emptySet(),
    finished = finished?.toBoolean() ?: false,
    metadata = metadata?.toValid(),
)

fun ReviewSessionMetadataRequest.toValid(): ValidReviewSessionMetadata = when (this) {
    is QuizMetadataRequest -> ValidQuizMetadata(
        stages = stages.orEmpty().toSet(),
        currRoundFlashcardIds = currRoundFlashcardIds.toIds(),
        nextRoundFlashcardIds = nextRoundFlashcardIds.toIds(),
        overallCorrectCount = overallCorrectCount?.toInt(),
        overallIncorrectCount = overallIncorrectCount?.toInt(),
        elapsedTotalTime = elapsedTotalTime?.toLong(),
    )

    is SelectedMetadataRequest -> ValidSelectedMetadata(
        selectedFlashcardIds = selectedFlashcardIds.toIds(),
    )
}

private fun List<String>?.toIds(): Set<Long> = orEmpty().map { it.toLong() }.toSet()

fun ReviewSessionCreateRequest.normalize() = ReviewSessionCreateRequest(
    type = type?.normalize(),
    chronodayId = chronodayId?.normalize(),
    metadata = metadata?.normalize(),
)

fun ReviewSessionUpdateRequest.normalize() = ReviewSessionUpdateRequest(
    elapsedTime = elapsedTime?.normalize(),
    flashcardIds = flashcardIds?.map { FlashcardId(it.id?.normalize()) },
    finished = finished?.normalize(),
    metadata = metadata?.normalize(),
)

fun ReviewSessionMetadataRequest.normalize(): ReviewSessionMetadataRequest = when (this) {
    is QuizMetadataRequest -> QuizMetadataRequest(
        stages = stages?.map { it.normalize() },
        currRoundFlashcardIds = currRoundFlashcardIds?.map { it.normalize() },
        nextRoundFlashcardIds = nextRoundFlashcardIds?.map { it.normalize() },
        overallCorrectCount = overallCorrectCount?.normalize(),
        overallIncorrectCount = overallIncorrectCount?.normalize(),
        elapsedTotalTime = elapsedTotalTime?.normalize(),
    )

    is SelectedMetadataRequest -> SelectedMetadataRequest(
        selectedFlashcardIds = selectedFlashcardIds?.map { it.normalize() },
    )
}
