package com.github.elimxim.flashcardsinspace.security

import com.github.elimxim.flashcardsinspace.entity.User
import com.github.elimxim.flashcardsinspace.entity.VerificationIntent
import com.github.elimxim.flashcardsinspace.entity.VerificationType
import com.github.elimxim.flashcardsinspace.entity.repository.VerificationIntentRepository
import com.github.elimxim.flashcardsinspace.language.Language
import com.github.elimxim.flashcardsinspace.service.UserService
import com.github.elimxim.flashcardsinspace.shared.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.shared.exception.HttpConflictException
import com.github.elimxim.flashcardsinspace.shared.exception.HttpUnauthorizedException
import com.github.elimxim.flashcardsinspace.shared.exception.TooManyRequestsException
import com.github.elimxim.flashcardsinspace.shared.mail.MailProperties
import com.github.elimxim.flashcardsinspace.shared.validation.RequestValidator
import com.github.elimxim.flashcardsinspace.web.dto.EmailChangeRequest
import com.github.elimxim.flashcardsinspace.web.dto.ValidEmailChangeRequest
import com.github.elimxim.flashcardsinspace.web.dto.toValid
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import jakarta.servlet.http.HttpServletResponse
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.time.ZonedDateTime

class VerificationCodeServiceTest {
    private val verificationIntentRepository = mockk<VerificationIntentRepository>(relaxed = true)
    private val requestValidator = mockk<RequestValidator>()
    private val userService = mockk<UserService>(relaxed = true)
    private val jwtService = mockk<JwtService>(relaxed = true)
    private val response = mockk<HttpServletResponse>(relaxed = true)
    private val service = VerificationCodeService(
        verificationIntentRepository = verificationIntentRepository,
        requestValidator = requestValidator,
        emailService = mockk(relaxed = true),
        securityProperties = mockk(relaxed = true),
        userService = userService,
        mailProperties = MailProperties(
            enabled = false,
            apiKey = "",
            senderName = "",
            senderDomain = "",
            replyToEmail = "",
        ),
        jwtService = jwtService,
        transactionManager = mockk(relaxed = true),
    )

    @Nested
    inner class ChangeEmail {

        @Test
        fun `should reject an unauthenticated request`() {
            assertThatThrownBy { service.changeEmail(null, EmailChangeRequest(NEW_EMAIL), response) }
                .isInstanceOf(HttpUnauthorizedException::class.java)
        }

        @Test
        fun `should reject a user whose email is verified`() {
            val user = user(emailVerified = true)
            givenEmail(NEW_EMAIL)

            assertThatThrownBy { service.changeEmail(user, EmailChangeRequest(NEW_EMAIL), response) }
                .isInstanceOf(HttpConflictException::class.java)
                .extracting("apiErrorCode").isEqualTo(ApiErrorCode.EAV409)
            verify(exactly = 0) { userService.changeEmail(any(), any()) }
        }

        @Test
        fun `should reject a user who requested too many codes`() {
            val user = user()
            givenEmail(NEW_EMAIL)
            every {
                verificationIntentRepository.countByUserAndTypeAndCreatedAtAfter(
                    user, VerificationType.REGISTRATION_REQUEST, any()
                )
            } returns 5

            assertThatThrownBy { service.changeEmail(user, EmailChangeRequest(NEW_EMAIL), response) }
                .isInstanceOf(TooManyRequestsException::class.java)
            verify(exactly = 0) { userService.changeEmail(any(), any()) }
        }

        @Test
        fun `should move the user to the new email and reissue the cookies`() {
            val user = user()
            val oldIntent = intent(user)
            givenEmail(NEW_EMAIL)
            every {
                verificationIntentRepository.findByEmailAndType(OLD_EMAIL, VerificationType.REGISTRATION_REQUEST)
            } returns listOf(oldIntent)
            every { userService.changeEmail(user, NEW_EMAIL) } answers {
                user.email = NEW_EMAIL
                user
            }

            service.changeEmail(user, EmailChangeRequest(NEW_EMAIL), response)

            assertThat(oldIntent.usedAt).isNotNull()
            verify { userService.changeEmail(user, NEW_EMAIL) }
            verify { jwtService.setCookies(match<User> { it.email == NEW_EMAIL }, response) }
        }

        @Test
        fun `should resend the code when the email is the same`() {
            val user = user()
            givenEmail(OLD_EMAIL)

            service.changeEmail(user, EmailChangeRequest(OLD_EMAIL), response)

            verify(exactly = 0) { userService.changeEmail(any(), any()) }
            verify(exactly = 0) { jwtService.setCookies(any(), any()) }
        }

        private fun givenEmail(email: String) {
            every { requestValidator.validate(any<EmailChangeRequest>(), EmailChangeRequest::toValid) } returns ValidEmailChangeRequest(email)
        }
    }

    private fun user(emailVerified: Boolean = false) = User(
        id = 1,
        email = OLD_EMAIL,
        emailVerified = emailVerified,
        name = "User",
        secret = "secret",
        roles = "ASTRONAUT",
        registeredAt = ZonedDateTime.now(),
        timezone = "UTC",
        language = Language(id = 1, name = "English", code = "en"),
    )

    private fun intent(user: User) = VerificationIntent(
        email = OLD_EMAIL,
        tokenHash = "hash",
        code = "1234",
        type = VerificationType.REGISTRATION_REQUEST,
        createdAt = ZonedDateTime.now(),
        expiresAt = ZonedDateTime.now().plusMinutes(10),
        user = user,
    )

    private companion object {
        const val OLD_EMAIL = "old@example.com"
        const val NEW_EMAIL = "new@example.com"
    }
}
