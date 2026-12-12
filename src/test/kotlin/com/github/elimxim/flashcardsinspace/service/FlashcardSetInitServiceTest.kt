package com.github.elimxim.flashcardsinspace.service

import com.github.elimxim.flashcardsinspace.entity.Chronoday
import com.github.elimxim.flashcardsinspace.entity.ChronodayStatus
import com.github.elimxim.flashcardsinspace.entity.FlashcardSet
import com.github.elimxim.flashcardsinspace.entity.repository.FlashcardSetRepository
import com.github.elimxim.flashcardsinspace.web.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.web.exception.HttpBadRequestException
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.LocalDate
import java.time.ZoneId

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
            val chronodays = mutableListOf<Chronoday>()
            val flashcardSet = flashcardSet(timezone, chronodays)

            service.init(flashcardSet)

            assertThat(chronodays).singleElement().satisfies({
                assertThat(it.status).isEqualTo(ChronodayStatus.INITIAL)
                assertThat(it.chronodate).isEqualTo(LocalDate.now(ZoneId.of(timezone)))
            })
        }
    }

    @Test
    fun `should record when the set started`() {
        val flashcardSet = flashcardSet("UTC", mutableListOf())

        service.init(flashcardSet)

        verify { flashcardSet.startedAt = any() }
        verify { flashcardSetRepository.save(flashcardSet) }
    }

    @Test
    fun `should refuse a set that is already started`() {
        val flashcardSet = flashcardSet("UTC", mutableListOf(mockk()))

        val exception = assertThrows<HttpBadRequestException> {
            service.init(flashcardSet)
        }

        assertThat(exception.apiErrorCode).isEqualTo(ApiErrorCode.SAS400)
        verify(exactly = 0) { flashcardSetRepository.save(any()) }
    }

    private fun flashcardSet(timezone: String, chronodays: MutableList<Chronoday>) =
        mockk<FlashcardSet>(relaxed = true) {
            every { user.timezone } returns timezone
            every { this@mockk.chronodays } returns chronodays
        }
}
