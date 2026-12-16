package com.github.elimxim.flashcardsinspace.service.task

import com.github.elimxim.flashcardsinspace.entity.UserTaskSchedule
import com.github.elimxim.flashcardsinspace.entity.UserTaskState
import com.github.elimxim.flashcardsinspace.entity.UserTaskStatus
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.time.LocalTime
import java.time.DayOfWeek.*
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime

private val UTC: ZoneId = ZoneOffset.UTC
private val BERLIN: ZoneId = ZoneId.of("Europe/Berlin")

class UserTaskUtilsTest {

    @Test
    fun `should pick a later time today`() {
        val schedule = UserTaskSchedule(mapOf(MONDAY to listOf(LocalTime.parse("18:00"), LocalTime.parse("09:00"))))

        val next = taskScheduleTime(schedule, UTC, utc(14, 10))

        assertThat(next).isEqualTo(utc(14, 18))
    }

    @Test
    fun `should count a time equal to the start as due`() {
        val schedule = UserTaskSchedule(mapOf(MONDAY to listOf(LocalTime.parse("09:00"))))

        val next = taskScheduleTime(schedule, UTC, utc(14, 9))

        assertThat(next).isEqualTo(utc(14, 9))
    }

    @Test
    fun `should move to the next scheduled weekday`() {
        val schedule = UserTaskSchedule(
            mapOf(WEDNESDAY to listOf(LocalTime.parse("07:30")), FRIDAY to listOf(LocalTime.parse("09:00")))
        )

        val next = taskScheduleTime(schedule, UTC, utc(14, 10))

        assertThat(next).isEqualTo(utc(16, 7, 30))
    }

    @Test
    fun `should wait a week when today's only time has passed`() {
        val schedule = UserTaskSchedule(mapOf(MONDAY to listOf(LocalTime.parse("09:00"))))

        val next = taskScheduleTime(schedule, UTC, utc(14, 10))

        assertThat(next).isEqualTo(utc(21, 9))
    }

    @Test
    fun `should read times in the given timezone`() {
        val schedule = UserTaskSchedule(mapOf(MONDAY to listOf(LocalTime.parse("09:00"))))

        val next = taskScheduleTime(schedule, BERLIN, utc(14, 7))

        assertThat(next).isEqualTo(utc(14, 8))
        assertThat(next?.zone).isEqualTo(UTC)
    }

    @Test
    fun `should use the local weekday, not the UTC one`() {
        val tokyo = ZoneId.of("Asia/Tokyo")
        val schedule = UserTaskSchedule(mapOf(TUESDAY to listOf(LocalTime.parse("06:00"))))

        // Monday 22:00 UTC is Tuesday 07:00 in Tokyo: today's 06:00 has passed
        val next = taskScheduleTime(schedule, tokyo, utc(14, 22))

        assertThat(next).isEqualTo(ZonedDateTime.of(2026, 12, 21, 21, 0, 0, 0, UTC))
    }

    @Test
    fun `should run a time skipped by a DST gap at the shifted time`() {
        // Berlin skips 02:00-03:00 on Sunday 2027-03-28
        val schedule = UserTaskSchedule(mapOf(SUNDAY to listOf(LocalTime.parse("02:30"))))
        val from = ZonedDateTime.of(2027, 3, 27, 12, 0, 0, 0, UTC)

        val next = taskScheduleTime(schedule, BERLIN, from)

        assertThat(next?.withZoneSameInstant(BERLIN)?.toLocalTime()?.toString()).isEqualTo("03:30")
    }

    @Test
    fun `should return null for an empty schedule`() {
        val next = taskScheduleTime(UserTaskSchedule(), UTC, utc(14, 10))

        assertThat(next).isNull()
    }

    @Test
    fun `should plan a task in its user's timezone`() {
        val task = launchTask(mapOf(MONDAY to listOf(LocalTime.parse("09:00"))), timezone = "Europe/Berlin")

        assertThat(taskRunTime(task, utc(14, 7))).isEqualTo(utc(14, 8))
    }

    @Test
    fun `should not plan the last scheduled time again`() {
        val task = launchTask(mapOf(MONDAY to listOf(LocalTime.parse("09:00"))))

        assertThat(taskRunTime(task, utc(14, 9))).isEqualTo(utc(14, 9))
        assertThat(taskRunTime(task, utc(14, 9), lastScheduledAt = utc(14, 9))).isEqualTo(utc(21, 9))
    }

    @Test
    fun `should run a time moved later the same day`() {
        val task = launchTask(mapOf(MONDAY to listOf(LocalTime.parse("18:00")))).apply {
            version = 1
            lastUpdatedAt = utc(14, 10)
        }
        val state = UserTaskState(
            userTask = task,
            nextRunAt = utc(21, 9),
            lastScheduledAt = utc(14, 9),
            taskVersion = 0,
            timezone = "UTC",
        )

        healState(state, task, utc(14, 10, 1))

        assertThat(state.nextRunAt).isEqualTo(utc(14, 18))
    }

    @Test
    fun `should not run the claimed time again after a change saved while it was claimed`() {
        // saved at 08:59 but committed only after the engine claimed the 09:00 run
        val task = launchTask(mapOf(MONDAY to listOf(LocalTime.parse("09:00")))).apply {
            version = 1
            lastUpdatedAt = utc(14, 8, 59)
        }
        val state = UserTaskState(userTask = task, nextRunAt = utc(21, 9), lastScheduledAt = utc(14, 9), taskVersion = 0, timezone = "UTC")

        healState(state, task, utc(14, 9, 1))

        assertThat(state.nextRunAt).isEqualTo(utc(21, 9))
    }

