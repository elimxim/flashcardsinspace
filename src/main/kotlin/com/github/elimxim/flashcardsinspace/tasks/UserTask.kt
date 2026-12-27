package com.github.elimxim.flashcardsinspace.tasks

import com.fasterxml.jackson.annotation.JsonFormat
import com.github.elimxim.flashcardsinspace.flashcards.set.FlashcardSet
import jakarta.persistence.*
import org.hibernate.annotations.DiscriminatorOptions
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

const val SCHEDULE_TIME_PATTERN = "HH:mm"

val SCHEDULE_TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern(SCHEDULE_TIME_PATTERN)

@Entity
@Table(name = "user_task")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "type", discriminatorType = DiscriminatorType.STRING)
@DiscriminatorOptions(insert = false)
abstract class UserTask(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false)
    val type: UserTaskType,

    @Column(nullable = false)
    var name: String,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var status: UserTaskStatus = UserTaskStatus.ACTIVE,

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "JSONB", nullable = false)
    var schedule: UserTaskSchedule,

    @Version
    @Column(nullable = false)
    var version: Long = 0,

    @Column(nullable = false)
    var createdAt: ZonedDateTime,

    @Column(nullable = true)
    var lastUpdatedAt: ZonedDateTime? = null,

    @Column(nullable = true)
    var archivedAt: ZonedDateTime? = null,

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "flashcard_set_id", referencedColumnName = "id")
    var flashcardSet: FlashcardSet,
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
