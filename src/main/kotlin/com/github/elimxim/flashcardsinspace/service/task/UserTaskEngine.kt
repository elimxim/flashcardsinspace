package com.github.elimxim.flashcardsinspace.service.task

import com.github.elimxim.flashcardsinspace.entity.SCHEDULE_STEP_MINUTES
import com.github.elimxim.flashcardsinspace.entity.UserTask
import com.github.elimxim.flashcardsinspace.entity.UserTaskRun
import com.github.elimxim.flashcardsinspace.entity.UserTaskRunStatus
import com.github.elimxim.flashcardsinspace.entity.UserTaskState
import com.github.elimxim.flashcardsinspace.entity.UserTaskType
import com.github.elimxim.flashcardsinspace.entity.isInSync
import com.github.elimxim.flashcardsinspace.entity.isNotActive
import com.github.elimxim.flashcardsinspace.entity.repository.UserTaskRepository
import com.github.elimxim.flashcardsinspace.entity.repository.UserTaskRunRepository
import com.github.elimxim.flashcardsinspace.entity.repository.UserTaskStateRepository
import com.github.elimxim.flashcardsinspace.util.withUserTaskLock
import com.github.elimxim.flashcardsinspace.util.withLoggingContext
import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionTemplate
import java.time.Duration
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.jvm.optionals.getOrNull
import kotlin.math.min
import kotlin.time.TimeSource

private val log = LoggerFactory.getLogger(UserTaskEngine::class.java)

private const val MAX_PARALLEL_RUNS = 10

private val FIRST_RETRY_DELAY: Duration = Duration.ofMinutes(SCHEDULE_STEP_MINUTES.toLong())

@Component
@ConditionalOnProperty(prefix = "app.tasks", name = ["enabled"], havingValue = "true", matchIfMissing = true)
class UserTaskEngine(
    private val userTaskRepository: UserTaskRepository,
    private val userTaskStateRepository: UserTaskStateRepository,
    private val userTaskRunRepository: UserTaskRunRepository,
    userTaskExecutors: List<UserTaskExecutor<*>>,
    transactionManager: PlatformTransactionManager,
) {
    private val transactionTemplate = TransactionTemplate(transactionManager)
    private val executors = userTaskExecutors.associateBy { it.taskType }

    init {
        // checked at startup, so a task type without an executor never gets as far as a run
        val shared = userTaskExecutors.groupBy { it.taskType }.filterValues { it.size > 1 }.keys
        check(shared.isEmpty()) { "More than one executor for task types $shared" }
        val missing = UserTaskType.entries - executors.keys
        check(missing.isEmpty()) { "No executor for task types $missing" }
    }
    private val polling = AtomicBoolean(false)

    @Scheduled(cron = "5 */$SCHEDULE_STEP_MINUTES * * * *", zone = "UTC")
    fun poll() {
        if (!polling.compareAndSet(false, true)) {
            log.warn("Skipping a poll: the previous one is still running")
            return
        }

        try {
            val started = TimeSource.Monotonic.markNow()
            val staleIds = userTaskStateRepository.findStaleTaskIds()

            staleIds.forEach { heal(it) }

            // a task that stays due, e.g. one not claimed, waits for the next poll
            val dueIds = userTaskStateRepository.findDueTaskIds(ZonedDateTime.now())

            // closing the pool waits for every run to finish; a pool can't have 0 threads
            if (dueIds.isNotEmpty()) {
                newRunPool(dueIds.size).use { pool ->
                    dueIds.forEach { id -> pool.execute { runDue(id) } }
                }
            }

            log.info("Poll took ${started.elapsedNow()}: healed ${staleIds.size}, due ${dueIds.size}")
        } finally {
            polling.set(false)
        }
    }

    private fun newRunPool(taskCount: Int): ExecutorService =
        Executors.newFixedThreadPool(
            min(taskCount, MAX_PARALLEL_RUNS),
            Thread.ofVirtual().name("user-task-", 1).factory()
        )

    private fun heal(taskId: Long) = locked(taskId) {
        transactionTemplate.executeWithoutResult {
            val task = userTaskRepository.findById(taskId).getOrNull() ?: return@executeWithoutResult
            val state = userTaskStateRepository.findById(taskId).getOrNull() ?: return@executeWithoutResult
            healState(state, task, ZonedDateTime.now())
            log.info("Healed task $taskId at version ${task.version}, next run at ${state.nextRunAt}")
        }
    }

    private fun runDue(taskId: Long) = locked(taskId) {
        val claim = claim(taskId) ?: return@locked
        val task = claim.task

        withLoggingContext(task.flashcardSet.user.id) {
            log.info("Running ${task.type} task ${task.id}, attempt ${claim.attempt}")

            val startedAt = ZonedDateTime.now()
            val outcome = try {
                execute(task)
            } catch (e: Exception) {
                log.error("Task ${task.id} failed on attempt ${claim.attempt}", e)
                UserTaskOutcome.failed(e)
            }

            val finishedAt = ZonedDateTime.now()
            log.info("Task ${task.id} ${outcome.status} ${outcome.reason ?: ""}".trim())
            complete(claim, startedAt, finishedAt, outcome)
        }
    }

    private fun claim(taskId: Long): Claim? = transactionTemplate.execute {
        val now = ZonedDateTime.now()

        val task = userTaskRepository.findById(taskId).getOrNull() ?: return@execute null
        val state = userTaskStateRepository.findById(taskId).getOrNull() ?: return@execute null

        val scheduledAt = state.nextRunAt

        if (
            task.isNotActive() ||
            scheduledAt == null ||
            scheduledAt.isAfter(now) ||
            !state.isInSync(task)
        ) {
            return@execute null
        }

        val claim = Claim(
            task = task,
            taskVersion = task.version,
            timezone = task.flashcardSet.user.timezone,
            scheduledAt = scheduledAt,
            attempt = state.failedAttempts + 1,
        )

        planNexTaskRun(state, task, now)

        claim
    }

    @Suppress("UNCHECKED_CAST")
    private fun execute(task: UserTask): UserTaskOutcome {
        val executor = executors.getValue(task.type)
        return (executor as UserTaskExecutor<UserTask>).execute(task)
    }

    private fun complete(claim: Claim, startedAt: ZonedDateTime, finishedAt: ZonedDateTime, outcome: UserTaskOutcome) {
        transactionTemplate.executeWithoutResult {
            val task = userTaskRepository.findById(claim.task.id).getOrNull()
            val state = userTaskStateRepository.findById(claim.task.id).getOrNull()

            if (task == null || state == null) {
                log.warn("Task ${claim.task.id} was removed while it ran")
                return@executeWithoutResult
            }

            userTaskRunRepository.save(
                UserTaskRun(
                    status = outcome.status,
                    reason = outcome.reason,
                    error = outcome.error,
                    attempt = claim.attempt,
                    scheduledAt = claim.scheduledAt,
                    startedAt = startedAt,
                    finishedAt = finishedAt,
                    result = outcome.result,
                    userTask = task,
                )
            )

            state.taskVersion = claim.taskVersion
            state.timezone = claim.timezone

            val failed = outcome.status == UserTaskRunStatus.FAILED

            planNextRunAfterRun(state, task, claim.attempt, failed, finishedAt)
        }
    }
}

