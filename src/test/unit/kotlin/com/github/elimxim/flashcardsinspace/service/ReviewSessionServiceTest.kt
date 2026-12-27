package com.github.elimxim.flashcardsinspace.service

import com.github.elimxim.flashcardsinspace.entity.ReviewSession
import com.github.elimxim.flashcardsinspace.entity.ReviewSessionType
import com.github.elimxim.flashcardsinspace.entity.SelectedMetadata
import com.github.elimxim.flashcardsinspace.entity.repository.ReviewSessionRepository
import com.github.elimxim.flashcardsinspace.flashcards.chrono.ChronoService
import com.github.elimxim.flashcardsinspace.flashcards.Flashcard
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardSet
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardSetService
import com.github.elimxim.flashcardsinspace.shared.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.shared.exception.HttpBadRequestException
import com.github.elimxim.flashcardsinspace.shared.validation.RequestValidator
import com.github.elimxim.flashcardsinspace.user.User
import com.github.elimxim.flashcardsinspace.web.dto.ReviewSessionCreateRequest
import com.github.elimxim.flashcardsinspace.web.dto.SelectedMetadataDto
import com.github.elimxim.flashcardsinspace.web.dto.ValidQuizMetadata
import com.github.elimxim.flashcardsinspace.web.dto.ValidReviewSessionCreateRequest
import com.github.elimxim.flashcardsinspace.web.dto.ValidReviewSessionMetadata
import com.github.elimxim.flashcardsinspace.web.dto.ValidReviewSessionUpdateRequest
import com.github.elimxim.flashcardsinspace.web.dto.ValidSelectedMetadata
import com.github.elimxim.flashcardsinspace.web.dto.toValid
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import java.time.ZonedDateTime
import java.util.Optional
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

