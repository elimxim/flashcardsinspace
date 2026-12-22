package com.github.elimxim.flashcardsinspace.web

import com.github.elimxim.flashcardsinspace.entity.User
import com.github.elimxim.flashcardsinspace.security.normalize
import com.github.elimxim.flashcardsinspace.service.FlashcardService
import com.github.elimxim.flashcardsinspace.util.withLoggingContext
import com.github.elimxim.flashcardsinspace.web.dto.*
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
        @PageableDefault(size = 256) pageable: Pageable,
    ): ResponseEntity<PageDto<FlashcardDto>> = withLoggingContext(user) {
        return ResponseEntity.ok(flashcardService.getAll(user, setId, pageable).toDto())
    }

    @PostMapping
    fun addFlashcard(
        @AuthenticationPrincipal user: User,
        @PathVariable setId: Long,
        @RequestBody request: FlashcardCreationRequest,
    ): ResponseEntity<FlashcardCreationResponse> = withLoggingContext(user) {
        val dto = flashcardService.add(user, setId, request.normalize())
        return ResponseEntity.ok(dto)
    }

    @PutMapping("/{id:\\d+}")
    fun updateFlashcardContent(
        @AuthenticationPrincipal user: User,
        @PathVariable setId: Long,
        @PathVariable id: Long,
        @RequestBody request: FlashcardContentUpdateRequest,
    ): ResponseEntity<FlashcardDto> = withLoggingContext(user) {
        return ResponseEntity.ok(flashcardService.updateContent(user, setId, id, request.normalize()))
    }

    @PutMapping("/{id:\\d+}/review")
    fun updateFlashcardInSession(
        @AuthenticationPrincipal user: User,
        @PathVariable setId: Long,
        @PathVariable id: Long,
        @RequestParam(name = "sessionId") sessionId: Long,
        @RequestBody request: FlashcardSessionUpdateRequest,
    ): ResponseEntity<FlashcardSessionUpdateResponse> = withLoggingContext(user) {
        return ResponseEntity.ok(flashcardService.updateInSession(user, setId, id, sessionId, request.normalize()))
    }

    @DeleteMapping("/{id:\\d+}")
    fun removeFlashcard(
        @AuthenticationPrincipal user: User,
        @PathVariable setId: Long,
        @PathVariable id: Long,
    ): ResponseEntity<Unit> = withLoggingContext(user) {
        flashcardService.remove(user, setId, id)
        return ResponseEntity.ok().build()
    }

    @PostMapping("/bulk")
    fun addFlashcardsBulk(
        @AuthenticationPrincipal user: User,
        @PathVariable setId: Long,
        @RequestBody request: FlashcardBulkCreationRequest,
    ): ResponseEntity<FlashcardBulkCreationResponse> = withLoggingContext(user) {
        val result = flashcardService.addBulk(user, setId, request.normalize())
        return ResponseEntity.ok(result)
    }

    @PutMapping("/bulk")
    fun updateFlashcardsContentBulk(
        @AuthenticationPrincipal user: User,
        @PathVariable setId: Long,
        @RequestBody request: FlashcardContentBulkUpdateRequest,
    ): ResponseEntity<FlashcardContentBulkUpdateResponse> = withLoggingContext(user) {
        return ResponseEntity.ok(flashcardService.updateContentBulk(user, setId, request.normalize()))
    }

    @PutMapping("/bulk/review")
    fun updateFlashcardsInSessionBulk(
        @AuthenticationPrincipal user: User,
        @PathVariable setId: Long,
        @RequestParam(name = "sessionId") sessionId: Long,
        @RequestBody request: FlashcardSessionBulkUpdateRequest,
    ): ResponseEntity<FlashcardSessionBulkUpdateResponse> = withLoggingContext(user) {
        return ResponseEntity.ok(flashcardService.updateInSessionBulk(user, setId, sessionId, request.normalize()))
    }

    @DeleteMapping("/bulk")
    fun removeFlashcardsBulk(
        @AuthenticationPrincipal user: User,
        @PathVariable setId: Long,
        @RequestParam(name = "ids", required = false) ids: List<String>?,
    ): ResponseEntity<Unit> = withLoggingContext(user) {
        val request = FlashcardBulkRemovalRequest(ids = ids?.map { FlashcardId(it) })
        flashcardService.removeBulk(user, setId, request.normalize())
        return ResponseEntity.ok().build()
    }

    @PostMapping("/launch")
    fun launchFlashcards(
        @AuthenticationPrincipal user: User,
        @PathVariable setId: Long,
        @RequestBody request: FlashcardLaunchRequest,
    ): ResponseEntity<FlashcardLaunchResponse> = withLoggingContext(user) {
        val result = flashcardService.launch(user, setId, request.normalize())
        return ResponseEntity.ok(result)
    }

    @PostMapping("/move-back")
    fun moveFlashcardsBack(
        @AuthenticationPrincipal user: User,
        @PathVariable setId: Long,
        @RequestBody request: FlashcardMoveBackRequest,
    ): ResponseEntity<FlashcardMoveBackResponse> = withLoggingContext(user) {
        return ResponseEntity.ok(flashcardService.moveBack(user, setId, request.normalize()))
    }
}
