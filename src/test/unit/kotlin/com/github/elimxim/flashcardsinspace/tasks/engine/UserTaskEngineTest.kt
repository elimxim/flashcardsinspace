package com.github.elimxim.flashcardsinspace.tasks.engine

import com.github.elimxim.flashcardsinspace.flashcards.set.FlashcardSet
import com.github.elimxim.flashcardsinspace.tasks.UserTaskRepository
import com.github.elimxim.flashcardsinspace.tasks.UserTaskSchedule
import com.github.elimxim.flashcardsinspace.tasks.UserTaskState
import com.github.elimxim.flashcardsinspace.tasks.UserTaskStateRepository
import com.github.elimxim.flashcardsinspace.tasks.UserTaskStatus
import com.github.elimxim.flashcardsinspace.tasks.UserTaskType
import com.github.elimxim.flashcardsinspace.tasks.config.UserTaskProperties
import com.github.elimxim.flashcardsinspace.tasks.config.retriesDuration
import com.github.elimxim.flashcardsinspace.tasks.config.retryDelay
import com.github.elimxim.flashcardsinspace.tasks.healState
import com.github.elimxim.flashcardsinspace.tasks.launch.FlashcardsLaunchOrder
import com.github.elimxim.flashcardsinspace.tasks.launch.FlashcardsLaunchOrderField
import com.github.elimxim.flashcardsinspace.tasks.launch.FlashcardsLaunchSettings
import com.github.elimxim.flashcardsinspace.tasks.launch.FlashcardsLaunchTaskExecutor
import com.github.elimxim.flashcardsinspace.tasks.launch.FlashcardsLaunchUserTask
import com.github.elimxim.flashcardsinspace.tasks.launch.SortDirection
import com.github.elimxim.flashcardsinspace.tasks.launchTask
import com.github.elimxim.flashcardsinspace.tasks.utc
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.transaction.PlatformTransactionManager
import java.time.DayOfWeek
import java.time.DayOfWeek.MONDAY
import java.time.Duration
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import java.util.*

// the id of a task that was never saved
private const val TASK_ID = 0L

class UserTaskEngineTest {
    private val userTaskRepository = mockk<UserTaskRepository>()
    private val userTaskStateRepository = mockk<UserTaskStateRepository>()
    private val userTaskRunRepository = mockk<UserTaskRunRepository>()
    private val executor = mockk<FlashcardsLaunchTaskExecutor> {
        every { taskType } returns UserTaskType.FLASHCARDS_LAUNCH
    }

    private val properties = UserTaskProperties()

    private val engine = UserTaskEngine(
        userTaskRepository = userTaskRepository,
        userTaskStateRepository = userTaskStateRepository,
        userTaskRunRepository = userTaskRunRepository,
        userTaskExecutors = listOf(executor),
        userTaskProperties = properties,
        transactionManager = mockk<PlatformTransactionManager>(relaxed = true),
    )

    private val dueAt = ZonedDateTime.now(ZoneOffset.UTC).minusMinutes(1)
    private val task = FlashcardsLaunchUserTask(
        name = "Autopilot",
        // every day at a time an hour ahead, so the next run tells whether today was skipped
        schedule = UserTaskSchedule(DayOfWeek.entries.associateWith { listOf(timeAnHourAhead()) }),
        createdAt = dueAt.minusDays(1),
        flashcardSet = mockk<FlashcardSet> {
            every { user.id } returns 1L
            every { user.timezone } returns "UTC"
        },
        settings = FlashcardsLaunchSettings(count = 5, order = FlashcardsLaunchOrder(FlashcardsLaunchOrderField.CREATED, SortDirection.ASC)),
    )
    private val state = UserTaskState(
        id = TASK_ID,
        userTask = task,
        nextRunAt = dueAt,
        taskVersion = task.version,
        timezone = "UTC",
    )
    private val savedRun = slot<UserTaskRun>()

    @BeforeEach
    fun setUp() {
        every { userTaskStateRepository.findStaleTaskIds() } returns emptyList()
        every { userTaskStateRepository.findDueTaskIds(any()) } returns listOf(TASK_ID)
        every { userTaskRepository.findById(TASK_ID) } returns Optional.of(task)
        every { userTaskStateRepository.findById(TASK_ID) } returns Optional.of(state)
        every { userTaskRunRepository.save(capture(savedRun)) } answers { firstArg() }
    }

