package com.github.elimxim.flashcardsinspace.entity

import jakarta.persistence.Column
import jakarta.persistence.DiscriminatorValue
import jakarta.persistence.Entity
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.ZonedDateTime

@Entity
@DiscriminatorValue("FLASHCARDS_LAUNCH")
open class FlashcardsLaunchUserTask(
    name: String,
    schedule: UserTaskSchedule,
    maxAttempts: Int,
    maxPerDay: Int,
    createdAt: ZonedDateTime,
    flashcardSet: FlashcardSet,

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "settings", columnDefinition = "JSONB", nullable = false)
    open var settings: FlashcardsLaunchSettings,
) : UserTask(
    type = UserTaskType.FLASHCARDS_LAUNCH,
    name = name,
    schedule = schedule,
    maxAttempts = maxAttempts,
    maxPerDay = maxPerDay,
    createdAt = createdAt,
    flashcardSet = flashcardSet,
)

/**
 * Moves [count] Waiting Room flashcards to S1 in the given [order];
 * a run is skipped while S1 has more flashcards than [s1Limit].
 */
data class FlashcardsLaunchSettings(
    val count: Int,
    val s1Limit: Int? = null,
    val order: FlashcardsLaunchOrder,
)

data class FlashcardsLaunchOrder(
    val field: FlashcardsLaunchOrderField,
    val direction: SortDirection? = null,
)

enum class FlashcardsLaunchOrderField {
    FRONT_SIDE, CREATED, RANDOM
}

enum class SortDirection {
    ASC, DESC
}

data class FlashcardsLaunchRunResult(
    val flashcardIds: List<Long> = emptyList(),
    val initialized: Boolean = false,
) : UserTaskRunResult()
