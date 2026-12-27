package com.github.elimxim.flashcardsinspace.flashcards.set

import com.github.elimxim.flashcardsinspace.flashcards.FlashcardRepository
import com.github.elimxim.flashcardsinspace.flashcards.audio.FlashcardAudioRepository
import com.github.elimxim.flashcardsinspace.flashcards.chrono.Chronoday
import com.github.elimxim.flashcardsinspace.flashcards.chrono.ChronodayStatus
import com.github.elimxim.flashcardsinspace.flashcards.picture.FlashcardPictureRepository
import com.github.elimxim.flashcardsinspace.flashcards.picture.FlashcardPictureThumbnailRepository
import com.github.elimxim.flashcardsinspace.flashcards.verifyUserCanUse
import com.github.elimxim.flashcardsinspace.flashcards.verifyUserHasAccess
import com.github.elimxim.flashcardsinspace.language.LanguageService
import com.github.elimxim.flashcardsinspace.shared.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.shared.exception.HttpInvalidRequestFieldsException
import com.github.elimxim.flashcardsinspace.shared.exception.HttpNotFoundException
import com.github.elimxim.flashcardsinspace.shared.validation.RequestValidator
import com.github.elimxim.flashcardsinspace.user.User
import com.github.elimxim.flashcardsinspace.user.checkVerified
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.ZoneId
import java.time.ZonedDateTime

private val log = LoggerFactory.getLogger(FlashcardSetService::class.java)

private const val ARCHIVE_THRESHOLD = 30

@Service
class FlashcardSetService(
    private val flashcardSetRepository: FlashcardSetRepository,
    private val flashcardRepository: FlashcardRepository,
    private val flashcardAudioRepository: FlashcardAudioRepository,
    private val flashcardPictureRepository: FlashcardPictureRepository,
    private val flashcardPictureThumbnailRepository: FlashcardPictureThumbnailRepository,
    private val languageService: LanguageService,
    private val requestValidator: RequestValidator,
    private val flashcardSetCleanups: List<FlashcardSetCleanup>,
) {
    @Transactional(readOnly = true)
    fun getAll(user: User): List<FlashcardSetDto> {
        log.info("Retrieving all flashcard sets")
        user.checkVerified()
        val result = flashcardSetRepository.findAllByUserAndStatusIn(
            user, listOf(FlashcardSetStatus.ACTIVE, FlashcardSetStatus.SUSPENDED)
        )
        return result.map { it.toDto() }
    }

    @Transactional(readOnly = true)
    fun getAllExtra(user: User): List<FlashcardSetExtraDto> {
        log.info("Retrieving all flashcard sets extra")
        user.checkVerified()
        val counts = flashcardSetRepository.countFlashcardsByUserAndStatusIn(
            user, status = listOf(FlashcardSetStatus.ACTIVE, FlashcardSetStatus.SUSPENDED)
        )
        return counts.map {
            FlashcardSetExtraDto(
                id = it.id,
                flashcardsNumber = it.flashcardCount,
            )
        }
    }

    @Transactional(readOnly = true)
    fun get(user: User, id: Long): FlashcardSetDto {
        log.info("Retrieving flashcard set $id")
        user.checkVerified()
        val flashcardSet = getEntity(id)
        flashcardSet.verifyUserCanUse(user)
        return flashcardSet.toDto()
    }

    @Transactional
    fun create(user: User, request: FlashcardSetCreationRequest): FlashcardSetDto {
        log.info("Creating a new flashcard set")
        user.checkVerified()
        val validRequest = requestValidator.validate(request, FlashcardSetCreationRequest::toValid)
        val language = languageService.getEntity(validRequest.languageId)

        val now = ZonedDateTime.now()
        val flashcardSet = FlashcardSet(
            name = validRequest.name,
            language = language,
            createdAt = now,
            flashcards = arrayListOf(),
            user = user,
        )

        flashcardSet.chronodays.add(
            Chronoday(
                chronodate = now.withZoneSameInstant(ZoneId.of(user.timezone)).toLocalDate(),
                status = ChronodayStatus.CREATED,
                flashcardSet = flashcardSet,
            )
        )

        return flashcardSetRepository.save(flashcardSet).toDto()
    }

    @Transactional
    fun update(user: User, id: Long, request: FlashcardSetUpdateRequest): FlashcardSetDto {
        log.info("Updating flashcard set $id")
        user.checkVerified()
        val flashcardSet = getEntity(id)
        flashcardSet.verifyUserCanUse(user)
        val validRequest = requestValidator.validate(request, FlashcardSetUpdateRequest::toValid)

        if (validRequest.status == FlashcardSetStatus.SUSPENDED && !flashcardSet.isSuspended()) {
            throw HttpInvalidRequestFieldsException(listOf("status"), "An update can't suspend flashcard set $id")
        }
        val changed = mergeFlashcardSet(flashcardSet, validRequest)

        return if (changed) {
            flashcardSetRepository.save(flashcardSet).toDto()
        } else {
            flashcardSet.toDto()
        }
    }

    fun mergeFlashcardSet(flashcardSet: FlashcardSet, request: ValidFlashcardSetUpdateRequest): Boolean {
        var changed = false
        if (request.name != null && request.name != flashcardSet.name) {
            flashcardSet.name = request.name
            changed = true
        }
        if (request.status != null && request.status != flashcardSet.status) {
            flashcardSet.status = request.status
            changed = true
        }
        if (request.languageId != null && request.languageId != flashcardSet.language.id) {
            val language = languageService.getEntity(request.languageId)
            flashcardSet.language = language
            changed = true
        }

        if (changed) {
            flashcardSet.lastUpdatedAt = ZonedDateTime.now()
        }

        return changed
    }

    @Transactional
    fun remove(user: User, id: Long) {
        log.info("Removing flashcard set $id")
        user.checkVerified()
        val flashcardSet = getEntity(id)
        flashcardSet.verifyUserHasAccess(user)
        val flashcardCount = flashcardRepository.countByFlashcardSet(flashcardSet)
        if (flashcardCount >= ARCHIVE_THRESHOLD) {
            flashcardSet.status = FlashcardSetStatus.ARCHIVED
            // a repeated request keeps the first time
            flashcardSet.archivedAt = flashcardSet.archivedAt ?: ZonedDateTime.now()
            flashcardSetCleanups.forEach { it.onArchive(flashcardSet) }
            flashcardSetRepository.save(flashcardSet)
        } else {
            flashcardSet.dayStreak = null
            flashcardAudioRepository.deleteByFlashcardSetId(id)
            flashcardPictureThumbnailRepository.deleteByFlashcardSetId(id)
            flashcardPictureRepository.deleteByFlashcardSetId(id)
            flashcardSetCleanups.forEach { it.onDelete(flashcardSet) }
            flashcardSetRepository.delete(flashcardSet)
        }
    }

    @Transactional(readOnly = true)
    fun getEntity(id: Long): FlashcardSet {
        return flashcardSetRepository.findById(id).orElseThrow {
            HttpNotFoundException(ApiErrorCode.FSE404, "Flashcard set with id $id not found")
        }
    }
}
