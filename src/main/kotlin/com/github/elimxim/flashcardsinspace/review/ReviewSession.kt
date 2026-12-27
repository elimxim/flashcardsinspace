package com.github.elimxim.flashcardsinspace.review

import com.fasterxml.jackson.annotation.JsonSubTypes
import com.fasterxml.jackson.annotation.JsonTypeInfo
import com.github.elimxim.flashcardsinspace.flashcards.chrono.Chronoday
import com.github.elimxim.flashcardsinspace.flashcards.set.FlashcardSet
import jakarta.persistence.*
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.ZonedDateTime

@Entity
@Table(name = "review_session")
class ReviewSession(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var type: ReviewSessionType,

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(columnDefinition = "BIGINT[]", nullable = true)
    var flashcardIds: LongArray? = null,

    @Column(nullable = false)
    var elapsedTime: Long = 0,

    @Column(nullable = false)
    var startedAt: ZonedDateTime,

    @Column(nullable = true)
    var finishedAt: ZonedDateTime? = null,

    @Column(nullable = true)
    var lastUpdatedAt: ZonedDateTime? = null,

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "JSONB", nullable = true)
    var metadata: ReviewSessionMetadata? = null,

    @Column(nullable = true)
    var parentSessionId: Long? = null,

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "flashcard_set_id", referencedColumnName = "id")
    var flashcardSet: FlashcardSet,

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "chronoday_id", referencedColumnName = "id")
    @Suppress("unused") // only the database reads it
    var reviewDay: Chronoday,
)

enum class ReviewSessionType {
    LIGHTSPEED, WAITING_ROOM, ATTEMPTED, OUTER_SPACE, QUIZ, SELECTED
}

@JsonTypeInfo(
    use = JsonTypeInfo.Id.NAME,
    include = JsonTypeInfo.As.PROPERTY,
    property = "type"
)
@JsonSubTypes(
    JsonSubTypes.Type(value = QuizMetadata::class, name = "QUIZ"),
    JsonSubTypes.Type(value = SelectedMetadata::class, name = "SELECTED"),
)
sealed class ReviewSessionMetadata

data class QuizMetadata(
    var stages: MutableSet<String> = mutableSetOf(),
    var round: Int,
    var nextRoundFlashcardIds: MutableSet<Long> = mutableSetOf(),
    var currRoundFlashcardIds: MutableSet<Long> = mutableSetOf(),
    var overallCorrectCount: Int,
    var overallIncorrectCount: Int,
    var elapsedTotalTime: Long,
) : ReviewSessionMetadata()

data class SelectedMetadata(
    var selectedFlashcardIds: MutableSet<Long> = mutableSetOf(),
) : ReviewSessionMetadata()
