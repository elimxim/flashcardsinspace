package com.github.elimxim.flashcardsinspace.review

import com.github.elimxim.flashcardsinspace.flashcards.FlashcardRepository
import com.github.elimxim.flashcardsinspace.flashcards.chrono.ChronoService
import com.github.elimxim.flashcardsinspace.flashcards.set.FlashcardSet
import com.github.elimxim.flashcardsinspace.flashcards.set.FlashcardSetService
import com.github.elimxim.flashcardsinspace.flashcards.set.verifyNotSuspended
import com.github.elimxim.flashcardsinspace.flashcards.set.verifyNotArchived
import com.github.elimxim.flashcardsinspace.review.metadata.addQuizMetadata
import com.github.elimxim.flashcardsinspace.review.metadata.addSelectedMetadata
import com.github.elimxim.flashcardsinspace.review.metadata.updateQuizMetadata
import com.github.elimxim.flashcardsinspace.shared.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.shared.exception.HttpBadRequestException
import com.github.elimxim.flashcardsinspace.shared.exception.HttpNotFoundException
import com.github.elimxim.flashcardsinspace.shared.util.executeNotNull
import com.github.elimxim.flashcardsinspace.shared.validation.RequestValidator
import com.github.elimxim.flashcardsinspace.shared.withFlashcardSetLock
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.ZonedDateTime
import kotlin.jvm.optionals.getOrNull
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionTemplate

private val log = LoggerFactory.getLogger(ReviewSessionService::class.java)

