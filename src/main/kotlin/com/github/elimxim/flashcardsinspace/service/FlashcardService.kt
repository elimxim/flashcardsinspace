package com.github.elimxim.flashcardsinspace.service

import com.github.elimxim.flashcardsinspace.entity.*
import com.github.elimxim.flashcardsinspace.entity.repository.FlashcardAudioRepository
import com.github.elimxim.flashcardsinspace.entity.repository.FlashcardPictureRepository
import com.github.elimxim.flashcardsinspace.entity.repository.FlashcardPictureThumbnailRepository
import com.github.elimxim.flashcardsinspace.entity.repository.FlashcardRepository
import com.github.elimxim.flashcardsinspace.shared.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.shared.exception.HttpNotFoundException
import com.github.elimxim.flashcardsinspace.shared.validation.RequestValidator
import com.github.elimxim.flashcardsinspace.user.checkVerified
import com.github.elimxim.flashcardsinspace.user.User
import com.github.elimxim.flashcardsinspace.util.verifyNoDuplicates
import com.github.elimxim.flashcardsinspace.util.verifyNotSuspended
import com.github.elimxim.flashcardsinspace.util.verifyRelation
import com.github.elimxim.flashcardsinspace.util.verifyUserHasAccess
import com.github.elimxim.flashcardsinspace.web.dto.*
import org.slf4j.LoggerFactory
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.ZonedDateTime

private val log = LoggerFactory.getLogger(FlashcardService::class.java)

