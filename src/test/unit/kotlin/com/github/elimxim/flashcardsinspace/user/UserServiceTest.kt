package com.github.elimxim.flashcardsinspace.user

import com.github.elimxim.flashcardsinspace.language.Language
import com.github.elimxim.flashcardsinspace.language.LanguageService
import com.github.elimxim.flashcardsinspace.shared.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.shared.exception.HttpConflictException
import com.github.elimxim.flashcardsinspace.shared.exception.HttpNotFoundException
import com.github.elimxim.flashcardsinspace.shared.validation.RequestValidator
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.time.ZonedDateTime
import java.util.Optional

class UserServiceTest {
    private val userRepository = mockk<UserRepository>(relaxed = true)
    private val requestValidator = mockk<RequestValidator>()
    private val languageService = mockk<LanguageService>()
    private val service = UserService(userRepository, requestValidator, languageService)

    private val english = Language(id = 1, name = "English", code = "en")
    private val french = Language(id = 2, name = "French", code = "fr")

    @Nested
    inner class Update {

        @Test
        fun `should save a changed name`() {
            val user = user()
            givenUpdate(name = "Stacy", languageId = 1)
            every { userRepository.save(user) } returns user

            val dto = service.update(user, UserUpdateRequest())

            assertThat(dto.name).isEqualTo("Stacy")
            assertThat(dto.languageId).isEqualTo(1)
            assertThat(user.lastUpdatedAt).isNotNull()
            verify { userRepository.save(user) }
        }

        @Test
        fun `should save a changed language`() {
            val user = user()
            givenUpdate(name = "User", languageId = 2)
            every { languageService.getEntity(2) } returns french
            every { userRepository.save(user) } returns user

            val dto = service.update(user, UserUpdateRequest())

            assertThat(dto.name).isEqualTo("User")
            assertThat(dto.languageId).isEqualTo(2)
            assertThat(user.lastUpdatedAt).isNotNull()
            verify { userRepository.save(user) }
        }

        @Test
        fun `should not save the same name and language`() {
            val user = user()
            givenUpdate(name = "User", languageId = 1)

            service.update(user, UserUpdateRequest())

            assertThat(user.lastUpdatedAt).isNull()
            verify(exactly = 0) { userRepository.save(any()) }
        }

        @Test
        fun `should keep the values that are not sent`() {
            val user = user()
            every { languageService.getEntity(2) } returns french
            every { userRepository.save(user) } returns user

            givenUpdate(name = "Stacy")
            service.update(user, UserUpdateRequest())
            assertThat(user.name to user.language).isEqualTo("Stacy" to english)

            givenUpdate(languageId = 2)
            service.update(user, UserUpdateRequest())
            assertThat(user.name to user.language).isEqualTo("Stacy" to french)
        }

        @Test
        fun `should save nothing when nothing is sent`() {
            val user = user()
            givenUpdate()

            service.update(user, UserUpdateRequest())

            assertThat(user.lastUpdatedAt).isNull()
            verify(exactly = 0) { userRepository.save(any()) }
        }

        @Test
        fun `should save nothing when the language is unknown`() {
            givenUpdate(name = "Stacy", languageId = 3)
            every { languageService.getEntity(3) } throws HttpNotFoundException(ApiErrorCode.LAN404, "Unknown")

            assertThatThrownBy { service.update(user(), UserUpdateRequest()) }
                .isInstanceOf(HttpNotFoundException::class.java)
            verify(exactly = 0) { userRepository.save(any()) }
        }

        private fun givenUpdate(name: String? = null, languageId: Long? = null) {
            every { requestValidator.validate(any<UserUpdateRequest>(), UserUpdateRequest::toValid) } returns
                    ValidUserUpdateRequest(name, languageId)
        }
    }

    @Nested
    inner class UpdateTimezone {

        @Test
        fun `should save a changed timezone`() {
            val user = user("Europe/Berlin")
            givenTimezone("Asia/Tokyo")
            every { userRepository.save(user) } returns user

            val dto = service.updateTimezone(user, UserTimezoneUpdateRequest("Asia/Tokyo"))

            assertThat(dto.timezone).isEqualTo("Asia/Tokyo")
            assertThat(user.lastUpdatedAt).isNotNull()
            verify { userRepository.save(user) }
        }

        @Test
        fun `should not save the same timezone`() {
            val user = user("Asia/Tokyo")
            givenTimezone("Asia/Tokyo")

            val dto = service.updateTimezone(user, UserTimezoneUpdateRequest("Asia/Tokyo"))

            assertThat(dto.timezone).isEqualTo("Asia/Tokyo")
            assertThat(user.lastUpdatedAt).isNull()
            verify(exactly = 0) { userRepository.save(any()) }
        }

        private fun givenTimezone(timezone: String) {
            every { requestValidator.validate(any<UserTimezoneUpdateRequest>(), UserTimezoneUpdateRequest::toValid) } returns
                    ValidUserTimezoneUpdateRequest(timezone)
        }
    }

    @Nested
    inner class Verify {

        @Test
        fun `should mark the email as verified`() {
            val user = user(emailVerified = false)
            every { userRepository.save(user) } returns user

            service.markAsVerified(user)

            assertThat(user.emailVerified).isTrue()
            assertThat(user.lastUpdatedAt).isNotNull()
            verify { userRepository.save(user) }
        }
    }

    @Nested
    inner class ChangeEmail {

        @Test
        fun `should save the new email`() {
            val user = user()
            every { userRepository.findByEmail("new@example.com") } returns Optional.empty()
            every { userRepository.save(user) } returns user

            service.changeEmail(user, "new@example.com")

            assertThat(user.email).isEqualTo("new@example.com")
            assertThat(user.lastUpdatedAt).isNotNull()
            verify { userRepository.save(user) }
        }

        @Test
        fun `should reject a taken email`() {
            val user = user()
            every { userRepository.findByEmail("taken@example.com") } returns Optional.of(user())

            assertThatThrownBy { service.changeEmail(user, "taken@example.com") }
                .isInstanceOf(HttpConflictException::class.java)
                .extracting("apiErrorCode").isEqualTo(ApiErrorCode.EAT409)
            assertThat(user.email).isEqualTo("user@example.com")
            verify(exactly = 0) { userRepository.save(any()) }
        }
    }

    private fun user(timezone: String = "UTC", emailVerified: Boolean = true) = User(
        email = "user@example.com",
        emailVerified = emailVerified,
        name = "User",
        secret = "secret",
        roles = "USER",
        registeredAt = ZonedDateTime.now(),
        timezone = timezone,
        language = english,
    )
}
