package com.github.elimxim.flashcardsinspace.service

import com.github.elimxim.flashcardsinspace.entity.*
import com.github.elimxim.flashcardsinspace.entity.repository.ReviewSessionRepository
import com.github.elimxim.flashcardsinspace.flashcards.chrono.ChronoService
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardSet
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardSetService
import com.github.elimxim.flashcardsinspace.flashcards.verifyUserCanUse
import com.github.elimxim.flashcardsinspace.shared.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.shared.exception.HttpBadRequestException
import com.github.elimxim.flashcardsinspace.shared.exception.HttpNotFoundException
import com.github.elimxim.flashcardsinspace.shared.util.executeNotNull
import com.github.elimxim.flashcardsinspace.shared.validation.RequestValidator
import com.github.elimxim.flashcardsinspace.shared.withFlashcardSetLock
import com.github.elimxim.flashcardsinspace.user.checkVerified
import com.github.elimxim.flashcardsinspace.user.User
import com.github.elimxim.flashcardsinspace.util.addQuizMetadata
import com.github.elimxim.flashcardsinspace.util.addSelectedMetadata
import com.github.elimxim.flashcardsinspace.util.updateQuizMetadata
import com.github.elimxim.flashcardsinspace.web.dto.*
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
    transactionManager: PlatformTransactionManager,
) {
    private val transactionTemplate = TransactionTemplate(transactionManager)

    @Transactional
    fun createReviewSession(user: User, setId: Long, request: ReviewSessionCreateRequest): ReviewSessionDto {
        log.info("Creating a new review session for set $setId")
        user.checkVerified()
        val flashcardSet = flashcardSetService.getEntity(setId)
        flashcardSet.verifyUserCanUse(user)

        val validRequest = requestValidator.validate(request, ReviewSessionCreateRequest::toValid)
        val session = createNewReviewSession(flashcardSet, validRequest)
        when (session.type) {
            ReviewSessionType.QUIZ -> addQuizMetadata(session, validRequest)
            ReviewSessionType.SELECTED -> addSelectedMetadata(session, validRequest)
            else -> {}
        }
        val savedSession = reviewSessionRepository.save(session)
        return savedSession.toDto()
    }

    fun updateReviewSession(user: User, setId: Long, id: Long, request: ReviewSessionUpdateRequest): ReviewSessionDto {
        val validRequest = requestValidator.validate(request, ReviewSessionUpdateRequest::toValid)
        return withFlashcardSetLock(setId) {
            transactionTemplate.executeNotNull { updateReviewSession(user, setId, id, validRequest) }
        }
    }

    /** The caller holds the lock of the set, or simultaneous updates overwrite each other */
    @Transactional
    fun updateReviewSession(
        user: User,
        setId: Long,
        id: Long,
        validRequest: ValidReviewSessionUpdateRequest,
    ): ReviewSessionDto {
        log.info("Updating review session $id for set $setId")
        val session = getVerifiedSession(user, setId, id)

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
        user: User, setId: Long, parentId: Long,
        request: ReviewSessionCreateRequest
    ): ReviewSessionDto = withFlashcardSetLock(setId) {
        transactionTemplate.executeNotNull { createChildInTransaction(user, setId, parentId, request) }
    }

    private fun createChildInTransaction(
        user: User, setId: Long, parentId: Long,
        request: ReviewSessionCreateRequest
    ): ReviewSessionDto {
        log.info("Creating a child review session of $parentId for set $setId")
        val parentSession = getVerifiedSession(user, setId, parentId)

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
    fun getReviewSession(user: User, setId: Long, id: Long): ReviewSessionDto {
        log.info("Getting review session $id for set $setId")
        return getVerifiedSession(user, setId, id).toDto()
    }

    @Transactional(readOnly = true)
    fun getLatestUncompletedQuizSession(user: User, setId: Long): ReviewSessionDto? {
        log.info("Getting latest uncompleted review session for set $setId")
        user.checkVerified()
        val flashcardSet = flashcardSetService.getEntity(setId)
        flashcardSet.verifyUserCanUse(user)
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

    @Transactional(readOnly = true)
    fun getEntity(setId: Long, id: Long): ReviewSession {
        return reviewSessionRepository.findById(id).filter { it.flashcardSet.id == setId }.orElseThrow {
            HttpNotFoundException(ApiErrorCode.RES404, "Review session $id of flashcard set $setId not found")
        }
    }

    private fun getVerifiedSession(user: User, setId: Long, id: Long): ReviewSession {
        user.checkVerified()
        val session = getEntity(setId, id)
        session.flashcardSet.verifyUserCanUse(user)
        return session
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
