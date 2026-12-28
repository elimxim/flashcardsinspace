package com.github.elimxim.flashcardsinspace.user

import com.github.elimxim.flashcardsinspace.shared.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.shared.exception.HttpForbiddenException

fun User.checkVerified() {
    if (!this.emailVerified) {
        throw HttpForbiddenException(ApiErrorCode.UFO403, "User ${this.id} is not verified")
    }
}
