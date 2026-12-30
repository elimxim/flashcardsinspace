package com.github.elimxim.flashcardsinspace.auth.verification

import com.github.elimxim.flashcardsinspace.auth.EmailService
import com.github.elimxim.flashcardsinspace.auth.security.SecurityProperties
import com.github.elimxim.flashcardsinspace.auth.security.getSecurityTokenProperties
import com.github.elimxim.flashcardsinspace.auth.token.JwtService
import com.github.elimxim.flashcardsinspace.auth.token.TokenHelper
import com.github.elimxim.flashcardsinspace.auth.token.VERIFICATION_TOKEN_COOKIE
import com.github.elimxim.flashcardsinspace.auth.token.addPasswordResetTokenCookie
import com.github.elimxim.flashcardsinspace.auth.token.addVerificationTokenCookie
import com.github.elimxim.flashcardsinspace.auth.token.clearVerificationTokenCookie
import com.github.elimxim.flashcardsinspace.auth.token.generateSecureCode
import com.github.elimxim.flashcardsinspace.shared.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.shared.exception.HttpConflictException
import com.github.elimxim.flashcardsinspace.shared.exception.HttpInternalServerErrorException
import com.github.elimxim.flashcardsinspace.shared.exception.HttpUnauthorizedException
import com.github.elimxim.flashcardsinspace.shared.exception.TooManyRequestsException
import com.github.elimxim.flashcardsinspace.shared.mail.MailProperties
import com.github.elimxim.flashcardsinspace.shared.mail.Recipient
import com.github.elimxim.flashcardsinspace.shared.security.Secret
import com.github.elimxim.flashcardsinspace.shared.security.escapeJava
import com.github.elimxim.flashcardsinspace.shared.security.maskSecret
import com.github.elimxim.flashcardsinspace.shared.util.trimOneLine
import com.github.elimxim.flashcardsinspace.shared.validation.RequestValidator
import com.github.elimxim.flashcardsinspace.shared.withLoggingContext
import com.github.elimxim.flashcardsinspace.shared.withUserLock
import com.github.elimxim.flashcardsinspace.user.User
import com.github.elimxim.flashcardsinspace.user.UserService
import jakarta.servlet.http.HttpServletResponse
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.hibernate.Hibernate
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.support.TransactionTemplate
import java.time.Duration
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

private val log = LoggerFactory.getLogger(VerificationCodeService::class.java)

enum class VerificationResult {
    SUCCESS,
    SENT,
    SKIPPED,
    FOUND,
    NOT_FOUND,
    SESSION_EXPIRED,
    EXPIRED,
    INVALID,
    USED,
    LOCKED,
    LIMITED,
}

private const val MAX_ATTEMPTS = 3
private const val MAX_INTENTS_PER_WINDOW = 5
private val INTENT_LIMIT_WINDOW: Duration = Duration.ofHours(4)