    @Test
    fun `should record a successful run and keep today's later time`() {
        every { executor.execute(task) } returns
                UserTaskOutcome.succeeded(FlashcardsLaunchRunResult(flashcardIds = listOf(1L, 2L)))

        engine.poll()

        assertThat(savedRun.captured.status).isEqualTo(UserTaskRunStatus.SUCCEEDED)
        assertThat(savedRun.captured.attempt).isEqualTo(1)
        assertThat(savedRun.captured.scheduledAt).isEqualTo(dueAt)
        assertThat(state.failedAttempts).isEqualTo(0)
        assertThat(state.lastScheduledAt).isEqualTo(dueAt)
        assertThat(state.nextRunAt).isAfter(ZonedDateTime.now())
        assertThat(state.nextRunAt).isBefore(ZonedDateTime.now().plusHours(1))
    }

    @Test
    fun `should keep today's later time after a skipped run`() {
        every { executor.execute(task) } returns UserTaskOutcome.skipped(UserTaskRunReason.WAITING_ROOM_EMPTY)

        engine.poll()

        assertThat(savedRun.captured.status).isEqualTo(UserTaskRunStatus.SKIPPED)
        assertThat(state.nextRunAt).isAfter(ZonedDateTime.now())
        assertThat(state.nextRunAt).isBefore(ZonedDateTime.now().plusHours(1))
    }

    @Test
    fun `should retry a failed run after a delay`() {
        every { executor.execute(task) } throws IllegalStateException("boom")

        engine.poll()

        assertThat(savedRun.captured.status).isEqualTo(UserTaskRunStatus.FAILED)
        assertThat(savedRun.captured.reason).isEqualTo(UserTaskRunReason.ERROR)
        assertThat(savedRun.captured.error).isEqualTo("IllegalStateException: boom")
        assertThat(state.failedAttempts).isEqualTo(1)
        // on the mark nearest to ten minutes after the run
        val retryAt = state.nextRunAt!!
        assertThat(retryAt).isAfter(ZonedDateTime.now().plusMinutes(4)).isBeforeOrEqualTo(ZonedDateTime.now().plusMinutes(15))
        assertThat(retryAt.minute % 10).isZero()
        assertThat(retryAt.second).isZero()
    }

    @Test
    fun `should give up after the last attempt and wait for the next scheduled time`() {
        state.failedAttempts = properties.maxAttempts - 1
        every { executor.execute(task) } throws IllegalStateException("boom")

        engine.poll()

        assertThat(savedRun.captured.attempt).isEqualTo(properties.maxAttempts)
        assertThat(state.failedAttempts).isEqualTo(0)
        assertThat(state.nextRunAt).isAfter(ZonedDateTime.now().plusMinutes(10))
    }

    @Test
    fun `should not count a retry cut short against the next scheduled run`() {
        state.failedAttempts = 1
        every { executor.execute(task) } returns UserTaskOutcome.skipped(UserTaskRunReason.WAITING_ROOM_EMPTY)
        // the result never reaches the database, as when the app stops during the run
        every { userTaskRunRepository.save(any()) } throws IllegalStateException("stopped")

        engine.poll()

        verify { executor.execute(task) }
        assertThat(state.failedAttempts).isEqualTo(0)
        assertThat(state.nextRunAt).isAfter(ZonedDateTime.now())
    }

    @Test
    fun `should not run a frozen task`() {
        task.status = UserTaskStatus.FROZEN

        engine.poll()

        verify(exactly = 0) { executor.execute(any()) }
        verify(exactly = 0) { userTaskRunRepository.save(any()) }
    }

    @Test
    fun `should not run a task changed since the last healing`() {
        task.version = 1

        engine.poll()

        verify(exactly = 0) { executor.execute(any()) }
        assertThat(state.nextRunAt).isEqualTo(dueAt)
    }

    @Test
    fun `should leave the state behind a change made while the task ran`() {
        every { executor.execute(task) } answers {
            task.version = 1
            UserTaskOutcome.skipped(UserTaskRunReason.WAITING_ROOM_EMPTY)
        }

        engine.poll()

        assertThat(savedRun.captured.status).isEqualTo(UserTaskRunStatus.SKIPPED)
        assertThat(state.taskVersion).isEqualTo(0)
    }

    @Test
    fun `should heal the state of a changed task before running due tasks`() {
        task.version = 1
        task.lastUpdatedAt = ZonedDateTime.now()
        state.failedAttempts = 1
        every { userTaskStateRepository.findStaleTaskIds() } returns listOf(TASK_ID)
        every { userTaskStateRepository.findDueTaskIds(any()) } returns emptyList()

        engine.poll()

        assertThat(state.taskVersion).isEqualTo(1)
        assertThat(state.failedAttempts).isEqualTo(0)
        assertThat(state.nextRunAt).isAfter(ZonedDateTime.now())
        assertThat(state.nextRunAt).isBefore(ZonedDateTime.now().plusHours(1))
    }

