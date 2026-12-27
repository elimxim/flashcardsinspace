package com.github.elimxim.flashcardsinspace.service

import com.github.elimxim.flashcardsinspace.entity.Chronoday
import com.github.elimxim.flashcardsinspace.entity.ChronodayStatus
import com.github.elimxim.flashcardsinspace.entity.FlashcardSet
import com.github.elimxim.flashcardsinspace.entity.repository.FlashcardSetRepository
import com.github.elimxim.flashcardsinspace.shared.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.shared.exception.HttpBadRequestException
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime

class FlashcardSetInitServiceTest {
    private val flashcardSetRepository = mockk<FlashcardSetRepository>(relaxed = true)

    private val service = FlashcardSetInitService(flashcardSetRepository)

    @BeforeEach
    fun setUp() {
        every { flashcardSetRepository.save(any<FlashcardSet>()) } answers { firstArg() }
    }

    @Test
    fun `should start the set with today in the user's timezone as its initial day`() {
        // UTC+14 and UTC-11 are 25 hours apart, so their dates always differ
        for (timezone in listOf("Pacific/Kiritimati", "Pacific/Pago_Pago")) {
            val today = LocalDate.now(ZoneId.of(timezone))
            val chronodays = mutableListOf(chronoday(today.minusDays(1), ChronodayStatus.CREATED))
            val flashcardSet = flashcardSet(timezone, chronodays)

            service.init(flashcardSet)

            assertThat(chronodays.last().status).isEqualTo(ChronodayStatus.INITIAL)
            assertThat(chronodays.last().chronodate).isEqualTo(today)
        }
    }

    @Test
    fun `should refuse a set that has no chronodays`() {
        val flashcardSet = flashcardSet("UTC", mutableListOf())

        val exception = assertThrows<HttpBadRequestException> {
            service.init(flashcardSet)
        }

        assertThat(exception.apiErrorCode).isEqualTo(ApiErrorCode.CDN400)
        verify(exactly = 0) { flashcardSet.startedAt = any() }
        verify(exactly = 0) { flashcardSetRepository.save(any()) }
    }

    @Test
    fun `should keep today's created day and add the initial day on the same date`() {
        val today = LocalDate.now(ZoneOffset.UTC)
        val chronodays = mutableListOf(chronoday(today, ChronodayStatus.CREATED))
        val flashcardSet = flashcardSet("UTC", chronodays)

        service.init(flashcardSet)

        assertThat(chronodays.map { it.status })
            .containsExactly(ChronodayStatus.CREATED, ChronodayStatus.INITIAL)
        assertThat(chronodays.map { it.chronodate }).containsOnly(today)
    }

    @Test
    fun `should add the initial day on the created day's date when it is ahead of today`() {
        val tomorrow = LocalDate.now(ZoneOffset.UTC).plusDays(1)
        val chronodays = mutableListOf(chronoday(tomorrow, ChronodayStatus.CREATED))
        val flashcardSet = flashcardSet("UTC", chronodays)

        service.init(flashcardSet)

        assertThat(chronodays.map { it.status })
            .containsExactly(ChronodayStatus.CREATED, ChronodayStatus.INITIAL)
        assertThat(chronodays.map { it.chronodate }).containsOnly(tomorrow)
    }

    @Test
    fun `should make today's prelaunch day the initial day`() {
        val today = LocalDate.now(ZoneOffset.UTC)
        val chronodays = mutableListOf(
            chronoday(today.minusDays(1), ChronodayStatus.CREATED),
            chronoday(today, ChronodayStatus.PRELAUNCH),
        )
        val flashcardSet = flashcardSet("UTC", chronodays)

        service.init(flashcardSet)

        assertThat(chronodays.map { it.status })
            .containsExactly(ChronodayStatus.CREATED, ChronodayStatus.INITIAL)
    }

