package com.github.elimxim.flashcardsinspace.flashcards

import com.github.elimxim.flashcardsinspace.flashcards.audio.FlashcardAudioRepository
import com.github.elimxim.flashcardsinspace.flashcards.picture.FlashcardPictureRepository
import com.github.elimxim.flashcardsinspace.flashcards.picture.FlashcardPictureThumbnailRepository
import com.github.elimxim.flashcardsinspace.flashcards.set.FlashcardSet
import com.github.elimxim.flashcardsinspace.flashcards.set.FlashcardSetService
import com.github.elimxim.flashcardsinspace.flashcards.set.FlashcardSetStatus
import com.github.elimxim.flashcardsinspace.shared.exception.HttpInvalidRequestFieldsException
import com.github.elimxim.flashcardsinspace.shared.exception.HttpNotFoundException
import com.github.elimxim.flashcardsinspace.shared.validation.RequestValidator
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.LocalDate

private const val SET_ID = 1L
private val REVIEW_DATE = LocalDate.of(2025, 2, 1)

class FlashcardServiceTest {
    private val flashcardRepository = mockk<FlashcardRepository>(relaxed = true)
    private val flashcardAudioRepository = mockk<FlashcardAudioRepository>(relaxed = true)
    private val flashcardPictureRepository = mockk<FlashcardPictureRepository>(relaxed = true)
    private val flashcardPictureThumbnailRepository = mockk<FlashcardPictureThumbnailRepository>(relaxed = true)
    private val requestValidator = mockk<RequestValidator>()
    private val flashcardLaunchService = mockk<FlashcardLaunchService>()
    private val flashcardSetService = mockk<FlashcardSetService>()

    private val service = FlashcardService(
        flashcardRepository = flashcardRepository,
        flashcardAudioRepository = flashcardAudioRepository,
        flashcardPictureRepository = flashcardPictureRepository,
        flashcardPictureThumbnailRepository = flashcardPictureThumbnailRepository,
        requestValidator = requestValidator,
        flashcardLaunchService = flashcardLaunchService,
        flashcardSetService = flashcardSetService,
    )

    private val flashcardSet = flashcardSet(SET_ID)

    @BeforeEach
    fun setUp() {
        every { flashcardSetService.getEntity(SET_ID) } returns flashcardSet
        every { flashcardRepository.save(any<Flashcard>()) } answers { firstArg() }
        every { flashcardRepository.saveAll(any<Iterable<Flashcard>>()) } answers {
            firstArg<Iterable<Flashcard>>().toList()
        }
    }

    @Nested
    inner class Add {

        @Test
        fun `should create the flashcard in the Waiting Room whatever stage is asked`() {
            every {
                requestValidator.validate(
                    any<FlashcardCreationRequest>(),
                    FlashcardCreationRequest::toValid
                )
            } returns creation("front")

            val response = service.add(SET_ID, FlashcardCreationRequest())

            assertThat(response.flashcard.frontSide).isEqualTo("front")
            assertThat(response.flashcard.stage).isEqualTo(FlashcardStage.WR.name)
        }

        @Test
        fun `should create a draft only when it is asked`() {
            val saved = mutableListOf<Flashcard>()
            every { flashcardRepository.save(capture(saved)) } answers { firstArg() }
            every {
                requestValidator.validate(any<FlashcardCreationRequest>(), FlashcardCreationRequest::toValid)
            } returnsMany listOf(creation("front"), creation("front").copy(draft = true))

            repeat(2) { service.add(SET_ID, FlashcardCreationRequest()) }

            assertThat(saved.map { it.draft }).containsExactly(false, true)
        }

        @Test
        fun `should create every flashcard of a bulk in the Waiting Room whatever stage is asked`() {
            every {
                requestValidator.validate(
                    any<FlashcardBulkCreationRequest>(),
                    FlashcardBulkCreationRequest::toValid
                )
            } returns
                    ValidFlashcardBulkCreationRequest(listOf(creation("one"), creation("two")))

            val response = service.addBulk(SET_ID, FlashcardBulkCreationRequest())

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
            val launched =
                FlashcardLaunchResponse(flashcards = emptyList(), launchedIds = emptyList(), initialized = true)
            every { requestValidator.validate(any<FlashcardLaunchRequest>(), FlashcardLaunchRequest::toValid) } returns
                    ValidFlashcardLaunchRequest(listOf(10L, 11L))
            every { flashcardLaunchService.launch(SET_ID, listOf(10L, 11L)) } returns launched

            val response = service.launch(SET_ID, FlashcardLaunchRequest())

            assertThat(response).isSameAs(launched)
        }
    }

