package com.github.elimxim.flashcardsinspace.service.task

import com.github.elimxim.flashcardsinspace.entity.UserTaskType
import org.springframework.boot.context.properties.ConfigurationProperties
import java.time.Duration
import kotlin.math.min

@ConfigurationProperties(prefix = "app.tasks")
data class UserTaskProperties(
    val enabled: Boolean = true,
    /** Scheduled times, retries and polls sit on marks this many minutes apart, counted from the hour */
    val scheduleStepMinutes: Int = 10,
    /** The least time between two scheduled times, across midnight and the end of the week too */
    val minScheduleGapMinutes: Int = 60,
    /** Keep it below the database pool size (spring.datasource.hikari), or runs hold up user requests */
    val maxParallelRuns: Int = 2,
    /** Runs of one scheduled time, the first one included */
    val maxAttempts: Int = 3,
    /** The wait before each retry, in order; the last one repeats for the retries past the list */
    val retryDelayMinutes: List<Int> = listOf(10, 20),
    val flashcardsLaunch: UserTaskLimits = UserTaskLimits(),
)

fun UserTaskProperties.limitsOf(type: UserTaskType): UserTaskLimits = when (type) {
    UserTaskType.FLASHCARDS_LAUNCH -> flashcardsLaunch
}

/** The wait after the [failedAttempt]-th run failed, counted from 1 */
fun UserTaskProperties.retryDelay(failedAttempt: Int): Duration {
    val minutes = retryDelayMinutes[min(failedAttempt, retryDelayMinutes.size) - 1]
    return Duration.ofMinutes(minutes.toLong())
}

/** How long all the retries of one scheduled time take, from its first run to its last retry */
fun UserTaskProperties.retriesDuration(): Duration =
    (1 until maxAttempts).fold(Duration.ZERO) { total, attempt -> total.plus(retryDelay(attempt)) }

data class UserTaskLimits(
    val maxPerDay: Int = 1,
)