    @Test
    fun `should fill the days missing before today with prelaunch days`() {
        val today = LocalDate.now(ZoneOffset.UTC)
        val chronodays = mutableListOf(chronoday(today.minusDays(3), ChronodayStatus.CREATED))
        val flashcardSet = flashcardSet("UTC", chronodays)

        service.init(flashcardSet)

        assertThat(chronodays.map { it.chronodate }).containsExactly(
            today.minusDays(3), today.minusDays(2), today.minusDays(1), today,
        )
        assertThat(chronodays.map { it.status }).containsExactly(
            ChronodayStatus.CREATED,
            ChronodayStatus.PRELAUNCH,
            ChronodayStatus.PRELAUNCH,
            ChronodayStatus.INITIAL,
        )
    }

    @Test
    fun `should make the last day the initial day when it is ahead of today`() {
        val today = LocalDate.now(ZoneOffset.UTC)
        val chronodays = mutableListOf(
            chronoday(today, ChronodayStatus.CREATED),
            chronoday(today.plusDays(1), ChronodayStatus.PRELAUNCH),
        )
        val flashcardSet = flashcardSet("UTC", chronodays)

        service.init(flashcardSet)

        assertThat(chronodays.map { it.status })
            .containsExactly(ChronodayStatus.CREATED, ChronodayStatus.INITIAL)
    }

    @Test
    fun `should record when the set started`() {
        val today = LocalDate.now(ZoneOffset.UTC)
        val flashcardSet = flashcardSet("UTC", mutableListOf(chronoday(today, ChronodayStatus.CREATED)))

        service.init(flashcardSet)

        verify { flashcardSet.startedAt = any() }
        verify { flashcardSetRepository.save(flashcardSet) }
    }

    @Test
    fun `should refuse a set that is already started`() {
        val flashcardSet = flashcardSet("UTC", mutableListOf(), startedAt = ZonedDateTime.now())

        val exception = assertThrows<HttpBadRequestException> {
            service.init(flashcardSet)
        }

        assertThat(exception.apiErrorCode).isEqualTo(ApiErrorCode.SAS400)
        verify(exactly = 0) { flashcardSetRepository.save(any()) }
    }

    @Test
    fun `should refuse a set that already has an initial day`() {
        val today = LocalDate.now(ZoneOffset.UTC)
        val chronodays = mutableListOf(chronoday(today.minusDays(1), ChronodayStatus.INITIAL))
        val flashcardSet = flashcardSet("UTC", chronodays)

        val exception = assertThrows<HttpBadRequestException> {
            service.init(flashcardSet)
        }

        assertThat(exception.apiErrorCode).isEqualTo(ApiErrorCode.SAS400)
        assertThat(chronodays.map { it.status }).containsExactly(ChronodayStatus.INITIAL)
        verify(exactly = 0) { flashcardSetRepository.save(any()) }
    }

    @Test
    fun `should make today's prelaunch day the initial day when the created day shares no date with it`() {
        val today = LocalDate.now(ZoneOffset.UTC)
        val chronodays = mutableListOf(
            chronoday(today.minusDays(2), ChronodayStatus.CREATED),
            chronoday(today.minusDays(1), ChronodayStatus.PRELAUNCH),
            chronoday(today, ChronodayStatus.PRELAUNCH),
        )
        val flashcardSet = flashcardSet("UTC", chronodays)

        service.init(flashcardSet)

        assertThat(chronodays.map { it.status }).containsExactly(
            ChronodayStatus.CREATED, ChronodayStatus.PRELAUNCH, ChronodayStatus.INITIAL,
        )
        assertThat(chronodays.map { it.chronodate }).doesNotHaveDuplicates()
    }

    private fun flashcardSet(
        timezone: String,
        chronodays: MutableList<Chronoday>,
        startedAt: ZonedDateTime? = null,
    ) = mockk<FlashcardSet>(relaxed = true) {
        every { user.timezone } returns timezone
        every { this@mockk.chronodays } returns chronodays
        every { this@mockk.startedAt } returns startedAt
    }

    private fun chronoday(date: LocalDate, status: ChronodayStatus) =
        Chronoday(chronodate = date, status = status, flashcardSet = mockk())
}
