package com.github.elimxim.flashcardsinspace.flashcards.set

import com.github.elimxim.flashcardsinspace.flashcards.FlashcardRepository
import com.github.elimxim.flashcardsinspace.flashcards.chrono.Chronoday
import com.github.elimxim.flashcardsinspace.flashcards.chrono.ChronodayStatus
import com.github.elimxim.flashcardsinspace.language.Language
import com.github.elimxim.flashcardsinspace.language.LanguageService
import com.github.elimxim.flashcardsinspace.shared.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.shared.exception.HttpInvalidRequestFieldsException
import com.github.elimxim.flashcardsinspace.shared.exception.HttpNotFoundException
import com.github.elimxim.flashcardsinspace.shared.validation.RequestValidator
import com.github.elimxim.flashcardsinspace.user.User
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import io.mockk.verifyOrder
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Optional

private const val SET_ID = 1L

class FlashcardSetServiceTest {
    private val flashcardSetRepository = mockk<FlashcardSetRepository>(relaxed = true)
    private val flashcardRepository = mockk<FlashcardRepository>()
    private val languageService = mockk<LanguageService>()
    private val requestValidator = mockk<RequestValidator>()
    private val cleanup = mockk<FlashcardSetCleanup>(relaxed = true)

    private val service = FlashcardSetService(
        flashcardSetRepository = flashcardSetRepository,
        flashcardRepository = flashcardRepository,
        flashcardAudioRepository = mockk(relaxed = true),
        flashcardPictureRepository = mockk(relaxed = true),
        flashcardPictureThumbnailRepository = mockk(relaxed = true),
        languageService = languageService,
        requestValidator = requestValidator,
        flashcardSetCleanups = listOf(cleanup),
        transactionManager = mockk(relaxed = true),
    )

    private val english = language(1L)
    private val french = language(2L)
    private val owner = user(1L)
    private val flashcardSet = FlashcardSet(
        id = SET_ID,
        name = "Planets",
        createdAt = ZonedDateTime.now(),
        language = english,
        user = owner,
    )

    @BeforeEach
    fun setUp() {
        every { flashcardSetRepository.findById(any()) } returns Optional.empty()
        every { flashcardSetRepository.findById(SET_ID) } returns Optional.of(flashcardSet)
        every { flashcardSetRepository.save(any<FlashcardSet>()) } answers { firstArg() }
        every { languageService.getEntity(any()) } throws HttpNotFoundException(ApiErrorCode.LAN404, "Not found")
        every { languageService.getEntity(1L) } returns english
        every { languageService.getEntity(2L) } returns french
    }

    @Nested
    inner class Create {

        // the dates of these two timezones are never the same
        @ParameterizedTest
        @ValueSource(strings = ["Pacific/Kiritimati", "Etc/GMT+12"])
        fun `should start the timeline with a created day in the user's timezone`(timezone: String) {
            val saved = slot<FlashcardSet>()
            every { flashcardSetRepository.save(capture(saved)) } answers { firstArg() }
            requestCreation(ValidFlashcardSetCreationRequest("Planets", 2L))

            service.create(user(1L, timezone), FlashcardSetCreationRequest())

            val set = saved.captured
            assertThat(set.name).isEqualTo("Planets")
            assertThat(set.language).isEqualTo(french)
            assertThat(set.status).isEqualTo(FlashcardSetStatus.ACTIVE)
            assertThat(set.startedAt).isNull()
            val day = set.chronodays.single()
            assertThat(day.status).isEqualTo(ChronodayStatus.CREATED)
            assertThat(day.chronodate)
                .isEqualTo(set.createdAt.withZoneSameInstant(ZoneId.of(timezone)).toLocalDate())
        }

        @Test
        fun `should create nothing with an unknown language`() {
            requestCreation(ValidFlashcardSetCreationRequest("Planets", 404L))

            assertThrows<HttpNotFoundException> { service.create(owner, FlashcardSetCreationRequest()) }

            verify(exactly = 0) { flashcardSetRepository.save(any<FlashcardSet>()) }
        }

        private fun requestCreation(request: ValidFlashcardSetCreationRequest) {
            every {
                requestValidator.validate(any<FlashcardSetCreationRequest>(), FlashcardSetCreationRequest::toValid)
            } returns request
        }
    }

    @Nested
    inner class Get {

        @Test
        fun `should return the set`() {
            val dto = service.get(SET_ID)

            assertThat(dto.id).isEqualTo(SET_ID)
            assertThat(dto.name).isEqualTo("Planets")
            assertThat(dto.languageId).isEqualTo(1L)
        }

        @Test
        fun `should not find an unknown or an archived set`() {
            val unknown = assertThrows<HttpNotFoundException> { service.get(404L) }
            flashcardSet.status = FlashcardSetStatus.ARCHIVED
            val archived = assertThrows<HttpNotFoundException> { service.get(SET_ID) }

            assertThat(unknown.apiErrorCode).isEqualTo(ApiErrorCode.FSE404)
            assertThat(archived.apiErrorCode).isEqualTo(ApiErrorCode.FSE404)
        }
    }

