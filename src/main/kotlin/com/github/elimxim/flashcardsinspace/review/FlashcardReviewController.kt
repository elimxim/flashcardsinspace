package com.github.elimxim.flashcardsinspace.review

import com.github.elimxim.flashcardsinspace.shared.withLoggingContext
import com.github.elimxim.flashcardsinspace.user.User
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.stereotype.Controller
import org.springframework.web.bind.annotation.*

@Controller
@RequestMapping("/api/flashcard-sets/{setId:\\d+}/review-sessions/{sessionId:\\d+}/flashcards")
class FlashcardReviewController(
    private val flashcardReviewService: FlashcardReviewService,
) {
    @PutMapping("/{id:\\d+}")
    fun updateFlashcardInSession(
        @AuthenticationPrincipal user: User,
        @PathVariable setId: Long,
        @PathVariable sessionId: Long,
        @PathVariable id: Long,
        @RequestBody request: FlashcardSessionUpdateRequest,
    ): ResponseEntity<FlashcardSessionUpdateResponse> = withLoggingContext(user) {
        return ResponseEntity.ok(flashcardReviewService.updateInSession(user, setId, id, sessionId, request.normalize()))
    }

    @PutMapping("/bulk")
    fun updateFlashcardsInSessionBulk(
        @AuthenticationPrincipal user: User,
        @PathVariable setId: Long,
        @PathVariable sessionId: Long,
        @RequestBody request: FlashcardSessionBulkUpdateRequest,
    ): ResponseEntity<FlashcardSessionBulkUpdateResponse> = withLoggingContext(user) {
        return ResponseEntity.ok(flashcardReviewService.updateInSessionBulk(user, setId, sessionId, request.normalize()))
    }
}
