package com.github.elimxim.flashcardsinspace.flashcards.set

interface FlashcardSetCleanup {
    fun onArchive(flashcardSet: FlashcardSet)
    fun onDelete(flashcardSet: FlashcardSet)
}
