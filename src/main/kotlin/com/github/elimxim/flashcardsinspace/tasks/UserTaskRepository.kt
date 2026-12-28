package com.github.elimxim.flashcardsinspace.tasks

import com.github.elimxim.flashcardsinspace.flashcards.set.FlashcardSet
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.Repository
import java.time.ZonedDateTime
import java.util.Optional

interface UserTaskRepository : Repository<UserTask, Long> {
    fun findByIdAndFlashcardSetId(id: Long, flashcardSetId: Long): UserTask?

    fun findById(id: Long): Optional<UserTask>

    fun save(task: UserTask): UserTask

    fun delete(task: UserTask)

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