@Service
class ReviewSessionService(
    private val requestValidator: RequestValidator,
    private val flashcardSetService: FlashcardSetService,
    private val chronoService: ChronoService,
    private val reviewSessionRepository: ReviewSessionRepository,
    private val flashcardRepository: FlashcardRepository,
    transactionManager: PlatformTransactionManager,
) {
    private val transactionTemplate = TransactionTemplate(transactionManager)

    @Transactional
    fun createReviewSession(setId: Long, request: ReviewSessionCreateRequest): ReviewSessionDto {
        log.info("Creating a new review session for set $setId")
        val flashcardSet = flashcardSetService.getEntity(setId)

        val validRequest = requestValidator.validate(request, ReviewSessionCreateRequest::toValid)
        verifyNoForeignFlashcards(setId, validRequest.metadata.quizFlashcardIds())

        if (validRequest.type == ReviewSessionType.LIGHTSPEED) flashcardSet.verifyNotSuspended()

        val session = createNewReviewSession(flashcardSet, validRequest)
        when (session.type) {
            ReviewSessionType.QUIZ -> addQuizMetadata(session, validRequest)
            ReviewSessionType.SELECTED -> addSelectedMetadata(session, validRequest)
            else -> {}
        }
        val savedSession = reviewSessionRepository.save(session)
        return savedSession.toDto()
    }

    fun updateReviewSession(setId: Long, id: Long, request: ReviewSessionUpdateRequest): ReviewSessionDto? {
        val validRequest = requestValidator.validate(request, ReviewSessionUpdateRequest::toValid)
        return withFlashcardSetLock(setId) {
            transactionTemplate.execute {
                if (validRequest.finished && getEntity(setId, id).finishedAt != null) {
                    log.info("Review session $id is already finished")
                    null
                } else updateReviewSession(setId, id, validRequest)
            }
        }
    }

    /** The caller holds the lock of the set, or simultaneous updates overwrite each other, and has a transaction */
    fun updateReviewSession(
        setId: Long,
        id: Long,
        validRequest: ValidReviewSessionUpdateRequest,
    ): ReviewSessionDto {
        log.info("Updating review session $id for set $setId")
        val session = getEntity(setId, id)
        verifyNoForeignFlashcards(setId, validRequest.flashcardIds + validRequest.metadata.quizFlashcardIds())

        val changed = mergeReviewSession(session, validRequest)
        if (changed) {
            session.lastUpdatedAt = ZonedDateTime.now()
            val updatedSession = reviewSessionRepository.save(session)
            return updatedSession.toDto()
        }
        return session.toDto()
    }

    private fun mergeReviewSession(session: ReviewSession, request: ValidReviewSessionUpdateRequest): Boolean {
        var changed = false
        if (request.elapsedTime > session.elapsedTime) {
            session.elapsedTime = request.elapsedTime
            changed = true
        }

        if (request.flashcardIds.isNotEmpty()) {
            val sessionFlashcardIds = session.flashcardIds?.toSet() ?: emptySet()
            val totalFlashcardIds = sessionFlashcardIds + request.flashcardIds
            session.flashcardIds = totalFlashcardIds.toLongArray()
            changed = changed || sessionFlashcardIds.size != totalFlashcardIds.size
        }

        if (request.finished) {
            if (session.finishedAt != null) {
                throw HttpBadRequestException(ApiErrorCode.SAF400, "Review session ${session.id} is already finished")
            }
            session.finishedAt = ZonedDateTime.now()
            changed = true
        }

        if (session.type == ReviewSessionType.QUIZ) {
            if (updateQuizMetadata(session, request.metadata)) {
                changed = true
            }
        }

        return changed
    }

    /** A child that isn't finished yet is returned again, so a repeated request doesn't add another one */
    fun createChildReviewSession(
        setId: Long, parentId: Long,
        request: ReviewSessionCreateRequest
    ): ReviewSessionDto = withFlashcardSetLock(setId) {
        transactionTemplate.executeNotNull { createChildInTransaction(setId, parentId, request) }
    }

    private fun createChildInTransaction(
        setId: Long, parentId: Long,
        request: ReviewSessionCreateRequest
    ): ReviewSessionDto {
        log.info("Creating a child review session of $parentId for set $setId")
        val parentSession = getEntity(setId, parentId)

        val validRequest = requestValidator.validate(request, ReviewSessionCreateRequest::toValid)
        if (validRequest.type != parentSession.type) {
            throw HttpBadRequestException(
                ApiErrorCode.STM400,
                "Child session type ${validRequest.type} is not the same as parent session type ${parentSession.type}"
            )
        }

        reviewSessionRepository.findFirstByParentSessionIdAndFinishedAtIsNullOrderByIdDesc(parentId)?.let {
            log.info("Review session $parentId already has a child ${it.id}")
            return it.toDto()
        }

        if (parentSession.finishedAt == null) {
            parentSession.finishedAt = ZonedDateTime.now()
        }

        val session = createNewReviewSession(parentSession.flashcardSet, validRequest).apply {
            parentSessionId = parentSession.id
        }

        if (session.type == ReviewSessionType.QUIZ) {
            addQuizMetadata(session, validRequest, parentSession)
        }
        val savedSession = reviewSessionRepository.save(session)
        log.info("Created child review session ${savedSession.id} of $parentId for set $setId")
        return savedSession.toDto()
    }

    @Transactional(readOnly = true)
    fun getReviewSession(setId: Long, id: Long): ReviewSessionDto {
        log.info("Getting review session $id for set $setId")
        return getEntity(setId, id).toDto()
    }

    @Transactional(readOnly = true)
    fun getLatestUncompletedQuizSession(setId: Long): ReviewSessionDto? {
        log.info("Getting latest uncompleted review session for set $setId")
        val latestUncompletedSession = reviewSessionRepository
            .findLatestQuizSessionWithoutChildren(setId, 30)
            .filter {
                val meta = it.metadata
                if (meta == null || meta !is QuizMetadata) return@filter false

                val currRoundNotFinishedYet = (it.flashcardIds?.size ?: 0) < meta.currRoundFlashcardIds.size
                val nextRoundNotStartedYet = meta.nextRoundFlashcardIds.isNotEmpty()

                currRoundNotFinishedYet || nextRoundNotStartedYet
            }

        return latestUncompletedSession.getOrNull()?.toDto()
    }

    fun getEntity(setId: Long, id: Long): ReviewSession {
        val session = reviewSessionRepository.findByIdAndFlashcardSetId(id, setId)
            ?: throw HttpNotFoundException(ApiErrorCode.RES404, "Review session $id of flashcard set $setId not found")
        session.flashcardSet.verifyNotArchived()
        return session
    }

    private fun verifyNoForeignFlashcards(setId: Long, ids: Set<Long>) {
        if (ids.isEmpty()) return
        val foreignIds = flashcardRepository.findIdsInOtherSets(ids, setId)
        if (foreignIds.isNotEmpty()) {
            throw HttpNotFoundException(ApiErrorCode.FLA404, "Flashcards $foreignIds of flashcard set $setId not found")
        }
    }

    private fun createNewReviewSession(
        flashcardSet: FlashcardSet,
        request: ValidReviewSessionCreateRequest
    ): ReviewSession {
        return ReviewSession(
            type = request.type,
            flashcardIds = null,
            elapsedTime = 0,
            startedAt = ZonedDateTime.now(),
            flashcardSet = flashcardSet,
            reviewDay = chronoService.getEntity(flashcardSet.id, request.chronodayId),
        )
    }

}

private fun ValidReviewSessionMetadata?.quizFlashcardIds(): Set<Long> =
    if (this is ValidQuizMetadata) currRoundFlashcardIds + nextRoundFlashcardIds else emptySet()
