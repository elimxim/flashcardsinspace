package com.github.elimxim.flashcardsinspace.flashcards.chrono.streak

import com.github.elimxim.flashcardsinspace.flashcards.chrono.Chronoday
import com.github.elimxim.flashcardsinspace.flashcards.set.FlashcardSet
import jakarta.persistence.*

@Entity
@Table(name = "day_streak")
class DayStreak(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @Column(nullable = false)
    var streak: Int,

    @OneToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "chronoday_id", referencedColumnName = "id")
    var lastDay: Chronoday,

    @OneToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "flashcard_set_id", referencedColumnName = "id")
    var flashcardSet: FlashcardSet,
)
