package com.github.elimxim.flashcardsinspace.flashcards

import com.github.elimxim.flashcardsinspace.shared.web.PageDto
import com.github.elimxim.flashcardsinspace.shared.web.toDto
import com.github.elimxim.flashcardsinspace.shared.withLoggingContext
import com.github.elimxim.flashcardsinspace.user.User
import org.springframework.data.domain.Pageable
import org.springframework.data.web.PageableDefault
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.stereotype.Controller
import org.springframework.web.bind.annotation.*

@Controller
@RequestMapping("/api/flashcard-sets/{setId:\\d+}/flashcards")
class FlashcardController(
    private val flashcardService: FlashcardService,
) {
    @GetMapping
    fun getFlashcards(
        @AuthenticationPrincipal user: User,
        @PathVariable setId: Long,
        @PageableDefault(size = 256, sort = ["id"]) pageable: Pageable,
    ): ResponseEntity<PageDto<FlashcardDto>> = withLoggingContext(user) {
        return ResponseEntity.ok(flashcardService.getAll(setId, pageable).toDto())
    }

    @PostMapping
    fun addFlashcard(
        @AuthenticationPrincipal user: User,
        @PathVariable setId: Long,
        @RequestBody request: FlashcardCreationRequest,
    ): ResponseEntity<FlashcardCreationResponse> = withLoggingContext(user) {
        val dto = flashcardService.add(setId, request.normalize())
        return ResponseEntity.ok(dto)
    }

    @PatchMapping("/{id:\\d+}")
    fun updateFlashcardContent(
        @AuthenticationPrincipal user: User,
        @PathVariable setId: Long,
        @PathVariable id: Long,
        @RequestBody request: FlashcardContentUpdateRequest,
    ): ResponseEntity<FlashcardDto> = withLoggingContext(user) {
        return ResponseEntity.ok(flashcardService.updateContent(setId, id, request.normalize()))
    }

    @PutMapping("/{id:\\d+}/publish")
    fun publishFlashcard(
        @AuthenticationPrincipal user: User,
        @PathVariable setId: Long,
        @PathVariable id: Long,
    ): ResponseEntity<Unit> = withLoggingContext(user) {
        flashcardService.publish(setId, id)
        return ResponseEntity.noContent().build()
    }

    @DeleteMapping("/{id:\\d+}")
    fun removeFlashcard(
        @AuthenticationPrincipal user: User,
        @PathVariable setId: Long,
        @PathVariable id: Long,
    ): ResponseEntity<Unit> = withLoggingContext(user) {
        flashcardService.remove(setId, id)
        return ResponseEntity.ok().build()
    }

    @PostMapping("/bulk")
    fun addFlashcardsBulk(
        @AuthenticationPrincipal user: User,
        @PathVariable setId: Long,
        @RequestBody request: FlashcardBulkCreationRequest,
    ): ResponseEntity<FlashcardBulkCreationResponse> = withLoggingContext(user) {
        val result = flashcardService.addBulk(setId, request.normalize())
        return ResponseEntity.ok(result)
    }

    @PatchMapping("/bulk")
    fun updateFlashcardsContentBulk(
        @AuthenticationPrincipal user: User,
        @PathVariable setId: Long,
        @RequestBody request: FlashcardContentBulkUpdateRequest,
    ): ResponseEntity<FlashcardContentBulkUpdateResponse> = withLoggingContext(user) {
        return ResponseEntity.ok(flashcardService.updateContentBulk(setId, request.normalize()))
    }

    @DeleteMapping("/bulk")
    fun removeFlashcardsBulk(
        @AuthenticationPrincipal user: User,
        @PathVariable setId: Long,
        @RequestParam(name = "ids", required = false) ids: List<String>?,
    ): ResponseEntity<Unit> = withLoggingContext(user) {
        val request = FlashcardBulkRemovalRequest(ids = ids?.map { FlashcardId(it) })
        flashcardService.removeBulk(setId, request.normalize())
        return ResponseEntity.ok().build()
    }

    @PostMapping("/launch")
    fun launchFlashcards(
        @AuthenticationPrincipal user: User,
        @PathVariable setId: Long,
        @RequestBody request: FlashcardLaunchRequest,
    ): ResponseEntity<FlashcardLaunchResponse> = withLoggingContext(user) {
        val result = flashcardService.launch(setId, request.normalize())
        return ResponseEntity.ok(result)
    }

    @PostMapping("/move-back")
    fun moveFlashcardsBack(
        @AuthenticationPrincipal user: User,
        @PathVariable setId: Long,
        @RequestBody request: FlashcardMoveBackRequest,
    ): ResponseEntity<FlashcardMoveBackResponse> = withLoggingContext(user) {
        return ResponseEntity.ok(flashcardService.moveBack(setId, request.normalize()))
    }
}
