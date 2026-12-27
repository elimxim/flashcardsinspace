package com.github.elimxim.flashcardsinspace.shared.web

import org.springframework.data.domain.Page

data class PageDto<T>(
    val content: List<T>,
    val totalPages: Int,
    val last: Boolean,
)

fun <T : Any> Page<T>.toDto() = PageDto(
    content = content,
    totalPages = totalPages,
    last = isLast,
)
