package com.github.elimxim.flashcardsinspace.service

import com.github.elimxim.flashcardsinspace.entity.Flashcard
import com.github.elimxim.flashcardsinspace.entity.FlashcardSet
import com.github.elimxim.flashcardsinspace.entity.FlashcardStage
import com.github.elimxim.flashcardsinspace.entity.ReviewSession
import com.github.elimxim.flashcardsinspace.entity.ReviewSessionType
import com.github.elimxim.flashcardsinspace.entity.User
import com.github.elimxim.flashcardsinspace.entity.repository.FlashcardAudioRepository
import com.github.elimxim.flashcardsinspace.entity.repository.FlashcardPictureRepository
import com.github.elimxim.flashcardsinspace.entity.repository.FlashcardPictureThumbnailRepository
import com.github.elimxim.flashcardsinspace.entity.repository.FlashcardRepository
import com.github.elimxim.flashcardsinspace.service.validation.RequestValidator
import com.github.elimxim.flashcardsinspace.util.verifyNotSuspended
import com.github.elimxim.flashcardsinspace.web.dto.FlashcardBulkCreationRequest
import com.github.elimxim.flashcardsinspace.web.dto.FlashcardBulkRemovalRequest
import com.github.elimxim.flashcardsinspace.web.dto.FlashcardContentBulkUpdateRequest
import com.github.elimxim.flashcardsinspace.web.dto.FlashcardContentUpdateRequest
import com.github.elimxim.flashcardsinspace.web.dto.FlashcardCreationRequest
import com.github.elimxim.flashcardsinspace.web.dto.FlashcardLaunchRequest
import com.github.elimxim.flashcardsinspace.web.dto.FlashcardLaunchResponse
import com.github.elimxim.flashcardsinspace.web.dto.FlashcardMoveBackRequest
import com.github.elimxim.flashcardsinspace.web.dto.FlashcardSessionBulkUpdateRequest
import com.github.elimxim.flashcardsinspace.web.dto.FlashcardSessionUpdateRequest
import com.github.elimxim.flashcardsinspace.web.dto.ReviewSessionDto
import com.github.elimxim.flashcardsinspace.web.dto.ValidFlashcardBulkCreationRequest
import com.github.elimxim.flashcardsinspace.web.dto.ValidFlashcardBulkRemovalRequest
import com.github.elimxim.flashcardsinspace.web.dto.ValidFlashcardContentBulkUpdateRequest
import com.github.elimxim.flashcardsinspace.web.dto.ValidFlashcardContentUpdateRequest
import com.github.elimxim.flashcardsinspace.web.dto.ValidFlashcardCreationRequest
import com.github.elimxim.flashcardsinspace.web.dto.ValidFlashcardLaunchRequest
import com.github.elimxim.flashcardsinspace.web.dto.ValidFlashcardMoveBackRequest
import com.github.elimxim.flashcardsinspace.web.dto.ValidFlashcardReviewUpdateRequest
import com.github.elimxim.flashcardsinspace.web.dto.ValidFlashcardSessionBulkUpdateRequest
import com.github.elimxim.flashcardsinspace.web.dto.ValidFlashcardSessionUpdateRequest
import com.github.elimxim.flashcardsinspace.web.dto.ValidReviewSessionUpdateRequest
import com.github.elimxim.flashcardsinspace.web.dto.toValid
import com.github.elimxim.flashcardsinspace.web.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.web.exception.HttpBadRequestException
import com.github.elimxim.flashcardsinspace.web.exception.HttpConflictException
import com.github.elimxim.flashcardsinspace.web.exception.HttpInvalidRequestFieldsException
import com.github.elimxim.flashcardsinspace.web.exception.HttpNotFoundException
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

