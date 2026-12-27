package com.github.elimxim.flashcardsinspace.security

import com.github.elimxim.flashcardsinspace.entity.VerificationIntent
import com.github.elimxim.flashcardsinspace.entity.VerificationType
import com.github.elimxim.flashcardsinspace.entity.repository.VerificationIntentRepository
import com.github.elimxim.flashcardsinspace.language.Language
import com.github.elimxim.flashcardsinspace.service.mail.EmailService
import com.github.elimxim.flashcardsinspace.shared.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.shared.exception.HttpConflictException
import com.github.elimxim.flashcardsinspace.shared.exception.HttpUnauthorizedException
import com.github.elimxim.flashcardsinspace.shared.exception.TooManyRequestsException
import com.github.elimxim.flashcardsinspace.shared.mail.MailProperties
import com.github.elimxim.flashcardsinspace.shared.mail.Recipient
import com.github.elimxim.flashcardsinspace.shared.validation.RequestValidator
import com.github.elimxim.flashcardsinspace.user.User
import com.github.elimxim.flashcardsinspace.user.UserService
import com.github.elimxim.flashcardsinspace.util.PASSWORD_RESET_TOKEN_COOKIE
import com.github.elimxim.flashcardsinspace.util.TokenHelper
import com.github.elimxim.flashcardsinspace.util.VERIFICATION_TOKEN_COOKIE
import com.github.elimxim.flashcardsinspace.web.dto.EmailChangeRequest
import com.github.elimxim.flashcardsinspace.web.dto.ValidEmailChangeRequest
import com.github.elimxim.flashcardsinspace.web.dto.VerificationCodeRequest
import com.github.elimxim.flashcardsinspace.web.dto.VerificationIntentResponse
import com.github.elimxim.flashcardsinspace.web.dto.toValid
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.springframework.mock.web.MockHttpServletResponse
import java.time.ZonedDateTime

class VerificationCodeServiceTest {
    private val verificationIntentRepository = mockk<VerificationIntentRepository>(relaxed = true)
    private val requestValidator = mockk<RequestValidator>()
    private val userService = mockk<UserService>(relaxed = true)
    private val jwtService = mockk<JwtService>(relaxed = true)
    private val emailService = mockk<EmailService>(relaxed = true)
    private val response = MockHttpServletResponse()
    private val service = service(mailEnabled = false)

