package com.github.elimxim.flashcardsinspace.service.task

import com.github.elimxim.flashcardsinspace.entity.UserTask
import com.github.elimxim.flashcardsinspace.entity.UserTaskState
import com.github.elimxim.flashcardsinspace.entity.UserTaskStatus
import com.github.elimxim.flashcardsinspace.entity.UserTaskSchedule
import com.github.elimxim.flashcardsinspace.entity.changedAt
import com.github.elimxim.flashcardsinspace.entity.copy
import com.github.elimxim.flashcardsinspace.entity.isInSync
import com.github.elimxim.flashcardsinspace.entity.timesOn
import com.github.elimxim.flashcardsinspace.entity.userTimezone
import java.time.ZoneId
import java.time.ZonedDateTime

fun healState(state: UserTaskState, task: UserTask, now: ZonedDateTime) {
    if (state.isInSync(task)) return

    // the state isn't in sync
    when {
        task.status != UserTaskStatus.ACTIVE -> {
            state.nextRunAt = null
            state.failedAttempts = 0
        }

        state.taskVersion != task.version -> {
            val due = state.nextRunAt?.takeIf { !it.isAfter(now) && taskRunTime(task, it) == it }
            state.nextRunAt = due ?: taskRunTime(task, task.changedAt(), state.lastScheduledAt)
            state.failedAttempts = 0
        }

        // user timezone is changed but the last attempt failed
        // timezone doesn't matter for a retry
        state.failedAttempts > 0 -> Unit

        // unconditional
        // timezone is changed
        else -> state.nextRunAt = taskRunTime(task, now, state.lastScheduledAt)
    }

    state.taskVersion = task.version
    state.timezone = task.userTimezone()
}

fun healedStateCopy(state: UserTaskState, task: UserTask, now: ZonedDateTime): UserTaskState {
    if (state.isInSync(task)) return state
    val copy = state.copy()
    healState(copy, task, now)
    return copy
}

fun taskRunTime(task: UserTask, from: ZonedDateTime, lastScheduledAt: ZonedDateTime? = null): ZonedDateTime? {
    val notBefore = if (lastScheduledAt == null) from else maxOf(from, lastScheduledAt.plusSeconds(1))
    return taskScheduleTime(task.schedule, ZoneId.of(task.userTimezone()), notBefore)
}

fun taskScheduleTime(schedule: UserTaskSchedule, zone: ZoneId, from: ZonedDateTime): ZonedDateTime? {
    val start = from.withZoneSameInstant(zone)
    // 8 days to find once a week time
    for (offset in 0L..7L) {
        val date = start.toLocalDate().plusDays(offset)
        val first = schedule.timesOn(date.dayOfWeek)
            .map { ZonedDateTime.of(date, it, zone) }
            .firstOrNull { !it.isBefore(start) }

        if (first != null) return first.withZoneSameInstant(from.zone)
    }
    return null
}

