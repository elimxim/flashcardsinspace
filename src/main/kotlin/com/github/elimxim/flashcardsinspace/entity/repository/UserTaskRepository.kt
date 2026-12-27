package com.github.elimxim.flashcardsinspace.entity.repository

import com.github.elimxim.flashcardsinspace.entity.UserTask
import com.github.elimxim.flashcardsinspace.entity.UserTaskStatus
import com.github.elimxim.flashcardsinspace.entity.UserTaskType
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardSet
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import java.time.ZonedDateTime

@Repository
interface UserTaskRepository : JpaRepository<UserTask, Long> {
    fun findAllByFlashcardSetAndStatusNot(flashcardSet: FlashcardSet, status: UserTaskStatus): List<UserTask>

    fun existsByFlashcardSetAndTypeAndStatusNot(
        flashcardSet: FlashcardSet,
        type: UserTaskType,
        status: UserTaskStatus,
    ): Boolean

    @Modifying
    @Query("""
        UPDATE VERSIONED UserTask t
        SET t.status = UserTaskStatus.ARCHIVED, t.archivedAt = :now, t.lastUpdatedAt = :now
        WHERE t.flashcardSet = :flashcardSet AND t.status <> UserTaskStatus.ARCHIVED
    """)
    fun archiveByFlashcardSet(flashcardSet: FlashcardSet, now: ZonedDateTime)

    fun deleteByFlashcardSet(flashcardSet: FlashcardSet)
}
