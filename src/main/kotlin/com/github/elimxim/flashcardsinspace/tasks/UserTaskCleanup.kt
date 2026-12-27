package com.github.elimxim.flashcardsinspace.tasks

import com.github.elimxim.flashcardsinspace.flashcards.set.FlashcardSet
import com.github.elimxim.flashcardsinspace.flashcards.set.FlashcardSetCleanup
import com.github.elimxim.flashcardsinspace.tasks.engine.UserTaskRunRepository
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
