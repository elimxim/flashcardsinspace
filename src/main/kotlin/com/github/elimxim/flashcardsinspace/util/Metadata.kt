package com.github.elimxim.flashcardsinspace.util

import com.github.elimxim.flashcardsinspace.entity.ReviewSessionType
import com.github.elimxim.flashcardsinspace.shared.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.shared.exception.HttpBadRequestException
import com.github.elimxim.flashcardsinspace.web.dto.ValidReviewSessionMetadata

inline fun <reified T : ValidReviewSessionMetadata> requireMetadata(
    metadata: ValidReviewSessionMetadata,
    type: ReviewSessionType,
): T = metadata as? T
    ?: throw HttpBadRequestException(ApiErrorCode.SMM400, "The requested metadata is not of a $type session")
