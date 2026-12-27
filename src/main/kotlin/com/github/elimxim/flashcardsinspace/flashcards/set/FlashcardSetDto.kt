package com.github.elimxim.flashcardsinspace.flashcards.set

import java.time.ZonedDateTime

data class FlashcardSetDto(
    val id: Long,
    val name: String,
    val status: String,
    val languageId: Long,
    val createdAt: ZonedDateTime,
    val startedAt: ZonedDateTime?,
    val lastUpdatedAt: ZonedDateTime?,
)

data class FlashcardSetExtraDto(
    val id: Long,
    val flashcardsNumber: Int,
)

fun FlashcardSet.toDto() = FlashcardSetDto(
    id = id,
    name = name,
    status = status.name,
    languageId = language.id,
    createdAt = createdAt,
    startedAt = startedAt,
    lastUpdatedAt = lastUpdatedAt,
)
