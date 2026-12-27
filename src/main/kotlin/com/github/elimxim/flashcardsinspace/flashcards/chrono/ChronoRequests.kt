package com.github.elimxim.flashcardsinspace.flashcards.chrono

import com.github.elimxim.flashcardsinspace.flashcards.set.FlashcardSetDto
import com.github.elimxim.flashcardsinspace.shared.security.normalize
import com.github.elimxim.flashcardsinspace.shared.validation.NUMBER_PATTERN
import com.github.elimxim.flashcardsinspace.shared.validation.ValidEnum
import jakarta.validation.Valid
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

class ChronodayId(
    @field:NotNull
    @field:Pattern(regexp = NUMBER_PATTERN)
    var id: String? = null,
)

data class ChronoSyncResponse(
    val currDay: ChronodayDto,
    val chronodays: List<ChronodayDto>,
    val dayStreak: DayStreakDto,
)

class ChronoBulkUpdateRequest(
    @field:NotNull
    @field:Size(min = 1)
    var ids: List<@Valid ChronodayId> = emptyList(),
    @field:NotNull
    @field:ValidEnum(ChronodayStatus::class)
    var status: String? = null,
)

data class ValidChronoBulkUpdateRequest(
    val ids: List<Long>,
    val status: ChronodayStatus,
)

fun ChronoBulkUpdateRequest.toValid() = ValidChronoBulkUpdateRequest(
    ids = ids.map { it.id!!.toLong() },
    status = ChronodayStatus.valueOf(status!!),
)

fun ChronoBulkUpdateRequest.normalize() = ChronoBulkUpdateRequest(
    ids = ids.map { ChronodayId(it.id?.normalize()) },
    status = status?.normalize(),
)

data class ChronoUpdateResponse(
    val chronodays: List<ChronodayDto>,
    val dayStreak: DayStreakDto,
)

data class FlashcardSetSuspendResponse(
    val flashcardSet: FlashcardSetDto,
    val currDay: ChronodayDto,
    val chronodays: List<ChronodayDto>,
)
