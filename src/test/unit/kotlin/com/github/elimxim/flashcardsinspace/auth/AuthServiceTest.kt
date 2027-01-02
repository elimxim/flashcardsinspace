package com.github.elimxim.flashcardsinspace.auth

import com.github.elimxim.flashcardsinspace.auth.security.SecurityProperties
import com.github.elimxim.flashcardsinspace.auth.token.JwtService
import com.github.elimxim.flashcardsinspace.auth.token.TokenHelper
import com.github.elimxim.flashcardsinspace.auth.verification.VerificationCodeService
import com.github.elimxim.flashcardsinspace.auth.verification.VerificationIntent
import com.github.elimxim.flashcardsinspace.auth.verification.VerificationType
import com.github.elimxim.flashcardsinspace.language.Language
import com.github.elimxim.flashcardsinspace.language.LanguageService
import com.github.elimxim.flashcardsinspace.shared.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.shared.exception.HttpConflictException
import com.github.elimxim.flashcardsinspace.shared.exception.HttpUnauthorizedException
import com.github.elimxim.flashcardsinspace.shared.mail.Recipient
import com.github.elimxim.flashcardsinspace.shared.security.Password
import com.github.elimxim.flashcardsinspace.shared.validation.RequestValidator
import com.github.elimxim.flashcardsinspace.user.User
import com.github.elimxim.flashcardsinspace.user.UserRepository
import io.jsonwebtoken.MalformedJwtException
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import jakarta.servlet.http.HttpServletResponse
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.authentication.BadCredentialsException
import org.springframework.security.crypto.password.PasswordEncoder
import java.time.ZonedDateTime
import java.util.Optional

class AuthServiceTest {
    private val userRepository = mockk<UserRepository>()
    private val passwordEncoder = mockk<PasswordEncoder>()
    private val authenticationManager = mockk<AuthenticationManager>()
    private val jwtService = mockk<JwtService>(relaxed = true)
    private val languageService = mockk<LanguageService>()
    private val requestValidator = mockk<RequestValidator>()
    private val emailService = mockk<EmailService>(relaxed = true)
    private val verificationCodeService = mockk<VerificationCodeService>(relaxed = true)
    private val securityProperties = mockk<SecurityProperties> { every { secureCookies } returns true }
    private val response = mockk<HttpServletResponse>(relaxed = true)
    private val service = AuthService(
        userRepository = userRepository,
        passwordEncoder = passwordEncoder,
        authenticationManager = authenticationManager,
        jwtService = jwtService,
        languageService = languageService,
        requestValidator = requestValidator,
        emailService = emailService,
        verificationCodeService = verificationCodeService,
        securityProperties = securityProperties,
    )

    private val english = Language(id = 1, name = "English", code = "en")

    @Nested
    inner class SignUp {
        private val request = SignUpRequest(EMAIL, "Stacy", Password(PASSWORD), "1", "Asia/Tokyo")

        init {
            every { requestValidator.validate(request, SignUpRequest::toValid) } returns request.toValid()
        }

        @Test
        fun `should save an unverified user, log them in and send a code`() {
            every { userRepository.findByEmail(EMAIL) } returns Optional.empty()
            every { userRepository.save(any()) } answers { firstArg() }
            every { languageService.getEntity(1) } returns english
            every { passwordEncoder.encode(PASSWORD) } returns "encoded"

            val user = service.signUp(request, response)

            assertThat(user.email).isEqualTo(EMAIL)
            assertThat(user.emailVerified).isFalse()
            assertThat(user.name).isEqualTo("Stacy")
            assertThat(user.secret).isEqualTo("encoded")
            assertThat(user.roles).isEqualTo("ASTRONAUT")
            assertThat(user.language).isEqualTo(english)
            assertThat(user.timezone).isEqualTo("Asia/Tokyo")
            verify { userRepository.save(user) }
            verify { jwtService.setCookies(user, response) }
            verify { emailService.sendWelcomeEmail(Recipient(EMAIL, "Stacy")) }
            verify { verificationCodeService.send(user, EMAIL, VerificationType.REGISTRATION_REQUEST, response) }
        }

        @Test
        fun `should reject a taken email`() {
            every { userRepository.findByEmail(EMAIL) } returns Optional.of(user())

            assertThatThrownBy { service.signUp(request, response) }
                .isInstanceOf(HttpConflictException::class.java)
                .extracting("apiErrorCode").isEqualTo(ApiErrorCode.EAT409)
            verify(exactly = 0) { userRepository.save(any()) }
            verify(exactly = 0) { jwtService.setCookies(any(), any()) }
            verify(exactly = 0) { emailService.sendWelcomeEmail(any()) }
        }
    }

