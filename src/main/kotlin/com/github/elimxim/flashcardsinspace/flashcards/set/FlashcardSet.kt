package com.github.elimxim.flashcardsinspace.flashcards.set

import com.github.elimxim.flashcardsinspace.flashcards.Flashcard
import com.github.elimxim.flashcardsinspace.flashcards.chrono.Chronoday
import com.github.elimxim.flashcardsinspace.flashcards.chrono.streak.DayStreak
import com.github.elimxim.flashcardsinspace.language.Language
import com.github.elimxim.flashcardsinspace.user.User
import jakarta.persistence.*
import org.hibernate.annotations.DynamicUpdate
import java.time.ZonedDateTime

@Entity
@DynamicUpdate
@Table(name = "flashcard_set")
class FlashcardSet(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @Column(nullable = false)
    var name: String,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    var status: FlashcardSetStatus = FlashcardSetStatus.ACTIVE,

    @Column(nullable = false)
    var createdAt: ZonedDateTime,

    @Column(nullable = false)
    var startedAt: ZonedDateTime? = null,

    @Column(nullable = true)
    var lastUpdatedAt: ZonedDateTime? = null,

    @Column(nullable = true)
    var archivedAt: ZonedDateTime? = null,

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "language_id", referencedColumnName = "id")
    var language: Language,

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    @JoinColumn(name = "user_id", referencedColumnName = "id")
    var user: User,

    @OneToMany(
        mappedBy = "flashcardSet",
        cascade = [CascadeType.ALL],
        orphanRemoval = true,
        fetch = FetchType.LAZY,
    )
    var flashcards: MutableList<Flashcard> = mutableListOf(),

    @OneToMany(
        mappedBy = "flashcardSet",
        cascade = [CascadeType.ALL],
        orphanRemoval = true,
        fetch = FetchType.LAZY,
    )
    var chronodays: MutableList<Chronoday> = mutableListOf(),

    @OneToOne(
        mappedBy = "flashcardSet",
        cascade = [CascadeType.ALL],
        orphanRemoval = true,
        fetch = FetchType.LAZY,
    )
    var dayStreak: DayStreak? = null,
)

enum class FlashcardSetStatus {
    ACTIVE, SUSPENDED, ARCHIVED
}

interface FlashcardCount {
    val id: Long
    val flashcardCount: Int
}

fun FlashcardSet.isSuspended(): Boolean = status == FlashcardSetStatus.SUSPENDED
fun FlashcardSet.isArchived(): Boolean = status == FlashcardSetStatus.ARCHIVED
fun FlashcardSet.isStarted(): Boolean = startedAt != null
fun FlashcardSet.isNotStarted(): Boolean = startedAt == null
