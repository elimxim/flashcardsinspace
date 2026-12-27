package com.github.elimxim.flashcardsinspace.service

import com.github.elimxim.flashcardsinspace.entity.ReviewSession
import com.github.elimxim.flashcardsinspace.entity.ReviewSessionType
import com.github.elimxim.flashcardsinspace.flashcards.Flashcard
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardRepository
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardService
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardSet
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardStage
import com.github.elimxim.flashcardsinspace.flashcards.ValidFlashcardReviewUpdateRequest
import com.github.elimxim.flashcardsinspace.flashcards.VerificationService
import com.github.elimxim.flashcardsinspace.flashcards.verifyNotSuspended
import com.github.elimxim.flashcardsinspace.shared.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.shared.exception.HttpBadRequestException
import com.github.elimxim.flashcardsinspace.shared.exception.HttpConflictException
import com.github.elimxim.flashcardsinspace.shared.exception.HttpInvalidRequestFieldsException
import com.github.elimxim.flashcardsinspace.shared.exception.HttpNotFoundException
import com.github.elimxim.flashcardsinspace.shared.validation.RequestValidator
import com.github.elimxim.flashcardsinspace.user.User
import com.github.elimxim.flashcardsinspace.web.dto.FlashcardSessionBulkUpdateRequest
import com.github.elimxim.flashcardsinspace.web.dto.FlashcardSessionUpdateRequest
import com.github.elimxim.flashcardsinspace.web.dto.ReviewSessionDto
import com.github.elimxim.flashcardsinspace.web.dto.ValidFlashcardSessionBulkUpdateRequest
import com.github.elimxim.flashcardsinspace.web.dto.ValidFlashcardSessionUpdateRequest
import com.github.elimxim.flashcardsinspace.web.dto.ValidReviewSessionUpdateRequest
import com.github.elimxim.flashcardsinspace.web.dto.toValid
import io.mockk.every
import io.mockk.mockk
import io.mockk.spyk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.LocalDate

private const val SET_ID = 1L
private const val OTHER_SET_ID = 2L
private const val SESSION_ID = 7L
private val REVIEW_DATE = LocalDate.of(2025, 2, 1)

class FlashcardReviewServiceTest {
    private val flashcardRepository = mockk<FlashcardRepository>(relaxed = true)
    private val requestValidator = mockk<RequestValidator>()
    private val reviewSessionService = mockk<ReviewSessionService>()
    // real checks on the flashcards; the set lookup is stubbed below
    private val verificationService = spyk(VerificationService(mockk(), flashcardRepository))

    private val service = FlashcardReviewService(
        requestValidator = requestValidator,
        // the real one: it changes the flashcards
        flashcardService = FlashcardService(
            flashcardRepository = flashcardRepository,
            flashcardAudioRepository = mockk(),
            flashcardPictureRepository = mockk(),
            flashcardPictureThumbnailRepository = mockk(),
            requestValidator = requestValidator,
            flashcardLaunchService = mockk(),
            verificationService = verificationService,
        ),
        reviewSessionService = reviewSessionService,
        verificationService = verificationService,
        transactionManager = mockk(relaxed = true),
    )

    private val user = mockk<User>(relaxed = true) {
        every { emailVerified } returns true
        every { id } returns 1L
    }
    private val flashcardSet = flashcardSet(SET_ID)
    private val sessionDto = mockk<ReviewSessionDto>()

    @BeforeEach
    fun setUp() {
        givenSession(ReviewSessionType.LIGHTSPEED)
        every { verificationService.getVerifiedFlashcardSet(user, SET_ID) } returns flashcardSet
        every {
            reviewSessionService.updateReviewSession(user, SET_ID, SESSION_ID, any<ValidReviewSessionUpdateRequest>())
        } returns sessionDto
        every { flashcardRepository.save(any<Flashcard>()) } answers { firstArg() }
    }

