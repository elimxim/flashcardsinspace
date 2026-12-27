package com.github.elimxim.flashcardsinspace.util

import com.github.elimxim.flashcardsinspace.entity.Flashcard
import com.github.elimxim.flashcardsinspace.entity.FlashcardSet
import com.github.elimxim.flashcardsinspace.entity.isArchived
import com.github.elimxim.flashcardsinspace.entity.isSuspended
import com.github.elimxim.flashcardsinspace.shared.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.shared.exception.HttpBadRequestException
import com.github.elimxim.flashcardsinspace.shared.exception.HttpConflictException
import com.github.elimxim.flashcardsinspace.shared.exception.HttpForbiddenException
import com.github.elimxim.flashcardsinspace.shared.exception.HttpInvalidRequestFieldsException
import com.github.elimxim.flashcardsinspace.shared.exception.HttpNotFoundException
import com.github.elimxim.flashcardsinspace.shared.util.trimOneLine
import com.github.elimxim.flashcardsinspace.user.User

fun FlashcardSet.verifyUserHasAccess(user: User) {
    if (this.user.id != user.id) {
        throw HttpForbiddenException(
            ApiErrorCode.FSU403,
            "User ${user.id} does not have access to flashcard set ${this.id}"
        )
    }
}

fun FlashcardSet.verifyUserCanUse(user: User) {
    verifyUserHasAccess(user)
    if (this.isArchived()) {
        throw HttpNotFoundException(ApiErrorCode.FSE404, "Flashcard set ${this.id} is archived")
    }
}

fun FlashcardSet.verifyNotSuspended() {
    if (this.isSuspended()) {
        throw HttpBadRequestException(
            ApiErrorCode.FSS400,
            "Flashcard set $${this.id} is suspended"
        )
    }
}

fun Flashcard.verifyRelation(setId: Long) {
    if (this.flashcardSet.id != setId) {
        throw HttpConflictException(
            ApiErrorCode.FSF409,
            """
            Requested flashcard ${this.id}
            doesn't belong to the requested set $setId
            """.trimOneLine()
        )
    }
}

fun verifyNoDuplicates(ids: List<Long>) {
    if (ids.toSet().size != ids.size) {
        throw HttpInvalidRequestFieldsException(listOf("id"), "A flashcard can be updated only once in a bulk")
    }
}
