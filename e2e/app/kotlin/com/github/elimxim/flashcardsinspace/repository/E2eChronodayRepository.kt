package com.github.elimxim.flashcardsinspace.repository

import com.github.elimxim.flashcardsinspace.flashcards.chrono.Chronoday
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.Repository
import org.springframework.transaction.annotation.Transactional

interface E2eChronodayRepository : Repository<Chronoday, Long> {
    @Transactional
    @Modifying
    @Query("""
        UPDATE Chronoday c
        SET c.chronodate = c.chronodate - :days DAY
        WHERE c.flashcardSet.id = :flashcardSetId
    """)
    fun moveToPast(flashcardSetId: Long, days: Int)
}
