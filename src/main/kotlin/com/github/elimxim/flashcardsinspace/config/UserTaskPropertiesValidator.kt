package com.github.elimxim.flashcardsinspace.config

import com.github.elimxim.flashcardsinspace.service.task.UserTaskProperties
import com.github.elimxim.flashcardsinspace.service.task.retriesDuration
import org.springframework.validation.Errors
import org.springframework.validation.Validator

private const val HOUR_MINUTES = 60
private const val DAY_MINUTES = 24 * HOUR_MINUTES

class UserTaskPropertiesValidator : Validator {
    override fun supports(clazz: Class<*>): Boolean =
        UserTaskProperties::class.java.isAssignableFrom(clazz)

    override fun validate(target: Any, errors: Errors) {
        val properties = target as UserTaskProperties
        val step = properties.scheduleStepMinutes

        if (step !in 1..<HOUR_MINUTES || HOUR_MINUTES % step != 0)
            errors.rejectValue(
                "scheduleStepMinutes",
                "tasks.stepNotSplittingHour",
                "must split an hour evenly and be less than it: 1, 2, 3, 4, 5, 6, 10, 12, 15, 20 or 30",
            )

        if (properties.minScheduleGapMinutes < 1)
            errors.rejectValue("minScheduleGapMinutes", "tasks.notPositive", "must be at least 1")

        if (properties.maxParallelRuns < 1)
            errors.rejectValue("maxParallelRuns", "tasks.notPositive", "must be at least 1")

        if (properties.maxAttempts < 1)
            errors.rejectValue("maxAttempts", "tasks.notPositive", "must be at least 1")

        validateRetryDelays(properties, errors)

        val maxPerDay = properties.flashcardsLaunch.maxPerDay
        if (maxPerDay < 1)
            errors.rejectValue("flashcardsLaunch.maxPerDay", "tasks.notPositive", "must be at least 1")
        else if (maxPerDay * properties.minScheduleGapMinutes > DAY_MINUTES)
            errors.rejectValue(
                "flashcardsLaunch.maxPerDay",
                "tasks.maxPerDayNotFitting",
                "$maxPerDay times at least ${properties.minScheduleGapMinutes} minutes apart don't fit in a day",
            )
    }

    private fun validateRetryDelays(properties: UserTaskProperties, errors: Errors) {
        val delays = properties.retryDelayMinutes
        val step = properties.scheduleStepMinutes

        if (properties.maxAttempts <= 1) return

        if (delays.isEmpty()) {
            errors.rejectValue("retryDelayMinutes", "tasks.noRetryDelays", "must have a delay when retries are on")
            return
        }

        if (delays.any { it < 1 }) {
            errors.rejectValue("retryDelayMinutes", "tasks.notPositive", "must all be at least 1")
            return
        }

        if (step >= 1 && delays.any { it % step != 0 }) {
            errors.rejectValue(
                "retryDelayMinutes",
                "tasks.retryDelayOffMark",
                "must all be multiples of schedule-step-minutes ($step)",
            )
            return
        }

        val retriesMinutes = properties.retriesDuration().toMinutes()
        if (properties.minScheduleGapMinutes in 1..retriesMinutes) {
            errors.rejectValue(
                "retryDelayMinutes",
                "tasks.retriesOverlappingSchedule",
                "the ${properties.maxAttempts - 1} retries take $retriesMinutes minutes: " +
                        "they must end before the next scheduled time, " +
                        "at least min-schedule-gap-minutes (${properties.minScheduleGapMinutes}) later",
            )
        }
    }
}
