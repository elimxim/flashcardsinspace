package com.github.elimxim.flashcardsinspace.web.dto

import com.github.elimxim.flashcardsinspace.entity.FlashcardsLaunchOrder
import com.github.elimxim.flashcardsinspace.entity.FlashcardsLaunchOrderField
import com.github.elimxim.flashcardsinspace.entity.FlashcardsLaunchSettings
import com.github.elimxim.flashcardsinspace.entity.ReviewInfo
import com.github.elimxim.flashcardsinspace.entity.SortDirection
import com.github.elimxim.flashcardsinspace.entity.UserTaskSchedule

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

fun ValidFlashcardReviewUpdateRequest.toEntity() = ReviewInfo(
    stage = fromStage,
    reviewDate = reviewDate,
)
