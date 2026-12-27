package com.github.elimxim.flashcardsinspace.service

import com.github.elimxim.flashcardsinspace.entity.*
import com.github.elimxim.flashcardsinspace.entity.repository.ChronodayRepository
import com.github.elimxim.flashcardsinspace.entity.repository.DayStreakRepository
import com.github.elimxim.flashcardsinspace.flashcards.Flashcard
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardSet
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardSetRepository
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardSetService
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardSetStatus
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardStage
import com.github.elimxim.flashcardsinspace.language.Language
import com.github.elimxim.flashcardsinspace.shared.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.shared.exception.HttpBadRequestException
import com.github.elimxim.flashcardsinspace.shared.exception.HttpException
import com.github.elimxim.flashcardsinspace.shared.exception.HttpForbiddenException
import com.github.elimxim.flashcardsinspace.shared.exception.HttpInternalServerErrorException
import com.github.elimxim.flashcardsinspace.shared.validation.RequestValidator
import com.github.elimxim.flashcardsinspace.user.User
import com.github.elimxim.flashcardsinspace.web.dto.ChronoBulkUpdateRequest
import com.github.elimxim.flashcardsinspace.web.dto.ChronodayId
import com.github.elimxim.flashcardsinspace.web.dto.toValid
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.ZonedDateTime

@DisplayName("ChronoService")
class ChronoServiceTest {
    private val flashcardSetService = mockk<FlashcardSetService>(relaxed = true)
    private val flashcardSetRepository = mockk<FlashcardSetRepository>()
    private val dayStreakRepository = mockk<DayStreakRepository>()
    private val requestValidator = mockk<RequestValidator>()

    private val service = ChronoService(
        flashcardSetService = flashcardSetService,
        flashcardSetRepository = flashcardSetRepository,
        lightspeedService = LightspeedService(),
        requestValidator = requestValidator,
        dayStreakService = DayStreakService(),
        dayStreakRepository = dayStreakRepository,
        chronodayRepository = mockk<ChronodayRepository>(),
        transactionManager = mockk(relaxed = true),
    )

    private val today = LocalDate.now(ZoneOffset.UTC)
    private val user = testUser()
    private val flashcardSet = testFlashcardSet(user)
    private var nextId = 1L

    @BeforeEach
    fun setUp() {
        every { flashcardSetService.getEntity(flashcardSet.id) } returns flashcardSet
        every { flashcardSetRepository.save(any<FlashcardSet>()) } answers { firstArg() }
        every { dayStreakRepository.save(any<DayStreak>()) } answers { firstArg() }
        every { requestValidator.validate(any<ChronoBulkUpdateRequest>(), ChronoBulkUpdateRequest::toValid) } answers {
            firstArg<ChronoBulkUpdateRequest>().toValid()
        }
    }