    @Test
    fun `should not plan the claimed time again when claimed at that very time`() {
        val task = launchTask(mapOf(MONDAY to listOf(LocalTime.parse("09:00"), LocalTime.parse("18:00"))))
        val state = UserTaskState(userTask = task, nextRunAt = utc(14, 9), taskVersion = 0, timezone = "UTC")

        planNexTaskRun(state, task, utc(14, 9))

        assertThat(state.lastScheduledAt).isEqualTo(utc(14, 9))
        assertThat(state.nextRunAt).isEqualTo(utc(14, 18))
    }

    @Test
    fun `should move the run after a retry cut short to a new timezone`() {
        val task = launchTask(mapOf(MONDAY to listOf(LocalTime.parse("18:00"))), timezone = "Europe/Berlin")
        val state = UserTaskState(userTask = task, nextRunAt = utc(14, 9, 10), failedAttempts = 1, taskVersion = 0, timezone = "UTC")

        planNexTaskRun(state, task, utc(14, 9, 10))
        state.nextRunAt = utc(14, 18) // planned while the user was still in UTC
        healState(state, task, utc(14, 10))

        assertThat(state.nextRunAt).isEqualTo(utc(14, 17))
    }

    @Test
    fun `should retry on the mark ten minutes after a quick run`() {
        val task = launchTask(mapOf(MONDAY to listOf(LocalTime.parse("18:00"))))
        val state = UserTaskState(userTask = task, lastScheduledAt = utc(14, 9), taskVersion = 0, timezone = "UTC")

        planNextRunAfterRun(state, task, attempt = 1, failed = true, finishedAt = utc(14, 9).plusSeconds(7), properties)

        assertThat(state.nextRunAt).isEqualTo(utc(14, 9, 10))
        assertThat(state.failedAttempts).isEqualTo(1)
    }

    @Test
    fun `should retry a slow run on the mark nearest to the whole delay`() {
        val task = launchTask(mapOf(MONDAY to listOf(LocalTime.parse("18:00"))))
        val state = UserTaskState(userTask = task, lastScheduledAt = utc(14, 9), taskVersion = 0, timezone = "UTC")

        planNextRunAfterRun(state, task, attempt = 1, failed = true, finishedAt = utc(14, 9, 7), properties)

        assertThat(state.nextRunAt).isEqualTo(utc(14, 9, 20))
    }

    @Test
    fun `should let the next scheduled time take over a retry that would come after it`() {
        val task = launchTask(mapOf(MONDAY to listOf(LocalTime.parse("09:00"), LocalTime.parse("10:00"))))
        val state = UserTaskState(userTask = task, lastScheduledAt = utc(14, 9), taskVersion = 0, timezone = "UTC")
        val properties = UserTaskProperties(maxAttempts = 5, retryDelayMinutes = listOf(10, 20, 40, 80))

        // the 4th attempt would be retried 80 minutes later, at 10:20
        planNextRunAfterRun(state, task, attempt = 4, failed = true, finishedAt = utc(14, 9).plusSeconds(7), properties)

        assertThat(state.nextRunAt).isEqualTo(utc(14, 10))
        assertThat(state.failedAttempts).isEqualTo(0)
    }

    @Test
    fun `should collapse runs missed while the app was down into one`() {
        val task = launchTask(mapOf(MONDAY to listOf(LocalTime.parse("09:00"), LocalTime.parse("10:00"))))
        val state = UserTaskState(userTask = task, nextRunAt = utc(14, 9), taskVersion = 0, timezone = "UTC")

        // back up at 10:30: the overdue 09:00 run is claimed, and 10:00 has passed too
        planNexTaskRun(state, task, utc(14, 10, 30))

        assertThat(state.lastScheduledAt).isEqualTo(utc(14, 9))
        assertThat(state.nextRunAt).isEqualTo(utc(21, 9))
    }

    @Test
    fun `should plan the next scheduled time after a successful run`() {
        val task = launchTask(mapOf(MONDAY to listOf(LocalTime.parse("09:00"), LocalTime.parse("18:00"))))
        val state = UserTaskState(userTask = task, lastScheduledAt = utc(14, 9), failedAttempts = 2, taskVersion = 0, timezone = "UTC")

        planNextRunAfterRun(state, task, attempt = 3, failed = false, finishedAt = utc(14, 9).plusSeconds(7), properties)

        assertThat(state.nextRunAt).isEqualTo(utc(14, 18))
        assertThat(state.failedAttempts).isEqualTo(0)
    }