private const val SET_ID = 1L
private const val CHRONODAY_ID = 7L
private const val SESSION_ID = 5L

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
        transactionManager = mockk(relaxed = true),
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
        every { chronoService.getEntity(SET_ID, CHRONODAY_ID) } returns mockk(relaxed = true)
        every { reviewSessionRepository.save(capture(savedSession)) } answers { firstArg() }
        every { reviewSessionRepository.findFirstByParentSessionIdAndFinishedAtIsNullOrderByIdDesc(any()) } returns null
    }

    @Nested
    inner class CreateSelected {

        @Test
        fun `should keep the selected flashcards in the session`() {
            givenRequest(ValidSelectedMetadata(setOf(12L, 10L)))

            val response = service.createReviewSession(user, SET_ID, ReviewSessionCreateRequest())

            val metadata = savedSession.captured.metadata
            assertThat(metadata).isInstanceOf(SelectedMetadata::class.java)
            assertThat((metadata as SelectedMetadata).selectedFlashcardIds).containsExactlyInAnyOrder(10L, 12L)
            assertThat(response.metadata).isEqualTo(SelectedMetadataDto(setOf(12L, 10L)))
        }

        @Test
        fun `should reject flashcards from another set`() {
            givenRequest(ValidSelectedMetadata(setOf(10L, 99L)))

            val exception = assertThrows<HttpBadRequestException> {
                service.createReviewSession(user, SET_ID, ReviewSessionCreateRequest())
            }

            assertThat(exception.apiErrorCode).isEqualTo(ApiErrorCode.SFI400)
            verify(exactly = 0) { reviewSessionRepository.save(any()) }
        }

        @Test
        fun `should reject a session without flashcards`() {
            givenRequest(null)

            val exception = assertThrows<HttpBadRequestException> {
                service.createReviewSession(user, SET_ID, ReviewSessionCreateRequest())
            }

            assertThat(exception.apiErrorCode).isEqualTo(ApiErrorCode.SFI400)
            verify(exactly = 0) { reviewSessionRepository.save(any()) }
        }

        @Test
        fun `should reject metadata of another session type`() {
            givenRequest(ValidQuizMetadata())

            val exception = assertThrows<HttpBadRequestException> {
                service.createReviewSession(user, SET_ID, ReviewSessionCreateRequest())
            }

            assertThat(exception.apiErrorCode).isEqualTo(ApiErrorCode.SMM400)
            verify(exactly = 0) { reviewSessionRepository.save(any()) }
        }
    }

    @Nested
    inner class Update {

        @Test
        fun `should add flashcards and keep the longest time`() {
            val session = givenSession(flashcardIds = longArrayOf(10L), elapsedTime = 500)

            service.updateReviewSession(user, SET_ID, SESSION_ID, update(elapsedTime = 900, 10L, 11L))
            service.updateReviewSession(user, SET_ID, SESSION_ID, update(elapsedTime = 100, 12L))

            assertThat(session.flashcardIds).containsExactly(10L, 11L, 12L)
            assertThat(session.elapsedTime).isEqualTo(900)
            assertThat(session.lastUpdatedAt).isNotNull()
            assertThat(session.finishedAt).isNull()
        }

        @Test
        fun `should save nothing when an update repeats what is known`() {
            val session = givenSession(flashcardIds = longArrayOf(10L), elapsedTime = 500)

            service.updateReviewSession(user, SET_ID, SESSION_ID, update(elapsedTime = 500, 10L))

            assertThat(session.lastUpdatedAt).isNull()
            verify(exactly = 0) { reviewSessionRepository.save(any()) }
        }

        @Test
        fun `should finish a session only once`() {
            val session = givenSession()

            service.updateReviewSession(user, SET_ID, SESSION_ID, update(elapsedTime = 1, finished = true))
            val finishedAt = session.finishedAt
            val exception = assertThrows<HttpBadRequestException> {
                service.updateReviewSession(user, SET_ID, SESSION_ID, update(elapsedTime = 2, finished = true))
            }

            assertThat(finishedAt).isNotNull()
            assertThat(session.finishedAt).isEqualTo(finishedAt)
            assertThat(exception.apiErrorCode).isEqualTo(ApiErrorCode.SAF400)
        }

        private fun update(elapsedTime: Long, vararg flashcardIds: Long, finished: Boolean = false) =
            ValidReviewSessionUpdateRequest(elapsedTime, flashcardIds.toSet(), finished, metadata = null)
    }

    @Nested
    inner class CreateChild {

        @Test
        fun `should link the child to its parent and finish the parent`() {
            val parent = givenSession()
            givenRequest(null, ReviewSessionType.LIGHTSPEED)

            service.createChildReviewSession(user, SET_ID, SESSION_ID, ReviewSessionCreateRequest())

            assertThat(savedSession.captured.parentSessionId).isEqualTo(SESSION_ID)
            assertThat(savedSession.captured.flashcardSet).isSameAs(flashcardSet)
            assertThat(parent.finishedAt).isNotNull()
        }

        @Test
        fun `should refuse a child of another type`() {
            val parent = givenSession()
            givenRequest(null, ReviewSessionType.QUIZ)

            val exception = assertThrows<HttpBadRequestException> {
                service.createChildReviewSession(user, SET_ID, SESSION_ID, ReviewSessionCreateRequest())
            }

            assertThat(exception.apiErrorCode).isEqualTo(ApiErrorCode.STM400)
            assertThat(parent.finishedAt).isNull()
            verify(exactly = 0) { reviewSessionRepository.save(any()) }
        }
    }

    private fun givenSession(flashcardIds: LongArray? = null, elapsedTime: Long = 0): ReviewSession {
        val session = ReviewSession(
            id = SESSION_ID,
            type = ReviewSessionType.LIGHTSPEED,
            flashcardIds = flashcardIds,
            elapsedTime = elapsedTime,
            startedAt = ZonedDateTime.now(),
            flashcardSet = flashcardSet,
            reviewDay = mockk(),
        )
        every { reviewSessionRepository.findById(SESSION_ID) } returns Optional.of(session)
        return session
    }

    private fun givenRequest(
        metadata: ValidReviewSessionMetadata?,
        type: ReviewSessionType = ReviewSessionType.SELECTED,
    ) {
        every { requestValidator.validate(any<ReviewSessionCreateRequest>(), ReviewSessionCreateRequest::toValid) } returns
            ValidReviewSessionCreateRequest(
                type = type,
                chronodayId = CHRONODAY_ID,
                metadata = metadata,
            )
    }

    private fun flashcard(id: Long) = mockk<Flashcard>(relaxed = true) {
        every { this@mockk.id } returns id
    }
}
