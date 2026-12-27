package com.github.elimxim.flashcardsinspace.tasks.engine

import com.fasterxml.jackson.annotation.JsonSubTypes
import com.fasterxml.jackson.annotation.JsonTypeInfo
import com.github.elimxim.flashcardsinspace.tasks.UserTask
import jakarta.persistence.*
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.ZonedDateTime

/** One attempt of a [UserTask]: a failed run is retried as a new run with the next [attempt] */
@Entity
@Table(name = "user_task_run")
class UserTaskRun(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var status: UserTaskRunStatus,

    @Enumerated(EnumType.STRING)
    @Column(nullable = true)
    var reason: UserTaskRunReason? = null,

    @Column(nullable = true)
    var error: String? = null,

    @Column(nullable = false)
    var attempt: Int,

    @Column(nullable = false)
    var scheduledAt: ZonedDateTime,

    @Column(nullable = false)
    var startedAt: ZonedDateTime,

    @Column(nullable = false)
    var finishedAt: ZonedDateTime,

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "JSONB", nullable = true)
    var result: UserTaskRunResult? = null,

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_task_id", referencedColumnName = "id")
    var userTask: UserTask,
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

data class FlashcardsLaunchRunResult(
    val flashcardIds: List<Long> = emptyList(),
    val initialized: Boolean = false,
) : UserTaskRunResult()
