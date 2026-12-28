package com.github.elimxim.flashcardsinspace.tasks

import com.github.elimxim.flashcardsinspace.shared.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.shared.exception.HttpBadRequestException

fun UserTask.verifyNotArchived() {
    if (status == UserTaskStatus.ARCHIVED) {
        throw HttpBadRequestException(ApiErrorCode.UTA400, "Task ${id} is archived")
    }
}