class FlashcardServiceTest {
    private val flashcardRepository = mockk<FlashcardRepository>(relaxed = true)
    private val flashcardAudioRepository = mockk<FlashcardAudioRepository>(relaxed = true)
    private val flashcardPictureRepository = mockk<FlashcardPictureRepository>(relaxed = true)
    private val flashcardPictureThumbnailRepository = mockk<FlashcardPictureThumbnailRepository>(relaxed = true)
    private val requestValidator = mockk<RequestValidator>()
    private val reviewSessionService = mockk<ReviewSessionService>()
    private val flashcardLaunchService = mockk<FlashcardLaunchService>()
    // real checks on the flashcards; the set lookup is stubbed below
    private val verificationService = spyk(VerificationService(mockk(), flashcardRepository, mockk()))

    private val service = FlashcardService(
        flashcardRepository = flashcardRepository,
        flashcardAudioRepository = flashcardAudioRepository,
        flashcardPictureRepository = flashcardPictureRepository,
        flashcardPictureThumbnailRepository = flashcardPictureThumbnailRepository,
        requestValidator = requestValidator,
        flashcardLaunchService = flashcardLaunchService,
        reviewSessionService = reviewSessionService,
        verificationService = verificationService,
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
        every { verificationService.verifyFlashcardSet(user, SET_ID) } returns Unit
        every {
            reviewSessionService.updateReviewSession(user, SET_ID, SESSION_ID, any<ValidReviewSessionUpdateRequest>())
        } returns sessionDto
        every { flashcardRepository.save(any<Flashcard>()) } answers { firstArg() }
        every { flashcardRepository.saveAll(any<Iterable<Flashcard>>()) } answers {
            firstArg<Iterable<Flashcard>>().toList()
        }
    }

    @Nested
    inner class Add {

        @Test
        fun `should create the flashcard in the Waiting Room whatever stage is asked`() {
            every { requestValidator.validate(any<FlashcardCreationRequest>(), FlashcardCreationRequest::toValid) } returns creation("front")

            val response = service.add(user, SET_ID, FlashcardCreationRequest())

            assertThat(response.flashcard.frontSide).isEqualTo("front")
            assertThat(response.flashcard.stage).isEqualTo(FlashcardStage.WR.name)
        }

        @Test
        fun `should create every flashcard of a bulk in the Waiting Room whatever stage is asked`() {
            every { requestValidator.validate(any<FlashcardBulkCreationRequest>(), FlashcardBulkCreationRequest::toValid) } returns
                    ValidFlashcardBulkCreationRequest(listOf(creation("one"), creation("two")))

            val response = service.addBulk(user, SET_ID, FlashcardBulkCreationRequest())

            assertThat(response.flashcards.map { it.frontSide }).containsExactly("one", "two")
            assertThat(response.flashcards.map { it.stage }).containsOnly(FlashcardStage.WR.name)
        }

        private fun creation(frontSide: String) = ValidFlashcardCreationRequest(
            frontSide = frontSide,
            backSide = "back",
            stage = FlashcardStage.S3,
            creationDate = LocalDate.of(2025, 1, 1),
        )
    }

    @Nested
    inner class Launch {

        @Test
        fun `should launch the requested flashcards`() {
            val launched = FlashcardLaunchResponse(flashcards = emptyList(), launchedIds = emptyList(), initialized = true)
            givenLaunch(10L, 11L)
            every { flashcardLaunchService.launch(user, flashcardSet, listOf(10L, 11L)) } returns launched

            val response = service.launch(user, SET_ID, FlashcardLaunchRequest())

            assertThat(response).isSameAs(launched)
        }

        private fun givenLaunch(vararg ids: Long) {
            every { requestValidator.validate(any<FlashcardLaunchRequest>(), FlashcardLaunchRequest::toValid) } returns
                    ValidFlashcardLaunchRequest(ids.toList())
        }
    }