    @Nested
    @DisplayName("sync")
    inner class Sync {

        @Test
        fun `should fill the days up to today with prelaunch days for a set that is not started`() {
            addDay(today.minusDays(2), ChronodayStatus.CREATED)

            val response = service.sync(user, flashcardSet.id)

            assertThat(flashcardSet.chronodays.map { it.chronodate })
                .containsExactly(today.minusDays(2), today.minusDays(1), today)
            assertThat(flashcardSet.chronodays.map { it.status }).containsExactly(
                ChronodayStatus.CREATED, ChronodayStatus.PRELAUNCH, ChronodayStatus.PRELAUNCH,
            )
            assertThat(response.chronodays).allSatisfy {
                assertThat(it.seqNumber).isNull()
                assertThat(it.stages).isEmpty()
            }
            assertThat(response.currDay.chronodate).isEqualTo(today)
            assertThat(response.currDay.status).isEqualTo(ChronodayStatus.PRELAUNCH.name)
            verify { flashcardSetRepository.save(flashcardSet) }
        }

        @Test
        fun `should fill the days up to today with not started days for a started set`() {
            start()
            addDay(today.minusDays(2), ChronodayStatus.INITIAL)

            val response = service.sync(user, flashcardSet.id)

            assertThat(flashcardSet.chronodays.map { it.status }).containsExactly(
                ChronodayStatus.INITIAL, ChronodayStatus.NOT_STARTED, ChronodayStatus.NOT_STARTED,
            )
            assertThat(response.currDay.chronodate).isEqualTo(today)
            assertThat(response.currDay.seqNumber).isEqualTo(2)
            assertThat(response.currDay.stages).isNotEmpty()
        }

        @Test
        fun `should fill the days up to today with off days for a suspended set`() {
            start()
            flashcardSet.status = FlashcardSetStatus.SUSPENDED
            addDay(today.minusDays(2), ChronodayStatus.INITIAL)

            val response = service.sync(user, flashcardSet.id)

            assertThat(flashcardSet.chronodays.map { it.status }).containsExactly(
                ChronodayStatus.INITIAL, ChronodayStatus.OFF, ChronodayStatus.OFF,
            )
            assertThat(response.currDay.seqNumber).isNull()
        }

        @Test
        fun `should add nothing when the last day is today`() {
            addDay(today, ChronodayStatus.CREATED)

            service.sync(user, flashcardSet.id)

            assertThat(flashcardSet.chronodays).hasSize(1)
            verify(exactly = 0) { flashcardSetRepository.save(any()) }
        }

        @Test
        fun `should add nothing when the last day is ahead of today`() {
            start()
            addDay(today.minusDays(1), ChronodayStatus.INITIAL)
            addDay(today, ChronodayStatus.COMPLETED)
            addDay(today.plusDays(1), ChronodayStatus.NOT_STARTED)

            val response = service.sync(user, flashcardSet.id)

            assertThat(flashcardSet.chronodays).hasSize(3)
            assertThat(response.currDay.chronodate).isEqualTo(today.plusDays(1))
            verify(exactly = 0) { flashcardSetRepository.save(any()) }
        }

        @Test
        fun `should take the initial day as the current day when it shares its date with the created day`() {
            start()
            addDay(today, ChronodayStatus.CREATED)
            val initialDay = addDay(today, ChronodayStatus.INITIAL)

            val response = service.sync(user, flashcardSet.id)

            assertThat(response.currDay.id).isEqualTo(initialDay.id)
            assertThat(response.currDay.seqNumber).isEqualTo(0)
            assertThat(response.chronodays.take(2).map { it.status })
                .containsExactly(ChronodayStatus.CREATED.name, ChronodayStatus.INITIAL.name)
        }

        @Test
        fun `should give the day after the initial day the first stages`() {
            start()
            addDay(today.minusDays(3), ChronodayStatus.CREATED)
            addDay(today.minusDays(2), ChronodayStatus.PRELAUNCH)
            addDay(today.minusDays(1), ChronodayStatus.INITIAL)

            val response = service.sync(user, flashcardSet.id)

            assertThat(response.chronodays.take(4).map { it.seqNumber }).containsExactly(null, null, 0, 1)
            assertThat(response.currDay.chronodate).isEqualTo(today)
            assertThat(response.currDay.stages).containsExactly(FlashcardStage.S1.name)
        }

        @Test
        fun `should fail when the set has no chronodays`() {
            val exception = assertThrows<HttpInternalServerErrorException> {
                service.sync(user, flashcardSet.id)
            }

            assertThat(exception.apiErrorCode).isEqualTo(ApiErrorCode.LCF500)
        }

        @Test
        fun `should refuse an unverified user`() {
            user.emailVerified = false

            assertThrows<HttpForbiddenException> { service.sync(user, flashcardSet.id) }
        }
    }

