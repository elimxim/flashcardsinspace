package com.github.elimxim.flashcardsinspace.entity

import com.fasterxml.jackson.annotation.JsonFormat
import jakarta.persistence.*
import org.hibernate.annotations.DiscriminatorOptions
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

const val DEFAULT_MAX_ATTEMPTS = 3
const val DEFAULT_MAX_PER_DAY = 1
const val SCHEDULE_TIME_PATTERN = "HH:mm"
const val SCHEDULE_STEP_MINUTES = 10
const val MIN_SCHEDULE_GAP_MINUTES = 60

val SCHEDULE_TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern(SCHEDULE_TIME_PATTERN)

@Entity
@Table(name = "user_task")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "type", discriminatorType = DiscriminatorType.STRING)
@DiscriminatorOptions(insert = false)
abstract class UserTask(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    open val id: Long = 0,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    open val type: UserTaskType,

    @Column(nullable = false)
    open var name: String,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    open var status: UserTaskStatus = UserTaskStatus.ACTIVE,

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "JSONB", nullable = false)
    open var schedule: UserTaskSchedule,

    @Column(nullable = false)
    open var maxAttempts: Int = DEFAULT_MAX_ATTEMPTS,

    @Column(nullable = false)
    open var maxPerDay: Int = DEFAULT_MAX_PER_DAY,

    @Version
    @Column(nullable = false)
    open var version: Long = 0,

    @Column(nullable = false)
    open var createdAt: ZonedDateTime,

    @Column(nullable = true)
    open var lastUpdatedAt: ZonedDateTime? = null,

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "flashcard_set_id", referencedColumnName = "id")
    open var flashcardSet: FlashcardSet,
)

enum class UserTaskType {
    FLASHCARDS_LAUNCH,
}

enum class UserTaskStatus {
    ACTIVE, FROZEN, ARCHIVED
}

data class UserTaskSchedule(
    @field:JsonFormat(pattern = SCHEDULE_TIME_PATTERN)
    val days: Map<DayOfWeek, List<LocalTime>> = emptyMap(),
)

fun UserTask.isActive() = status == UserTaskStatus.ACTIVE
fun UserTask.isNotActive() = status != UserTaskStatus.ACTIVE
fun UserTask.userTimezone(): String = flashcardSet.user.timezone
fun UserTask.changedAt(): ZonedDateTime = lastUpdatedAt ?: createdAt
fun UserTaskSchedule.timesOn(day: DayOfWeek): List<LocalTime> = days[day].orEmpty().sorted()
