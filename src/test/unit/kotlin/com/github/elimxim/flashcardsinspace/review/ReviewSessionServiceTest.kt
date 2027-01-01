package com.github.elimxim.flashcardsinspace.review

import com.github.elimxim.flashcardsinspace.flashcards.Flashcard
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardRepository
import com.github.elimxim.flashcardsinspace.flashcards.chrono.ChronoService
import com.github.elimxim.flashcardsinspace.flashcards.set.FlashcardSet
import com.github.elimxim.flashcardsinspace.flashcards.set.FlashcardSetService
import com.github.elimxim.flashcardsinspace.flashcards.set.FlashcardSetStatus
import com.github.elimxim.flashcardsinspace.shared.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.shared.exception.HttpBadRequestException
import com.github.elimxim.flashcardsinspace.shared.exception.HttpNotFoundException
import com.github.elimxim.flashcardsinspace.shared.validation.RequestValidator
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import java.time.ZonedDateTime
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
    private val flashcardRepository = mockk<FlashcardRepository>()

    private val service = ReviewSessionService(
        requestValidator = requestValidator,
        flashcardSetService = flashcardSetService,
        chronoService = chronoService,
        reviewSessionRepository = reviewSessionRepository,
        flashcardRepository = flashcardRepository,
        transactionManager = mockk(relaxed = true),
    )

    private val flashcardSet = mockk<FlashcardSet>(relaxed = true) {
        every { id } returns SET_ID
        every { flashcards } returns mutableListOf(flashcard(10L), flashcard(11L), flashcard(12L))
    }
    private val savedSession = slot<ReviewSession>()

    @BeforeEach
    fun setUp() {
        every { flashcardSetService.getEntity(SET_ID) } returns flashcardSet
        every { chronoService.getEntity(SET_ID, CHRONODAY_ID) } returns mockk(relaxed = true)
        every { flashcardRepository.findIdsInOtherSets(any(), SET_ID) } returns emptyList()
        every { reviewSessionRepository.save(capture(savedSession)) } answers { firstArg() }
        every { reviewSessionRepository.findFirstByParentSessionIdAndFinishedAtIsNullOrderByIdDesc(any()) } returns null
    }

    @Nested
    inner class CreateSelected {

        @Test
        fun `should keep the selected flashcards in the session`() {
            givenRequest(ValidSelectedMetadata(setOf(12L, 10L)))

            val response = service.createReviewSession(SET_ID, ReviewSessionCreateRequest())

            val metadata = savedSession.captured.metadata
            assertThat(metadata).isInstanceOf(SelectedMetadata::class.java)
            assertThat((metadata as SelectedMetadata).selectedFlashcardIds).containsExactlyInAnyOrder(10L, 12L)
            assertThat(response.metadata).isEqualTo(SelectedMetadataDto(setOf(12L, 10L)))
        }

        @Test
        fun `should reject flashcards from another set`() {
            givenRequest(ValidSelectedMetadata(setOf(10L, 99L)))

            val exception = assertThrows<HttpBadRequestException> {
                service.createReviewSession(SET_ID, ReviewSessionCreateRequest())
            }

            assertThat(exception.apiErrorCode).isEqualTo(ApiErrorCode.SFI400)
            verify(exactly = 0) { reviewSessionRepository.save(any()) }
        }

        @Test
        fun `should reject a session without flashcards`() {
            givenRequest(null)

            val exception = assertThrows<HttpBadRequestException> {
                service.createReviewSession(SET_ID, ReviewSessionCreateRequest())
            }

            assertThat(exception.apiErrorCode).isEqualTo(ApiErrorCode.SFI400)
            verify(exactly = 0) { reviewSessionRepository.save(any()) }
        }

        @Test
        fun `should reject metadata of another session type`() {
            givenRequest(ValidQuizMetadata())

            val exception = assertThrows<HttpBadRequestException> {
                service.createReviewSession(SET_ID, ReviewSessionCreateRequest())
            }

            assertThat(exception.apiErrorCode).isEqualTo(ApiErrorCode.SMM400)
            verify(exactly = 0) { reviewSessionRepository.save(any()) }
        }
    }

    @Nested
    inner class CreateForSuspendedSet {

        @BeforeEach
        fun setUp() {
            every { flashcardSet.status } returns FlashcardSetStatus.SUSPENDED
        }

        @Test
        fun `should refuse a Lightspeed review`() {
            givenRequest(null, ReviewSessionType.LIGHTSPEED)

            val exception = assertThrows<HttpBadRequestException> {
                service.createReviewSession(SET_ID, ReviewSessionCreateRequest())
            }

            assertThat(exception.apiErrorCode).isEqualTo(ApiErrorCode.FSS400)
            verify(exactly = 0) { reviewSessionRepository.save(any()) }
        }

        @Test
        fun `should allow the other reviews`() {
            givenRequest(null, ReviewSessionType.OUTER_SPACE)

            service.createReviewSession(SET_ID, ReviewSessionCreateRequest())

            assertThat(savedSession.captured.type).isEqualTo(ReviewSessionType.OUTER_SPACE)
        }
    }

    @Nested
    inner class Update {

        @Test
        fun `should add flashcards and keep the longest time`() {
            val session = givenSession(flashcardIds = longArrayOf(10L), elapsedTime = 500)

            service.updateReviewSession(SET_ID, SESSION_ID, update(elapsedTime = 900, 10L, 11L))
            service.updateReviewSession(SET_ID, SESSION_ID, update(elapsedTime = 100, 12L))

            assertThat(session.flashcardIds).containsExactly(10L, 11L, 12L)
            assertThat(session.elapsedTime).isEqualTo(900)
            assertThat(session.lastUpdatedAt).isNotNull()
            assertThat(session.finishedAt).isNull()
        }

        @Test
        fun `should save nothing when an update repeats what is known`() {
            val session = givenSession(flashcardIds = longArrayOf(10L), elapsedTime = 500)

            service.updateReviewSession(SET_ID, SESSION_ID, update(elapsedTime = 500, 10L))

            assertThat(session.lastUpdatedAt).isNull()
            verify(exactly = 0) { reviewSessionRepository.save(any()) }
        }

        @Test
        fun `should change nothing when the finish is repeated`() {
            val session = givenSession()

            val first = patch(update(elapsedTime = 1, 10L, finished = true))
            val finishedAt = session.finishedAt
            val lastUpdatedAt = session.lastUpdatedAt
            val repeated = patch(update(elapsedTime = 2, 10L, 11L, finished = true))

            assertThat(first?.finishedAt).isNotNull()
            assertThat(repeated).isNull()
            assertThat(session.finishedAt).isEqualTo(finishedAt)
            assertThat(session.lastUpdatedAt).isEqualTo(lastUpdatedAt)
            assertThat(session.elapsedTime).isEqualTo(1)
            assertThat(session.flashcardIds).containsExactly(10L)
            verify(exactly = 1) { reviewSessionRepository.save(any()) }
        }

        @Test
        fun `should refuse a review that finishes a finished session`() {
            givenSession()
            service.updateReviewSession(SET_ID, SESSION_ID, update(elapsedTime = 1, finished = true))

            val exception = assertThrows<HttpBadRequestException> {
                service.updateReviewSession(SET_ID, SESSION_ID, update(elapsedTime = 2, 10L, finished = true))
            }

            assertThat(exception.apiErrorCode).isEqualTo(ApiErrorCode.SAF400)
        }

        @Test
        fun `should change nothing when a flashcard belongs to another set`() {
            val session = givenSession(flashcardIds = longArrayOf(10L), elapsedTime = 500)
            every { flashcardRepository.findIdsInOtherSets(setOf(11L, 99L), SET_ID) } returns listOf(99L)

            val exception = assertThrows<HttpNotFoundException> {
                service.updateReviewSession(SET_ID, SESSION_ID, update(elapsedTime = 900, 11L, 99L))
            }

            assertThat(exception.apiErrorCode).isEqualTo(ApiErrorCode.FLA404)
            assertThat(session.flashcardIds).containsExactly(10L)
            assertThat(session.elapsedTime).isEqualTo(500)
            verify(exactly = 0) { reviewSessionRepository.save(any()) }
        }

        private fun patch(request: ValidReviewSessionUpdateRequest): ReviewSessionDto? {
            every {
                requestValidator.validate(any<ReviewSessionUpdateRequest>(), ReviewSessionUpdateRequest::toValid)
            } returns request
            return service.updateReviewSession(SET_ID, SESSION_ID, ReviewSessionUpdateRequest())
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

            service.createChildReviewSession(SET_ID, SESSION_ID, ReviewSessionCreateRequest())

            assertThat(savedSession.captured.parentSessionId).isEqualTo(SESSION_ID)
            assertThat(savedSession.captured.flashcardSet).isSameAs(flashcardSet)
            assertThat(parent.finishedAt).isNotNull()
        }

        @Test
        fun `should refuse a child of another type`() {
            val parent = givenSession()
            givenRequest(null, ReviewSessionType.QUIZ)

            val exception = assertThrows<HttpBadRequestException> {
                service.createChildReviewSession(SET_ID, SESSION_ID, ReviewSessionCreateRequest())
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
        every { reviewSessionRepository.findByIdAndFlashcardSetId(SESSION_ID, SET_ID) } returns session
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
