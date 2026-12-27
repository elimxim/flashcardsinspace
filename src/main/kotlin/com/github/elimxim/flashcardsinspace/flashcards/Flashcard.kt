package com.github.elimxim.flashcardsinspace.flashcards

import com.fasterxml.jackson.annotation.JsonFormat
import jakarta.persistence.*
import org.hibernate.annotations.DynamicUpdate
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes
import java.time.LocalDate
import java.time.ZonedDateTime

@Entity
@DynamicUpdate
@Table(name = "flashcard")
open class Flashcard(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    open val id: Long = 0,

    @Column(nullable = true)
    open var frontSide: String? = null,

    @Column(nullable = true)
    open var backSide: String? = null,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    open var stage: FlashcardStage,

    @Column(nullable = false)
    open var timesReviewed: Int,

    @Column(nullable = false)
    open var timesAttempted: Int = 0,

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = true)
    open var reviewHistory: ReviewHistory = ReviewHistory(),

    @Column(nullable = false)
    open var creationDate: LocalDate,

    @Column(nullable = true)
    open var lastReviewDate: LocalDate? = null,

    @Column(nullable = true)
    open var lastUpdatedAt: ZonedDateTime? = null,

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "flashcard_set_id", referencedColumnName = "id")
    open var flashcardSet: FlashcardSet,
)

enum class FlashcardStage {
    WR, S1, S2, S3, S4, S5, S6, S7, SP;

    companion object {
        fun valueOfOrNull(value: String): FlashcardStage? = try {
            FlashcardStage.valueOf(value)
        } catch (_: IllegalArgumentException) {
            null
        }
    }
}

enum class FlashcardSide {
    FRONT, BACK
}

data class ReviewHistory(
    val history: MutableList<ReviewInfo> = arrayListOf()
)

data class ReviewInfo(
    /** The stage the flashcard was reviewed at, not the one it moved to */
    val stage: FlashcardStage,
    @field:JsonFormat(pattern = "yyyy-MM-dd")
    val reviewDate: LocalDate
)