    @Nested
    inner class Login {
        private val request = LoginRequest(EMAIL, Password(PASSWORD), "Asia/Tokyo")

        init {
            every { requestValidator.validate(request, LoginRequest::toValid) } returns request.toValid()
        }

        @Test
        fun `should log in and save the time and the timezone`() {
            val user = user()
            every {
                authenticationManager.authenticate(match { it.principal == EMAIL && it.credentials == PASSWORD })
            } returns mockk()
            every { userRepository.findByEmail(EMAIL) } returns Optional.of(user)
            every { userRepository.save(user) } returns user

            assertThat(service.login(null, request, response)).isEqualTo(user)

            assertThat(user.lastLoginAt).isNotNull()
            assertThat(user.timezone).isEqualTo("Asia/Tokyo")
            verify { userRepository.save(user) }
            verify { jwtService.setCookies(user, response) }
        }

        @Test
        fun `should reject a wrong password`() {
            every { authenticationManager.authenticate(any()) } throws BadCredentialsException("wrong")

            assertThatThrownBy { service.login(null, request, response) }
                .isInstanceOf(HttpUnauthorizedException::class.java)
                .extracting("apiErrorCode").isEqualTo(ApiErrorCode.AUF401)
            verify(exactly = 0) { jwtService.setCookies(any(), any()) }
        }
    }

    @Nested
    inner class RefreshToken {
        private val user = user()

        init {
            every { jwtService.extractUsername("token") } returns EMAIL
            every { userRepository.findByEmail(EMAIL) } returns Optional.of(user)
        }

        @Test
        fun `should issue new tokens`() {
            every { jwtService.isTokenValid("token", user) } returns true

            assertThat(service.refreshToken("token", response)).isEqualTo(user)

            verify { jwtService.setCookies(user, response) }
        }

        @Test
        fun `should issue nothing for an invalid token`() {
            every { jwtService.isTokenValid("token", user) } returns false

            assertThat(service.refreshToken("token", response)).isNull()

            verify(exactly = 0) { jwtService.setCookies(any(), any()) }
        }

        @Test
        fun `should issue nothing for a token that can't be read`() {
            every { jwtService.extractUsername("token") } throws MalformedJwtException("broken")

            assertThat(service.refreshToken("token", response)).isNull()

            verify(exactly = 0) { jwtService.setCookies(any(), any()) }
        }

        @Test
        fun `should issue nothing when the user is gone`() {
            every { userRepository.findByEmail(EMAIL) } returns Optional.empty()

            assertThat(service.refreshToken("token", response)).isNull()

            verify(exactly = 0) { jwtService.setCookies(any(), any()) }
        }

        @Test
        fun `should issue nothing without a token`() {
            assertThat(service.refreshToken(null, response)).isNull()
            assertThat(service.refreshToken("", response)).isNull()

            verify(exactly = 0) { jwtService.setCookies(any(), any()) }
        }
    }

    @Nested
    inner class ResetPassword {
        private val user = user()
        private val request = PasswordResetRequest(Password(PASSWORD))

        init {
            every { requestValidator.validate(request, PasswordResetRequest::toValid) } returns request.toValid()
        }

        @Test
        fun `should save the new password and use up the token`() {
            val intent = givenIntent()
            every { passwordEncoder.encode(PASSWORD) } returns "encoded"
            every { userRepository.save(user) } returns user

            service.resetPassword("token", request, response)

            assertThat(user.secret).isEqualTo("encoded")
            verify { userRepository.save(user) }
            verify { verificationCodeService.markAsUsed(intent) }
        }

        @Test
        fun `should reject a missing token`() {
            assertRejected(token = null, ApiErrorCode.RTE401)
        }

        @Test
        fun `should reject a token that was sent before the code was entered`() {
            givenIntent(type = VerificationType.PASSWORD_RESET_REQUEST)

            assertRejected("token", ApiErrorCode.VIT401)
        }

        @Test
        fun `should reject a used token`() {
            givenIntent(usedAt = ZonedDateTime.now())

            assertRejected("token", ApiErrorCode.RTE401)
        }

        @Test
        fun `should reject an expired token`() {
            givenIntent(expiresAt = ZonedDateTime.now().minusSeconds(1))

            assertRejected("token", ApiErrorCode.RTE401)
        }

        private fun assertRejected(token: String?, errorCode: ApiErrorCode) {
            assertThatThrownBy { service.resetPassword(token, request, response) }
                .isInstanceOf(HttpUnauthorizedException::class.java)
                .extracting("apiErrorCode").isEqualTo(errorCode)
            assertThat(user.secret).isEqualTo("secret")
            verify(exactly = 0) { userRepository.save(any()) }
        }

        private fun givenIntent(
            type: VerificationType = VerificationType.PASSWORD_RESET_ACCESS,
            usedAt: ZonedDateTime? = null,
            expiresAt: ZonedDateTime = ZonedDateTime.now().plusMinutes(10),
        ): VerificationIntent {
            val intent = VerificationIntent(
                email = EMAIL,
                tokenHash = TokenHelper.hashToken("token"),
                type = type,
                createdAt = ZonedDateTime.now(),
                expiresAt = expiresAt,
                usedAt = usedAt,
                user = user,
            )
            every { verificationCodeService.getEntity(intent.tokenHash) } returns intent
            return intent
        }
    }

    private fun user() = User(
        id = 1,
        email = EMAIL,
        emailVerified = true,
        name = "Stacy",
        secret = "secret",
        roles = "ASTRONAUT",
        registeredAt = ZonedDateTime.now(),
        timezone = "UTC",
        language = english,
    )

    private companion object {
        const val EMAIL = "stacy@example.com"
        const val PASSWORD = "Password-1"
    }
}
