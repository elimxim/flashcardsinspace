package com.github.elimxim.flashcardsinspace.service

import com.github.elimxim.flashcardsinspace.entity.ReviewSessionType
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardService
import com.github.elimxim.flashcardsinspace.flashcards.toDto
import com.github.elimxim.flashcardsinspace.flashcards.toEntity
import com.github.elimxim.flashcardsinspace.flashcards.VerificationService
import com.github.elimxim.flashcardsinspace.flashcards.verifyNoDuplicates
import com.github.elimxim.flashcardsinspace.flashcards.verifyNotSuspended
import com.github.elimxim.flashcardsinspace.shared.exception.HttpInvalidRequestFieldsException
import com.github.elimxim.flashcardsinspace.shared.util.executeNotNull
import com.github.elimxim.flashcardsinspace.shared.validation.RequestValidator
import com.github.elimxim.flashcardsinspace.shared.withFlashcardSetLock
import com.github.elimxim.flashcardsinspace.user.User
import com.github.elimxim.flashcardsinspace.web.dto.*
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
    private val verificationService: VerificationService,
    transactionManager: PlatformTransactionManager,
) {
    private val transactionTemplate = TransactionTemplate(transactionManager)

    fun updateInSession(
        user: User,
        setId: Long,
        id: Long,
        sessionId: Long,
        request: FlashcardSessionUpdateRequest,
    ): FlashcardSessionUpdateResponse = withFlashcardSetLock(setId) {
        transactionTemplate.executeNotNull { updateInTransaction(user, setId, id, sessionId, request) }
    }

    private fun updateInTransaction(
        user: User,
        setId: Long,
        id: Long,
        sessionId: Long,
        request: FlashcardSessionUpdateRequest,
    ): FlashcardSessionUpdateResponse {
        log.info("Updating flashcard $id in set $setId, session $sessionId")
        val flashcard = verificationService.getVerifiedFlashcard(user, setId, id)
        val validRequest = requestValidator.validate(request, FlashcardSessionUpdateRequest::toValid)

        verifySessionHasFlashcards(validRequest.sessionRequest, listOf(id))
        flashcard.flashcardSet.verifyNotSuspended()

        val updatedFlashcard = flashcardService.moveToStage(flashcard, validRequest.reviewRequest)
        val session = reviewSessionService.updateReviewSession(user, setId, sessionId, validRequest.sessionRequest)
        return FlashcardSessionUpdateResponse(updatedFlashcard.toDto(), session)
    }

    fun updateInSessionBulk(
        user: User,
        setId: Long,
        sessionId: Long,
        request: FlashcardSessionBulkUpdateRequest,
    ): FlashcardSessionBulkUpdateResponse = withFlashcardSetLock(setId) {
        transactionTemplate.executeNotNull { updateBulkInTransaction(user, setId, sessionId, request) }
    }

    private fun updateBulkInTransaction(
        user: User,
        setId: Long,
        sessionId: Long,
        request: FlashcardSessionBulkUpdateRequest,
    ): FlashcardSessionBulkUpdateResponse {
        log.info("Updating ${request.items?.size} flashcards in bulk in set $setId, session $sessionId")
        val flashcardSet = verificationService.getVerifiedFlashcardSet(user, setId)
        val validRequest = requestValidator.validate(request, FlashcardSessionBulkUpdateRequest::toValid)
        val ids = validRequest.items.map { it.id }

        verifyNoDuplicates(ids)
        verifySessionHasFlashcards(validRequest.sessionRequest, ids)

        val reviewSession = reviewSessionService.getEntity(setId, sessionId)
        val isLightspeed = reviewSession.type == ReviewSessionType.LIGHTSPEED

        if (isLightspeed) flashcardSet.verifyNotSuspended()

        val flashcardMap = flashcardService.getEntities(setId, ids).associateBy { it.id }
        val reviewedIds = reviewSession.flashcardIds?.toSet() ?: emptySet()
        val flashcards = validRequest.items.map {
            val flashcard = flashcardMap.getValue(it.id)
            when {
                isLightspeed -> flashcardService.moveToStage(flashcard, it.reviewRequest)
                it.id in reviewedIds -> flashcard // counted once per session, as PUTs are retried
                else -> flashcardService.addReview(flashcard, it.reviewRequest.toEntity())
            }
        }
        val session = reviewSessionService.updateReviewSession(user, setId, sessionId, validRequest.sessionRequest)
        return FlashcardSessionBulkUpdateResponse(flashcards.map { it.toDto() }, session)
    }

    private fun verifySessionHasFlashcards(request: ValidReviewSessionUpdateRequest, ids: List<Long>) {
        val missingIds = ids - request.flashcardIds
        if (missingIds.isNotEmpty()) {
            throw HttpInvalidRequestFieldsException(
                listOf("flashcardIds"),
                "The session update doesn't have the updated flashcards $missingIds",
            )
        }
    }
}