    @Test
    fun `should not retry after the last attempt`() {
        val task = launchTask(mapOf(MONDAY to listOf(LocalTime.parse("09:00"), LocalTime.parse("18:00"))))
        val state = UserTaskState(userTask = task, lastScheduledAt = utc(14, 9), failedAttempts = 2, taskVersion = 0, timezone = "UTC")

        planNextRunAfterRun(state, task, attempt = properties.maxAttempts, failed = true, finishedAt = utc(14, 9, 40), properties)

        assertThat(state.nextRunAt).isEqualTo(utc(14, 18))
        assertThat(state.failedAttempts).isEqualTo(0)
    }

    @Test
    fun `should retry a task that has no scheduled time to take over`() {
        val task = launchTask(emptyMap())
        val state = UserTaskState(userTask = task, lastScheduledAt = utc(14, 9), taskVersion = 0, timezone = "UTC")

        planNextRunAfterRun(state, task, attempt = 1, failed = true, finishedAt = utc(14, 9).plusSeconds(7), properties)

        assertThat(state.nextRunAt).isEqualTo(utc(14, 9, 10))
        assertThat(state.failedAttempts).isEqualTo(1)
    }

    @Test
    fun `should round to the nearest poll mark`() {
        assertThat(nearestPollMark(utc(14, 9, 20), 10)).isEqualTo(utc(14, 9, 20))
        assertThat(nearestPollMark(utc(14, 9, 24).plusSeconds(59), 10)).isEqualTo(utc(14, 9, 20))
        assertThat(nearestPollMark(utc(14, 9, 25), 10)).isEqualTo(utc(14, 9, 30))
        assertThat(nearestPollMark(utc(14, 23, 55), 10)).isEqualTo(utc(15, 0))
    }

    @Test
    fun `should round to the marks of the configured step`() {
        assertThat(nearestPollMark(utc(14, 9, 7), 15)).isEqualTo(utc(14, 9, 0))
        assertThat(nearestPollMark(utc(14, 9, 8), 15)).isEqualTo(utc(14, 9, 15))
    }

    @Test
    fun `should find the poll mark in UTC for a zone off the marks`() {
        // 14:57 in Kathmandu (UTC+5:45) is 09:12 UTC
        val kathmandu = ZonedDateTime.of(2026, 12, 14, 14, 57, 0, 0, ZoneId.of("Asia/Kathmandu"))

        assertThat(nearestPollMark(kathmandu, 10)).isEqualTo(utc(14, 9, 10))
    }

    @Test
    fun `should refuse to start without exactly one executor for every task type`() {
        fun engineWith(executors: List<UserTaskExecutor<*>>) = UserTaskEngine(
            userTaskRepository = userTaskRepository,
            userTaskStateRepository = userTaskStateRepository,
            userTaskRunRepository = userTaskRunRepository,
            userTaskExecutors = executors,
            userTaskProperties = properties,
            transactionManager = mockk<PlatformTransactionManager>(relaxed = true),
        )

        assertThrows<IllegalStateException> { engineWith(emptyList()) }
        assertThrows<IllegalStateException> { engineWith(listOf(executor, executor)) }
    }

    @Test
    fun `should take each retry's delay from the list and repeat the last one`() {
        val properties = UserTaskProperties(retryDelayMinutes = listOf(10, 20))

        assertThat(properties.retryDelay(1)).isEqualTo(Duration.ofMinutes(10))
        assertThat(properties.retryDelay(2)).isEqualTo(Duration.ofMinutes(20))
        assertThat(properties.retryDelay(3)).isEqualTo(Duration.ofMinutes(20))
    }

    @Test
    fun `should wait the same before every retry with a single delay`() {
        val properties = UserTaskProperties(retryDelayMinutes = listOf(30))

        assertThat(properties.retryDelay(1)).isEqualTo(Duration.ofMinutes(30))
        assertThat(properties.retryDelay(4)).isEqualTo(Duration.ofMinutes(30))
    }

    @Test
    fun `should add up the delays of all the retries`() {
        assertThat(UserTaskProperties(maxAttempts = 4, retryDelayMinutes = listOf(10, 20)).retriesDuration())
            .isEqualTo(Duration.ofMinutes(50))
        assertThat(UserTaskProperties(maxAttempts = 1).retriesDuration()).isEqualTo(Duration.ZERO)
    }

    private fun timeAnHourAhead(): LocalTime =
        LocalTime.now(ZoneOffset.UTC).plusHours(1).truncatedTo(ChronoUnit.MINUTES)
}
