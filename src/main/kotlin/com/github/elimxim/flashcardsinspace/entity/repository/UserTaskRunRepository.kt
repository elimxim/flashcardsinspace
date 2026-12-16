package com.github.elimxim.flashcardsinspace.entity.repository

import com.github.elimxim.flashcardsinspace.entity.FlashcardSet
import com.github.elimxim.flashcardsinspace.entity.UserTask
import com.github.elimxim.flashcardsinspace.entity.UserTaskRun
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

    @Modifying
    @Query("""
        DELETE FROM UserTaskRun r
        WHERE r.userTask.id IN (SELECT t.id FROM UserTask t WHERE t.flashcardSet = :flashcardSet)
    """)
    fun deleteByFlashcardSet(flashcardSet: FlashcardSet)
}