    @Nested
    @DisplayName("syncDay")
    inner class SyncDay {

        @BeforeEach
        fun setUp() {
            flashcardSet.flashcards.add(testFlashcard(lastReviewDate = null))
        }

        @Test
        fun `should add the next day after the last day`() {
            start()
            addDay(today.minusDays(1), ChronodayStatus.INITIAL)
            addDay(today, ChronodayStatus.COMPLETED)

            service.syncDay(user, flashcardSet.id, ChronoSyncDay.NEXT)

            assertThat(flashcardSet.chronodays.last().chronodate).isEqualTo(today.plusDays(1))
            assertThat(flashcardSet.chronodays.last().status).isEqualTo(ChronodayStatus.NOT_STARTED)
            verify { flashcardSetRepository.save(flashcardSet) }
        }

        @Test
        fun `should add the next day after the initial day that shares its date with the created day`() {
            start()
            addDay(today, ChronodayStatus.CREATED)
            addDay(today, ChronodayStatus.INITIAL)

            service.syncDay(user, flashcardSet.id, ChronoSyncDay.NEXT)

            assertThat(flashcardSet.chronodays.map { it.chronodate }).containsExactly(today, today, today.plusDays(1))
        }

        @Test
        fun `should remove the last day`() {
            start()
            addDay(today.minusDays(1), ChronodayStatus.INITIAL)
            addDay(today, ChronodayStatus.NOT_STARTED)

            service.syncDay(user, flashcardSet.id, ChronoSyncDay.PREV)

            assertThat(flashcardSet.chronodays.map { it.status }).containsExactly(ChronodayStatus.INITIAL)
            verify { flashcardSetRepository.save(flashcardSet) }
        }

        @Test
        fun `should move the day streak back when its last day is removed`() {
            start()
            addDay(today.minusDays(2), ChronodayStatus.INITIAL)
            val completedDay = addDay(today.minusDays(1), ChronodayStatus.COMPLETED)
            val lastDay = addDay(today, ChronodayStatus.COMPLETED)
            val dayStreak = DayStreak(streak = 2, lastDay = lastDay, flashcardSet = flashcardSet)
            flashcardSet.dayStreak = dayStreak

            service.syncDay(user, flashcardSet.id, ChronoSyncDay.PREV)

            assertThat(dayStreak.streak).isEqualTo(1)
            assertThat(dayStreak.lastDay).isSameAs(completedDay)
            verify { dayStreakRepository.save(dayStreak) }
        }

        @Test
        fun `should refuse to remove the initial day`() {
            start()
            addDay(today, ChronodayStatus.CREATED)
            addDay(today, ChronodayStatus.INITIAL)

            assertRefused(ApiErrorCode.CDO400) { service.syncDay(user, flashcardSet.id, ChronoSyncDay.PREV) }
            assertThat(flashcardSet.chronodays).hasSize(2)
        }

        @Test
        fun `should refuse to remove an off day`() {
            start()
            addDay(today.minusDays(1), ChronodayStatus.INITIAL)
            addDay(today, ChronodayStatus.OFF)

            assertRefused(ApiErrorCode.CDO400) { service.syncDay(user, flashcardSet.id, ChronoSyncDay.PREV) }
        }

        @Test
        fun `should refuse to remove a day with reviews on it`() {
            start()
            addDay(today.minusDays(1), ChronodayStatus.INITIAL)
            addDay(today, ChronodayStatus.IN_PROGRESS)
            flashcardSet.flashcards.add(testFlashcard(lastReviewDate = today))

            assertRefused(ApiErrorCode.CDU400) { service.syncDay(user, flashcardSet.id, ChronoSyncDay.PREV) }
            assertThat(flashcardSet.chronodays).hasSize(2)
        }

        @Test
        fun `should refuse a set that is not started`() {
            addDay(today, ChronodayStatus.CREATED)

            for (day in ChronoSyncDay.entries) {
                assertRefused(ApiErrorCode.FSI400) { service.syncDay(user, flashcardSet.id, day) }
            }
            assertThat(flashcardSet.chronodays).hasSize(1)
        }

        @Test
        fun `should refuse a set without flashcards`() {
            start()
            addDay(today, ChronodayStatus.INITIAL)
            flashcardSet.flashcards.clear()

            assertRefused(ApiErrorCode.FNC400) { service.syncDay(user, flashcardSet.id, ChronoSyncDay.NEXT) }
        }

        @Test
        fun `should refuse a started set without chronodays`() {
            start()

            assertRefused(ApiErrorCode.CDN400) { service.syncDay(user, flashcardSet.id, ChronoSyncDay.NEXT) }
        }
    }

