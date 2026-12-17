package com.github.elimxim.flashcardsinspace.service.task

import com.github.elimxim.flashcardsinspace.entity.UserTaskType
import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "app.tasks")
data class UserTaskProperties(
    val enabled: Boolean = true,
    val flashcardsLaunch: UserTaskLimits = UserTaskLimits(),
)

fun UserTaskProperties.limitsOf(type: UserTaskType): UserTaskLimits = when (type) {
    UserTaskType.FLASHCARDS_LAUNCH -> flashcardsLaunch
}

data class UserTaskLimits(
    val maxPerDay: Int = 1,
)
