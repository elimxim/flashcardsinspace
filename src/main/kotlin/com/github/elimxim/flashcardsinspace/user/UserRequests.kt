package com.github.elimxim.flashcardsinspace.user

import com.github.elimxim.flashcardsinspace.shared.security.normalize
import com.github.elimxim.flashcardsinspace.shared.validation.NUMBER_PATTERN
import com.github.elimxim.flashcardsinspace.shared.validation.ValidTimezone
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Pattern
import jakarta.validation.constraints.Size

data class UserUpdateRequest(
    @field:NotNull
    @field:NotBlank
    @field:Size(max = 64)
    @field:Pattern(regexp = "^[A-Za-z0-9 _-]+$")
    var name: String? = null,
    @field:NotNull
    @field:NotBlank
    @field:Pattern(regexp = NUMBER_PATTERN)
    var languageId: String? = null,
)

data class ValidUserUpdateRequest(
    val name: String,
    val languageId: Long,
)

fun UserUpdateRequest.toValid() = ValidUserUpdateRequest(
    name = name!!,
    languageId = languageId!!.toLong(),
)

fun UserUpdateRequest.normalize() = UserUpdateRequest(
    name = name?.normalize(),
    languageId = languageId?.normalize(),
)

class UserTimezoneUpdateRequest(
    @field:NotNull
    @field:NotBlank
    @field:Size(max = 50)
    @field:ValidTimezone
    var timezone: String? = null,
)

data class ValidUserTimezoneUpdateRequest(
    val timezone: String,
)

fun UserTimezoneUpdateRequest.toValid() = ValidUserTimezoneUpdateRequest(
    timezone = timezone!!,
)

fun UserTimezoneUpdateRequest.normalize() = UserTimezoneUpdateRequest(
    timezone = timezone?.normalize(),
)