    @Test
    fun `should show a state in sync as it is`() {
        val task = launchTask(mapOf(MONDAY to listOf(LocalTime.parse("18:00"))))
        val state = UserTaskState(userTask = task, nextRunAt = utc(14, 12), taskVersion = 0, timezone = "UTC")

        assertThat(healedStateCopy(state, task, utc(14, 10))).isSameAs(state)
    }

    @Test
    fun `should show a state behind the task as healed without changing it`() {
        val task = launchTask(mapOf(MONDAY to listOf(LocalTime.parse("18:00")))).apply {
            version = 1
            lastUpdatedAt = utc(14, 10)
        }
        val state = UserTaskState(userTask = task, nextRunAt = utc(14, 12), taskVersion = 0, timezone = "UTC")

        val synced = healedStateCopy(state, task, utc(14, 10))

        assertThat(synced.nextRunAt).isEqualTo(utc(14, 18))
        assertThat(state.nextRunAt).isEqualTo(utc(14, 12))
        assertThat(state.taskVersion).isEqualTo(0)
    }

    @Test
    fun `should still run a due time that a change kept`() {
        // renamed at 09:11, after the 09:10 run was due but before it was claimed
        val task = launchTask(mapOf(MONDAY to listOf(LocalTime.parse("09:10")))).apply {
            version = 1
            lastUpdatedAt = utc(14, 9, 11)
        }
        val state = UserTaskState(userTask = task, nextRunAt = utc(14, 9, 10), taskVersion = 0, timezone = "UTC")

        healState(state, task, utc(14, 9, 20))

        assertThat(state.nextRunAt).isEqualTo(utc(14, 9, 10))
    }

    @Test
    fun `should not run a due time that a change removed`() {
        // moved from 09:10 to 10:00 at 09:11, after the 09:10 run was due
        val task = launchTask(mapOf(MONDAY to listOf(LocalTime.parse("10:00")))).apply {
            version = 1
            lastUpdatedAt = utc(14, 9, 11)
        }
        val state = UserTaskState(userTask = task, nextRunAt = utc(14, 9, 10), taskVersion = 0, timezone = "UTC")

        healState(state, task, utc(14, 9, 20))

        assertThat(state.nextRunAt).isEqualTo(utc(14, 10))
    }

    @Test
    fun `should schedule a changed task from the moment it changed`() {
        val task = launchTask(mapOf(MONDAY to listOf(LocalTime.parse("09:00")))).apply {
            version = 1
            lastUpdatedAt = utc(14, 8, 59)
        }
        val state = UserTaskState(userTask = task, nextRunAt = utc(14, 18), taskVersion = 0, timezone = "UTC")

        // healed a minute after the change, the 09:00 run still happens
        healState(state, task, utc(14, 9, 1))

        assertThat(state.nextRunAt).isEqualTo(utc(14, 9))
        assertThat(state.taskVersion).isEqualTo(1)
    }

    @Test
    fun `should drop a pending retry when the task changes`() {
        val task = launchTask(mapOf(MONDAY to listOf(LocalTime.parse("18:00")))).apply {
            version = 1
            lastUpdatedAt = utc(14, 10)
        }
        val state = UserTaskState(userTask = task, nextRunAt = utc(14, 10, 5), failedAttempts = 1, taskVersion = 0, timezone = "UTC")

        healState(state, task, utc(14, 10, 1))

        assertThat(state.failedAttempts).isEqualTo(0)
        assertThat(state.nextRunAt).isEqualTo(utc(14, 18))
    }

    @Test
    fun `should keep a pending retry when the timezone changes`() {
        val task = launchTask(mapOf(MONDAY to listOf(LocalTime.parse("18:00"))), timezone = "Europe/Berlin")
        val state = UserTaskState(userTask = task, nextRunAt = utc(14, 10, 5), failedAttempts = 1, taskVersion = 0, timezone = "UTC")

        healState(state, task, utc(14, 10, 1))

        assertThat(state.failedAttempts).isEqualTo(1)
        assertThat(state.nextRunAt).isEqualTo(utc(14, 10, 5))
        assertThat(state.timezone).isEqualTo("Europe/Berlin")
    }

    @Test
    fun `should move the next run to a new timezone`() {
        val task = launchTask(mapOf(MONDAY to listOf(LocalTime.parse("18:00"))), timezone = "Europe/Berlin")
        val state = UserTaskState(userTask = task, nextRunAt = utc(14, 18), taskVersion = 0, timezone = "UTC")

        healState(state, task, utc(14, 10))

        assertThat(state.nextRunAt).isEqualTo(utc(14, 17))
    }

    @Test
    fun `should clear the next run of a frozen task`() {
        val task = launchTask(mapOf(MONDAY to listOf(LocalTime.parse("18:00")))).apply {
            status = UserTaskStatus.FROZEN
            version = 1
        }
        val state = UserTaskState(userTask = task, nextRunAt = utc(14, 18), failedAttempts = 1, taskVersion = 0, timezone = "UTC")

        healState(state, task, utc(14, 10))

        assertThat(state.nextRunAt).isNull()
        assertThat(state.failedAttempts).isEqualTo(0)
    }

    @Test
    fun `should leave a state in sync as it is when healed`() {
        val task = launchTask(mapOf(MONDAY to listOf(LocalTime.parse("18:00"))))
        val state = UserTaskState(userTask = task, nextRunAt = utc(14, 10, 5), taskVersion = 0, timezone = "UTC")

        healState(state, task, utc(14, 10))

        assertThat(state.nextRunAt).isEqualTo(utc(14, 10, 5))
    }
}
