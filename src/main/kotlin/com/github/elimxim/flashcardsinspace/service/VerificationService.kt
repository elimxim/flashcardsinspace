package com.github.elimxim.flashcardsinspace.service

import com.github.elimxim.flashcardsinspace.entity.Flashcard
import com.github.elimxim.flashcardsinspace.entity.FlashcardSet
import com.github.elimxim.flashcardsinspace.entity.User
import com.github.elimxim.flashcardsinspace.entity.UserTask
import com.github.elimxim.flashcardsinspace.entity.checkVerified
import com.github.elimxim.flashcardsinspace.entity.repository.FlashcardRepository
import com.github.elimxim.flashcardsinspace.entity.repository.FlashcardSetRepository
import com.github.elimxim.flashcardsinspace.entity.repository.UserTaskRepository
import com.github.elimxim.flashcardsinspace.util.verifyRelation
import com.github.elimxim.flashcardsinspace.util.verifyUserHasAccess
import com.github.elimxim.flashcardsinspace.web.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.web.exception.HttpNotFoundException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import kotlin.jvm.optionals.getOrNull

@Service
class VerificationService(
    private val flashcardSetRepository: FlashcardSetRepository,
    private val flashcardRepository: FlashcardRepository,
    private val userTaskRepository: UserTaskRepository,
) {
    @Transactional(readOnly = true)
    fun getVerifiedFlashcardSet(user: User, id: Long): FlashcardSet {
        user.checkVerified()
        val set = flashcardSetRepository.findById(id).orElseThrow {
            HttpNotFoundException(ApiErrorCode.FSE404, "Flashcard set with id $id not found")
        }
        set.verifyUserHasAccess(user)
        return set
    }

    @Transactional(readOnly = true)
    fun verifyFlashcardSet(user: User, id: Long) {
        getVerifiedFlashcardSet(user, id)
    }

    @Transactional(readOnly = true)
    fun getVerifiedFlashcard(user: User, setId: Long, id: Long): Flashcard {
        user.checkVerified()
        val flashcard = flashcardRepository.findById(id).orElseThrow {
            HttpNotFoundException(ApiErrorCode.FLA404, "Flashcard with id $id not found")
        }
        flashcard.flashcardSet.verifyUserHasAccess(user)
        flashcard.verifyRelation(setId)
        return flashcard
    }

    @Transactional(readOnly = true)
    fun verifyFlashcard(user: User, setId: Long, id: Long) {
        getVerifiedFlashcard(user, setId, id)
    }

    @Transactional(readOnly = true)
    fun verifyFlashcards(setId: Long, ids: List<Long>, flashcards: List<Flashcard>) {
        val flashcardIdSet = flashcards.map { it.id }.toHashSet()
        val missingIds = ids.filter { it !in flashcardIdSet }
        if (missingIds.isNotEmpty()) {
            throw HttpNotFoundException(ApiErrorCode.FLA404, "Flashcards with ids $missingIds not found")
        }

        flashcards.forEach { it.verifyRelation(setId) }
    }

    @Transactional(readOnly = true)
    fun getVerifiedUserTask(user: User, setId: Long, id: Long): UserTask {
        val flashcardSet = getVerifiedFlashcardSet(user, setId)
        val task = userTaskRepository.findById(id).getOrNull()
        if (task == null || task.flashcardSet.id != flashcardSet.id) {
            throw HttpNotFoundException(ApiErrorCode.UTN404, "Task $id not found in set $setId")
        }
        return task
    }
}
