package com.github.elimxim.flashcardsinspace.review

import com.github.elimxim.flashcardsinspace.flashcards.FlashcardRepository
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardService
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardStage
import com.github.elimxim.flashcardsinspace.flashcards.getAllInSet
import com.github.elimxim.flashcardsinspace.flashcards.getInSet
import com.github.elimxim.flashcardsinspace.flashcards.toDto
import com.github.elimxim.flashcardsinspace.flashcards.toEntity
import com.github.elimxim.flashcardsinspace.flashcards.set.verifyNoDuplicates
import com.github.elimxim.flashcardsinspace.flashcards.set.verifyNotSuspended
import com.github.elimxim.flashcardsinspace.shared.exception.HttpInvalidRequestFieldsException
import com.github.elimxim.flashcardsinspace.shared.util.executeNotNull
import com.github.elimxim.flashcardsinspace.shared.validation.RequestValidator
import com.github.elimxim.flashcardsinspace.shared.withFlashcardSetLock
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionTemplate

private val log = LoggerFactory.getLogger(FlashcardReviewService::class.java)

@Service
class FlashcardReviewService(
    private val requestValidator: RequestValidator,
    private val flashcardService: FlashcardService,
    private val reviewSessionService: ReviewSessionService,
    private val flashcardRepository: FlashcardRepository,
    transactionManager: PlatformTransactionManager,
) {
    private val transactionTemplate = TransactionTemplate(transactionManager)

    fun updateInSession(
        setId: Long,
        id: Long,
        sessionId: Long,
        request: FlashcardSessionUpdateRequest,
    ): FlashcardSessionUpdateResponse = withFlashcardSetLock(setId) {
        transactionTemplate.executeNotNull { updateInTransaction(setId, id, sessionId, request) }
    }

    private fun updateInTransaction(
        setId: Long,
        id: Long,
        sessionId: Long,
        request: FlashcardSessionUpdateRequest,
    ): FlashcardSessionUpdateResponse {
        log.info("Updating flashcard $id in set $setId, session $sessionId")
        val flashcard = flashcardRepository.getInSet(setId, id)
        val validRequest = requestValidator.validate(request, FlashcardSessionUpdateRequest::toValid)

        checkSessionHasFlashcards(validRequest.sessionRequest, listOf(id))
        val move = validRequest.reviewRequest
        val isMoveBack = move.fromStage == FlashcardStage.SP && move.toStage == FlashcardStage.WR
        if (!isMoveBack) flashcard.flashcardSet.verifyNotSuspended()

        val updatedFlashcard = flashcardService.moveToStage(flashcard, move)
        val session = reviewSessionService.updateReviewSession(setId, sessionId, validRequest.sessionRequest)
        return FlashcardSessionUpdateResponse(updatedFlashcard.toDto(), session)
    }

    fun updateInSessionBulk(
        setId: Long,
        sessionId: Long,
        request: FlashcardSessionBulkUpdateRequest,
    ): FlashcardSessionBulkUpdateResponse = withFlashcardSetLock(setId) {
        transactionTemplate.executeNotNull { updateBulkInTransaction(setId, sessionId, request) }
    }

    private fun updateBulkInTransaction(
        setId: Long,
        sessionId: Long,
        request: FlashcardSessionBulkUpdateRequest,
    ): FlashcardSessionBulkUpdateResponse {
        log.info("Updating ${request.items?.size} flashcards in bulk in set $setId, session $sessionId")
        val validRequest = requestValidator.validate(request, FlashcardSessionBulkUpdateRequest::toValid)
        val ids = validRequest.items.map { it.id }

        ids.verifyNoDuplicates()
        checkSessionHasFlashcards(validRequest.sessionRequest, ids)

        val reviewSession = reviewSessionService.getEntity(setId, sessionId)
        val isLightspeed = reviewSession.type == ReviewSessionType.LIGHTSPEED

        if (isLightspeed) reviewSession.flashcardSet.verifyNotSuspended()

        val flashcardMap = flashcardRepository.getAllInSet(setId, ids).associateBy { it.id }
        val reviewedIds = reviewSession.flashcardIds?.toSet() ?: emptySet()
        val flashcards = validRequest.items.map {
            val flashcard = flashcardMap.getValue(it.id)
            when {
                isLightspeed -> flashcardService.moveToStage(flashcard, it.reviewRequest)
                it.id in reviewedIds -> flashcard // counted once per session, as PUTs are retried
                else -> flashcardService.addReview(flashcard, it.reviewRequest.toEntity())
            }
        }
        val session = reviewSessionService.updateReviewSession(setId, sessionId, validRequest.sessionRequest)
        return FlashcardSessionBulkUpdateResponse(flashcards.map { it.toDto() }, session)
    }

    private fun checkSessionHasFlashcards(request: ValidReviewSessionUpdateRequest, ids: List<Long>) {
        val missingIds = ids - request.flashcardIds
        if (missingIds.isNotEmpty()) {
            throw HttpInvalidRequestFieldsException(
                listOf("flashcardIds"),
                "The session update doesn't have the updated flashcards $missingIds",
            )
        }
    }
}
