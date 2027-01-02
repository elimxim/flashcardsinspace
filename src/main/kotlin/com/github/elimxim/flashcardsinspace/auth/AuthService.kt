package com.github.elimxim.flashcardsinspace.auth

import com.github.elimxim.flashcardsinspace.auth.security.SecurityProperties
import com.github.elimxim.flashcardsinspace.auth.token.JwtService
import com.github.elimxim.flashcardsinspace.auth.token.TokenHelper
import com.github.elimxim.flashcardsinspace.auth.token.clearPasswordResetTokenCookie
import com.github.elimxim.flashcardsinspace.auth.verification.VerificationCodeService
import com.github.elimxim.flashcardsinspace.auth.verification.VerificationType
import com.github.elimxim.flashcardsinspace.auth.verification.isExpired
import com.github.elimxim.flashcardsinspace.auth.verification.isUsed
import com.github.elimxim.flashcardsinspace.language.LanguageService
import com.github.elimxim.flashcardsinspace.shared.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.shared.exception.HttpConflictException
import com.github.elimxim.flashcardsinspace.shared.exception.HttpNotFoundException
import com.github.elimxim.flashcardsinspace.shared.exception.HttpUnauthorizedException
import com.github.elimxim.flashcardsinspace.shared.mail.Recipient
import com.github.elimxim.flashcardsinspace.shared.security.escapeJava
import com.github.elimxim.flashcardsinspace.shared.security.maskSecret
import com.github.elimxim.flashcardsinspace.shared.validation.RequestValidator
import com.github.elimxim.flashcardsinspace.shared.withLoggingContext
import com.github.elimxim.flashcardsinspace.user.User
import com.github.elimxim.flashcardsinspace.user.UserRepository
import com.github.elimxim.flashcardsinspace.user.changeTimezone
import io.jsonwebtoken.JwtException
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.LoggerFactory
import org.springframework.security.authentication.AuthenticationManager
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.ZonedDateTime

private val log = LoggerFactory.getLogger(AuthService::class.java)

