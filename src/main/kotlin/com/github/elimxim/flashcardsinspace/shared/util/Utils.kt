package com.github.elimxim.flashcardsinspace.shared.util

val newLinePattern = Regex("\\r?\\n")

fun String.trimOneLine() = this.trimIndent()
    .split(newLinePattern)
    .filter { it.isNotBlank() }
    .joinToString(separator = " ") {
        it.trim()
    }
