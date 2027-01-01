package com.github.elimxim.flashcardsinspace.flashcards.audio

import com.github.elimxim.flashcardsinspace.flashcards.Flashcard
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardRepository
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardSide
import com.github.elimxim.flashcardsinspace.flashcards.set.FlashcardSetStatus
import com.github.elimxim.flashcardsinspace.shared.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.shared.exception.HttpBadRequestException
import com.github.elimxim.flashcardsinspace.shared.exception.HttpNotFoundException
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.mock.web.MockMultipartFile
import java.time.ZonedDateTime

private const val SET_ID = 1L
private const val FLASHCARD_ID = 10L
private const val AUDIO_ID = 100L

class FlashcardAudioServiceTest {
    private val flashcardAudioRepository = mockk<FlashcardAudioRepository>(relaxed = true)
    private val flashcardRepository = mockk<FlashcardRepository>()

    private val service = FlashcardAudioService(
        flashcardAudioRepository = flashcardAudioRepository,
        flashcardRepository = flashcardRepository,
        transactionManager = mockk(relaxed = true),
    )

    private val flashcard = mockk<Flashcard> {
        every { id } returns FLASHCARD_ID
        every { draft } returns false
        every { flashcardSet.status } returns FlashcardSetStatus.ACTIVE
    }
    private val uploadedAt = ZonedDateTime.now().minusDays(1)
    private val frontAudio = FlashcardAudio(
        id = AUDIO_ID,
        side = FlashcardSide.FRONT,
        mimeType = "audio/mp4",
        audioData = byteArrayOf(1),
        audioSize = 1,
        uploadedAt = uploadedAt,
        flashcard = flashcard,
    )

    @BeforeEach
    fun setUp() {
        every { flashcardRepository.findByIdAndFlashcardSetId(FLASHCARD_ID, SET_ID) } returns flashcard
        every { flashcardAudioRepository.save(any<FlashcardAudio>()) } answers { firstArg() }
        every { flashcardAudioRepository.findByFlashcardIdAndSide(any(), any()) } returns null
        every {
            flashcardAudioRepository.findByFlashcardIdAndSide(FLASHCARD_ID, FlashcardSide.FRONT)
        } returns frontAudio
        every { flashcardAudioRepository.findByIdAndFlashcardId(any(), any()) } returns null
        every { flashcardAudioRepository.findByIdAndFlashcardId(AUDIO_ID, FLASHCARD_ID) } returns frontAudio
    }

    @Test
    fun `should save the first audio of a side`() {
        val saved = slot<FlashcardAudio>()
        every { flashcardAudioRepository.save(capture(saved)) } answers { firstArg() }

        val dto = upload("BACK")

        assertThat(saved.captured).isNotSameAs(frontAudio)
        assertThat(saved.captured.flashcard).isSameAs(flashcard)
        assertThat(saved.captured.side).isEqualTo(FlashcardSide.BACK)
        assertThat(saved.captured.audioData).containsExactly(1, 2, 3)
        assertThat(saved.captured.lastUpdatedAt).isNull()
        assertThat(dto.side).isEqualTo("BACK")
        assertThat(dto.mimeType).isEqualTo("audio/webm")
        assertThat(dto.audioSize).isEqualTo(3)
    }

    @Test
    fun `should replace the audio of the same side`() {
        val dto = upload("front")

        verify(exactly = 1) { flashcardAudioRepository.save(frontAudio) }
        assertThat(dto.id).isEqualTo(AUDIO_ID)
        assertThat(frontAudio.mimeType).isEqualTo("audio/webm")
        assertThat(frontAudio.audioData).containsExactly(1, 2, 3)
        assertThat(frontAudio.audioSize).isEqualTo(3)
        assertThat(frontAudio.uploadedAt).isEqualTo(uploadedAt)
        assertThat(frontAudio.lastUpdatedAt).isNotNull()
    }

    @Test
    fun `should refuse an unknown side`() {
        val uploading = assertThrows<HttpBadRequestException> { upload("TOP") }
        val fetching = assertThrows<HttpBadRequestException> { service.fetchAudio(SET_ID, FLASHCARD_ID, "TOP") }

        assertThat(uploading.apiErrorCode).isEqualTo(ApiErrorCode.WFS400)
        assertThat(fetching.apiErrorCode).isEqualTo(ApiErrorCode.WFS400)
        verify(exactly = 0) { flashcardAudioRepository.save(any<FlashcardAudio>()) }
    }

    @Test
    fun `should return nothing for a side without an audio`() {
        assertThat(service.fetchAudio(SET_ID, FLASHCARD_ID, "FRONT")).isSameAs(frontAudio)
        assertThat(service.fetchAudio(SET_ID, FLASHCARD_ID, "BACK")).isNull()
    }

    @Test
    fun `should remove an audio, and refuse when it is already gone`() {
        every { flashcardAudioRepository.findByIdAndFlashcardId(404L, FLASHCARD_ID) } returns null
        val exception = assertThrows<HttpNotFoundException> { service.removeAudio(SET_ID, FLASHCARD_ID, 404L) }
        assertThat(exception.apiErrorCode).isEqualTo(ApiErrorCode.FAU404)
        verify(exactly = 0) { flashcardAudioRepository.delete(any()) }

        service.removeAudio(SET_ID, FLASHCARD_ID, AUDIO_ID)
        verify(exactly = 1) { flashcardAudioRepository.delete(frontAudio) }
    }

    private fun upload(side: String) = service.saveOrUpdateAudio(
        SET_ID, FLASHCARD_ID, side, MockMultipartFile("file", "audio.webm", "audio/webm", byteArrayOf(1, 2, 3)),
    )
}
