package com.github.elimxim.flashcardsinspace.service.task

import com.github.elimxim.flashcardsinspace.entity.repository.UserTaskRepository
import com.github.elimxim.flashcardsinspace.entity.repository.UserTaskRunRepository
import com.github.elimxim.flashcardsinspace.entity.repository.UserTaskStateRepository
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardSet
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardSetCleanup
import org.springframework.stereotype.Component
import java.time.ZonedDateTime

@Component
class UserTaskCleanup(
    private val userTaskRepository: UserTaskRepository,
    private val userTaskRunRepository: UserTaskRunRepository,
    private val userTaskStateRepository: UserTaskStateRepository,
) : FlashcardSetCleanup {

    override fun onArchive(flashcardSet: FlashcardSet) {
        userTaskRepository.archiveByFlashcardSet(flashcardSet, ZonedDateTime.now())
    }

    override fun onDelete(flashcardSet: FlashcardSet) {
        userTaskRunRepository.deleteByFlashcardSet(flashcardSet)
        userTaskStateRepository.deleteByFlashcardSet(flashcardSet)
        userTaskRepository.deleteByFlashcardSet(flashcardSet)
    }
}
