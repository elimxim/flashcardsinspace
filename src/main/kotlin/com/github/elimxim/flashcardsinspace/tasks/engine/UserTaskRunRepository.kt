package com.github.elimxim.flashcardsinspace.tasks.engine

import com.github.elimxim.flashcardsinspace.flashcards.set.FlashcardSet
import com.github.elimxim.flashcardsinspace.tasks.UserTask
import com.github.elimxim.flashcardsinspace.tasks.UserTaskType
import org.springframework.data.domain.Limit
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository

@Repository
interface UserTaskRunRepository : JpaRepository<UserTaskRun, Long> {
    fun findAllByUserTaskOrderByStartedAtDescIdDesc(userTask: UserTask, pageable: Pageable): Page<UserTaskRun>

    fun existsByUserTask(userTask: UserTask): Boolean

    @Query("""
        SELECT r
        FROM UserTaskRun r
        JOIN r.userTask t
        WHERE t.flashcardSet.id = :flashcardSetId
          AND t.type = :type
          AND r.status = :status
        ORDER BY r.finishedAt DESC, r.id DESC
    """)
    fun findSetRunsLatestFirst(
        flashcardSetId: Long,
        type: UserTaskType,
        status: UserTaskRunStatus,
        limit: Limit,
    ): List<UserTaskRun>

    @Modifying
    @Query("""
        DELETE FROM UserTaskRun r
        WHERE r.userTask.id IN (SELECT t.id FROM UserTask t WHERE t.flashcardSet = :flashcardSet)
    """)
    fun deleteByFlashcardSet(flashcardSet: FlashcardSet)
}
