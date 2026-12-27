package com.github.elimxim.flashcardsinspace.tasks

import com.fasterxml.jackson.annotation.JsonFormat
import com.github.elimxim.flashcardsinspace.tasks.engine.FlashcardsLaunchRunResult
import com.github.elimxim.flashcardsinspace.tasks.engine.UserTaskRun
import com.github.elimxim.flashcardsinspace.tasks.engine.UserTaskRunResult
import com.github.elimxim.flashcardsinspace.tasks.launch.FlashcardsLaunchOrder
import com.github.elimxim.flashcardsinspace.tasks.launch.FlashcardsLaunchOrderField
import com.github.elimxim.flashcardsinspace.tasks.launch.FlashcardsLaunchSettings
import com.github.elimxim.flashcardsinspace.tasks.launch.FlashcardsLaunchUserTask
import com.github.elimxim.flashcardsinspace.tasks.launch.SortDirection
import java.time.DayOfWeek
import java.time.Duration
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

fun UserTask.toDto() = UserTaskDto(
    id = id,
    type = type.name,
    name = name,
    status = status.name,
    schedule = schedule.toDto(),
    createdAt = createdAt,
    lastUpdatedAt = lastUpdatedAt,
    settings = settingsDto(),
)

fun UserTaskState.toDto() = UserTaskStateDto(
    nextRunAt = nextRunAt,
    failedAttempts = failedAttempts,
)

private fun UserTask.settingsDto(): UserTaskSettingsDto = when (this) {
    is FlashcardsLaunchUserTask -> FlashcardsLaunchSettingsDto(
        count = settings.count,
        s1Limit = settings.s1Limit,
        order = FlashcardsLaunchOrderDto(
            field = settings.order.field,
            direction = settings.order.direction,
        ),
    )

    else -> error("Unknown user task type: $type")
}

fun UserTaskSchedule.toDto() = UserTaskScheduleDto(
    days = days.keys
        .sorted()
        .map { day -> UserTaskScheduleDayDto(day = day, times = timesOn(day)) },
)

fun UserTaskRun.toDto() = UserTaskRunDto(
    id = id,
    status = status.name,
    reason = reason?.name,
    attempt = attempt,
    scheduledAt = scheduledAt,
    startedAt = startedAt,
    finishedAt = finishedAt,
    durationMs = Duration.between(startedAt, finishedAt).toMillis(),
    result = result?.toDto(),
)

fun UserTaskRunResult.toDto(): UserTaskRunResultDto = when (this) {
    is FlashcardsLaunchRunResult -> FlashcardsLaunchRunResultDto(
        flashcardIds = flashcardIds,
        initialized = initialized,
    )
}

fun UserTaskScheduleDto.toEntity() = UserTaskSchedule(
    days = days.associate { day ->
        day.day to day.times.sorted()
    },
)

fun FlashcardsLaunchSettingsDto.toEntity() = FlashcardsLaunchSettings(
    count = count,
    s1Limit = s1Limit,
    order = FlashcardsLaunchOrder(
        field = order.field,
        direction = when (order.field) {
            FlashcardsLaunchOrderField.RANDOM -> null
            else -> order.direction ?: SortDirection.ASC
        },
    ),
)