    @Nested
    inner class UpdateContent {

        @Test
        fun `should change the text and keep the progress of a flashcard launched meanwhile`() {
            val launched = flashcard(10L, FlashcardStage.S1)
            givenFlashcard(launched)
            givenContent(ValidFlashcardContentUpdateRequest(frontSide = "new front", backSide = "new back"))

            val response = service.updateContent(SET_ID, 10L, FlashcardContentUpdateRequest())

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

            val response = service.updateContent(SET_ID, 10L, FlashcardContentUpdateRequest())

            assertThat(response.backSide).isEqualTo("back 10")
        }

        @Test
        fun `should save nothing when the text is the same`() {
            givenFlashcard(flashcard(10L))
            givenContent(ValidFlashcardContentUpdateRequest(frontSide = "front 10", backSide = "back 10"))

            service.updateContent(SET_ID, 10L, FlashcardContentUpdateRequest())

            verifyNothingSaved()
        }

        @Test
        fun `should allow text changes in a suspended set`() {
            givenSuspendedSet()
            givenFlashcard(flashcard(10L))
            givenContent(ValidFlashcardContentUpdateRequest(frontSide = "new front"))

            val response = service.updateContent(SET_ID, 10L, FlashcardContentUpdateRequest())

            assertThat(response.frontSide).isEqualTo("new front")
        }

        private fun givenContent(request: ValidFlashcardContentUpdateRequest) {
            every {
                requestValidator.validate(
                    any<FlashcardContentUpdateRequest>(),
                    FlashcardContentUpdateRequest::toValid
                )
            } returns request
        }
    }

    @Nested
    inner class UpdateContentBulk {

        @Test
        fun `should update every flashcard and return them in request order`() {
            givenFlashcards(flashcard(10L), flashcard(11L))
            givenContents(11L to "eleven", 10L to "ten")

            val response = service.updateContentBulk(SET_ID, FlashcardContentBulkUpdateRequest())

            assertThat(response.flashcards.map { it.id }).containsExactly(11L, 10L)
            assertThat(response.flashcards.map { it.frontSide }).containsExactly("eleven", "ten")
            assertThat(response.flashcards.map { it.backSide }).containsExactly("back 11", "back 10")
        }

        @Test
        fun `should change nothing when a flashcard is sent twice`() {
            givenFlashcards(flashcard(10L))
            givenContents(10L to "one", 10L to "two")

            val exception = assertThrows<HttpInvalidRequestFieldsException> {
                service.updateContentBulk(SET_ID, FlashcardContentBulkUpdateRequest())
            }

            assertThat(exception.fields).containsExactly("id")
            verifyNothingSaved()
        }

        private fun givenContents(vararg contents: Pair<Long, String>) {
            every {
                requestValidator.validate(
                    any<FlashcardContentBulkUpdateRequest>(),
                    FlashcardContentBulkUpdateRequest::toValid
                )
            } returns
                    ValidFlashcardContentBulkUpdateRequest(
                        contents.map { (id, frontSide) ->
                            ValidFlashcardContentBulkUpdateRequest.Item(
                                id,
                                ValidFlashcardContentUpdateRequest(frontSide = frontSide)
                            )
                        }
                    )
        }
    }

