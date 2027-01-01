package com.github.elimxim.flashcardsinspace.flashcards.set

import com.github.elimxim.flashcardsinspace.flashcards.FlashcardRepository
import com.github.elimxim.flashcardsinspace.flashcards.audio.FlashcardAudioRepository
import com.github.elimxim.flashcardsinspace.flashcards.chrono.Chronoday
import com.github.elimxim.flashcardsinspace.flashcards.chrono.ChronodayStatus
import com.github.elimxim.flashcardsinspace.flashcards.chrono.addDaysUntil
import com.github.elimxim.flashcardsinspace.flashcards.picture.FlashcardPictureRepository
import com.github.elimxim.flashcardsinspace.flashcards.picture.FlashcardPictureThumbnailRepository
import com.github.elimxim.flashcardsinspace.language.LanguageService
import com.github.elimxim.flashcardsinspace.shared.exception.HttpInvalidRequestFieldsException
import com.github.elimxim.flashcardsinspace.shared.util.executeNotNull
import com.github.elimxim.flashcardsinspace.shared.validation.RequestValidator
import com.github.elimxim.flashcardsinspace.shared.withFlashcardSetLock
import com.github.elimxim.flashcardsinspace.user.User
import com.github.elimxim.flashcardsinspace.user.checkVerified
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.support.TransactionTemplate
import java.time.LocalDate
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
    transactionManager: PlatformTransactionManager,
) {
    private val transactionTemplate = TransactionTemplate(transactionManager)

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
    fun get(id: Long): FlashcardSetDto {
        log.info("Retrieving flashcard set $id")
        val flashcardSet = getEntity(id)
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

    fun update(id: Long, request: FlashcardSetUpdateRequest): FlashcardSetDto = withFlashcardSetLock(id) {
        transactionTemplate.executeNotNull { updateInTransaction(id, request) }
    }

    private fun updateInTransaction(id: Long, request: FlashcardSetUpdateRequest): FlashcardSetDto {
        log.info("Updating flashcard set $id")
        val flashcardSet = flashcardSetRepository.getSet(id)
        flashcardSet.verifyNotArchived()

        val validRequest = requestValidator.validate(request, FlashcardSetUpdateRequest::toValid)

        if (validRequest.status == FlashcardSetStatus.SUSPENDED && !flashcardSet.isSuspended()) {
            throw HttpInvalidRequestFieldsException(listOf("status"), "An update can't suspend flashcard set $id")
        }
        if (validRequest.status == FlashcardSetStatus.ACTIVE && flashcardSet.isSuspended()) {
            // otherwise the next sync adds the days of the vacation as missed ones
            flashcardSet.addDaysUntil(LocalDate.now(ZoneId.of(flashcardSet.user.timezone)))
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
    fun remove(id: Long) {
        log.info("Removing flashcard set $id")
        val flashcardSet = flashcardSetRepository.getSet(id)
        val flashcardCount = flashcardRepository.countByFlashcardSetAndDraftFalse(flashcardSet)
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
        val flashcardSet = flashcardSetRepository.getSet(id)
        flashcardSet.verifyNotArchived()
        return flashcardSet
    }
}
