package com.github.elimxim.flashcardsinspace.util

val numbersOnlyPattern = Regex("^\\d+$")
val newLinePattern = Regex("\\r?\\n")

fun String.trimOneLine() = this.trimIndent()
    .split(newLinePattern)
    .filter { it.isNotBlank() }
    .joinToString(separator = " ") {
        it.trim()
    }

fun parseNumericArray(value: Any): List<Long> {
    return when (value) {
        is String -> value.split(",")
            .filter { it.matches(numbersOnlyPattern) }
            .map { it.toLong() }

        is List<*> -> value.mapNotNull { item ->
            when (item) {
                is Number -> item.toLong()
                is String -> if (item.matches(numbersOnlyPattern)) item.toLong() else null
                else -> null
            }
        }

        else -> emptyList()
    }
}