    @Nested
    inner class Update {

        @Test
        fun `should change only what is sent`() {
            requestUpdate(ValidFlashcardSetUpdateRequest(languageId = 2L))

            val dto = service.update(SET_ID, FlashcardSetUpdateRequest())

            assertThat(dto.name).isEqualTo("Planets")
            assertThat(dto.status).isEqualTo(FlashcardSetStatus.ACTIVE.name)
            assertThat(dto.languageId).isEqualTo(2L)
            assertThat(dto.lastUpdatedAt).isNotNull()
            verify(exactly = 1) { flashcardSetRepository.save(flashcardSet) }
        }

        @Test
        fun `should save nothing when nothing changed`() {
            requestUpdate(ValidFlashcardSetUpdateRequest("Planets", FlashcardSetStatus.ACTIVE, 1L))

            val dto = service.update(SET_ID, FlashcardSetUpdateRequest())

            assertThat(dto.lastUpdatedAt).isNull()
            verify(exactly = 0) { flashcardSetRepository.save(any<FlashcardSet>()) }
        }

        @Test
        fun `should not suspend a set`() {
            requestUpdate(ValidFlashcardSetUpdateRequest(name = "Stars", status = FlashcardSetStatus.SUSPENDED))

            val exception = assertThrows<HttpInvalidRequestFieldsException> {
                service.update(SET_ID, FlashcardSetUpdateRequest())
            }

            assertThat(exception.fields).containsExactly("status")
            assertThat(flashcardSet.name).isEqualTo("Planets")
            assertThat(flashcardSet.status).isEqualTo(FlashcardSetStatus.ACTIVE)
            verify(exactly = 0) { flashcardSetRepository.save(any<FlashcardSet>()) }
        }

        @Test
        fun `should rename a suspended set and resume it`() {
            flashcardSet.status = FlashcardSetStatus.SUSPENDED

            requestUpdate(ValidFlashcardSetUpdateRequest(name = "Stars", status = FlashcardSetStatus.SUSPENDED))
            val renamed = service.update(SET_ID, FlashcardSetUpdateRequest())
            requestUpdate(ValidFlashcardSetUpdateRequest(status = FlashcardSetStatus.ACTIVE))
            val resumed = service.update(SET_ID, FlashcardSetUpdateRequest())

            assertThat(renamed.name).isEqualTo("Stars")
            assertThat(renamed.status).isEqualTo("SUSPENDED")
            assertThat(resumed.status).isEqualTo("ACTIVE")
        }

        @Test
        fun `should add the days off that are missing when a set is resumed`() {
            val today = LocalDate.now(ZoneId.of("UTC"))
            flashcardSet.startedAt = ZonedDateTime.now()
            flashcardSet.status = FlashcardSetStatus.SUSPENDED
            flashcardSet.chronodays.add(
                Chronoday(
                    chronodate = today.minusDays(2),
                    status = ChronodayStatus.COMPLETED,
                    flashcardSet = flashcardSet,
                )
            )

            requestUpdate(ValidFlashcardSetUpdateRequest(name = "Stars"))
            service.update(SET_ID, FlashcardSetUpdateRequest())
            assertThat(flashcardSet.chronodays).hasSize(1)

            requestUpdate(ValidFlashcardSetUpdateRequest(status = FlashcardSetStatus.ACTIVE))
            repeat(2) { service.update(SET_ID, FlashcardSetUpdateRequest()) }

            assertThat(flashcardSet.chronodays.map { it.chronodate to it.status }).containsExactly(
                today.minusDays(2) to ChronodayStatus.COMPLETED,
                today.minusDays(1) to ChronodayStatus.OFF,
                today to ChronodayStatus.OFF,
            )
        }

        private fun requestUpdate(request: ValidFlashcardSetUpdateRequest) {
            every {
                requestValidator.validate(any<FlashcardSetUpdateRequest>(), FlashcardSetUpdateRequest::toValid)
            } returns request
        }
    }

    @Nested
    inner class Remove {

        @Test
        fun `should delete a set of 29 flashcards after its cleanup`() {
            every { flashcardRepository.countByFlashcardSetAndDraftFalse(flashcardSet) } returns 29

            service.remove(SET_ID)

            verifyOrder {
                cleanup.onDelete(flashcardSet)
                flashcardSetRepository.delete(flashcardSet)
            }
            verify(exactly = 0) { cleanup.onArchive(any()) }
        }

        @Test
        fun `should archive a set of 30 flashcards`() {
            every { flashcardRepository.countByFlashcardSetAndDraftFalse(flashcardSet) } returns 30

            service.remove(SET_ID)

            assertThat(flashcardSet.status).isEqualTo(FlashcardSetStatus.ARCHIVED)
            assertThat(flashcardSet.archivedAt).isNotNull()
            verify(exactly = 1) { cleanup.onArchive(flashcardSet) }
            verify(exactly = 0) { cleanup.onDelete(any()) }
            verify(exactly = 0) { flashcardSetRepository.delete(any()) }
        }
    }

    private fun user(userId: Long, userTimezone: String = "UTC") = mockk<User> {
        every { id } returns userId
        every { emailVerified } returns true
        every { timezone } returns userTimezone
    }

    private fun language(languageId: Long) = mockk<Language> {
        every { id } returns languageId
    }
}
