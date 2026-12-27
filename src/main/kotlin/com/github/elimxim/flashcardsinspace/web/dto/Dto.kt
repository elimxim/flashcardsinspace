package com.github.elimxim.flashcardsinspace.web.dto

import com.fasterxml.jackson.annotation.JsonFormat
import com.github.elimxim.flashcardsinspace.entity.FlashcardsLaunchOrderField
import com.github.elimxim.flashcardsinspace.entity.SCHEDULE_TIME_PATTERN
import com.github.elimxim.flashcardsinspace.entity.SortDirection
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.ZonedDateTime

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
