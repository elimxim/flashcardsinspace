package com.github.elimxim.flashcardsinspace.tasks

import jakarta.persistence.*
import java.time.ZonedDateTime

@Entity
@Table(name = "user_task_state")
class UserTaskState(
    @Id
    val id: Long = 0,

    @MapsId
    @OneToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_task_id", referencedColumnName = "id")
    var userTask: UserTask,

    @Column(nullable = true)
    var nextRunAt: ZonedDateTime? = null,

    @Column(nullable = false)
    var failedAttempts: Int = 0,

    @Column(nullable = true)
    var lastScheduledAt: ZonedDateTime? = null,

    @Column(nullable = false)
    var taskVersion: Long,

    @Column(nullable = false)
    var timezone: String,
)

fun UserTaskState.copy() = UserTaskState(
    id = id,
    userTask = userTask,
    nextRunAt = nextRunAt,
    failedAttempts = failedAttempts,
    lastScheduledAt = lastScheduledAt,
    taskVersion = taskVersion,
    timezone = timezone,
)

fun UserTaskState.isInSync(task: UserTask): Boolean =
    this.taskVersion == task.version && this.timezone == task.userTimezone()
