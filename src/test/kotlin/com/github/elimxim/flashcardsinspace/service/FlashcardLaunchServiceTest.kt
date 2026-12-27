package com.github.elimxim.flashcardsinspace.service

import com.github.elimxim.flashcardsinspace.entity.Flashcard
import com.github.elimxim.flashcardsinspace.entity.FlashcardSet
import com.github.elimxim.flashcardsinspace.entity.FlashcardStage
import com.github.elimxim.flashcardsinspace.entity.User
import com.github.elimxim.flashcardsinspace.entity.repository.FlashcardRepository
import com.github.elimxim.flashcardsinspace.shared.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.shared.exception.HttpBadRequestException
import com.github.elimxim.flashcardsinspace.shared.exception.HttpConflictException
import com.github.elimxim.flashcardsinspace.shared.exception.HttpNotFoundException
import com.github.elimxim.flashcardsinspace.util.verifyNotSuspended
import io.mockk.every
import io.mockk.mockk
import io.mockk.spyk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.TransactionDefinition
import java.time.LocalDate
import java.time.ZonedDateTime

private const val SET_ID = 1L
private const val OTHER_SET_ID = 2L

class FlashcardLaunchServiceTest {
    private val flashcardSetInitService = mockk<FlashcardSetInitService>(relaxed = true)
    private val flashcardRepository = mockk<FlashcardRepository>()
    private val transactionManager = mockk<PlatformTransactionManager>(relaxed = true)
    // real checks on the flashcards; the set lookup is stubbed below
    private val verificationService = spyk(VerificationService(mockk(), flashcardRepository))

    private val service = FlashcardLaunchService(
        flashcardSetInitService = flashcardSetInitService,
        flashcardRepository = flashcardRepository,
        verificationService = verificationService,
        transactionManager = transactionManager,
    )

    private val user = mockk<User>(relaxed = true)
    private val flashcardSet = mockk<FlashcardSet>(relaxed = true) {
        every { id } returns SET_ID
        every { startedAt } returns ZonedDateTime.now()
    }

    @BeforeEach
    fun setUp() {
        every { verificationService.getVerifiedFlashcardSet(user, SET_ID) } returns flashcardSet
        every { flashcardRepository.saveAll(any<Iterable<Flashcard>>()) } answers {
            firstArg<Iterable<Flashcard>>().toList()
        }
    }

    @Test
    fun `should move waiting flashcards to S1`() {
        givenFlashcards(flashcard(10L), flashcard(11L))

        val response = service.launch(user, flashcardSet, listOf(10L, 11L))

        assertThat(response.flashcards.map { it.id }).containsExactlyInAnyOrder(10L, 11L)
        assertThat(response.launchedIds).containsExactlyInAnyOrder(10L, 11L)
        assertThat(response.flashcards.map { it.stage }).containsOnly(FlashcardStage.S1.name)
        assertThat(response.flashcards.map { it.lastUpdatedAt }).doesNotContainNull()
        verify(exactly = 1) { transactionManager.commit(any()) }
    }

    @Test
    fun `should run in its own transaction even inside a caller's one`() {
        givenFlashcards(flashcard(10L))

        service.launch(user, flashcardSet, listOf(10L))

        verify {
            transactionManager.getTransaction(match {
                it.propagationBehavior == TransactionDefinition.PROPAGATION_REQUIRES_NEW
            })
        }
    }

    @Test
    fun `should start the set on its first launch`() {
        every { flashcardSet.startedAt } returns null
        givenFlashcards(flashcard(10L))

        val response = service.launch(user, flashcardSet, listOf(10L))

        assertThat(response.initialized).isTrue()
        verify(exactly = 1) { flashcardSetInitService.init(flashcardSet) }
    }

    @Test
    fun `should leave a started set alone`() {
        givenFlashcards(flashcard(10L))

        val response = service.launch(user, flashcardSet, listOf(10L))

        assertThat(response.initialized).isFalse()
        verify(exactly = 0) { flashcardSetInitService.init(any()) }
    }

    @Test
    fun `should skip flashcards that already left the Waiting Room and return them as they are`() {
        val waiting = flashcard(10L)
        val reviewed = flashcard(11L, FlashcardStage.S3)
        givenFlashcards(waiting, reviewed)

        val response = service.launch(user, flashcardSet, listOf(10L, 11L))

        assertThat(response.launchedIds).containsExactly(10L)
        assertThat(response.flashcards.associate { it.id to it.stage })
            .containsEntry(10L, FlashcardStage.S1.name)
            .containsEntry(11L, FlashcardStage.S3.name)
        assertThat(reviewed.lastUpdatedAt).isNull()
        verify { flashcardRepository.saveAll(listOf(waiting)) }
    }

    @Test
    fun `should neither start the set nor save when no flashcard is waiting`() {
        every { flashcardSet.startedAt } returns null
        givenFlashcards(flashcard(10L, FlashcardStage.S1), flashcard(11L, FlashcardStage.S2))

        val response = service.launch(user, flashcardSet, listOf(10L, 11L))

        assertThat(response.launchedIds).isEmpty()
        assertThat(response.initialized).isFalse()
        assertThat(response.flashcards.map { it.id }).containsExactlyInAnyOrder(10L, 11L)
        verify(exactly = 0) { flashcardSetInitService.init(any()) }
        verify(exactly = 0) { flashcardRepository.saveAll(any<Iterable<Flashcard>>()) }
    }

    @Test
    fun `should launch nothing when one flashcard is missing`() {
        every { flashcardSet.startedAt } returns null
        givenFlashcards(flashcard(10L))

        assertThrows<HttpNotFoundException> {
            service.launch(user, flashcardSet, listOf(10L, 99L))
        }

        verify(exactly = 0) { flashcardSetInitService.init(any()) }
        verify(exactly = 0) { flashcardRepository.saveAll(any<Iterable<Flashcard>>()) }
        verifyRolledBack()
    }

    @Test
    fun `should launch nothing when one flashcard belongs to another set`() {
        every { flashcardSet.startedAt } returns null
        val otherSet = mockk<FlashcardSet>(relaxed = true) {
            every { id } returns OTHER_SET_ID
        }
        givenFlashcards(flashcard(10L), flashcard(11L, flashcardSet = otherSet))

        assertThrows<HttpConflictException> {
            service.launch(user, flashcardSet, listOf(10L, 11L))
        }

        verify(exactly = 0) { flashcardSetInitService.init(any()) }
        verify(exactly = 0) { flashcardRepository.saveAll(any<Iterable<Flashcard>>()) }
        verifyRolledBack()
    }

    @Test
    fun `should launch nothing in a suspended set`() {
        every { flashcardSet.verifyNotSuspended() } throws
                HttpBadRequestException(ApiErrorCode.FSS400, "suspended")
        givenFlashcards(flashcard(10L))

        assertThrows<HttpBadRequestException> {
            service.launch(user, flashcardSet, listOf(10L))
        }

        verify(exactly = 0) { flashcardSetInitService.init(any()) }
        verify(exactly = 0) { flashcardRepository.saveAll(any<Iterable<Flashcard>>()) }
        verifyRolledBack()
    }

    private fun verifyRolledBack() {
        verify(exactly = 1) { transactionManager.rollback(any()) }
        verify(exactly = 0) { transactionManager.commit(any()) }
    }

    private fun givenFlashcards(vararg flashcards: Flashcard) {
        every { flashcardRepository.findAllById(any()) } returns flashcards.toList()
    }

    private fun flashcard(
        id: Long,
        stage: FlashcardStage = FlashcardStage.WR,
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
