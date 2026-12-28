package com.github.elimxim.flashcardsinspace.flashcards.set

import com.github.elimxim.flashcardsinspace.shared.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.shared.exception.HttpBadRequestException
import com.github.elimxim.flashcardsinspace.shared.exception.HttpForbiddenException
import com.github.elimxim.flashcardsinspace.shared.exception.HttpInvalidRequestFieldsException
import com.github.elimxim.flashcardsinspace.shared.exception.HttpNotFoundException
import com.github.elimxim.flashcardsinspace.user.User

fun FlashcardSet.verifyNotArchived() {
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

fun FlashcardSet.verifyOwner(user: User) {
    if (this.user.id != user.id) {
        throw HttpForbiddenException(
            ApiErrorCode.FSU403,
            "User ${user.id} does not have access to flashcard set ${this.id}"
        )
    }
}

fun List<Long>.verifyNoDuplicates() {
    if (this.toSet().size != this.size) {
        throw HttpInvalidRequestFieldsException(listOf("id"), "A flashcard can be updated only once in a bulk")
    }
}