    @Nested
    inner class MoveBack {

        @Test
        fun `should move flashcards from Outer space to the Waiting Room and record it`() {
            givenFlashcards(flashcard(10L, FlashcardStage.SP), flashcard(11L, FlashcardStage.SP))
            givenMove(10L, 11L)

            val response = service.moveBack(SET_ID, FlashcardMoveBackRequest())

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

            val response = service.moveBack(SET_ID, FlashcardMoveBackRequest())

            assertThat(response.flashcards.single().stage).isEqualTo(FlashcardStage.S1.name)
            verifyNothingSaved()
        }

        @Test
        fun `should move flashcards in a suspended set`() {
            givenSuspendedSet()
            givenFlashcards(flashcard(10L, FlashcardStage.SP))
            givenMove(10L)

            val response = service.moveBack(SET_ID, FlashcardMoveBackRequest())

            assertThat(response.flashcards.single().stage).isEqualTo(FlashcardStage.WR.name)
        }

        private fun givenMove(vararg ids: Long) {
            every {
                requestValidator.validate(
                    any<FlashcardMoveBackRequest>(),
                    FlashcardMoveBackRequest::toValid
                )
            } returns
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

            service.removeBulk(SET_ID, FlashcardBulkRemovalRequest())

            verify { flashcardAudioRepository.deleteByFlashcardIdIn(match { it.toSet() == setOf(10L, 11L) }) }
            verify { flashcardPictureRepository.deleteByFlashcardIdIn(match { it.toSet() == setOf(10L, 11L) }) }
            verify {
                flashcardPictureThumbnailRepository.deleteByFlashcardIdIn(match {
                    it.toSet() == setOf(
                        10L,
                        11L
                    )
                })
            }
            verify { flashcardRepository.deleteAll(match<Iterable<Flashcard>> { it.toSet() == flashcards.toSet() }) }
        }

        @Test
        fun `should remove nothing when one flashcard is missing`() {
            givenFlashcards(flashcard(10L))
            givenRemovals(10L, 99L)

            assertThrows<HttpNotFoundException> {
                service.removeBulk(SET_ID, FlashcardBulkRemovalRequest())
            }

            verifyNothingRemoved()
        }

        private fun givenRemovals(vararg ids: Long) {
            every {
                requestValidator.validate(
                    any<FlashcardBulkRemovalRequest>(),
                    FlashcardBulkRemovalRequest::toValid
                )
            } returns
                    ValidFlashcardBulkRemovalRequest(ids.toList())
        }

        private fun verifyNothingRemoved() {
            verify(exactly = 0) { flashcardAudioRepository.deleteByFlashcardIdIn(any()) }
            verify(exactly = 0) { flashcardPictureRepository.deleteByFlashcardIdIn(any()) }
            verify(exactly = 0) { flashcardPictureThumbnailRepository.deleteByFlashcardIdIn(any()) }
            verify(exactly = 0) { flashcardRepository.deleteAll(any<Iterable<Flashcard>>()) }
        }
    }

    @Nested
    inner class Publish {

        @Test
        fun `should publish a draft, and a published flashcard again`() {
            val flashcard = flashcard(1L).apply { draft = true }
            givenFlashcard(flashcard)

            repeat(2) {
                service.publish(SET_ID, 1L)
                assertThat(flashcard.draft).isFalse()
            }
        }

        @Test
        fun `should change the text of a draft, but not find it otherwise`() {
            val flashcard = flashcard(1L).apply { draft = true }
            givenFlashcard(flashcard)
            every {
                requestValidator.validate(
                    any<FlashcardContentUpdateRequest>(),
                    FlashcardContentUpdateRequest::toValid
                )
            } returns ValidFlashcardContentUpdateRequest(frontSide = "Mars")

            service.updateContent(SET_ID, 1L, FlashcardContentUpdateRequest())

            assertThat(flashcard.frontSide).isEqualTo("Mars")
            assertThat(flashcard.draft).isTrue()
            assertThrows<HttpNotFoundException> { service.remove(SET_ID, 1L) }
        }
    }

    private fun givenFlashcards(vararg flashcards: Flashcard) {
        every { flashcardRepository.findAllByIdInAndFlashcardSetIdAndDraftFalse(any(), SET_ID) } returns flashcards.toList()
    }

    private fun givenFlashcard(flashcard: Flashcard) {
        every { flashcardRepository.findByIdAndFlashcardSetId(flashcard.id, SET_ID) } returns flashcard
    }

    private fun givenSuspendedSet() {
        every { flashcardSet.status } returns FlashcardSetStatus.SUSPENDED
    }

    private fun verifyNothingSaved() {
        verify(exactly = 0) { flashcardRepository.save(any<Flashcard>()) }
    }

    private fun flashcard(
        id: Long,
        stage: FlashcardStage = FlashcardStage.S1,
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