@Service
class FlashcardService(
    private val flashcardRepository: FlashcardRepository,
    private val flashcardAudioRepository: FlashcardAudioRepository,
    private val flashcardPictureRepository: FlashcardPictureRepository,
    private val flashcardPictureThumbnailRepository: FlashcardPictureThumbnailRepository,
    private val requestValidator: RequestValidator,
    private val flashcardLaunchService: FlashcardLaunchService,
    private val verificationService: VerificationService,
) {
    @Transactional(readOnly = true)
    fun getAll(user: User, setId: Long, pageable: Pageable): Page<FlashcardDto> {
        log.info("Retrieving flashcards from set $setId")
        verificationService.verifyFlashcardSet(user, setId)
        return flashcardRepository.findAllByFlashcardSetId(setId, pageable).map { it.toDto() }
    }

    @Transactional
    fun add(user: User, setId: Long, request: FlashcardCreationRequest): FlashcardCreationResponse {
        log.info("Adding a new flashcard to set $setId")
        val flashcardSet = verificationService.getVerifiedFlashcardSet(user, setId)
        val validRequest = requestValidator.validate(request, FlashcardCreationRequest::toValid)
        val flashcard = flashcardRepository.save(newFlashcard(flashcardSet, validRequest).inWaitingRoom())
        return FlashcardCreationResponse(flashcard.toDto())
    }

    @Transactional
    fun addBulk(user: User, setId: Long, request: FlashcardBulkCreationRequest): FlashcardBulkCreationResponse {
        log.info("Adding flashcards in bulk to set $setId")
        val flashcardSet = verificationService.getVerifiedFlashcardSet(user, setId)
        val validRequest = requestValidator.validate(request, FlashcardBulkCreationRequest::toValid)
        val flashcards = flashcardRepository.saveAll(validRequest.requests.map {
            newFlashcard(flashcardSet, it).inWaitingRoom()
        })
        return FlashcardBulkCreationResponse(flashcards.map { it.toDto() })
    }

    fun launch(user: User, setId: Long, request: FlashcardLaunchRequest): FlashcardLaunchResponse {
        log.info("Launching ${request.ids?.size} flashcards to S1 in set $setId")
        val flashcardSet = verificationService.getVerifiedFlashcardSet(user, setId)
        val validRequest = requestValidator.validate(request, FlashcardLaunchRequest::toValid)
        return flashcardLaunchService.launch(user, flashcardSet, validRequest.ids)
    }

    @Transactional
    fun updateContent(user: User, setId: Long, id: Long, request: FlashcardContentUpdateRequest): FlashcardDto {
        log.info("Updating the content of flashcard $id in set $setId")
        val flashcard = verificationService.getVerifiedFlashcard(user, setId, id)
        val validRequest = requestValidator.validate(request, FlashcardContentUpdateRequest::toValid)
        return updateContent(flashcard, validRequest).toDto()
    }

    @Transactional
    fun updateContentBulk(
        user: User,
        setId: Long,
        request: FlashcardContentBulkUpdateRequest,
    ): FlashcardContentBulkUpdateResponse {
        log.info("Updating the content of ${request.items?.size} flashcards in bulk in set $setId")
        verificationService.verifyFlashcardSet(user, setId)
        val validRequest = requestValidator.validate(request, FlashcardContentBulkUpdateRequest::toValid)
        val ids = validRequest.items.map { it.id }

        verifyNoDuplicates(ids)

        val flashcardMap = getEntities(setId, ids).associateBy { it.id }
        val flashcards = validRequest.items.map { updateContent(flashcardMap.getValue(it.id), it.contentRequest) }
        return FlashcardContentBulkUpdateResponse(flashcards.map { it.toDto() })
    }

    @Transactional
    fun moveBack(user: User, setId: Long, request: FlashcardMoveBackRequest): FlashcardMoveBackResponse {
        log.info("Moving ${request.ids?.size} flashcards back to the Waiting Room in set $setId")
        val flashcardSet = verificationService.getVerifiedFlashcardSet(user, setId)
        val validRequest = requestValidator.validate(request, FlashcardMoveBackRequest::toValid)
        val flashcards = getEntities(setId, validRequest.ids)

        flashcardSet.verifyNotSuspended()

        val move = ValidFlashcardReviewUpdateRequest(validRequest.reviewDate, FlashcardStage.SP, FlashcardStage.WR)
        val updatedFlashcards = flashcards.map {
            if (it.stage == FlashcardStage.SP) moveToStage(it, move) else it
        }
        return FlashcardMoveBackResponse(updatedFlashcards.map { it.toDto() })
    }

    private fun updateContent(flashcard: Flashcard, request: ValidFlashcardContentUpdateRequest): Flashcard {
        val frontSide = request.frontSide ?: flashcard.frontSide
        val backSide = request.backSide ?: flashcard.backSide

        if (frontSide == flashcard.frontSide && backSide == flashcard.backSide) return flashcard

        flashcard.frontSide = frontSide
        flashcard.backSide = backSide
        flashcard.lastUpdatedAt = ZonedDateTime.now()

        return flashcardRepository.save(flashcard)
    }

    fun moveToStage(flashcard: Flashcard, request: ValidFlashcardReviewUpdateRequest): Flashcard {
        val review = request.toEntity()

        if (isAlreadyApplied(flashcard, request)) return flashcard

        flashcard.stage = request.toStage
        flashcard.lastReviewDate = review.reviewDate

        if (request.toStage == FlashcardStage.S1) {
            flashcard.timesAttempted += 1
        }

        return addReview(flashcard, review)
    }

    fun addReview(flashcard: Flashcard, review: ReviewInfo): Flashcard {
        flashcard.timesReviewed += 1
        flashcard.reviewHistory = ReviewHistory((flashcard.reviewHistory.history + review).toMutableList())
        flashcard.lastUpdatedAt = ZonedDateTime.now()

        return flashcardRepository.save(flashcard)
    }

    private fun isAlreadyApplied(flashcard: Flashcard, request: ValidFlashcardReviewUpdateRequest): Boolean =
        flashcard.stage == request.toStage && flashcard.lastReviewDate == request.reviewDate

    @Transactional
    fun remove(user: User, setId: Long, id: Long) {
        log.info("Removing flashcard $id from set $setId")
        user.checkVerified()
        val flashcard = getEntity(id)
        flashcard.verifyRelation(setId)
        flashcard.flashcardSet.verifyUserHasAccess(user)
        removeAll(listOf(flashcard))
    }

    @Transactional
    fun removeBulk(user: User, setId: Long, request: FlashcardBulkRemovalRequest) {
        log.info("Removing ${request.ids?.size} flashcards in bulk from set $setId")
        verificationService.verifyFlashcardSet(user, setId)
        val validRequest = requestValidator.validate(request, FlashcardBulkRemovalRequest::toValid)
        removeAll(getEntities(setId, validRequest.ids))
    }

    private fun removeAll(flashcards: List<Flashcard>) {
        val ids = flashcards.map { it.id }
        flashcardAudioRepository.deleteByFlashcardIdIn(ids)
        flashcardPictureThumbnailRepository.deleteByFlashcardIdIn(ids)
        flashcardPictureRepository.deleteByFlashcardIdIn(ids)
        flashcardRepository.deleteAll(flashcards)
    }

    @Transactional(readOnly = true)
    fun getEntity(id: Long): Flashcard =
        flashcardRepository.findById(id).orElseThrow {
            HttpNotFoundException(ApiErrorCode.FLA404, "Flashcard with id $id not found")
        }

    @Transactional(readOnly = true)
    fun getEntities(setId: Long, ids: List<Long>): List<Flashcard> {
        val flashcards = flashcardRepository.findAllById(ids)
        verificationService.verifyFlashcards(setId, ids, flashcards)
        return flashcards
    }
}

private fun newFlashcard(flashcardSet: FlashcardSet, request: ValidFlashcardCreationRequest) =
    Flashcard(
        frontSide = request.frontSide,
        backSide = request.backSide,
        stage = request.stage,
        timesReviewed = 0,
        creationDate = request.creationDate,
        flashcardSet = flashcardSet,
    )

private fun Flashcard.inWaitingRoom() = this.apply { stage = FlashcardStage.WR }
