package com.github.elimxim.flashcardsinspace.tasks.launch

import com.github.elimxim.flashcardsinspace.flashcards.FlashcardDto
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardLaunchResponse
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardLaunchService
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardRepository
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardSortKey
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardStage
import com.github.elimxim.flashcardsinspace.flashcards.set.FlashcardSet
import com.github.elimxim.flashcardsinspace.flashcards.set.FlashcardSetService
import com.github.elimxim.flashcardsinspace.flashcards.set.FlashcardSetStatus
import com.github.elimxim.flashcardsinspace.tasks.UserTaskSchedule
import com.github.elimxim.flashcardsinspace.tasks.engine.FlashcardsLaunchRunResult
import com.github.elimxim.flashcardsinspace.tasks.engine.UserTaskRunReason
import com.github.elimxim.flashcardsinspace.tasks.engine.UserTaskRunStatus
import com.github.elimxim.flashcardsinspace.user.User
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.LocalDate
import java.time.ZonedDateTime
import java.util.*

private const val SET_ID = 1L

class FlashcardsLaunchTaskExecutorTest {
    private val flashcardSetService = mockk<FlashcardSetService>()
    private val flashcardRepository = mockk<FlashcardRepository>()
    private val flashcardLaunchService = mockk<FlashcardLaunchService>()

    private val executor = FlashcardsLaunchTaskExecutor(
        flashcardSetService = flashcardSetService,
        flashcardRepository = flashcardRepository,
        flashcardLaunchService = flashcardLaunchService,
    )

    private val owner = mockk<User>()
    private val flashcardSet = mockk<FlashcardSet> {
        every { id } returns SET_ID
        every { status } returns FlashcardSetStatus.ACTIVE
        every { user } returns owner
        every { language.code } returns "en"
    }

    @BeforeEach
    fun setUp() {
        every { flashcardSetService.getEntity(SET_ID) } returns flashcardSet
        every { flashcardRepository.countByFlashcardSetIdAndStage(SET_ID, FlashcardStage.S1) } returns 0
        every { flashcardLaunchService.launch(owner, flashcardSet, any()) } answers {
            FlashcardLaunchResponse(
                flashcards = thirdArg<List<Long>>().map { flashcardDto(it) },
                launchedIds = thirdArg(),
                initialized = false,
            )
        }
    }

    @Test
    fun `should move the picked flashcards to S1`() {
        givenWaiting(key(1, "b"), key(2, "a"), key(3, "c"))

        val outcome = executor.execute(task(count = 2, order = order(FlashcardsLaunchOrderField.FRONT_SIDE, SortDirection.ASC)))

        assertThat(outcome.status).isEqualTo(UserTaskRunStatus.SUCCEEDED)
        assertThat((outcome.result as FlashcardsLaunchRunResult).flashcardIds).containsExactly(2L, 1L)
        verify { flashcardLaunchService.launch(owner, flashcardSet, listOf(2L, 1L)) }
    }

    @Test
    fun `should skip when the picked flashcards left the Waiting Room meanwhile`() {
        givenWaiting(key(1, "a"))
        every { flashcardLaunchService.launch(owner, flashcardSet, any()) } returns
                FlashcardLaunchResponse(flashcards = listOf(flashcardDto(1L)), launchedIds = emptyList(), initialized = false)

        val outcome = executor.execute(task())

        assertThat(outcome.status).isEqualTo(UserTaskRunStatus.SKIPPED)
        assertThat(outcome.reason).isEqualTo(UserTaskRunReason.WAITING_ROOM_EMPTY)
    }

    @Test
    fun `should skip a suspended set`() {
        every { flashcardSet.status } returns FlashcardSetStatus.SUSPENDED
        givenWaiting(key(1, "a"))

        val outcome = executor.execute(task())

        assertThat(outcome.status).isEqualTo(UserTaskRunStatus.SKIPPED)
        assertThat(outcome.reason).isEqualTo(UserTaskRunReason.SET_SUSPENDED)
        verify(exactly = 0) { flashcardLaunchService.launch(any(), any(), any()) }
    }

    @Test
    fun `should skip when S1 has more flashcards than the limit`() {
        every { flashcardRepository.countByFlashcardSetIdAndStage(SET_ID, FlashcardStage.S1) } returns 11
        givenWaiting(key(1, "a"))

        val outcome = executor.execute(task(s1Limit = 10))

        assertThat(outcome.status).isEqualTo(UserTaskRunStatus.SKIPPED)
        assertThat(outcome.reason).isEqualTo(UserTaskRunReason.S1_LIMIT_EXCEEDED)
    }