    @Nested
    inner class UpdateInSession {

        @Test
        fun `should move the flashcard, record the review and update the session`() {
            givenFlashcard(flashcard(10L, FlashcardStage.S1))
            givenUpdate(FlashcardStage.S2, sessionFlashcardIds = setOf(10L))

            val response = service.updateInSession(user, SET_ID, 10L, SESSION_ID, FlashcardSessionUpdateRequest())

            assertThat(response.session).isSameAs(sessionDto)
            assertThat(response.flashcard.stage).isEqualTo(FlashcardStage.S2.name)
            assertThat(response.flashcard.timesReviewed).isEqualTo(1)
            assertThat(response.flashcard.lastReviewDate).isEqualTo(REVIEW_DATE)
            assertThat(response.flashcard.reviewHistory.history.map { it.stage to it.reviewDate })
                .containsExactly(FlashcardStage.S1.name to REVIEW_DATE)
            assertThat(response.flashcard.timesAttempted).isZero()
        }

        @Test
        fun `should record the stage a wrong answer was given at and count the attempt`() {
            givenFlashcard(flashcard(10L, FlashcardStage.S4))
            givenUpdate(FlashcardStage.S1, sessionFlashcardIds = setOf(10L), fromStage = FlashcardStage.S4)

            val response = service.updateInSession(user, SET_ID, 10L, SESSION_ID, FlashcardSessionUpdateRequest())

            assertThat(response.flashcard.stage).isEqualTo(FlashcardStage.S1.name)
            assertThat(response.flashcard.reviewHistory.history.map { it.stage }).containsExactly(FlashcardStage.S4.name)
            assertThat(response.flashcard.timesAttempted).isEqualTo(1)
        }

        @Test
        fun `should count a repeated request once`() {
            givenFlashcard(flashcard(10L, FlashcardStage.S1))
            givenUpdate(FlashcardStage.S1, sessionFlashcardIds = setOf(10L))

            service.updateInSession(user, SET_ID, 10L, SESSION_ID, FlashcardSessionUpdateRequest())
            val response = service.updateInSession(user, SET_ID, 10L, SESSION_ID, FlashcardSessionUpdateRequest())

            assertThat(response.flashcard.timesReviewed).isEqualTo(1)
            assertThat(response.flashcard.timesAttempted).isEqualTo(1)
            assertThat(response.flashcard.reviewHistory.history).hasSize(1)
        }

        @Test
        fun `should count the same answer on another day`() {
            givenFlashcard(flashcard(10L, FlashcardStage.S1))
            givenUpdate(FlashcardStage.S1, sessionFlashcardIds = setOf(10L))
            service.updateInSession(user, SET_ID, 10L, SESSION_ID, FlashcardSessionUpdateRequest())
            givenUpdate(FlashcardStage.S1, sessionFlashcardIds = setOf(10L), reviewDate = REVIEW_DATE.plusDays(1))

            val response = service.updateInSession(user, SET_ID, 10L, SESSION_ID, FlashcardSessionUpdateRequest())

            assertThat(response.flashcard.timesReviewed).isEqualTo(2)
            assertThat(response.flashcard.reviewHistory.history).hasSize(2)
        }

        @Test
        fun `should change nothing when the session update misses the flashcard`() {
            givenFlashcard(flashcard(10L))
            givenUpdate(FlashcardStage.S2, sessionFlashcardIds = setOf(11L))

            val exception = assertThrows<HttpInvalidRequestFieldsException> {
                service.updateInSession(user, SET_ID, 10L, SESSION_ID, FlashcardSessionUpdateRequest())
            }

            assertThat(exception.fields).containsExactly("flashcardIds")
            verifyNothingSaved()
        }

        private fun givenUpdate(
            toStage: FlashcardStage,
            sessionFlashcardIds: Set<Long>,
            reviewDate: LocalDate = REVIEW_DATE,
            fromStage: FlashcardStage = FlashcardStage.S1,
        ) {
            every { requestValidator.validate(any<FlashcardSessionUpdateRequest>(), FlashcardSessionUpdateRequest::toValid) } returns
                    ValidFlashcardSessionUpdateRequest(
                        reviewRequest = ValidFlashcardReviewUpdateRequest(reviewDate, fromStage, toStage),
                        sessionRequest = sessionUpdate(sessionFlashcardIds),
                    )
        }
    }

