package com.github.elimxim.flashcardsinspace.flashcards

interface FlashcardSetCleanup {
    fun onArchive(flashcardSet: FlashcardSet)
    fun onDelete(flashcardSet: FlashcardSet)
}
