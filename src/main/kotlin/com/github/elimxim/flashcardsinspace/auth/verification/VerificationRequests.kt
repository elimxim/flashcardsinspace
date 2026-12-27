package com.github.elimxim.flashcardsinspace.auth.verification

import com.github.elimxim.flashcardsinspace.shared.security.normalize
import com.github.elimxim.flashcardsinspace.shared.validation.EnumExclusion
import com.github.elimxim.flashcardsinspace.shared.validation.NUMBER_PATTERN
import com.github.elimxim.flashcardsinspace.shared.validation.ValidEnum
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Pattern

object PasswordResetAccess : EnumExclusion(VerificationType.PASSWORD_RESET_ACCESS)

class VerificationIntentRequest(
    @field:NotNull
    @field:NotBlank
    @field:Email
    var email: String? = null,
    @field:NotNull
    @field:NotBlank
    @field:ValidEnum(VerificationType::class, exclude = [PasswordResetAccess::class])
    var type: String? = null,
)

data class ValidVerificationIntentRequest(
    val email: String,
    val type: VerificationType,
)

fun VerificationIntentRequest.toValid() = ValidVerificationIntentRequest(
    email = email!!,
    type = VerificationType.valueOf(type!!),
)

fun VerificationIntentRequest.normalize() = VerificationIntentRequest(
    email = email?.normalize()?.lowercase(),
    type = type?.normalize(),
)

class EmailChangeRequest(
    @field:NotNull
    @field:NotBlank
    @field:Email
    var email: String? = null,
)

data class ValidEmailChangeRequest(
    val email: String,
)

fun EmailChangeRequest.toValid() = ValidEmailChangeRequest(
    email = email!!,
)

fun EmailChangeRequest.normalize() = EmailChangeRequest(
    email = email?.normalize()?.lowercase(),
)

class VerificationCodeRequest(
    @field:NotNull
    @field:NotBlank
    @field:Pattern(regexp = NUMBER_PATTERN)
    var code: String? = null,
)

data class ValidVerificationCodeRequest(
    val code: String,
)

fun VerificationCodeRequest.toValid() = ValidVerificationCodeRequest(
    code = code!!,
)

fun VerificationCodeRequest.normalize() = VerificationCodeRequest(
    code = code?.normalize(),
)

data class VerificationIntentResponse(
    val result: String,
    val type: String? = null,
    val attempts: Int? = null,
)
