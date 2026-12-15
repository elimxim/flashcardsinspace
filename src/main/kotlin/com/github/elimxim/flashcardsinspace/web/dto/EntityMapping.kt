package com.github.elimxim.flashcardsinspace.web.dto

import com.github.elimxim.flashcardsinspace.entity.FlashcardsLaunchOrder
import com.github.elimxim.flashcardsinspace.entity.FlashcardsLaunchOrderField
import com.github.elimxim.flashcardsinspace.entity.FlashcardsLaunchSettings
import com.github.elimxim.flashcardsinspace.entity.SCHEDULE_TIME_FORMAT
import com.github.elimxim.flashcardsinspace.entity.SortDirection
import com.github.elimxim.flashcardsinspace.entity.UserTaskSchedule

fun UserTaskScheduleDto.toEntity() = UserTaskSchedule(
    days = days.associate { day ->
        day.day to day.times.sorted().map { it.format(SCHEDULE_TIME_FORMAT) }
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