@Service
class VerificationCodeService(
    private val verificationIntentRepository: VerificationIntentRepository,
    private val requestValidator: RequestValidator,
    private val emailService: EmailService,
    private val securityProperties: SecurityProperties,
    private val userService: UserService,
    private val mailProperties: MailProperties,
    private val jwtService: JwtService,
    transactionManager: PlatformTransactionManager,
) {
    private val transactionTemplate = TransactionTemplate(transactionManager)

    fun send(
        user: User?,
        verificationToken: String?,
        request: VerificationIntentRequest?,
        response: HttpServletResponse
    ): VerificationIntentResponse {
        log.info(
            """
            Sending verification code, 
            on behalf of user: ${user?.id},
            email: ${maskSecret(request?.email?.escapeJava())},
            type: ${request?.type?.escapeJava()},
            verification token: ${maskSecret(verificationToken?.escapeJava())}
            """.trimOneLine()
        )

        val target = checkNotNull(transactionTemplate.execute {
            if (request != null) {
                val (email, type) = requestValidator.validate(request, VerificationIntentRequest::toValid)
                // the code belongs to the owner of the email, even if someone else is logged in
                val owner = userService.getEntity(email)
                if (user != null && user.id != owner.id) {
                    log.warn("User ${user.id} requested a code for the email of another user: ${owner.id}, type: $type")
                }
                VerificationTarget(owner, email, type)
            } else if (verificationToken == null) {
                if (user != null && !user.emailVerified) {
                    VerificationTarget(user, user.email, VerificationType.REGISTRATION_REQUEST)
                } else {
                    throw HttpUnauthorizedException(ApiErrorCode.AUF401, "Verification token is expired")
                }
            } else {
                val tokenHash = TokenHelper.hashToken(verificationToken)
                val intent = findIntent(tokenHash)
                // a password reset token can't be used to get a new one: that takes a new code
                if (intent.type == VerificationType.PASSWORD_RESET_ACCESS) {
                    throw HttpUnauthorizedException(ApiErrorCode.VIT401, "Intent ${intent.id} has wrong type: ${intent.type}")
                }
                // the user is lazy, and the rest of the work happens in another transaction
                VerificationTarget(Hibernate.unproxy(intent.user) as User, intent.email, intent.type)
            }
        })
        return send(target.user, target.email, target.type, response)
    }

    fun send(
        user: User,
        email: String,
        type: VerificationType,
        response: HttpServletResponse
    ): VerificationIntentResponse =
        withLoggingContext(user) {
            withUserLock(user) {
                checkNotNull(transactionTemplate.execute { sendInTransaction(user, email, type, response) })
            }
        }

    private fun sendInTransaction(
        user: User,
        email: String,
        type: VerificationType,
        response: HttpServletResponse
    ): VerificationIntentResponse {
        if (!mailProperties.enabled) {
            log.info("Mail sending is disabled, completing verification without a code, type: $type")
            completeVerification(user, email, type, response)
            return VerificationIntentResponse(VerificationResult.SKIPPED.name, type.name)
        }

        if (intentsPerWindowExceeded(email, type)) {
            throw TooManyRequestsException(ApiErrorCode.MIW429, "Intents per window exceeded")
        }

        invalidateExistingIntents(email, type)

        val tokenProperties = securityProperties.getSecurityTokenProperties(type)
        val code = generateSecureCode(tokenProperties.length)
        val token = TokenHelper.generateRawToken()
        val tokenHash = TokenHelper.hashToken(token)
        val now = ZonedDateTime.now()
        val expiresAt = now.plus(tokenProperties.maxAge.toLong(), ChronoUnit.SECONDS)

        val verificationIntent = VerificationIntent(
            email = email,
            tokenHash = tokenHash,
            code = code,
            type = type,
            createdAt = now,
            expiresAt = expiresAt,
            user = user,
        )

        verificationIntentRepository.save(verificationIntent)
        log.info("Verification intent created, email: ${maskSecret(email)}, type: $type")
        addVerificationTokenCookie(response, token, tokenProperties.maxAge, securityProperties.secureCookies)

        try {
            emailService.sendVerificationIntentEmail(
                recipient = Recipient(email, user.name),
                code = code,
                type = type,
                maxAgeSeconds = tokenProperties.maxAge,
            )
        } catch (e: Exception) {
            log.error("Failed to email verification code to ${maskSecret(email)}", e)
            throw HttpInternalServerErrorException(ApiErrorCode.ESF500, "Failed to email verification code")
        }

        return VerificationIntentResponse(VerificationResult.SENT.name, type.name)
    }

    fun changeEmail(
        user: User?,
        request: EmailChangeRequest,
        response: HttpServletResponse
    ): VerificationIntentResponse {
        log.info("Changing email before verification, user: ${user?.id}, email: ${maskSecret(request.email?.escapeJava())}")
        if (user == null) {
            throw HttpUnauthorizedException(ApiErrorCode.AUF401, "User is not authenticated")
        }

        val (email) = requestValidator.validate(request, EmailChangeRequest::toValid)

        return withUserLock(user) {
            checkNotNull(transactionTemplate.execute { changeEmailInTransaction(user, email, response) })
        }
    }

    private fun changeEmailInTransaction(
        user: User,
        email: String,
        response: HttpServletResponse
    ): VerificationIntentResponse {
        val type = VerificationType.REGISTRATION_REQUEST
        return withLoggingContext(user) {
            if (user.emailVerified) {
                throw HttpConflictException(ApiErrorCode.EAV409, "Email is already verified")
            }

            if (email == user.email) {
                return send(user, email, type, response)
            }

            val window = ZonedDateTime.now().minus(INTENT_LIMIT_WINDOW)
            if (verificationIntentRepository.countByUserAndTypeAndCreatedAtAfter(
                    user,
                    type,
                    window
                ) >= MAX_INTENTS_PER_WINDOW
            ) {
                throw TooManyRequestsException(ApiErrorCode.MIW429, "Intents per window exceeded")
            }

            invalidateExistingIntents(user.email, type)
            val updatedUser = userService.changeEmail(user, email)
            val intentResponse = send(updatedUser, email, type, response)
            jwtService.setCookies(updatedUser, response)
            intentResponse
        }
    }

    fun verify(
        verificationToken: String?,
        request: VerificationCodeRequest,
        response: HttpServletResponse
    ): VerificationIntentResponse {
        log.info("Verifying code, token: ${maskSecret(verificationToken?.escapeJava())}")

        val (code) = requestValidator.validate(request, VerificationCodeRequest::toValid)

        // codes sent at the same moment must wait for each other, or not all of them are counted
        return withUserLock(findTokenUser(verificationToken)) {
            checkNotNull(transactionTemplate.execute { verifyInTransaction(verificationToken, code, response) })
        }
    }

    private fun findTokenUser(verificationToken: String?): User? {
        if (verificationToken == null) return null

        val tokenHash = TokenHelper.hashToken(verificationToken)
        return transactionTemplate.execute {
            verificationIntentRepository.findByTokenHash(tokenHash)?.let { Hibernate.unproxy(it.user) as User }
        }
    }

    private fun verifyInTransaction(
        verificationToken: String?,
        code: String,
        response: HttpServletResponse
    ): VerificationIntentResponse {
        val intent = when (val result = lookupIntent(verificationToken)) {
            is LookupResult.Success -> result.verificationIntent
            is LookupResult.Failure -> {
                if (result.verificationResult == VerificationResult.EXPIRED) {
                    clearVerificationTokenCookie(response, securityProperties.secureCookies)
                }

                return VerificationIntentResponse(result.verificationResult.name, result.type?.name)
            }
        }

        withLoggingContext(intent.user) {
            val secretEmail = Secret(intent.email)
            if (intent.code != code) {
                intent.attempts++
                intent.lastUpdatedAt = ZonedDateTime.now()
                verificationIntentRepository.save(intent)
                val attempts = intent.attempts
                log.info("Invalid code, email: $secretEmail, type: ${intent.type}, attempts remaining: $attempts")
                val reason = if (attempts >= MAX_ATTEMPTS) {
                    VerificationResult.LOCKED.name
                } else {
                    VerificationResult.INVALID.name
                }

                return VerificationIntentResponse(
                    result = reason,
                    type = intent.type.name,
                    attempts = intent.attempts
                )
            }

            markAsUsed(intent)
            log.info("Verification code is correct, email: $secretEmail, type: ${intent.type}")
            clearVerificationTokenCookie(response, securityProperties.secureCookies)
            completeVerification(intent.user, intent.email, intent.type, response)
            return VerificationIntentResponse(VerificationResult.SUCCESS.name, intent.type.name)
        }
    }

    @Transactional(readOnly = true)
    fun context(verificationToken: String?, response: HttpServletResponse): VerificationIntentResponse {
        log.info("Retrieving verification intent context, token: ${maskSecret(verificationToken?.escapeJava())}")
        return when (val result = lookupIntent(verificationToken)) {
            is LookupResult.Success -> {
                VerificationIntentResponse(
                    result = VerificationResult.FOUND.name,
                    type = result.verificationIntent.type.name,
                    attempts = result.verificationIntent.attempts
                )
            }

            is LookupResult.Failure -> {
                if (result.verificationResult == VerificationResult.EXPIRED) {
                    clearVerificationTokenCookie(response, securityProperties.secureCookies)
                }

                VerificationIntentResponse(result.verificationResult.name, result.type?.name)
            }
        }
    }

    /** Someone else could sign up in this browser before, and their code must not mix with the user's one */
    fun dropTokenOfAnotherUser(user: User, verificationToken: String?, response: HttpServletResponse) {
        val owner = findTokenUser(verificationToken) ?: return
        if (owner.id != user.id) {
            log.info("Dropping the verification token of another user, user: ${user.id}, owner: ${owner.id}")
            clearVerificationTokenCookie(response, securityProperties.secureCookies)
        }
    }

    @Transactional(readOnly = true)
    fun getEntity(tokenHash: String): VerificationIntent = findIntent(tokenHash)

    private fun findIntent(tokenHash: String): VerificationIntent =
        verificationIntentRepository.findByTokenHash(tokenHash)
            ?: throw HttpUnauthorizedException(ApiErrorCode.VIN401, "Verification intent not found")

    fun markAsUsed(intent: VerificationIntent) {
        val now = ZonedDateTime.now()
        intent.usedAt = now
        intent.lastUpdatedAt = now
        verificationIntentRepository.save(intent)
    }

    private fun intentsPerWindowExceeded(email: String, type: VerificationType): Boolean {
        val intentLimitWindow = ZonedDateTime.now().minus(INTENT_LIMIT_WINDOW)
        val intentCount = verificationIntentRepository.countByEmailAndTypeAndCreatedAtAfter(
            email, type, intentLimitWindow
        )
        return intentCount >= MAX_INTENTS_PER_WINDOW
    }

    sealed class LookupResult {
        data class Success(val verificationIntent: VerificationIntent) : LookupResult()
        data class Failure(
            val verificationResult: VerificationResult,
            val type: VerificationType? = null
        ) : LookupResult()
    }

    private fun lookupIntent(verificationToken: String?): LookupResult {
        if (verificationToken == null) {
            log.info("$VERIFICATION_TOKEN_COOKIE is not in cookies")
            return LookupResult.Failure(VerificationResult.SESSION_EXPIRED)
        }

        val tokenHash = TokenHelper.hashToken(verificationToken)
        val intent = verificationIntentRepository.findByTokenHash(tokenHash)
        if (intent == null) {
            log.info("Verification intent not found, token hash: $tokenHash")
            return LookupResult.Failure(VerificationResult.NOT_FOUND)
        }

        val secretEmail = Secret(intent.email)

        if (intent.isUsed()) {
            log.info("Verification intent already used, token hash: $tokenHash")
            return LookupResult.Failure(VerificationResult.USED, intent.type)
        }

        if (intent.isExpired()) {
            log.info("Verification intent expired, email: $secretEmail, type: ${intent.type}")
            return LookupResult.Failure(limitedOr(VerificationResult.EXPIRED, intent), intent.type)
        }

        if (intent.attempts >= MAX_ATTEMPTS) {
            log.info("Verification intent locked, email: $secretEmail, type: ${intent.type}")
            return LookupResult.Failure(limitedOr(VerificationResult.LOCKED, intent), intent.type)
        }

        return LookupResult.Success(intent)
    }

    /** LIMITED tells that a new code can't be requested either */
    private fun limitedOr(result: VerificationResult, intent: VerificationIntent): VerificationResult =
        if (intentsPerWindowExceeded(intent.email, intent.type)) VerificationResult.LIMITED else result

    private fun completeVerification(user: User, email: String, type: VerificationType, response: HttpServletResponse) {
        if (type == VerificationType.REGISTRATION_REQUEST) {
            log.info("Email $email verified")
            userService.markAsVerified(user)
        }

        if (type == VerificationType.PASSWORD_RESET_REQUEST) {
            log.info("Password reset request verified")
            issuePasswordResetAccess(user, email, response)
        }
    }

    private fun issuePasswordResetAccess(user: User, email: String, response: HttpServletResponse) {
        val tokenProperties = securityProperties.getSecurityTokenProperties(VerificationType.PASSWORD_RESET_ACCESS)
        val token = TokenHelper.generateRawToken()
        val tokenHash = TokenHelper.hashToken(token)
        val now = ZonedDateTime.now()
        val expiresAt = now.plus(tokenProperties.maxAge.toLong(), ChronoUnit.SECONDS)

        val accessIntent = VerificationIntent(
            email = email,
            tokenHash = tokenHash,
            code = null,
            type = VerificationType.PASSWORD_RESET_ACCESS,
            createdAt = now,
            expiresAt = expiresAt,
            user = user,
        )

        verificationIntentRepository.save(accessIntent)
        addPasswordResetTokenCookie(response, token, tokenProperties.maxAge, securityProperties.secureCookies)
        log.info("Password reset token generated, user: ${user.id}")
    }

    private fun invalidateExistingIntents(email: String, type: VerificationType) {
        val now = ZonedDateTime.now()
        val invalidatedCodes = verificationIntentRepository.findByEmailAndType(email, type)
            .filter { it.usedAt == null }
            .onEach { it.usedAt = now }

        if (invalidatedCodes.isNotEmpty()) {
            verificationIntentRepository.saveAll(invalidatedCodes)
            log.info("Invalidated ${invalidatedCodes.size} existing codes, type: $type")
        }
    }

    private data class VerificationTarget(val user: User, val email: String, val type: VerificationType)
}