    @Nested
    @DisplayName("bulkUpdate")
    inner class BulkUpdate {

        @Test
        fun `should update the days and return only them with their schedule`() {
            start()
            addDay(today.minusDays(2), ChronodayStatus.INITIAL)
            val day1 = addDay(today.minusDays(1), ChronodayStatus.NOT_STARTED)
            val day2 = addDay(today, ChronodayStatus.NOT_STARTED)

            val response = service.bulkUpdate(user, flashcardSet.id, request(ChronodayStatus.COMPLETED, day1, day2))

            assertThat(day1.status).isEqualTo(ChronodayStatus.COMPLETED)
            assertThat(day2.status).isEqualTo(ChronodayStatus.COMPLETED)
            assertThat(response.chronodays.map { it.id }).containsExactly(day1.id, day2.id)
            assertThat(response.chronodays.map { it.seqNumber }).containsExactly(1, 2)
            assertThat(response.dayStreak.streak).isEqualTo(2)
            verify { flashcardSetRepository.save(flashcardSet) }
        }

        @Test
        fun `should leave the days of other sets alone`() {
            start()
            addDay(today, ChronodayStatus.INITIAL)
            val otherSetDay = Chronoday(id = 999, chronodate = today, status = ChronodayStatus.NOT_STARTED, flashcardSet = flashcardSet)

            val response = service.bulkUpdate(user, flashcardSet.id, request(ChronodayStatus.COMPLETED, otherSetDay))

            assertThat(otherSetDay.status).isEqualTo(ChronodayStatus.NOT_STARTED)
            assertThat(response.chronodays).isEmpty()
            verify(exactly = 0) { flashcardSetRepository.save(any()) }
        }

        @Test
        fun `should refuse to set a status that comes before the schedule`() {
            start()
            addDay(today.minusDays(1), ChronodayStatus.INITIAL)
            val day = addDay(today, ChronodayStatus.NOT_STARTED)

            for (status in listOf(ChronodayStatus.CREATED, ChronodayStatus.PRELAUNCH, ChronodayStatus.INITIAL)) {
                assertRefused(ApiErrorCode.CDS400) { service.bulkUpdate(user, flashcardSet.id, request(status, day)) }
            }
            assertThat(day.status).isEqualTo(ChronodayStatus.NOT_STARTED)
        }

        @Test
        fun `should refuse to change a day that comes before the schedule`() {
            start()
            val createdDay = addDay(today.minusDays(2), ChronodayStatus.CREATED)
            val prelaunchDay = addDay(today.minusDays(1), ChronodayStatus.PRELAUNCH)
            val initialDay = addDay(today, ChronodayStatus.INITIAL)

            for (day in listOf(createdDay, prelaunchDay, initialDay)) {
                assertRefused(ApiErrorCode.CDS400) {
                    service.bulkUpdate(user, flashcardSet.id, request(ChronodayStatus.COMPLETED, day))
                }
            }
            assertThat(flashcardSet.chronodays.map { it.status }).containsExactly(
                ChronodayStatus.CREATED, ChronodayStatus.PRELAUNCH, ChronodayStatus.INITIAL,
            )
        }

        @Test
        fun `should change none of the days when one of them comes before the schedule`() {
            start()
            val initialDay = addDay(today.minusDays(1), ChronodayStatus.INITIAL)
            val day = addDay(today, ChronodayStatus.NOT_STARTED)

            assertRefused(ApiErrorCode.CDS400) {
                service.bulkUpdate(user, flashcardSet.id, request(ChronodayStatus.COMPLETED, initialDay, day))
            }
            assertThat(day.status).isEqualTo(ChronodayStatus.NOT_STARTED)
        }
    }

    private fun start() {
        flashcardSet.startedAt = ZonedDateTime.now()
    }

    private fun addDay(date: LocalDate, status: ChronodayStatus) =
        Chronoday(id = nextId++, chronodate = date, status = status, flashcardSet = flashcardSet)
            .also { flashcardSet.chronodays.add(it) }

    private fun request(status: ChronodayStatus, vararg days: Chronoday) = ChronoBulkUpdateRequest(
        ids = days.map { ChronodayId(it.id.toString()) },
        status = status.name,
    )

    private fun assertRefused(code: ApiErrorCode, action: () -> Unit) {
        val exception = assertThrows<HttpException> { action() }
        assertThat(exception).isInstanceOf(HttpBadRequestException::class.java)
        assertThat(exception.apiErrorCode).isEqualTo(code)
    }

    private fun testFlashcard(lastReviewDate: LocalDate?) = Flashcard(
        stage = FlashcardStage.S1,
        timesReviewed = if (lastReviewDate == null) 0 else 1,
        creationDate = today.minusDays(10),
        lastReviewDate = lastReviewDate,
        flashcardSet = flashcardSet,
    )

    private fun testUser() = User(
        id = 1,
        email = "test@test.com",
        emailVerified = true,
        name = "Test User",
        secret = "secret",
        roles = "USER",
        registeredAt = ZonedDateTime.now(),
        language = Language(id = 1, name = "English", code = "en"),
    )

    private fun testFlashcardSet(user: User) = FlashcardSet(
        id = 1,
        name = "Test Set",
        createdAt = ZonedDateTime.now(),
        language = Language(id = 1, name = "English", code = "en"),
        user = user,
    )
}
