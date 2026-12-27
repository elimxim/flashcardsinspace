package com.github.elimxim.flashcardsinspace.review.metadata

import com.github.elimxim.flashcardsinspace.review.QuizMetadata
import com.github.elimxim.flashcardsinspace.review.ReviewSession
import com.github.elimxim.flashcardsinspace.review.ReviewSessionType
import com.github.elimxim.flashcardsinspace.review.ValidQuizMetadata
import com.github.elimxim.flashcardsinspace.review.ValidReviewSessionCreateRequest
import com.github.elimxim.flashcardsinspace.review.ValidReviewSessionMetadata
import com.github.elimxim.flashcardsinspace.shared.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.shared.exception.HttpBadRequestException

fun addQuizMetadata(
    session: ReviewSession,
    request: ValidReviewSessionCreateRequest,
    parentSession: ReviewSession? = null
) {
    val metadata = if (parentSession?.metadata != null) {
        val parentMetadata = parentSession.metadata
        if (parentMetadata !is QuizMetadata) {
            throw HttpBadRequestException(
                ApiErrorCode.SMM400,
                "Parent session ${parentSession.id} metadata is not ${ReviewSessionType.QUIZ}"
            )
        }

        QuizMetadata(
            stages = parentMetadata.stages,
            round = parentMetadata.round + 1,
            currRoundFlashcardIds = parentMetadata.nextRoundFlashcardIds,
            nextRoundFlashcardIds = mutableSetOf(),
            overallCorrectCount = parentMetadata.overallCorrectCount,
            overallIncorrectCount = parentMetadata.overallIncorrectCount,
            elapsedTotalTime = parentMetadata.elapsedTotalTime,
        )
    } else {
        val quiz = request.metadata?.let { requireMetadata<ValidQuizMetadata>(it, ReviewSessionType.QUIZ) }

        QuizMetadata(
            stages = quiz?.stages.orEmpty().toMutableSet(),
            round = 1,
            currRoundFlashcardIds = quiz?.currRoundFlashcardIds.orEmpty().toMutableSet(),
            nextRoundFlashcardIds = mutableSetOf(),
            overallCorrectCount = 0, // a new session doesn't have any correct flashcards
            overallIncorrectCount = 0, // a new session doesn't have any incorrect flashcards
            elapsedTotalTime = 0,
        )
    }

    session.metadata = metadata
}

fun updateQuizMetadata(session: ReviewSession, metadata: ValidReviewSessionMetadata?): Boolean {
    val sessionMetadata = session.metadata
        ?: throw HttpBadRequestException(
            ApiErrorCode.SNM400,
            "Review session ${session.id} has no metadata"
        )

    if (sessionMetadata !is QuizMetadata) {
        throw HttpBadRequestException(
            ApiErrorCode.NQM400,
            "Review session ${session.id} metadata is not ${ReviewSessionType.QUIZ}"
        )
    }

    if (metadata == null) return false

    val quiz = requireMetadata<ValidQuizMetadata>(metadata, ReviewSessionType.QUIZ)

    var changed = sessionMetadata.nextRoundFlashcardIds.addAll(quiz.nextRoundFlashcardIds)

    // a zero never resets a count: an update sends the totals so far
    quiz.overallCorrectCount?.takeIf { it > 0 }?.let {
        sessionMetadata.overallCorrectCount = it
        changed = true
    }

    quiz.overallIncorrectCount?.takeIf { it > 0 }?.let {
        sessionMetadata.overallIncorrectCount = it
        changed = true
    }

    quiz.elapsedTotalTime?.takeIf { it > 0 }?.let {
        sessionMetadata.elapsedTotalTime = it
        changed = true
    }

    return changed
}
