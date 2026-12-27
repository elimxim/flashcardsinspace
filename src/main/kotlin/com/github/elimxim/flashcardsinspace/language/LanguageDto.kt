package com.github.elimxim.flashcardsinspace.language

data class LanguageDto(
    val id: Long,
    val name: String,
    val code: String,
)

fun Language.toDto() = LanguageDto(
    id = id,
    name = name,
    code = code,
)
