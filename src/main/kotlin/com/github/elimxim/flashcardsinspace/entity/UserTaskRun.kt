package com.github.elimxim.flashcardsinspace.entity

import com.fasterxml.jackson.annotation.JsonSubTypes
import com.fasterxml.jackson.annotation.JsonTypeInfo
import jakarta.persistence.*
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.ZonedDateTime

/** One attempt of a [UserTask]: a failed run is retried as a new run with the next [attempt] */
@Entity
@Table(name = "user_task_run")
open class UserTaskRun(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    open val id: Long = 0,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    open var status: UserTaskRunStatus,

    @Enumerated(EnumType.STRING)
    @Column(nullable = true)
    open var reason: UserTaskRunReason? = null,

    @Column(nullable = true)
    open var error: String? = null,

    @Column(nullable = false)
    open var attempt: Int,

    @Column(nullable = false)
    open var scheduledAt: ZonedDateTime,

    @Column(nullable = false)
    open var startedAt: ZonedDateTime,

    @Column(nullable = false)
    open var finishedAt: ZonedDateTime,

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "JSONB", nullable = true)
    open var result: UserTaskRunResult? = null,

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_task_id", referencedColumnName = "id")
    open var userTask: UserTask,
)

enum class UserTaskRunStatus {
    SUCCEEDED, SKIPPED, FAILED
}

enum class UserTaskRunReason {
    SET_SUSPENDED,
    WAITING_ROOM_EMPTY,
    S1_LIMIT_EXCEEDED,
    ERROR,
}

@JsonTypeInfo(
    use = JsonTypeInfo.Id.NAME,
    include = JsonTypeInfo.As.PROPERTY,
    property = "type"
)
@JsonSubTypes(
    JsonSubTypes.Type(value = FlashcardsLaunchRunResult::class, name = "FLASHCARDS_LAUNCH"),
)
sealed class UserTaskRunResult
