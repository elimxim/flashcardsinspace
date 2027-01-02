package com.github.elimxim.flashcardsinspace.flashcards.chrono.suspend

import com.github.elimxim.flashcardsinspace.flashcards.chrono.Chronoday
import com.github.elimxim.flashcardsinspace.flashcards.chrono.ChronodayStatus
import com.github.elimxim.flashcardsinspace.flashcards.chrono.lightspeed.LightspeedService
import com.github.elimxim.flashcardsinspace.flashcards.set.FlashcardSet
import com.github.elimxim.flashcardsinspace.flashcards.set.FlashcardSetRepository
import com.github.elimxim.flashcardsinspace.flashcards.set.FlashcardSetService
import com.github.elimxim.flashcardsinspace.flashcards.set.FlashcardSetStatus
import com.github.elimxim.flashcardsinspace.flashcards.set.FlashcardSetUpdateRequest
import com.github.elimxim.flashcardsinspace.flashcards.set.ValidFlashcardSetUpdateRequest
import com.github.elimxim.flashcardsinspace.flashcards.set.toValid
import com.github.elimxim.flashcardsinspace.shared.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.shared.exception.HttpException
import com.github.elimxim.flashcardsinspace.shared.validation.RequestValidator
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import java.time.LocalDate
import java.time.ZonedDateTime
import java.util.Optional

private const val SET_ID = 1L

class FlashcardSetSuspendServiceTest {
    private val flashcardSetRepository = mockk<FlashcardSetRepository>()
    private val requestValidator = mockk<RequestValidator>()

    private val service = FlashcardSetSuspendService(
        flashcardSetService = FlashcardSetService(
            flashcardSetRepository = flashcardSetRepository,
            flashcardRepository = mockk(),
            flashcardAudioRepository = mockk(),
            flashcardPictureRepository = mockk(),
            flashcardPictureThumbnailRepository = mockk(),
            languageService = mockk(),
            requestValidator = requestValidator,
            flashcardSetCleanups = emptyList(),
            transactionManager = mockk(relaxed = true),
        ),
        flashcardSetRepository = flashcardSetRepository,
        requestValidator = requestValidator,
        lightspeedService = LightspeedService(),
        transactionManager = mockk(relaxed = true),
    )

    private val today = LocalDate.of(2026, 12, 27)
    private val flashcardSet = FlashcardSet(
        id = SET_ID,
        name = "Planets",
        createdAt = ZonedDateTime.now(),
        startedAt = ZonedDateTime.now(),
        language = mockk { every { id } returns 1L },
        user = mockk(),
    )

    @BeforeEach
    fun setUp() {
        every { flashcardSetRepository.findById(SET_ID) } returns Optional.of(flashcardSet)
        every { flashcardSetRepository.save(any<FlashcardSet>()) } answers { firstArg() }
        requestUpdate(ValidFlashcardSetUpdateRequest(status = FlashcardSetStatus.SUSPENDED))
    }

    @Test
    fun `should suspend the set and turn its current day off`() {
        addDay(today.minusDays(2), ChronodayStatus.INITIAL)
        addDay(today.minusDays(1), ChronodayStatus.NOT_STARTED)
        addDay(today, ChronodayStatus.NOT_STARTED)

        val response = suspendSet()

        assertThat(flashcardSet.status).isEqualTo(FlashcardSetStatus.SUSPENDED)
        assertThat(flashcardSet.chronodays.map { it.status }).containsExactly(
            ChronodayStatus.INITIAL, ChronodayStatus.NOT_STARTED, ChronodayStatus.OFF,
        )
        assertThat(response.flashcardSet.status).isEqualTo("SUSPENDED")
        assertThat(response.currDay.chronodate).isEqualTo(today)
        assertThat(response.currDay.status).isEqualTo("OFF")
        assertThat(response.currDay.stages).isEmpty()
        verify(exactly = 1) { flashcardSetRepository.save(flashcardSet) }
    }

    @ParameterizedTest
    @EnumSource(ChronodayStatus::class, names = ["IN_PROGRESS", "COMPLETED"])
    fun `should keep a current day that was already used`(status: ChronodayStatus) {
        addDay(today.minusDays(1), ChronodayStatus.INITIAL)
        addDay(today, status)

        val response = suspendSet()

        assertThat(flashcardSet.status).isEqualTo(FlashcardSetStatus.SUSPENDED)
        assertThat(response.currDay.status).isEqualTo(status.name)
    }

    @Test
    fun `should return the initial day when the set was created and started on the same day`() {
        addDay(today, ChronodayStatus.CREATED)
        addDay(today, ChronodayStatus.INITIAL)

        val response = suspendSet()

        assertThat(response.currDay.status).isEqualTo("INITIAL")
        assertThat(flashcardSet.chronodays.map { it.status })
            .containsExactly(ChronodayStatus.CREATED, ChronodayStatus.INITIAL)
    }

    @Test
    fun `should save the other settings and suspend whatever status is sent`() {
        addDay(today, ChronodayStatus.INITIAL)
        requestUpdate(ValidFlashcardSetUpdateRequest(name = "Stars", status = FlashcardSetStatus.ACTIVE))

        val response = suspendSet()

        assertThat(response.flashcardSet.name).isEqualTo("Stars")
        assertThat(flashcardSet.name).isEqualTo("Stars")
        assertThat(flashcardSet.status).isEqualTo(FlashcardSetStatus.SUSPENDED)
    }

    @Test
    fun `should accept a repeated request`() {
        addDay(today.minusDays(1), ChronodayStatus.INITIAL)
        addDay(today, ChronodayStatus.NOT_STARTED)

        val first = suspendSet()
        val second = suspendSet()

        assertThat(second.flashcardSet.status).isEqualTo("SUSPENDED")
        assertThat(second.currDay).isEqualTo(first.currDay)
        assertThat(second.chronodays).isEqualTo(first.chronodays)
    }

    @Test
    fun `should refuse a set that is not started`() {
        addDay(today, ChronodayStatus.CREATED)
        flashcardSet.startedAt = null

        assertRefused(ApiErrorCode.FSI400)
    }

    @Test
    fun `should refuse a set without chronodays`() {
        assertRefused(ApiErrorCode.FNC400)
    }

    private fun suspendSet() = service.suspend(SET_ID, FlashcardSetUpdateRequest())

    private fun assertRefused(code: ApiErrorCode) {
        val statusBefore = flashcardSet.status
        val exception = assertThrows<HttpException> { suspendSet() }
        assertThat(exception.apiErrorCode).isEqualTo(code)
        assertThat(flashcardSet.status).isEqualTo(statusBefore)
        verify(exactly = 0) { flashcardSetRepository.save(any()) }
    }

    private fun requestUpdate(request: ValidFlashcardSetUpdateRequest) {
        every {
            requestValidator.validate(any<FlashcardSetUpdateRequest>(), FlashcardSetUpdateRequest::toValid)
        } returns request
    }

    private fun addDay(date: LocalDate, status: ChronodayStatus) {
        flashcardSet.chronodays.add(
            Chronoday(
                id = flashcardSet.chronodays.size + 1L,
                chronodate = date,
                status = status,
                flashcardSet = flashcardSet,
            )
        )
    }
}