    private fun service(mailEnabled: Boolean) = VerificationCodeService(
        verificationIntentRepository = verificationIntentRepository,
        requestValidator = requestValidator,
        emailService = emailService,
        securityProperties = SecurityProperties(
            jwt = mockk(),
            verificationTokens = VerificationTokenProperties(
                registrationRequest = SecurityTokenProperties(length = 4, maxAge = 60),
                passwordResetRequest = SecurityTokenProperties(length = 5, maxAge = 50),
                passwordResetAccess = SecurityTokenProperties(length = 6, maxAge = 40),
            ),
        ),
        userService = userService,
        mailProperties = MailProperties(
            enabled = mailEnabled,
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

    @Nested
    inner class Send {
        private val service = service(mailEnabled = true)
        private val type = VerificationType.PASSWORD_RESET_REQUEST

        @Test
        fun `should email a new code and cancel the old one`() {
            val user = user()
            val oldIntent = intent(user, type)
            val saved = slot<VerificationIntent>()
            every { verificationIntentRepository.findByEmailAndType(OLD_EMAIL, type) } returns listOf(oldIntent)
            every { verificationIntentRepository.save(capture(saved)) } answers { firstArg() }

            val result = service.send(user, OLD_EMAIL, type, response)

            assertThat(result).isEqualTo(VerificationIntentResponse("SENT", type.name))
            assertThat(oldIntent.usedAt).isNotNull()
            val token = response.getCookie(VERIFICATION_TOKEN_COOKIE)!!
            assertThat(token.maxAge).isEqualTo(50)
            assertThat(saved.captured.tokenHash).isEqualTo(TokenHelper.hashToken(token.value))
            assertThat(saved.captured.code).matches("\\d{5}")
            verify {
                emailService.sendVerificationIntentEmail(
                    Recipient(OLD_EMAIL, user.name), saved.captured.code!!, type, maxAgeSeconds = 50
                )
            }
        }

        @Test
        fun `should send nothing after too many codes`() {
            every { verificationIntentRepository.countByEmailAndTypeAndCreatedAtAfter(OLD_EMAIL, type, any()) } returns 5

            assertThatThrownBy { service.send(user(), OLD_EMAIL, type, response) }
                .isInstanceOf(TooManyRequestsException::class.java)
                .extracting("apiErrorCode").isEqualTo(ApiErrorCode.MIW429)
            verify(exactly = 0) { emailService.sendVerificationIntentEmail(any(), any(), any(), any()) }
            verify(exactly = 0) { verificationIntentRepository.save(any()) }
        }
    }

    @Nested
    inner class Verify {
        private val user = user()

        @Test
        fun `should verify the user with the right code`() {
            val intent = givenIntent(intent(user))

            assertThat(verifyCode("1234")).isEqualTo(VerificationIntentResponse("SUCCESS"))

            assertThat(intent.usedAt).isNotNull()
            assertThat(response.getCookie(VERIFICATION_TOKEN_COOKIE)!!.maxAge).isZero()
            verify { userService.verify(user) }
        }

        @Test
        fun `should give access to a password reset with the right code`() {
            val saved = mutableListOf<VerificationIntent>()
            givenIntent(intent(user, VerificationType.PASSWORD_RESET_REQUEST))
            every { verificationIntentRepository.save(capture(saved)) } answers { firstArg() }

            assertThat(verifyCode("1234")).isEqualTo(VerificationIntentResponse("SUCCESS"))

            val access = saved.single { it.type == VerificationType.PASSWORD_RESET_ACCESS }
            val token = response.getCookie(PASSWORD_RESET_TOKEN_COOKIE)!!
            assertThat(access.user).isEqualTo(user)
            assertThat(access.tokenHash).isEqualTo(TokenHelper.hashToken(token.value))
            assertThat(token.maxAge).isEqualTo(40)
            verify(exactly = 0) { userService.verify(any()) }
        }

        @Test
        fun `should count a wrong code`() {
            val intent = givenIntent(intent(user))

            assertThat(verifyCode("9999")).isEqualTo(refused("INVALID", attempts = 1))

            assertThat(intent.attempts).isEqualTo(1)
            assertNotVerified()
        }

        @Test
        fun `should lock after the third wrong code`() {
            givenIntent(intent(user, attempts = 2))

            assertThat(verifyCode("9999")).isEqualTo(refused("LOCKED", attempts = 3))
            assertThat(verifyCode("1234")).isEqualTo(refused("LOCKED"))

            assertNotVerified()
        }

        @Test
        fun `should reject a used code`() {
            givenIntent(intent(user).apply { usedAt = ZonedDateTime.now() })

            assertThat(verifyCode("1234")).isEqualTo(refused("USED"))

            assertNotVerified()
        }

        @Test
        fun `should reject an expired code`() {
            givenIntent(intent(user, expiresAt = ZonedDateTime.now().minusSeconds(1)))

            assertThat(verifyCode("1234")).isEqualTo(refused("EXPIRED"))

            assertThat(response.getCookie(VERIFICATION_TOKEN_COOKIE)!!.maxAge).isZero()
            assertNotVerified()
        }

        @Test
        fun `should accept the last code that could be requested`() {
            givenIntent(intent(user))
            givenTooManyCodes()

            assertThat(verifyCode("1234")).isEqualTo(VerificationIntentResponse("SUCCESS"))
        }

        @Test
        fun `should tell when a new code can't be requested either`() {
            givenTooManyCodes()

            givenIntent(intent(user, attempts = 3))
            assertThat(verifyCode("1234")).isEqualTo(refused("LIMITED"))

            givenIntent(intent(user, expiresAt = ZonedDateTime.now().minusSeconds(1)))
            assertThat(verifyCode("1234")).isEqualTo(refused("LIMITED"))
            assertNotVerified()
        }

        @Test
        fun `should reject a missing or an unknown token`() {
            every { verificationIntentRepository.findByTokenHash(any()) } returns null

            assertThat(verifyCode("1234", token = null)).isEqualTo(VerificationIntentResponse("SESSION_EXPIRED"))
            assertThat(verifyCode("1234")).isEqualTo(VerificationIntentResponse("NOT_FOUND"))

            assertNotVerified()
        }

        private fun verifyCode(code: String, token: String? = "token"): VerificationIntentResponse {
            val request = VerificationCodeRequest(code)
            every { requestValidator.validate(request, VerificationCodeRequest::toValid) } returns request.toValid()
            return service.verify(token, request, response)
        }

        private fun refused(result: String, attempts: Int? = null) =
            VerificationIntentResponse(result, VerificationType.REGISTRATION_REQUEST.name, attempts)

        private fun givenIntent(intent: VerificationIntent): VerificationIntent {
            every { verificationIntentRepository.findByTokenHash(TokenHelper.hashToken("token")) } returns intent
            every { verificationIntentRepository.save(any()) } answers { firstArg() }
            return intent
        }

        private fun givenTooManyCodes() {
            every { verificationIntentRepository.countByEmailAndTypeAndCreatedAtAfter(any(), any(), any()) } returns 5
        }

        private fun assertNotVerified() {
            verify(exactly = 0) { userService.verify(any()) }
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

    private fun intent(
        user: User,
        type: VerificationType = VerificationType.REGISTRATION_REQUEST,
        attempts: Int = 0,
        expiresAt: ZonedDateTime = ZonedDateTime.now().plusMinutes(10),
    ) = VerificationIntent(
        email = OLD_EMAIL,
        tokenHash = "hash",
        code = "1234",
        type = type,
        attempts = attempts,
        createdAt = ZonedDateTime.now(),
        expiresAt = expiresAt,
        user = user,
    )

    private companion object {
        const val OLD_EMAIL = "old@example.com"
        const val NEW_EMAIL = "new@example.com"
    }
}
