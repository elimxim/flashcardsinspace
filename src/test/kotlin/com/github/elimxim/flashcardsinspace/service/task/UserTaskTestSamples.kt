package com.github.elimxim.flashcardsinspace.service.task

import com.github.elimxim.flashcardsinspace.entity.DEFAULT_MAX_ATTEMPTS
import com.github.elimxim.flashcardsinspace.entity.DEFAULT_MAX_PER_DAY
import com.github.elimxim.flashcardsinspace.entity.FlashcardSet
import com.github.elimxim.flashcardsinspace.entity.FlashcardsLaunchOrder
import com.github.elimxim.flashcardsinspace.entity.FlashcardsLaunchOrderField
import com.github.elimxim.flashcardsinspace.entity.FlashcardsLaunchSettings
import com.github.elimxim.flashcardsinspace.entity.FlashcardsLaunchUserTask
import com.github.elimxim.flashcardsinspace.entity.SortDirection
import com.github.elimxim.flashcardsinspace.entity.UserTaskSchedule
import io.mockk.every
import io.mockk.mockk
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.ZonedDateTime

// 2026-12-14 is a Monday
internal fun utc(day: Int, hour: Int, minute: Int = 0): ZonedDateTime =
    ZonedDateTime.of(2026, 12, day, hour, minute, 0, 0, ZoneOffset.UTC)

/** Created on Tuesday 2026-12-01 at 00:00 UTC, by a user in [timezone] */
internal fun launchTask(days: Map<DayOfWeek, List<LocalTime>>, timezone: String = "UTC") =
    FlashcardsLaunchUserTask(
        name = "Autopilot",
        schedule = UserTaskSchedule(days),
        maxAttempts = DEFAULT_MAX_ATTEMPTS,
        maxPerDay = DEFAULT_MAX_PER_DAY,
        createdAt = utc(1, 0),
        flashcardSet = mockk<FlashcardSet> {
            every { user.timezone } returns timezone
        },
        settings = FlashcardsLaunchSettings(count = 5, order = FlashcardsLaunchOrder(FlashcardsLaunchOrderField.CREATED, SortDirection.ASC)),
    )