private data class Claim(
    val task: UserTask,
    val taskVersion: Long,
    val timezone: String,
    val scheduledAt: ZonedDateTime,
    val attempt: Int,
)

private fun locked(taskId: Long, action: () -> Unit) {
    try {
        withUserTaskLock(taskId, action)
    } catch (e: Exception) {
        log.error("Failed to process task $taskId", e)
    }
}

internal fun planNexTaskRun(state: UserTaskState, task: UserTask, now: ZonedDateTime) {
    state.lastScheduledAt = state.nextRunAt
    state.nextRunAt = taskRunTime(task, now, state.lastScheduledAt)
}

internal fun planNextRunAfterRun(
    state: UserTaskState,
    task: UserTask,
    attempt: Int,
    failed: Boolean,
    finishedAt: ZonedDateTime
) {
    val scheduledAt = taskRunTime(task, finishedAt, state.lastScheduledAt)
    // on a mark, so the engine polls at it; even a slow run waits about the whole delay
    val retryAt = nearestPollMark(finishedAt.plus(retryDelay(attempt)))
    if (failed && attempt < task.maxAttempts && (scheduledAt == null || retryAt.isBefore(scheduledAt))) {
        state.failedAttempts = attempt
        state.nextRunAt = retryAt
    } else {
        state.failedAttempts = 0
        state.nextRunAt = scheduledAt
    }
}

internal fun retryDelay(failedAttempt: Int): Duration =
    FIRST_RETRY_DELAY.multipliedBy(Math.powExact(2L, failedAttempt - 1)) // 10, 20, 40... minutes

/** The 10-minute mark (UTC) closest to [time]: 09:24:59 gives 09:20, 09:25 gives 09:30 */
internal fun nearestPollMark(time: ZonedDateTime): ZonedDateTime {
    val utc = time.withZoneSameInstant(ZoneOffset.UTC)
        .plusSeconds(SCHEDULE_STEP_MINUTES * 60L / 2)
        .truncatedTo(ChronoUnit.MINUTES)

    return utc.minusMinutes((utc.minute % SCHEDULE_STEP_MINUTES).toLong())
}
