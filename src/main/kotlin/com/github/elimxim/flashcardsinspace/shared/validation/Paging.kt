package com.github.elimxim.flashcardsinspace.shared.validation

import com.github.elimxim.flashcardsinspace.shared.exception.HttpInvalidRequestFieldsException
import org.springframework.data.domain.Pageable

fun Pageable.verifyOffset() {
    if (isPaged && offset > Int.MAX_VALUE) {
        throw HttpInvalidRequestFieldsException(listOf("page"), "Page $pageNumber of $pageSize items is out of range")
    }
}
