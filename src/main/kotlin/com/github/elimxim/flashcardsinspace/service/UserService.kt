package com.github.elimxim.flashcardsinspace.service

import com.github.elimxim.flashcardsinspace.entity.User
import com.github.elimxim.flashcardsinspace.entity.repository.UserRepository
import com.github.elimxim.flashcardsinspace.security.maskSecret
import com.github.elimxim.flashcardsinspace.service.task.UserTaskService
import com.github.elimxim.flashcardsinspace.service.validation.RequestValidator
import com.github.elimxim.flashcardsinspace.web.dto.UserDto
import com.github.elimxim.flashcardsinspace.web.dto.UserTimezoneUpdateRequest
import com.github.elimxim.flashcardsinspace.web.dto.UserUpdateRequest
import com.github.elimxim.flashcardsinspace.web.dto.ValidUserUpdateRequest
import com.github.elimxim.flashcardsinspace.web.dto.toDto
import com.github.elimxim.flashcardsinspace.web.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.web.exception.HttpConflictException
import com.github.elimxim.flashcardsinspace.web.exception.HttpNotFoundException
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.ZonedDateTime
import com.github.elimxim.flashcardsinspace.web.dto.toValid

private val log = LoggerFactory.getLogger(UserService::class.java)

@Service
class UserService(
    private val userRepository: UserRepository,
    private val requestValidator: RequestValidator,
    private val languageService: LanguageService,
    private val userTaskService: UserTaskService,
) {
    @Transactional(readOnly = true)
    fun getEntity(email: String): User {
        return userRepository.findByEmail(email).orElseThrow {
            HttpNotFoundException(
                ApiErrorCode.USR404,
                "User not found: ${maskSecret(email)}"
            )
        }
    }

    @Transactional(readOnly = true)
    fun findByEmail(email: String): UserDto {
        return getEntity(email).toDto()
    }

    @Transactional
    fun update(user: User, request: UserUpdateRequest): UserDto {
        log.info("Updating user info")
        val validRequest = requestValidator.validate(request, UserUpdateRequest::toValid)
        val updatedUser = if (mergeUser(user, validRequest)) {
            userRepository.save(user)
        } else user
        return updatedUser.toDto()
    }

    @Transactional
    fun updateTimezone(user: User, request: UserTimezoneUpdateRequest): UserDto {
        val validRequest = requestValidator.validate(request, UserTimezoneUpdateRequest::toValid)
        val updatedUser = if (user.changeTimezone(validRequest.timezone)) {
            // the principal is detached: reschedule once the new timezone is merged into the session
            userRepository.save(user).also { userTaskService.rescheduleAll(it) }
        } else user
        return updatedUser.toDto()
    }

    private fun mergeUser(user: User, request: ValidUserUpdateRequest): Boolean {
        var changed = false
        if (request.name != user.name) {
            user.name = request.name
            changed = true
        }
        if (request.languageId != user.language.id) {
            user.language = languageService.getEntity(request.languageId)
            changed = true
        }

        if (changed) {
            user.lastUpdatedAt = ZonedDateTime.now()
        }

        return changed
    }

    @Transactional
    fun verify(user: User) {
        user.emailVerified = true
        user.lastUpdatedAt = ZonedDateTime.now()
        userRepository.save(user)
        log.info("User verified")
    }

    @Transactional
    fun changeEmail(user: User, email: String): User {
        if (userRepository.findByEmail(email).isPresent) {
            throw HttpConflictException(ApiErrorCode.EAT409, "Email ${maskSecret(email)} is already taken")
        }

        log.info("Changing email ${maskSecret(user.email)} -> ${maskSecret(email)}")
        user.email = email
        user.lastUpdatedAt = ZonedDateTime.now()
        return userRepository.save(user)
    }
}

fun User.changeTimezone(timezone: String): Boolean {
    val timezoneChanged = this.timezone != timezone
    if (timezoneChanged) {
        log.info("Updating timezone for user $id: ${this.timezone} -> $timezone")
        this.timezone = timezone
        lastUpdatedAt = ZonedDateTime.now()
    }
    return timezoneChanged
}