    @Nested
    inner class UpdateInSessionBulk {

        @Test
        fun `should update every flashcard and return them in request order`() {
            givenFlashcards(flashcard(10L), flashcard(11L))
            givenUpdates(11L to FlashcardStage.S2, 10L to FlashcardStage.S1)

            val response = service.updateInSessionBulk(user, SET_ID, SESSION_ID, FlashcardSessionBulkUpdateRequest())

            assertThat(response.flashcards.map { it.id }).containsExactly(11L, 10L)
            assertThat(response.flashcards.map { it.stage }).containsExactly(FlashcardStage.S2.name, FlashcardStage.S1.name)
            assertThat(response.flashcards.map { it.timesReviewed }).containsOnly(1)
            assertThat(response.session).isSameAs(sessionDto)
        }

        @Test
        fun `should change nothing when the session update misses one flashcard`() {
            givenFlashcards(flashcard(10L), flashcard(11L))
            givenUpdates(10L to FlashcardStage.S2, 11L to FlashcardStage.S2, sessionFlashcardIds = setOf(10L))

            val exception = assertThrows<HttpInvalidRequestFieldsException> { updateBulk() }

            assertThat(exception.fields).containsExactly("flashcardIds")
            verifyNothingSaved()
        }

        @Test
        fun `should change nothing when a flashcard is sent twice`() {
            givenFlashcards(flashcard(10L))
            givenUpdates(10L to FlashcardStage.S1, 10L to FlashcardStage.S2)

            val exception = assertThrows<HttpInvalidRequestFieldsException> { updateBulk() }

            assertThat(exception.fields).containsExactly("id")
            verifyNothingSaved()
        }

        @Test
        fun `should change nothing when one flashcard is missing`() {
            givenFlashcards(flashcard(10L))
            givenUpdates(10L to FlashcardStage.S2, 99L to FlashcardStage.S2)

            val exception = assertThrows<HttpNotFoundException> { updateBulk() }

            assertThat(exception.apiErrorCode).isEqualTo(ApiErrorCode.FLA404)
            verifyNothingSaved()
        }

        @Test
        fun `should change nothing when one flashcard belongs to another set`() {
            givenFlashcards(flashcard(10L), flashcard(11L, flashcardSet = flashcardSet(OTHER_SET_ID)))
            givenUpdates(10L to FlashcardStage.S2, 11L to FlashcardStage.S2)

            assertThrows<HttpConflictException> { updateBulk() }

            verifyNothingSaved()
        }

        @Test
        fun `should change nothing in a suspended set`() {
            givenSuspendedSet()
            givenFlashcards(flashcard(10L))
            givenUpdates(10L to FlashcardStage.S2)

            assertThrows<HttpBadRequestException> { updateBulk() }

            verifyNothingSaved()
        }

        @Test
        fun `should count an attempt when a Lightspeed answer keeps the flashcard in S1`() {
            givenFlashcards(flashcard(10L))
            givenUpdates(10L to FlashcardStage.S1)

            val flashcard = updateBulk().flashcards.single()

            assertThat(flashcard.timesAttempted).isEqualTo(1)
            assertThat(flashcard.lastReviewDate).isEqualTo(REVIEW_DATE)
        }

        @Test
        fun `should only add a review in other sessions`() {
            givenSession(ReviewSessionType.QUIZ)
            givenFlashcards(flashcard(10L))
            givenUpdates(10L to FlashcardStage.S1)

            val flashcard = updateBulk().flashcards.single()

            assertThat(flashcard.timesReviewed).isEqualTo(1)
            assertThat(flashcard.reviewHistory.history.map { it.stage to it.reviewDate })
                .containsExactly(FlashcardStage.S1.name to REVIEW_DATE)
            assertThat(flashcard.stage).isEqualTo(FlashcardStage.S1.name)
            assertThat(flashcard.timesAttempted).isZero()
            assertThat(flashcard.lastReviewDate).isNull()
        }

        @Test
        fun `should add one review per session, even on the same day`() {
            givenFlashcards(flashcard(10L))
            givenUpdates(10L to FlashcardStage.S1)
            givenSession(ReviewSessionType.QUIZ)
            updateBulk()
            givenSession(ReviewSessionType.QUIZ, reviewedIds = longArrayOf(10L))
            updateBulk()
            givenSession(ReviewSessionType.ATTEMPTED)

            val flashcard = updateBulk().flashcards.single()

            assertThat(flashcard.timesReviewed).isEqualTo(2)
            assertThat(flashcard.reviewHistory.history).hasSize(2)
        }

        @Test
        fun `should save a Lightspeed answer once after another review on the same day`() {
            givenFlashcards(flashcard(10L))
            givenUpdates(10L to FlashcardStage.S1)
            givenSession(ReviewSessionType.QUIZ)
            updateBulk()
            givenSession(ReviewSessionType.LIGHTSPEED)
            updateBulk()

            val flashcard = updateBulk().flashcards.single()

            assertThat(flashcard.timesReviewed).isEqualTo(2)
            assertThat(flashcard.timesAttempted).isEqualTo(1)
            assertThat(flashcard.lastReviewDate).isEqualTo(REVIEW_DATE)
        }

        @Test
        fun `should add a review in a suspended set when the stage stays`() {
            givenSuspendedSet()
            givenSession(ReviewSessionType.QUIZ)
            givenFlashcards(flashcard(10L))
            givenUpdates(10L to FlashcardStage.S1)

            assertThat(updateBulk().flashcards.single().timesReviewed).isEqualTo(1)
        }

        private fun updateBulk() =
            service.updateInSessionBulk(user, SET_ID, SESSION_ID, FlashcardSessionBulkUpdateRequest())

        private fun givenUpdates(
            vararg updates: Pair<Long, FlashcardStage>,
            sessionFlashcardIds: Set<Long> = updates.map { it.first }.toSet(),
        ) {
            every { requestValidator.validate(any<FlashcardSessionBulkUpdateRequest>(), FlashcardSessionBulkUpdateRequest::toValid) } returns
                    ValidFlashcardSessionBulkUpdateRequest(
                        items = updates.map { (id, toStage) ->
                            ValidFlashcardSessionBulkUpdateRequest.Item(id, ValidFlashcardReviewUpdateRequest(REVIEW_DATE, FlashcardStage.S1, toStage))
                        },
                        sessionRequest = sessionUpdate(sessionFlashcardIds),
                    )
        }
    }