    @Nested
    inner class UpdateContent {

        @Test
        fun `should change the text and keep the progress of a flashcard launched meanwhile`() {
            val launched = flashcard(10L, FlashcardStage.S1)
            givenFlashcard(launched)
            givenContent(ValidFlashcardContentUpdateRequest(frontSide = "new front", backSide = "new back"))

            val response = service.updateContent(user, SET_ID, 10L, FlashcardContentUpdateRequest())

            assertThat(response.frontSide).isEqualTo("new front")
            assertThat(response.backSide).isEqualTo("new back")
            assertThat(response.stage).isEqualTo(FlashcardStage.S1.name)
            assertThat(response.timesReviewed).isZero()
            assertThat(response.lastReviewDate).isNull()
            assertThat(response.reviewHistory.history).isEmpty()
        }

        @Test
        fun `should keep a side that is not sent`() {
            givenFlashcard(flashcard(10L))
            givenContent(ValidFlashcardContentUpdateRequest(frontSide = "new front"))

            val response = service.updateContent(user, SET_ID, 10L, FlashcardContentUpdateRequest())

            assertThat(response.backSide).isEqualTo("back 10")
        }

        @Test
        fun `should save nothing when the text is the same`() {
            givenFlashcard(flashcard(10L))
            givenContent(ValidFlashcardContentUpdateRequest(frontSide = "front 10", backSide = "back 10"))

            service.updateContent(user, SET_ID, 10L, FlashcardContentUpdateRequest())

            verifyNothingSaved()
        }

        @Test
        fun `should allow text changes in a suspended set`() {
            givenSuspendedSet()
            givenFlashcard(flashcard(10L))
            givenContent(ValidFlashcardContentUpdateRequest(frontSide = "new front"))

            val response = service.updateContent(user, SET_ID, 10L, FlashcardContentUpdateRequest())

            assertThat(response.frontSide).isEqualTo("new front")
        }

        private fun givenContent(request: ValidFlashcardContentUpdateRequest) {
            every { requestValidator.validate(any<FlashcardContentUpdateRequest>(), FlashcardContentUpdateRequest::toValid) } returns request
        }
    }

