package com.github.elimxim.flashcardsinspace.service

import com.github.elimxim.flashcardsinspace.entity.Language
import com.github.elimxim.flashcardsinspace.entity.User
import com.github.elimxim.flashcardsinspace.entity.repository.UserRepository
import com.github.elimxim.flashcardsinspace.service.task.UserTaskService
import com.github.elimxim.flashcardsinspace.service.validation.RequestValidator
import com.github.elimxim.flashcardsinspace.web.dto.UserTimezoneUpdateRequest
import com.github.elimxim.flashcardsinspace.web.dto.ValidUserTimezoneUpdateRequest
import com.github.elimxim.flashcardsinspace.web.dto.toValid
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.time.ZonedDateTime

class UserServiceTest {
    private val userRepository = mockk<UserRepository>(relaxed = true)
    private val requestValidator = mockk<RequestValidator>()
    private val userTaskService = mockk<UserTaskService>(relaxed = true)
    private val service = UserService(userRepository, requestValidator, mockk(), userTaskService)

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
            verify { userTaskService.rescheduleAll(user) }
        }

        @Test
        fun `should not save the same timezone`() {
            val user = user("Asia/Tokyo")
            givenTimezone("Asia/Tokyo")

            val dto = service.updateTimezone(user, UserTimezoneUpdateRequest("Asia/Tokyo"))

            assertThat(dto.timezone).isEqualTo("Asia/Tokyo")
            assertThat(user.lastUpdatedAt).isNull()
            verify(exactly = 0) { userRepository.save(any()) }
            verify(exactly = 0) { userTaskService.rescheduleAll(any()) }
        }

        private fun givenTimezone(timezone: String) {
            every { requestValidator.validate(any<UserTimezoneUpdateRequest>(), UserTimezoneUpdateRequest::toValid) } returns
                    ValidUserTimezoneUpdateRequest(timezone)
        }
    }

    private fun user(timezone: String) = User(
        email = "user@example.com",
        emailVerified = true,
        name = "User",
        secret = "secret",
        roles = "USER",
        registeredAt = ZonedDateTime.now(),
        timezone = timezone,
        language = Language(id = 1, name = "English", code = "en"),
    )
}
