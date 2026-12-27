package com.github.elimxim.flashcardsinspace.auth

import com.github.elimxim.flashcardsinspace.shared.security.ConfidentialLength
import com.github.elimxim.flashcardsinspace.shared.security.ConfidentialPattern
import com.github.elimxim.flashcardsinspace.shared.security.Password
import com.github.elimxim.flashcardsinspace.shared.security.PASSWORD_REGEX
import com.github.elimxim.flashcardsinspace.shared.security.RequiredConfidential
import com.github.elimxim.flashcardsinspace.shared.security.normalize
import com.github.elimxim.flashcardsinspace.shared.validation.NUMBER_PATTERN
import com.github.elimxim.flashcardsinspace.shared.validation.ValidTimezone
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

class SignUpRequest(
    @field:NotNull
    @field:NotBlank
    @field:Email
    var email: String? = null,
    @field:NotNull
    @field:NotBlank
    @field:Size(max = 64)
    @field:Pattern(regexp = "^[A-Za-z0-9 _-]+$")
    var name: String? = null,
    @field:RequiredConfidential
    @field:ConfidentialLength(min = 6, max = 64)
    @field:ConfidentialPattern(regexp = PASSWORD_REGEX)
    var secret: Password? = null,
    @field:NotNull
    @field:NotBlank
    @field:Pattern(regexp = NUMBER_PATTERN)
    var languageId: String? = null,
    @field:NotNull
    @field:NotBlank
    @field:Size(max = 50)
    @field:ValidTimezone
    var timezone: String? = null,
)

data class ValidSignUpRequest(
    val email: String,
    val name: String,
    val secret: Password,
    val languageId: Long,
    val timezone: String,
)

fun SignUpRequest.toValid() = ValidSignUpRequest(
    email = email!!,
    name = name!!,
    secret = secret!!,
    languageId = languageId!!.toLong(),
    timezone = timezone!!,
)

fun SignUpRequest.normalize() = SignUpRequest(
    email = email?.normalize()?.lowercase(),
    name = name?.normalize(),
    secret = secret?.normalize(),
    languageId = languageId?.normalize(),
    timezone = timezone?.normalize(),
)

class LoginRequest(
    @field:NotNull
    @field:NotBlank
    @field:Email
    var email: String? = null,
    @field:RequiredConfidential
    var secret: Password? = null,
    @field:NotNull
    @field:NotBlank
    @field:Size(max = 50)
    @field:ValidTimezone
    var timezone: String? = null,
)

data class ValidLoginRequest(
    val email: String,
    val secret: Password,
    val timezone: String,
)

fun LoginRequest.toValid() = ValidLoginRequest(
    email = email!!,
    secret = secret!!,
    timezone = timezone!!,
)

fun LoginRequest.normalize() = LoginRequest(
    email = email?.normalize()?.lowercase(),
    secret = secret?.normalize(),
    timezone = timezone?.normalize(),
)

class PasswordResetRequest(
    @field:RequiredConfidential
    @field:ConfidentialLength(min = 6, max = 64)
    @field:ConfidentialPattern(regexp = PASSWORD_REGEX)
    var secret: Password? = null,
)

class ValidPasswordResetRequest(
    val secret: Password,
)

fun PasswordResetRequest.toValid() = ValidPasswordResetRequest(
    secret = secret!!,
)

fun PasswordResetRequest.normalize() = PasswordResetRequest(
    secret = secret?.normalize(),
)
