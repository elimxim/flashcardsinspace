package com.github.elimxim.flashcardsinspace.flashcards.audio

import com.github.elimxim.flashcardsinspace.shared.security.escapeJava
import com.github.elimxim.flashcardsinspace.shared.security.normalize
import com.github.elimxim.flashcardsinspace.shared.withLoggingContext
import com.github.elimxim.flashcardsinspace.user.User
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.stereotype.Controller
import org.springframework.web.bind.annotation.*
import org.springframework.web.multipart.MultipartFile

@Controller
@RequestMapping("/api/flashcard-sets/{setId:\\d+}")
class FlashcardAudioController(
    private val flashcardAudioService: FlashcardAudioService,
) {
    @GetMapping("/audios/metadata")
    fun getMetadata(
        @AuthenticationPrincipal user: User,
        @PathVariable setId: Long,
    ): ResponseEntity<List<FlashcardAudioMetadataDto>> = withLoggingContext(user) {
        val result = flashcardAudioService.getMetadata(setId)
        return ResponseEntity.ok(result)
    }

    @PostMapping("/flashcards/{flashcardId:\\d+}/audio", consumes = [MediaType.MULTIPART_FORM_DATA_VALUE])
    fun uploadFlashcardAudio(
        @AuthenticationPrincipal user: User,
        @PathVariable setId: Long,
        @PathVariable flashcardId: Long,
        @RequestParam side: String,
        @RequestParam file: MultipartFile,
    ): ResponseEntity<FlashcardAudioDto> = withLoggingContext(user) {
        val dto = flashcardAudioService.saveOrUpdateAudio(setId, flashcardId, side.normalize().escapeJava(), file)
        return ResponseEntity.status(HttpStatus.CREATED).body(dto)
    }

    @GetMapping("/flashcards/{flashcardId:\\d+}/audio")
    fun fetchFlashcardAudio(
        @AuthenticationPrincipal user: User,
        @PathVariable setId: Long,
        @PathVariable flashcardId: Long,
        @RequestParam side: String,
    ): ResponseEntity<ByteArray> = withLoggingContext(user) {
        val audio = flashcardAudioService.fetchAudio(setId, flashcardId, side.normalize().escapeJava())
        return if (audio != null) {
            fetchAudioResponseEntity(audio)
        } else {
            ResponseEntity.noContent().build()
        }
    }


    @GetMapping("/flashcards/{flashcardId:\\d+}/audio/{audioId:\\d+}")
    fun fetchFlashcardAudioById(
        @AuthenticationPrincipal user: User,
        @PathVariable setId: Long,
        @PathVariable flashcardId: Long,
        @PathVariable audioId: Long,
    ): ResponseEntity<ByteArray> = withLoggingContext(user) {
        val audio = flashcardAudioService.fetchAudio(setId, flashcardId, audioId)
        return fetchAudioResponseEntity(audio)
    }

    @DeleteMapping("/flashcards/{flashcardId:\\d+}/audio/{audioId:\\d+}")
    fun deleteFlashcardAudio(
        @AuthenticationPrincipal user: User,
        @PathVariable setId: Long,
        @PathVariable flashcardId: Long,
        @PathVariable audioId: Long,
    ): ResponseEntity<Unit> = withLoggingContext(user) {
        flashcardAudioService.removeAudio(setId, flashcardId, audioId)
        return ResponseEntity.noContent().build()
    }
}

private fun fetchAudioResponseEntity(audio: FlashcardAudio) = ResponseEntity.ok().run {
    header("X-Audio-Id", audio.id.toString())
    val mimeType = audio.mimeType
    if (mimeType != null) {
        contentType(MediaType.parseMediaType(mimeType))
    }
    contentLength(audio.audioSize)
    body(audio.audioData)
}