    @Nested
    inner class UpdateContentBulk {

        @Test
        fun `should update every flashcard and return them in request order`() {
            givenFlashcards(flashcard(10L), flashcard(11L))
            givenContents(11L to "eleven", 10L to "ten")

            val response = service.updateContentBulk(user, SET_ID, FlashcardContentBulkUpdateRequest())

            assertThat(response.flashcards.map { it.id }).containsExactly(11L, 10L)
            assertThat(response.flashcards.map { it.frontSide }).containsExactly("eleven", "ten")
        }

        @Test
        fun `should change nothing when a flashcard is sent twice`() {
            givenFlashcards(flashcard(10L))
            givenContents(10L to "one", 10L to "two")

            val exception = assertThrows<HttpInvalidRequestFieldsException> {
                service.updateContentBulk(user, SET_ID, FlashcardContentBulkUpdateRequest())
            }

            assertThat(exception.fields).containsExactly("id")
            verifyNothingSaved()
        }

        private fun givenContents(vararg contents: Pair<Long, String>) {
            every { requestValidator.validate(any<FlashcardContentBulkUpdateRequest>(), FlashcardContentBulkUpdateRequest::toValid) } returns
                    ValidFlashcardContentBulkUpdateRequest(
                        contents.map { (id, frontSide) ->
                            ValidFlashcardContentBulkUpdateRequest.Item(id, ValidFlashcardContentUpdateRequest(frontSide = frontSide))
                        }
                    )
        }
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

    @Nested
    inner class MoveBack {

        @Test
        fun `should move flashcards from Outer space to the Waiting Room and record it`() {
            givenFlashcards(flashcard(10L, FlashcardStage.SP), flashcard(11L, FlashcardStage.SP))
            givenMove(10L, 11L)

            val response = service.moveBack(user, SET_ID, FlashcardMoveBackRequest())

            assertThat(response.flashcards.map { it.stage }).containsOnly(FlashcardStage.WR.name)
            assertThat(response.flashcards.map { it.lastReviewDate }).containsOnly(REVIEW_DATE)
            assertThat(response.flashcards.flatMap { it.reviewHistory.history }.map { it.stage })
                .containsExactly(FlashcardStage.SP.name, FlashcardStage.SP.name)
            assertThat(response.flashcards.map { it.timesAttempted }).containsOnly(0)
        }

        @Test
        fun `should leave a flashcard that is no longer in Outer space where it is`() {
            givenFlashcards(flashcard(10L, FlashcardStage.S1))
            givenMove(10L)

            val response = service.moveBack(user, SET_ID, FlashcardMoveBackRequest())

            assertThat(response.flashcards.single().stage).isEqualTo(FlashcardStage.S1.name)
            verifyNothingSaved()
        }

        @Test
        fun `should move nothing in a suspended set`() {
            givenSuspendedSet()
            givenFlashcards(flashcard(10L, FlashcardStage.SP))
            givenMove(10L)

            assertThrows<HttpBadRequestException> { service.moveBack(user, SET_ID, FlashcardMoveBackRequest()) }

            verifyNothingSaved()
        }

        private fun givenMove(vararg ids: Long) {
            every { requestValidator.validate(any<FlashcardMoveBackRequest>(), FlashcardMoveBackRequest::toValid) } returns
                    ValidFlashcardMoveBackRequest(ids.toList(), REVIEW_DATE)
        }
    }

    @Nested
    inner class RemoveBulk {

        @Test
        fun `should remove every flashcard with its audio and pictures`() {
            val flashcards = listOf(flashcard(10L), flashcard(11L))
            givenFlashcards(*flashcards.toTypedArray())
            givenRemovals(10L, 11L)

            service.removeBulk(user, SET_ID, FlashcardBulkRemovalRequest())

            verify { flashcardAudioRepository.deleteByFlashcardIdIn(match { it.toSet() == setOf(10L, 11L) }) }
            verify { flashcardPictureRepository.deleteByFlashcardIdIn(match { it.toSet() == setOf(10L, 11L) }) }
            verify { flashcardPictureThumbnailRepository.deleteByFlashcardIdIn(match { it.toSet() == setOf(10L, 11L) }) }
            verify { flashcardRepository.deleteAll(match<Iterable<Flashcard>> { it.toSet() == flashcards.toSet() }) }
        }

        @Test
        fun `should remove nothing when one flashcard is missing`() {
            givenFlashcards(flashcard(10L))
            givenRemovals(10L, 99L)

            assertThrows<HttpNotFoundException> {
                service.removeBulk(user, SET_ID, FlashcardBulkRemovalRequest())
            }

            verifyNothingRemoved()
        }

        @Test
        fun `should remove nothing when one flashcard belongs to another set`() {
            givenFlashcards(flashcard(10L), flashcard(11L, flashcardSet = flashcardSet(OTHER_SET_ID)))
            givenRemovals(10L, 11L)

            assertThrows<HttpConflictException> {
                service.removeBulk(user, SET_ID, FlashcardBulkRemovalRequest())
            }

            verifyNothingRemoved()
        }

        private fun givenRemovals(vararg ids: Long) {
            every { requestValidator.validate(any<FlashcardBulkRemovalRequest>(), FlashcardBulkRemovalRequest::toValid) } returns
                    ValidFlashcardBulkRemovalRequest(ids.toList())
        }

        private fun verifyNothingRemoved() {
            verify(exactly = 0) { flashcardAudioRepository.deleteByFlashcardIdIn(any()) }
            verify(exactly = 0) { flashcardPictureRepository.deleteByFlashcardIdIn(any()) }
            verify(exactly = 0) { flashcardPictureThumbnailRepository.deleteByFlashcardIdIn(any()) }
            verify(exactly = 0) { flashcardRepository.deleteAll(any<Iterable<Flashcard>>()) }
        }
    }

    private fun givenFlashcards(vararg flashcards: Flashcard) {
        every { flashcardRepository.findAllById(any()) } returns flashcards.toList()
    }

    private fun givenFlashcard(flashcard: Flashcard) {
        every { verificationService.getVerifiedFlashcard(user, SET_ID, flashcard.id) } returns flashcard
    }

    private fun givenSession(type: ReviewSessionType, reviewedIds: LongArray? = null) {
        every { reviewSessionService.getEntity(SESSION_ID) } returns mockk<ReviewSession> {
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
