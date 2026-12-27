package com.github.elimxim.flashcardsinspace.flashcards.set

import com.github.elimxim.flashcardsinspace.shared.security.normalize
import com.github.elimxim.flashcardsinspace.shared.validation.EnumExclusion
import com.github.elimxim.flashcardsinspace.shared.validation.IsoZonedDateTime
import com.github.elimxim.flashcardsinspace.shared.validation.NUMBER_PATTERN
import com.github.elimxim.flashcardsinspace.shared.validation.ValidEnum
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

class FlashcardSetCreationRequest(
    @field:NotNull
    @field:NotBlank
    @field:Size(max = 64)
    @field:Pattern(regexp = "^[A-Za-z0-9 _-]+$")
    var name: String? = null,
    @field:NotNull
    @field:NotBlank
    @field:Pattern(regexp = NUMBER_PATTERN)
    var languageId: String? = null,
)

data class ValidFlashcardSetCreationRequest(
    val name: String,
    val languageId: Long,
)

fun FlashcardSetCreationRequest.toValid() = ValidFlashcardSetCreationRequest(
    name = name!!,
    languageId = languageId!!.toLong(),
)

fun FlashcardSetCreationRequest.normalize() = FlashcardSetCreationRequest(
    name = name?.normalize(),
    languageId = languageId?.normalize(),
)

object ArchivedSet : EnumExclusion(FlashcardSetStatus.ARCHIVED)

class FlashcardSetUpdateRequest(
    @field:Size(max = 64)
    @field:Pattern(regexp = "^[A-Za-z0-9 _-]+$")
    var name: String? = null,
    @field:ValidEnum(FlashcardSetStatus::class, exclude = [ArchivedSet::class])
    var status: String? = null,
    @field:Pattern(regexp = NUMBER_PATTERN)
    var languageId: String? = null,
    @field:IsoZonedDateTime
    var startedAt: String? = null,
)

class ValidFlashcardSetUpdateRequest(
    val name: String? = null,
    val status: FlashcardSetStatus? = null,
    val languageId: Long? = null,
    val startedAt: ZonedDateTime? = null,
)

fun FlashcardSetUpdateRequest.toValid() = ValidFlashcardSetUpdateRequest(
    name = name,
    status = status?.let { FlashcardSetStatus.valueOf(it) },
    languageId = languageId?.toLong(),
    startedAt = startedAt?.let { ZonedDateTime.parse(it, DateTimeFormatter.ISO_ZONED_DATE_TIME) },
)

fun FlashcardSetUpdateRequest.normalize() = FlashcardSetUpdateRequest(
    name = name?.normalize(),
    status = status?.normalize(),
    languageId = languageId?.normalize(),
    startedAt = startedAt?.normalize(),
)