    @Test
    fun `should run when S1 is exactly at the limit`() {
        every { flashcardRepository.countByFlashcardSetIdAndStage(SET_ID, FlashcardStage.S1) } returns 10
        givenWaiting(key(1, "a"))

        val outcome = executor.execute(task(s1Limit = 10))

        assertThat(outcome.status).isEqualTo(UserTaskRunStatus.SUCCEEDED)
    }

    @Test
    fun `should skip an empty Waiting Room`() {
        givenWaiting()

        val outcome = executor.execute(task())

        assertThat(outcome.status).isEqualTo(UserTaskRunStatus.SKIPPED)
        assertThat(outcome.reason).isEqualTo(UserTaskRunReason.WAITING_ROOM_EMPTY)
    }

    @Nested
    inner class Pick {
        private val keys = listOf(
            key(1, "banana", created = 3),
            key(2, "Apple", created = 1),
            key(3, null, created = 2),
            key(4, "apricot", created = 1),
            key(5, "Éclair", created = 4),
        )

        @Test
        fun `should sort alphabetically ignoring case and accents, without a front side last`() {
            assertThat(pick(keys, order(FlashcardsLaunchOrderField.FRONT_SIDE, SortDirection.ASC), 5, Locale.ENGLISH))
                .containsExactly(2L, 4L, 1L, 5L, 3L)
        }

        @Test
        fun `should keep flashcards without a front side last in descending order too`() {
            assertThat(pick(keys, order(FlashcardsLaunchOrderField.FRONT_SIDE, SortDirection.DESC), 5, Locale.ENGLISH))
                .containsExactly(5L, 1L, 4L, 2L, 3L)
        }

        @Test
        fun `should sort by creation date, then by the order added`() {
            assertThat(pick(keys, order(FlashcardsLaunchOrderField.CREATED, SortDirection.ASC), 5, Locale.ENGLISH))
                .containsExactly(2L, 4L, 3L, 1L, 5L)
            assertThat(pick(keys, order(FlashcardsLaunchOrderField.CREATED, SortDirection.DESC), 5, Locale.ENGLISH))
                .containsExactly(5L, 1L, 3L, 4L, 2L)
        }

        @Test
        fun `should take at most the count`() {
            assertThat(pick(keys, order(FlashcardsLaunchOrderField.CREATED, SortDirection.ASC), 2, Locale.ENGLISH)).containsExactly(2L, 4L)
            assertThat(pick(keys, order(FlashcardsLaunchOrderField.RANDOM), 3, Locale.ENGLISH)).hasSize(3).doesNotHaveDuplicates()
            assertThat(pick(keys, order(FlashcardsLaunchOrderField.RANDOM), 10, Locale.ENGLISH)).hasSize(5)
        }
    }

    private fun givenWaiting(vararg keys: FlashcardSortKey) {
        every { flashcardRepository.findSortKeysByFlashcardSetIdAndStage(SET_ID, FlashcardStage.WR) } returns keys.toList()
    }

    private fun task(
        count: Int = 5,
        s1Limit: Int? = null,
        order: FlashcardsLaunchOrder = FlashcardsLaunchOrder(FlashcardsLaunchOrderField.CREATED, SortDirection.ASC),
    ) = FlashcardsLaunchUserTask(
        name = "Autopilot",
        schedule = UserTaskSchedule(mapOf(DayOfWeek.MONDAY to listOf(LocalTime.parse("09:00")))),
        createdAt = ZonedDateTime.now(),
        flashcardSet = flashcardSet,
        settings = FlashcardsLaunchSettings(count = count, s1Limit = s1Limit, order = order),
    )
}

private fun key(id: Long, frontSide: String?, created: Int = 1) = object : FlashcardSortKey {
    override val id = id
    override val frontSide = frontSide
    override val creationDate: LocalDate = LocalDate.of(2026, 12, created)
}

private fun flashcardDto(id: Long) = mockk<FlashcardDto> {
    every { this@mockk.id } returns id
}

private fun order(field: FlashcardsLaunchOrderField, direction: SortDirection? = null) =
    FlashcardsLaunchOrder(field, direction)
