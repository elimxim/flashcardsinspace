package com.github.elimxim.flashcardsinspace.review

import com.github.elimxim.flashcardsinspace.shared.withLoggingContext
import com.github.elimxim.flashcardsinspace.user.User
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.stereotype.Controller
import org.springframework.web.bind.annotation.*

@Controller
@RequestMapping("/api/flashcard-sets/{setId:\\d+}/review-sessions")
class ReviewSessionController(
    private val reviewSessionService: ReviewSessionService,
) {

    @PostMapping
    fun createReviewSession(
        @AuthenticationPrincipal user: User,
        @PathVariable setId: Long,
        @RequestBody request: ReviewSessionCreateRequest,
    ): ResponseEntity<ReviewSessionDto> = withLoggingContext(user) {
        val dto = reviewSessionService.createReviewSession(setId, request.normalize())
        return ResponseEntity.ok(dto)
    }

    @PatchMapping("/{id:\\d+}")
    fun updateReviewSession(
        @AuthenticationPrincipal user: User,
        @PathVariable setId: Long,
        @PathVariable id: Long,
        @RequestBody request: ReviewSessionUpdateRequest,
    ): ResponseEntity<ReviewSessionDto> = withLoggingContext(user) {
        val dto = reviewSessionService.updateReviewSession(setId, id, request.normalize())
        return if (dto != null) ResponseEntity.ok(dto) else ResponseEntity.noContent().build()
    }

    @PostMapping("/{parentId:\\d+}/children")
    fun createChildReviewSession(
        @AuthenticationPrincipal user: User,
        @PathVariable setId: Long,
        @PathVariable parentId: Long,
        @RequestBody request: ReviewSessionCreateRequest,
    ): ResponseEntity<ReviewSessionDto> = withLoggingContext(user) {
        val dto = reviewSessionService.createChildReviewSession(setId, parentId, request.normalize())
        return ResponseEntity.ok(dto)
    }

    @GetMapping("/{id:\\d+}")
    fun getReviewSession(
        @AuthenticationPrincipal user: User,
        @PathVariable setId: Long,
        @PathVariable id: Long,
    ): ResponseEntity<ReviewSessionDto> = withLoggingContext(user) {
        val dto = reviewSessionService.getReviewSession(setId, id)
        return ResponseEntity.ok(dto)
    }

    @GetMapping("/latest-uncompleted-quiz")
    fun getLatestUncompletedQuizSession(
        @AuthenticationPrincipal user: User,
        @PathVariable setId: Long,
    ): ResponseEntity<ReviewSessionDto> = withLoggingContext(user) {
        val dto = reviewSessionService.getLatestUncompletedQuizSession(setId)
        return if (dto != null) {
            ResponseEntity.ok(dto)
        } else {
            ResponseEntity.noContent().build()
        }
    }
}