    private fun givenFlashcards(vararg flashcards: Flashcard) {
        every { flashcardRepository.findAllById(any()) } returns flashcards.toList()
    }

    private fun givenFlashcard(flashcard: Flashcard) {
        every { verificationService.getVerifiedFlashcard(user, SET_ID, flashcard.id) } returns flashcard
    }

    private fun givenSession(type: ReviewSessionType, reviewedIds: LongArray? = null) {
        every { reviewSessionService.getEntity(SET_ID, SESSION_ID) } returns mockk<ReviewSession> {
            every { this@mockk.type } returns type
            every { flashcardIds } returns reviewedIds
        }
    }

    private fun givenSuspendedSet() {
        every { flashcardSet.verifyNotSuspended() } throws HttpBadRequestException(ApiErrorCode.FSS400, "suspended")
    }

    private fun sessionUpdate(flashcardIds: Set<Long>) = ValidReviewSessionUpdateRequest(
        elapsedTime = 42,
        flashcardIds = flashcardIds,
        finished = false,
        metadata = null,
    )

    private fun verifyNothingSaved() {
        verify(exactly = 0) { flashcardRepository.save(any<Flashcard>()) }
    }

    private fun flashcard(
        id: Long,
        stage: FlashcardStage = FlashcardStage.S1,
        flashcardSet: FlashcardSet = this.flashcardSet,
    ) = Flashcard(
        id = id,
        frontSide = "front $id",
        backSide = "back $id",
        stage = stage,
        timesReviewed = 0,
        creationDate = LocalDate.of(2025, 1, 1),
        flashcardSet = flashcardSet,
    )
}

private fun flashcardSet(id: Long) = mockk<FlashcardSet>(relaxed = true) {
    every { this@mockk.id } returns id
}
