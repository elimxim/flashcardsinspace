package com.github.elimxim.flashcardsinspace.flashcards

import java.time.LocalDate
import java.time.ZonedDateTime

data class FlashcardDto(
    val id: Long,
    val frontSide: String? = null,
    val backSide: String? = null,
    val stage: String,
    val timesReviewed: Int,
    val timesAttempted: Int,
    val reviewHistory: ReviewHistoryDto,
    val creationDate: LocalDate,
    val lastReviewDate: LocalDate?,
    val lastUpdatedAt: ZonedDateTime?,
)

data class ReviewHistoryDto(
    val history: List<ReviewInfoDto>
)

data class ReviewInfoDto(
    val stage: String,
    val reviewDate: LocalDate,
)

fun Flashcard.toDto() = FlashcardDto(
    id = id,
    frontSide = frontSide,
    backSide = backSide,
    stage = stage.name,
    timesReviewed = timesReviewed,
    timesAttempted = timesAttempted,
    reviewHistory = reviewHistory.toDto(),
    creationDate = creationDate,
    lastReviewDate = lastReviewDate,
    lastUpdatedAt = lastUpdatedAt,
)

fun ReviewHistory.toDto() = ReviewHistoryDto(
    history = history.map { it.toDto() }
)

fun ReviewInfo.toDto() = ReviewInfoDto(
    stage = stage.name,
    reviewDate = reviewDate,
)
