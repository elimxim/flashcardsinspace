package com.github.elimxim.flashcardsinspace.review.metadata

import com.github.elimxim.flashcardsinspace.review.ReviewSessionType
import com.github.elimxim.flashcardsinspace.review.ValidReviewSessionMetadata
import com.github.elimxim.flashcardsinspace.shared.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.shared.exception.HttpBadRequestException

inline fun <reified T : ValidReviewSessionMetadata> requireMetadata(
    metadata: ValidReviewSessionMetadata,
    type: ReviewSessionType,
): T = metadata as? T
    ?: throw HttpBadRequestException(ApiErrorCode.SMM400, "The requested metadata is not of a $type session")
