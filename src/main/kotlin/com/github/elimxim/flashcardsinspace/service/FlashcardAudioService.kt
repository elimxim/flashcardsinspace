package com.github.elimxim.flashcardsinspace.service

import com.github.elimxim.flashcardsinspace.entity.FlashcardAudio
import com.github.elimxim.flashcardsinspace.entity.repository.FlashcardAudioRepository
import com.github.elimxim.flashcardsinspace.entity.sizeKB
import com.github.elimxim.flashcardsinspace.flashcards.VerificationService
import com.github.elimxim.flashcardsinspace.shared.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.shared.exception.HttpBadRequestException
import com.github.elimxim.flashcardsinspace.shared.exception.HttpNotFoundException
import com.github.elimxim.flashcardsinspace.shared.util.executeNotNull
import com.github.elimxim.flashcardsinspace.shared.withFlashcardSetLock
import com.github.elimxim.flashcardsinspace.user.User
import com.github.elimxim.flashcardsinspace.util.parseSideOrThrow
import com.github.elimxim.flashcardsinspace.web.dto.FlashcardAudioDto
import com.github.elimxim.flashcardsinspace.web.dto.FlashcardAudioMetadataDto
import com.github.elimxim.flashcardsinspace.web.dto.toDto
import org.slf4j.LoggerFactory
import org.springframework.http.MediaType
import org.springframework.stereotype.Service
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.support.TransactionTemplate
import org.springframework.web.multipart.MultipartFile
import java.time.ZonedDateTime

private val log = LoggerFactory.getLogger(FlashcardAudioService::class.java)

@Service
class FlashcardAudioService(
    private val flashcardAudioRepository: FlashcardAudioRepository,
    private val verificationService: VerificationService,
    transactionManager: PlatformTransactionManager,
) {
    private val transactionTemplate = TransactionTemplate(transactionManager)

    @Transactional(readOnly = true)
    fun getMetadata(user: User, setId: Long): List<FlashcardAudioMetadataDto> {
        log.info("Getting audio metadata for flashcard set $setId")
        verificationService.verifyFlashcardSet(user, setId)

        return flashcardAudioRepository.findAllMetadata(setId).map {
            FlashcardAudioMetadataDto(
                audioId = it.getAudioId(),
                flashcardSide = it.getSide().name,
                flashcardId = it.getFlashcardId(),
            )
        }
    }

    @Transactional(readOnly = true)
    fun fetchAudio(user: User, setId: Long, flashcardId: Long, side: String): FlashcardAudio? {
        log.info("Fetching audio for flashcard $flashcardId in set $setId, side: $side")
        verificationService.verifyFlashcard(user, setId, flashcardId)

        val side = side.parseSideOrThrow {
            HttpBadRequestException(ApiErrorCode.WFS400, "Invalid side $it for uploading audio")
        }
        return flashcardAudioRepository.findByFlashcardIdAndSide(flashcardId, side)
    }

    @Transactional(readOnly = true)
    fun fetchAudio(user: User, setId: Long, flashcardId: Long, audioId: Long): FlashcardAudio {
        log.info("Fetching audio $audioId for flashcard $flashcardId in set $setId")
        verificationService.verifyFlashcard(user, setId, flashcardId)
        return getAudio(flashcardId, audioId)
    }

    fun saveOrUpdateAudio(
        user: User,
        setId: Long,
        flashcardId: Long,
        side: String,
        file: MultipartFile,
    ): FlashcardAudioDto = withFlashcardSetLock(setId) {
        transactionTemplate.executeNotNull { saveOrUpdateInTransaction(user, setId, flashcardId, side, file) }
    }

    private fun saveOrUpdateInTransaction(
        user: User,
        setId: Long,
        flashcardId: Long,
        side: String,
        file: MultipartFile,
    ): FlashcardAudioDto {
        log.info("Uploading audio file ${file.originalFilename} for flashcard $flashcardId in set $setId, size: ${file.size} bytes")
        val flashcard = verificationService.getVerifiedFlashcard(user, setId, flashcardId)

        val flashcardSide = side.parseSideOrThrow {
            HttpBadRequestException(ApiErrorCode.WFS400, "Invalid side $it for uploading audio")
        }

        verifyAudio(file)
        val audioData = file.bytes

        val existingAudio = flashcardAudioRepository.findByFlashcardIdAndSide(flashcardId, flashcardSide)

        val updatedAudio = if (existingAudio != null) {
            existingAudio.mimeType = file.contentType
            existingAudio.audioData = audioData
            existingAudio.audioSize = audioData.size.toLong()
            existingAudio.lastUpdatedAt = ZonedDateTime.now()
            existingAudio
        } else {
            FlashcardAudio(
                side = flashcardSide,
                mimeType = file.contentType,
                audioData = audioData,
                audioSize = audioData.size.toLong(),
                uploadedAt = ZonedDateTime.now(),
                flashcard = flashcard,
            )
        }

        return flashcardAudioRepository.save(updatedAudio).run {
            log.info("Audio $id saved, side: $side, size: ${sizeKB()} KBs")
            toDto()
        }
    }

    @Transactional
    fun removeAudio(user: User, setId: Long, flashcardId: Long, audioId: Long) {
        log.info("Removing audio $audioId for flashcard $flashcardId in set $setId")
        verificationService.verifyFlashcard(user, setId, flashcardId)

        val audio = getAudio(flashcardId, audioId)
        flashcardAudioRepository.delete(audio)
    }

    private fun verifyAudio(file: MultipartFile) {
        val mediaType = runCatching { MediaType.parseMediaType(file.contentType.orEmpty()) }.getOrNull()
        if (file.isEmpty || mediaType == null || mediaType.type != "audio" || !mediaType.isConcrete) {
            throw HttpBadRequestException(
                ApiErrorCode.FAU400,
                "Not an audio file: type ${file.contentType}, size ${file.size} bytes"
            )
        }
    }

    private fun getAudio(flashcardId: Long, id: Long): FlashcardAudio =
        flashcardAudioRepository.findByIdAndFlashcardId(id, flashcardId)
            ?: throw HttpNotFoundException(ApiErrorCode.FAU404, "Audio $id of flashcard $flashcardId not found")
}
