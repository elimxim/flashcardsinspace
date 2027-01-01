package com.github.elimxim.flashcardsinspace.flashcards

import com.github.elimxim.flashcardsinspace.flashcards.audio.FlashcardAudioRepository
import com.github.elimxim.flashcardsinspace.flashcards.picture.FlashcardPictureRepository
import com.github.elimxim.flashcardsinspace.flashcards.picture.FlashcardPictureThumbnailRepository
import com.github.elimxim.flashcardsinspace.flashcards.set.FlashcardSet
import com.github.elimxim.flashcardsinspace.flashcards.set.FlashcardSetService
import com.github.elimxim.flashcardsinspace.flashcards.set.verifyNoDuplicates
import com.github.elimxim.flashcardsinspace.shared.validation.RequestValidator
import com.github.elimxim.flashcardsinspace.shared.validation.verifyOffset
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
    private val flashcardSetService: FlashcardSetService,
) {
    @Transactional(readOnly = true)
    fun getAll(setId: Long, pageable: Pageable): Page<FlashcardDto> {
        log.info("Retrieving flashcards from set $setId")
        pageable.verifyOffset()
        return flashcardRepository.findAllByFlashcardSetIdAndDraftFalse(setId, pageable).map { it.toDto() }
    }

    @Transactional
    fun add(setId: Long, request: FlashcardCreationRequest): FlashcardCreationResponse {
        log.info("Adding a new flashcard to set $setId")
        val flashcardSet = flashcardSetService.getEntity(setId)
        val validRequest = requestValidator.validate(request, FlashcardCreationRequest::toValid)
        val flashcard = flashcardRepository.save(newFlashcard(flashcardSet, validRequest).inWaitingRoom())
        return FlashcardCreationResponse(flashcard.toDto())
    }

    @Transactional
    fun addBulk(setId: Long, request: FlashcardBulkCreationRequest): FlashcardBulkCreationResponse {
        log.info("Adding flashcards in bulk to set $setId")
        val flashcardSet = flashcardSetService.getEntity(setId)
        val validRequest = requestValidator.validate(request, FlashcardBulkCreationRequest::toValid)
        val flashcards = flashcardRepository.saveAll(validRequest.requests.map {
            newFlashcard(flashcardSet, it).inWaitingRoom()
        })
        return FlashcardBulkCreationResponse(flashcards.map { it.toDto() })
    }

    @Transactional
    fun publish(setId: Long, id: Long) {
        log.info("Publishing flashcard $id in set $setId")
        val flashcard = flashcardRepository.getInSet(setId, id, draftAllowed = true)
        flashcard.draft = false
        flashcardRepository.save(flashcard)
    }

    fun launch(setId: Long, request: FlashcardLaunchRequest): FlashcardLaunchResponse {
        log.info("Launching ${request.ids?.size} flashcards to S1 in set $setId")
        val validRequest = requestValidator.validate(request, FlashcardLaunchRequest::toValid)
        return flashcardLaunchService.launch(setId, validRequest.ids)
    }

    @Transactional
    fun updateContent(setId: Long, id: Long, request: FlashcardContentUpdateRequest): FlashcardDto {
        log.info("Updating the content of flashcard $id in set $setId")
        val flashcard = flashcardRepository.getInSet(setId, id, draftAllowed = true)
        val validRequest = requestValidator.validate(request, FlashcardContentUpdateRequest::toValid)
        return updateContent(flashcard, validRequest).toDto()
    }

    @Transactional
    fun updateContentBulk(
        setId: Long,
        request: FlashcardContentBulkUpdateRequest,
    ): FlashcardContentBulkUpdateResponse {
        log.info("Updating the content of ${request.items?.size} flashcards in bulk in set $setId")
        val validRequest = requestValidator.validate(request, FlashcardContentBulkUpdateRequest::toValid)
        val ids = validRequest.items.map { it.id }

        ids.verifyNoDuplicates()

        val flashcardMap = flashcardRepository.getAllInSet(setId, ids).associateBy { it.id }
        val flashcards = validRequest.items.map { updateContent(flashcardMap.getValue(it.id), it.contentRequest) }
        return FlashcardContentBulkUpdateResponse(flashcards.map { it.toDto() })
    }

    @Transactional
    fun moveBack(setId: Long, request: FlashcardMoveBackRequest): FlashcardMoveBackResponse {
        log.info("Moving ${request.ids?.size} flashcards back to the Waiting Room in set $setId")
        val validRequest = requestValidator.validate(request, FlashcardMoveBackRequest::toValid)
        val flashcards = flashcardRepository.getAllInSet(setId, validRequest.ids)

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
    fun remove(setId: Long, id: Long) {
        log.info("Removing flashcard $id from set $setId")
        removeAll(listOf(flashcardRepository.getInSet(setId, id)))
    }

    @Transactional
    fun removeBulk(setId: Long, request: FlashcardBulkRemovalRequest) {
        log.info("Removing ${request.ids?.size} flashcards in bulk from set $setId")
        val validRequest = requestValidator.validate(request, FlashcardBulkRemovalRequest::toValid)
        removeAll(flashcardRepository.getAllInSet(setId, validRequest.ids))
    }

    private fun removeAll(flashcards: List<Flashcard>) {
        val ids = flashcards.map { it.id }
        flashcardAudioRepository.deleteByFlashcardIdIn(ids)
        flashcardPictureThumbnailRepository.deleteByFlashcardIdIn(ids)
        flashcardPictureRepository.deleteByFlashcardIdIn(ids)
        flashcardRepository.deleteAll(flashcards)
    }
}

private fun newFlashcard(flashcardSet: FlashcardSet, request: ValidFlashcardCreationRequest) =
    Flashcard(
        frontSide = request.frontSide,
        backSide = request.backSide,
        stage = request.stage,
        draft = request.draft,
        timesReviewed = 0,
        creationDate = request.creationDate,
        flashcardSet = flashcardSet,
    )

private fun Flashcard.inWaitingRoom() = this.apply { stage = FlashcardStage.WR }
