package com.github.elimxim.flashcardsinspace.web.dto

import com.fasterxml.jackson.annotation.JsonFormat
import com.fasterxml.jackson.annotation.JsonUnwrapped
import com.github.elimxim.flashcardsinspace.entity.FlashcardsLaunchOrderField
import com.github.elimxim.flashcardsinspace.entity.SCHEDULE_TIME_PATTERN
import com.github.elimxim.flashcardsinspace.entity.SortDirection
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

data class UserDto(
    val id: Long,
    val email: String,
    val emailVerified: Boolean,
    val name: String,
    val roles: List<String>,
    val registeredAt: ZonedDateTime,
    val timezone: String,
    val languageId: Long,
)

data class LanguageDto(
    val id: Long,
    val name: String,
    val code: String,
)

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

data class FlashcardSessionUpdateResponse(
    @field:JsonUnwrapped
    val flashcard: FlashcardDto,
    val session: ReviewSessionDto,
)

data class FlashcardAudioDto(
    val id: Long,
    val side: String,
    val mimeType: String?,
    val audioSize: Long,
    val flashcardId: Long,
    val uploadedAt: ZonedDateTime?,
)

data class FlashcardPictureDto(
    val id: Long,
    val side: String,
    val mimeType: String?,
    val pictureSize: Long,
    val width: Int,
    val height: Int,
    val flashcardId: Long,
    val uploadedAt: ZonedDateTime?,
)

data class PageDto<T>(
    val content: List<T>,
    val totalPages: Int,
    val last: Boolean,
)

data class ReviewHistoryDto(
    val history: List<ReviewInfoDto>
)

data class ReviewInfoDto(
    val stage: String,
    val reviewDate: LocalDate,
)

data class ChronodayDto(
    val id: Long,
    val chronodate: LocalDate,
    val seqNumber: Int?,
    val status: String,
    val stages: List<String>,
)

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

data class FlashcardAudioMetadataDto(
    val audioId: Long,
    val flashcardSide: String,
    val flashcardId: Long,
)

data class FlashcardPictureMetadataDto(
    val pictureId: Long,
    val flashcardSide: String,
    val flashcardId: Long,
    val width: Int,
    val height: Int,
)

data class DayStreakDto(
    val streak: Int,
    val lastDate: LocalDate,
)

data class UserTaskDto(
    val id: Long,
    val type: String,
    val name: String,
    val status: String,
    val schedule: UserTaskScheduleDto,
    val createdAt: ZonedDateTime,
    val lastUpdatedAt: ZonedDateTime?,
    val settings: UserTaskSettingsDto,
)

data class UserTaskLimitsDto(
    val maxPerDay: Int,
    val scheduleStepMinutes: Int,
    val minScheduleGapMinutes: Int,
)

data class UserTaskStateDto(
    val nextRunAt: ZonedDateTime?,
    val failedAttempts: Int,
)

data class UserTaskScheduleDto(
    val days: List<UserTaskScheduleDayDto>,
)

data class UserTaskScheduleDayDto(
    val day: DayOfWeek,
    @field:JsonFormat(pattern = SCHEDULE_TIME_PATTERN)
    val times: List<LocalTime>,
)

sealed interface UserTaskSettingsDto

data class FlashcardsLaunchSettingsDto(
    val count: Int,
    val s1Limit: Int?,
    val order: FlashcardsLaunchOrderDto,
) : UserTaskSettingsDto

data class FlashcardsLaunchOrderDto(
    val field: FlashcardsLaunchOrderField,
    val direction: SortDirection?,
)

data class UserTaskRunDto(
    val id: Long,
    val status: String,
    val reason: String?,
    val attempt: Int,
    val scheduledAt: ZonedDateTime,
    val startedAt: ZonedDateTime,
    val finishedAt: ZonedDateTime,
    val durationMs: Long,
    val result: UserTaskRunResultDto?,
)

sealed interface UserTaskRunResultDto

data class FlashcardsLaunchRunResultDto(
    val flashcardIds: List<Long>,
    val initialized: Boolean,
) : UserTaskRunResultDto
