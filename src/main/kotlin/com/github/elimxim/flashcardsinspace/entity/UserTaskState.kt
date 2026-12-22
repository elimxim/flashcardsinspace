package com.github.elimxim.flashcardsinspace.entity

import jakarta.persistence.*
import java.time.ZonedDateTime

@Entity
@Table(name = "user_task_state")
open class UserTaskState(
    @Id
    open val id: Long = 0,

    @MapsId
    @OneToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_task_id", referencedColumnName = "id")
    open var userTask: UserTask,

    @Column(nullable = true)
    open var nextRunAt: ZonedDateTime? = null,

    @Column(nullable = false)
    open var failedAttempts: Int = 0,

    @Column(nullable = true)
    open var lastScheduledAt: ZonedDateTime? = null,

    @Column(nullable = false)
    open var taskVersion: Long,

    @Column(nullable = false)
    open var timezone: String,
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
