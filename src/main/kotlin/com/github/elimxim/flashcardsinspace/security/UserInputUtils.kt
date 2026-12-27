package com.github.elimxim.flashcardsinspace.security

import com.github.elimxim.flashcardsinspace.shared.security.normalize
import com.github.elimxim.flashcardsinspace.web.dto.*

fun UserTaskRequest.normalize() = UserTaskRequest(
    type = type?.normalize(),
    name = name?.normalize(),
    status = status?.normalize(),
    schedule = schedule?.let { schedule ->
        UserTaskRequest.Schedule(
            days = schedule.days?.map {
                UserTaskRequest.Day(
                    day = it.day?.normalize(),
                    times = it.times?.map { time -> time.normalize() },
                )
            },
        )
    },
    settings = when (val settings = settings) {
        is UserTaskRequest.FlashcardsLaunchSettings -> UserTaskRequest.FlashcardsLaunchSettings(
            count = settings.count?.normalize(),
            s1Limit = settings.s1Limit?.normalize(),
            order = settings.order?.let {
                UserTaskRequest.FlashcardsLaunchOrder(
                    field = it.field?.normalize(),
                    direction = it.direction?.normalize(),
                )
            },
        )

        null -> null
    },
)
