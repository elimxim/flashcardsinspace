package com.github.elimxim.flashcardsinspace.entity.repository

import com.github.elimxim.flashcardsinspace.entity.UserTaskState
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardSet
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import java.time.ZonedDateTime

@Repository
interface UserTaskStateRepository : JpaRepository<UserTaskState, Long> {
    @Query(
        nativeQuery = true,
        value = """
            SELECT s.user_task_id
            FROM user_task_state s
            JOIN user_task t ON t.id = s.user_task_id
            JOIN flashcard_set fs ON fs.id = t.flashcard_set_id
            WHERE s.next_run_at <= :now
              AND t.status = 'ACTIVE'
              AND fs.status <> 'ARCHIVED'
            ORDER BY s.next_run_at
        """
    )
    fun findDueTaskIds(now: ZonedDateTime): List<Long>

    @Query("""
        SELECT s.id
        FROM UserTaskState s
        JOIN s.userTask t
        WHERE s.taskVersion <> t.version
           OR s.timezone <> t.flashcardSet.user.timezone
    """)
    fun findStaleTaskIds(): List<Long>

    @Modifying
    @Query("""
        DELETE FROM UserTaskState s
        WHERE s.id IN (SELECT t.id FROM UserTask t WHERE t.flashcardSet = :flashcardSet)
    """)
    fun deleteByFlashcardSet(flashcardSet: FlashcardSet)
}
