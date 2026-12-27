package com.github.elimxim.flashcardsinspace.user

import java.time.ZonedDateTime

data class UserDto(
    val id: Long,
    val email: String,
    val emailVerified: Boolean,
    val name: String,
    val roles: List<String>,
    val registeredAt: ZonedDateTime,
    val timezone: String,
    val languageId: Long,
)

fun User.toDto() = UserDto(
    id = id,
    name = name,
    email = email,
    emailVerified = emailVerified,
    roles = roles.split(",").toList(),
    registeredAt = registeredAt,
    timezone = timezone,
    languageId = language.id,
)
