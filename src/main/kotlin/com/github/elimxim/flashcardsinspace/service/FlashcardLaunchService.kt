package com.github.elimxim.flashcardsinspace.service

import com.github.elimxim.flashcardsinspace.entity.FlashcardSet
import com.github.elimxim.flashcardsinspace.entity.FlashcardStage
import com.github.elimxim.flashcardsinspace.entity.User
import com.github.elimxim.flashcardsinspace.entity.isNotStarted
import com.github.elimxim.flashcardsinspace.entity.repository.FlashcardRepository
import com.github.elimxim.flashcardsinspace.shared.withFlashcardSetLock
import com.github.elimxim.flashcardsinspace.util.verifyNotSuspended
import com.github.elimxim.flashcardsinspace.web.dto.FlashcardLaunchResponse
import com.github.elimxim.flashcardsinspace.web.dto.toDto
import org.springframework.stereotype.Service
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.TransactionDefinition
import org.springframework.transaction.support.TransactionTemplate
import java.time.ZonedDateTime

@Service
class FlashcardLaunchService(
    private val flashcardSetInitService: FlashcardSetInitService,
    private val flashcardRepository: FlashcardRepository,
    private val verificationService: VerificationService,
    transactionManager: PlatformTransactionManager,
) {
    private val transactionTemplate = TransactionTemplate(transactionManager).apply {
        propagationBehavior = TransactionDefinition.PROPAGATION_REQUIRES_NEW
    }

    /**
     * Moves flashcards from the Waiting Room to S1; the first launch starts the set.
     * Flashcards that already left the Waiting Room (e.g. the launch schedule moved them) are
     * skipped: the response returns every requested flashcard as it is now, so a
     * client with a stale Waiting Room catches up instead of failing.
     *
     * The transaction commits before the lock is released, so the next launch sees
     * the set started and two launches can't both start it.
     */
    fun launch(user: User, flashcardSet: FlashcardSet, ids: List<Long>): FlashcardLaunchResponse {
        return withFlashcardSetLock(flashcardSet.id) {
            checkNotNull(transactionTemplate.execute { launchInTransaction(user, flashcardSet.id, ids) })
        }
    }

    private fun launchInTransaction(user: User, setId: Long, ids: List<Long>): FlashcardLaunchResponse {
        val flashcardSet = verificationService.getVerifiedFlashcardSet(user, setId)
        flashcardSet.verifyNotSuspended()

        val flashcards = flashcardRepository.findAllById(ids)
        verificationService.verifyFlashcards(setId, ids, flashcards)
        val waiting = flashcards.filter { it.stage == FlashcardStage.WR }
        if (waiting.isEmpty()) {
            return FlashcardLaunchResponse(
                flashcards = flashcards.map { it.toDto() },
                launchedIds = emptyList(),
                initialized = false,
            )
        }

        val initialized = flashcardSet.isNotStarted()
        if (initialized) {
            flashcardSetInitService.init(flashcardSet)
        }

        val now = ZonedDateTime.now()
        waiting.forEach {
            it.stage = FlashcardStage.S1
            it.lastUpdatedAt = now
        }
        flashcardRepository.saveAll(waiting)

        return FlashcardLaunchResponse(
            flashcards = flashcards.map { it.toDto() },
            launchedIds = waiting.map { it.id },
            initialized = initialized,
        )
    }
}