@Service
class AuthService(
    private val userRepository: UserRepository,
    private val passwordEncoder: PasswordEncoder,
    private val authenticationManager: AuthenticationManager,
    private val jwtService: JwtService,
    private val languageService: LanguageService,
    private val requestValidator: RequestValidator,
    private val emailService: EmailService,
    private val verificationCodeService: VerificationCodeService,
    private val securityProperties: SecurityProperties,
) {
    @Transactional
    fun signUp(request: SignUpRequest, response: HttpServletResponse): User {
        log.info("Sign up attempt ${maskSecret(request.email?.escapeJava())}")
        val (email, name, secret, languageId, timezone) = requestValidator.validate(request, SignUpRequest::toValid)
        if (userRepository.findByEmail(email).isPresent) {
            log.info("Email ${maskSecret(email)} is already taken")
            throw HttpConflictException(
                ApiErrorCode.EAT409,
                "Email ${maskSecret(email)} is already taken"
            )
        }

        val language = languageService.getEntity(languageId)

        val user = User(
            email = email,
            emailVerified = false,
            name = name,
            secret = passwordEncoder.encode(secret.unmasked())!!,
            language = language,
            roles = "ASTRONAUT",
            registeredAt = ZonedDateTime.now(),
            timezone = timezone,
        )

        val savedUser = userRepository.save(user)
        log.info("Signup successful ${user.email} => ${user.id}, timezone: ${user.timezone}")

        emailService.sendWelcomeEmail(recipient = Recipient(user.email, user.name))
        jwtService.setCookies(savedUser, response)
        verificationCodeService.send(savedUser, savedUser.email, VerificationType.REGISTRATION_REQUEST, response)
        return savedUser
    }

    @Transactional
    fun login(verificationToken: String?, request: LoginRequest, response: HttpServletResponse): User {
        log.info("Login attempt ${maskSecret(request.email?.escapeJava())}")
        val (email, secret, timezone) = requestValidator.validate(request, LoginRequest::toValid)
        try {
            val token = UsernamePasswordAuthenticationToken(email, secret.unmasked())
            authenticationManager.authenticate(token)
        } catch (e: Exception) {
            throw HttpUnauthorizedException(
                ApiErrorCode.AUF401, "Failed to authenticate user: ${maskSecret(email.escapeJava())}", e
            )
        }

        val user = userRepository.findByEmail(email).orElseThrow {
            HttpNotFoundException(ApiErrorCode.USR404, "User not found: ${maskSecret(email.escapeJava())}")
        }

        user.lastLoginAt = ZonedDateTime.now()
        user.changeTimezone(timezone)
        userRepository.save(user)

        log.info("Login successful ${maskSecret(user.email)} => ${user.id}, timezone: ${user.timezone}")
        jwtService.setCookies(user, response)
        verificationCodeService.dropTokenOfAnotherUser(user, verificationToken, response)
        clearPasswordResetTokenCookie(response, securityProperties.secureCookies)
        return user
    }

    fun logout(response: HttpServletResponse) {
        log.info("Logout attempt")
        jwtService.clearCookies(response)
    }

    @Transactional
    fun refreshToken(refreshToken: String?, response: HttpServletResponse): User? {
        if (refreshToken.isNullOrBlank()) {
            log.info("No refresh token, can't refresh")
            return null
        }

        val user = findTokenUser(refreshToken) ?: return null

        withLoggingContext {
            if (!jwtService.isTokenValid(refreshToken, user)) {
                log.info("Invalid/Expired refresh token for user {}", user.email)
                return null
            }

            jwtService.setCookies(user, response)
            return user
        }
    }

    private fun findTokenUser(token: String): User? {
        val email = try {
            jwtService.extractUsername(token)
        } catch (e: JwtException) {
            log.info("Broken or expired refresh token: ${e.javaClass.simpleName}")
            return null
        }

        val user = userRepository.findByEmail(email).orElse(null)
        if (user == null) {
            log.info("No user for the refresh token: ${maskSecret(email.escapeJava())}")
        }
        return user
    }

    @Transactional
    fun resetPassword(resetToken: String?, request: PasswordResetRequest, response: HttpServletResponse) {
        log.info("Reset password attempt")
        val validRequest = requestValidator.validate(request, PasswordResetRequest::toValid)

        if (resetToken == null) {
            log.error("Reset token is null, can't reset password")
            throw HttpUnauthorizedException(ApiErrorCode.RTE401, "Reset token is null")
        }

        val tokenHash = TokenHelper.hashToken(resetToken)
        val intent = verificationCodeService.getEntity(tokenHash)

        val user = intent.user
        withLoggingContext(intent.user) {
            if (intent.type != VerificationType.PASSWORD_RESET_ACCESS) {
                log.error("Intent ${intent.id} has wrong type, type: ${intent.type}, expected: ${VerificationType.PASSWORD_RESET_ACCESS}")
                throw HttpUnauthorizedException(ApiErrorCode.VIT401, "intent")
            }

            if (intent.isUsed() || intent.isExpired()) {
                throw HttpUnauthorizedException(ApiErrorCode.RTE401, "Reset token is used or expired, intent: ${intent.id}")
            }

            user.secret = passwordEncoder.encode(validRequest.secret.unmasked())!!
            userRepository.save(user)
            log.info("User password changed")
            verificationCodeService.markAsUsed(intent)
            clearPasswordResetTokenCookie(response, securityProperties.secureCookies)
        }
    }

    @Transactional
    fun cancelPasswordReset(resetToken: String?, response: HttpServletResponse) {
        log.info("Cancel password reset attempt")
        clearPasswordResetTokenCookie(response, securityProperties.secureCookies)
        if (resetToken == null) return

        val intent = verificationCodeService.getEntity(TokenHelper.hashToken(resetToken))
        if (intent.type == VerificationType.PASSWORD_RESET_ACCESS && !intent.isUsed()) {
            verificationCodeService.markAsUsed(intent)
            log.info("Password reset cancelled, user: ${intent.user.id}")
        }
    }
}
