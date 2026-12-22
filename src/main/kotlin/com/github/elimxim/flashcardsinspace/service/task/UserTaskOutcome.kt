package com.github.elimxim.flashcardsinspace.service.task

import com.github.elimxim.flashcardsinspace.entity.UserTaskRunReason
import com.github.elimxim.flashcardsinspace.entity.UserTaskRunResult
import com.github.elimxim.flashcardsinspace.entity.UserTaskRunStatus

data class UserTaskOutcome(
    val status: UserTaskRunStatus,
    val reason: UserTaskRunReason? = null,
    val result: UserTaskRunResult? = null,
    val error: String? = null,
) {
    companion object {
        fun succeeded(result: UserTaskRunResult) =
            UserTaskOutcome(UserTaskRunStatus.SUCCEEDED, result = result)

        fun skipped(reason: UserTaskRunReason, result: UserTaskRunResult? = null) =
            UserTaskOutcome(UserTaskRunStatus.SKIPPED, reason = reason, result = result)

        fun failed(e: Exception) =
            UserTaskOutcome(
                UserTaskRunStatus.FAILED,
                reason = UserTaskRunReason.ERROR,
                error = "${e::class.simpleName}: ${e.message}".take(MAX_ERROR_LENGTH),
            )
    }
}

private const val MAX_ERROR_LENGTH = 1000
