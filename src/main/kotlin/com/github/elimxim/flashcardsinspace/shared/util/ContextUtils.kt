package com.github.elimxim.flashcardsinspace.shared.util

import com.github.elimxim.flashcardsinspace.shared.UserIdentity
import org.springframework.security.core.context.SecurityContextHolder

fun getCurrentUser(): UserIdentity? {
    return try {
        val authentication = SecurityContextHolder.getContext().authentication
        if (authentication != null && authentication.isAuthenticated && authentication.principal is UserIdentity) {
            authentication.principal as UserIdentity
        } else {
            null
        }
    } catch (_: Exception) {
        null
    }
}
