package com.github.elimxim.flashcardsinspace.web.dto

import com.github.elimxim.flashcardsinspace.entity.*
import com.github.elimxim.flashcardsinspace.flashcards.toValid
import java.time.DayOfWeek
import java.time.LocalTime

fun UserTaskRequest.toValid() = ValidUserTaskRequest(
    type = UserTaskType.valueOf(type!!),
    name = name,
    status = status?.let { UserTaskStatus.valueOf(it) },
    schedule = schedule!!.toDto(),
    settings = when (val settings = settings!!) {
        is UserTaskRequest.FlashcardsLaunchSettings -> settings.toDto()
    },
)

fun UserTaskRequest.Schedule.toDto() = UserTaskScheduleDto(
    days = days!!.map { it.toDto() }
)

fun UserTaskRequest.Day.toDto() = UserTaskScheduleDayDto(
    day = DayOfWeek.valueOf(day!!),
    times = times!!.map { time -> LocalTime.parse(time, SCHEDULE_TIME_FORMAT) },
)

fun UserTaskRequest.FlashcardsLaunchSettings.toDto() = FlashcardsLaunchSettingsDto(
    count = count!!.toInt(),
    s1Limit = s1Limit?.toInt(),
    order = order!!.toDto(),
)

fun UserTaskRequest.FlashcardsLaunchOrder.toDto() = FlashcardsLaunchOrderDto(
    field = FlashcardsLaunchOrderField.valueOf(field!!),
    direction = direction?.let { SortDirection.valueOf(it) },
)

fun UserTaskLatestRunRequest.toValid() = ValidUserTaskLatestRunRequest(
    type = UserTaskType.valueOf(type!!),
    status = UserTaskRunStatus.valueOf(status!!),
)
