package com.github.elimxim.flashcardsinspace.util

import com.github.elimxim.flashcardsinspace.entity.ReviewSession
import com.github.elimxim.flashcardsinspace.entity.ReviewSessionType
import com.github.elimxim.flashcardsinspace.entity.SelectedMetadata
import com.github.elimxim.flashcardsinspace.shared.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.shared.exception.HttpBadRequestException
import com.github.elimxim.flashcardsinspace.web.dto.ValidReviewSessionCreateRequest
import com.github.elimxim.flashcardsinspace.web.dto.ValidSelectedMetadata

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
