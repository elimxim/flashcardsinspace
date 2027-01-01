package com.github.elimxim.flashcardsinspace.flashcards.audio

import com.github.elimxim.flashcardsinspace.flashcards.FlashcardRepository
import com.github.elimxim.flashcardsinspace.flashcards.getInSet
import com.github.elimxim.flashcardsinspace.flashcards.parseSideOrThrow
import com.github.elimxim.flashcardsinspace.shared.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.shared.exception.HttpBadRequestException
import com.github.elimxim.flashcardsinspace.shared.exception.HttpNotFoundException
import com.github.elimxim.flashcardsinspace.shared.util.executeNotNull
import com.github.elimxim.flashcardsinspace.shared.withFlashcardSetLock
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
    private val flashcardRepository: FlashcardRepository,
    transactionManager: PlatformTransactionManager,
) {
    private val transactionTemplate = TransactionTemplate(transactionManager)

    @Transactional(readOnly = true)
    fun getMetadata(setId: Long): List<FlashcardAudioMetadataDto> {
        log.info("Getting audio metadata for flashcard set $setId")

        return flashcardAudioRepository.findAllMetadata(setId).map {
            FlashcardAudioMetadataDto(
                audioId = it.getAudioId(),
                flashcardSide = it.getSide().name,
                flashcardId = it.getFlashcardId(),
            )
        }
    }

    @Transactional(readOnly = true)
    fun fetchAudio(setId: Long, flashcardId: Long, side: String): FlashcardAudio? {
        log.info("Fetching audio for flashcard $flashcardId in set $setId, side: $side")
        flashcardRepository.getInSet(setId, flashcardId)

        val side = side.parseSideOrThrow {
            HttpBadRequestException(ApiErrorCode.WFS400, "Invalid side $it for uploading audio")
        }
        return flashcardAudioRepository.findByFlashcardIdAndSide(flashcardId, side)
    }

    @Transactional(readOnly = true)
    fun fetchAudio(setId: Long, flashcardId: Long, audioId: Long): FlashcardAudio {
        log.info("Fetching audio $audioId for flashcard $flashcardId in set $setId")
        flashcardRepository.getInSet(setId, flashcardId)
        return getAudio(flashcardId, audioId)
    }

    fun saveOrUpdateAudio(
        setId: Long,
        flashcardId: Long,
        side: String,
        file: MultipartFile,
    ): FlashcardAudioDto = withFlashcardSetLock(setId) {
        transactionTemplate.executeNotNull { saveOrUpdateInTransaction(setId, flashcardId, side, file) }
    }

    private fun saveOrUpdateInTransaction(
        setId: Long,
        flashcardId: Long,
        side: String,
        file: MultipartFile,
    ): FlashcardAudioDto {
        log.info("Uploading audio file ${file.originalFilename} for flashcard $flashcardId in set $setId, size: ${file.size} bytes")
        val flashcard = flashcardRepository.getInSet(setId, flashcardId, draftAllowed = true)

        val flashcardSide = side.parseSideOrThrow {
            HttpBadRequestException(ApiErrorCode.WFS400, "Invalid side $it for uploading audio")
        }

        validateAudio(file)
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
    fun removeAudio(setId: Long, flashcardId: Long, audioId: Long) {
        log.info("Removing audio $audioId for flashcard $flashcardId in set $setId")
        flashcardRepository.getInSet(setId, flashcardId, draftAllowed = true)
        val audio = getAudio(flashcardId, audioId)
        flashcardAudioRepository.delete(audio)
    }

    private fun getAudio(flashcardId: Long, id: Long): FlashcardAudio =
        flashcardAudioRepository.findByIdAndFlashcardId(id, flashcardId)
            ?: throw HttpNotFoundException(ApiErrorCode.FAU404, "Audio $id of flashcard $flashcardId not found")

    private fun validateAudio(file: MultipartFile) {
        val mediaType = runCatching { MediaType.parseMediaType(file.contentType.orEmpty()) }.getOrNull()
        if (file.isEmpty || mediaType == null || mediaType.type != "audio" || !mediaType.isConcrete) {
            throw HttpBadRequestException(
                ApiErrorCode.FAU400,
                "Not an audio file: type ${file.contentType}, size ${file.size} bytes"
            )
        }
    }

}
