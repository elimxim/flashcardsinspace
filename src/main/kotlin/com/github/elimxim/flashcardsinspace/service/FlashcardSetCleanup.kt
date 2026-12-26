package com.github.elimxim.flashcardsinspace.service

import com.github.elimxim.flashcardsinspace.entity.FlashcardSet

interface FlashcardSetCleanup {
    fun onArchive(flashcardSet: FlashcardSet)
    fun onDelete(flashcardSet: FlashcardSet)
}
