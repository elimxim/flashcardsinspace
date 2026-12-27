package com.github.elimxim.flashcardsinspace.review

import java.time.ZonedDateTime

data class ReviewSessionDto(
    val id: Long,
    val type: String,
    val flashcardIds: List<Long>,
    val elapsedTime: Long,
    val startedAt: ZonedDateTime,
    val finishedAt: ZonedDateTime?,
    val lastUpdatedAt: ZonedDateTime?,
    val metadata: ReviewSessionMetadataDto?,
)

sealed interface ReviewSessionMetadataDto

data class QuizMetadataDto(
    val stages: Set<String>,
    val round: Int,
    val nextRoundFlashcardIds: Set<Long>,
    val currRoundFlashcardIds: Set<Long>,
    val overallCorrectCount: Int,
    val overallIncorrectCount: Int,
    val elapsedTotalTime: Long,
) : ReviewSessionMetadataDto

data class SelectedMetadataDto(
    val selectedFlashcardIds: Set<Long>,
) : ReviewSessionMetadataDto

fun ReviewSession.toDto() = ReviewSessionDto(
    id = id,
    type = type.name,
    flashcardIds = flashcardIds?.toList() ?: emptyList(),
    elapsedTime = elapsedTime,
    startedAt = startedAt,
    finishedAt = finishedAt,
    lastUpdatedAt = lastUpdatedAt,
    metadata = metadata?.toDto(),
)

fun ReviewSessionMetadata.toDto(): ReviewSessionMetadataDto = when (this) {
    is QuizMetadata -> QuizMetadataDto(
        stages = stages,
        round = round,
        nextRoundFlashcardIds = nextRoundFlashcardIds,
        currRoundFlashcardIds = currRoundFlashcardIds,
        overallCorrectCount = overallCorrectCount,
        overallIncorrectCount = overallIncorrectCount,
        elapsedTotalTime = elapsedTotalTime,
    )

    is SelectedMetadata -> SelectedMetadataDto(
        selectedFlashcardIds = selectedFlashcardIds,
    )
}
