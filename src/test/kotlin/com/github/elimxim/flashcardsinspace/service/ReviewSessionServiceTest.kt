package com.github.elimxim.flashcardsinspace.service

import com.github.elimxim.flashcardsinspace.entity.Flashcard
import com.github.elimxim.flashcardsinspace.entity.FlashcardSet
import com.github.elimxim.flashcardsinspace.entity.ReviewSession
import com.github.elimxim.flashcardsinspace.entity.ReviewSessionType
import com.github.elimxim.flashcardsinspace.entity.SelectedMetadata
import com.github.elimxim.flashcardsinspace.entity.User
import com.github.elimxim.flashcardsinspace.entity.repository.ReviewSessionRepository
import com.github.elimxim.flashcardsinspace.service.validation.RequestValidator
import com.github.elimxim.flashcardsinspace.web.dto.ReviewSessionCreateRequest
import com.github.elimxim.flashcardsinspace.web.dto.ValidReviewSessionCreateRequest
import com.github.elimxim.flashcardsinspace.web.dto.toValid
import com.github.elimxim.flashcardsinspace.web.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.web.exception.HttpBadRequestException
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

private const val SET_ID = 1L
private const val CHRONODAY_ID = 7L

class ReviewSessionServiceTest {
    private val requestValidator = mockk<RequestValidator>()
    private val flashcardSetService = mockk<FlashcardSetService>(relaxed = true)
    private val chronoService = mockk<ChronoService>()
    private val reviewSessionRepository = mockk<ReviewSessionRepository>()

    private val service = ReviewSessionService(
        requestValidator = requestValidator,
        flashcardSetService = flashcardSetService,
        chronoService = chronoService,
        reviewSessionRepository = reviewSessionRepository,
    )

    private val user = mockk<User>(relaxed = true) {
        every { emailVerified } returns true
    }
    private val flashcardSet = mockk<FlashcardSet>(relaxed = true) {
        every { id } returns SET_ID
        every { flashcards } returns mutableListOf(flashcard(10L), flashcard(11L), flashcard(12L))
    }
    private val savedSession = slot<ReviewSession>()

    @BeforeEach
    fun setUp() {
        every { flashcardSetService.getEntity(SET_ID) } returns flashcardSet
        every { chronoService.getEntity(CHRONODAY_ID) } returns mockk(relaxed = true)
        every { reviewSessionRepository.save(capture(savedSession)) } answers { firstArg() }
    }

    @Nested
    inner class CreateSelected {

        @Test
        fun `should keep the selected flashcards in the session`() {
            givenRequest(mapOf("selectedFlashcardIds" to listOf(12, 10)))

            val response = service.createReviewSession(user, SET_ID, ReviewSessionCreateRequest())

            val metadata = savedSession.captured.metadata
            assertThat(metadata).isInstanceOf(SelectedMetadata::class.java)
            assertThat((metadata as SelectedMetadata).selectedFlashcardIds).containsExactlyInAnyOrder(10L, 12L)
            assertThat(response.metadata).containsEntry("selectedFlashcardIds", setOf(12L, 10L))
        }

        @Test
        fun `should reject flashcards from another set`() {
            givenRequest(mapOf("selectedFlashcardIds" to listOf(10, 99)))

            val exception = assertThrows<HttpBadRequestException> {
                service.createReviewSession(user, SET_ID, ReviewSessionCreateRequest())
            }

            assertThat(exception.apiErrorCode).isEqualTo(ApiErrorCode.SFI400)
            verify(exactly = 0) { reviewSessionRepository.save(any()) }
        }

        @Test
        fun `should reject a session without flashcards`() {
            givenRequest(emptyMap())

            val exception = assertThrows<HttpBadRequestException> {
                service.createReviewSession(user, SET_ID, ReviewSessionCreateRequest())
            }

            assertThat(exception.apiErrorCode).isEqualTo(ApiErrorCode.SFI400)
            verify(exactly = 0) { reviewSessionRepository.save(any()) }
        }
    }

    private fun givenRequest(metadata: Map<String, Any>) {
        every { requestValidator.validate(any<ReviewSessionCreateRequest>(), ReviewSessionCreateRequest::toValid) } returns
            ValidReviewSessionCreateRequest(
                type = ReviewSessionType.SELECTED,
                chronodayId = CHRONODAY_ID,
                metadata = metadata,
            )
    }

    private fun flashcard(id: Long) = mockk<Flashcard>(relaxed = true) {
        every { this@mockk.id } returns id
    }
}
