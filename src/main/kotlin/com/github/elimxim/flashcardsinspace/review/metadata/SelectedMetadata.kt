package com.github.elimxim.flashcardsinspace.review.metadata

import com.github.elimxim.flashcardsinspace.review.ReviewSession
import com.github.elimxim.flashcardsinspace.review.ReviewSessionType
import com.github.elimxim.flashcardsinspace.review.SelectedMetadata
import com.github.elimxim.flashcardsinspace.review.ValidReviewSessionCreateRequest
import com.github.elimxim.flashcardsinspace.review.ValidSelectedMetadata
import com.github.elimxim.flashcardsinspace.shared.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.shared.exception.HttpBadRequestException

fun addSelectedMetadata(session: ReviewSession, request: ValidReviewSessionCreateRequest) {
    val selectedFlashcardIds = request.metadata
        ?.let { requireMetadata<ValidSelectedMetadata>(it, ReviewSessionType.SELECTED) }
        ?.selectedFlashcardIds
        .orEmpty()

    if (selectedFlashcardIds.isEmpty()) {
        throw HttpBadRequestException(ApiErrorCode.SFI400, "A selected review session needs flashcards")
    }

    val setFlashcardIds = session.flashcardSet.flashcards.map { it.id }.toSet()
    val foreignFlashcardIds = selectedFlashcardIds - setFlashcardIds
    if (foreignFlashcardIds.isNotEmpty()) {
        throw HttpBadRequestException(
            ApiErrorCode.SFI400,
            "Flashcards $foreignFlashcardIds are not in flashcard set ${session.flashcardSet.id}"
        )
    }

    session.metadata = SelectedMetadata(selectedFlashcardIds = selectedFlashcardIds.toMutableSet())
}
