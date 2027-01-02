package com.github.elimxim.flashcardsinspace

import com.github.elimxim.flashcardsinspace.flashcards.FlashcardStage
import com.github.elimxim.flashcardsinspace.repository.E2eChronodayRepository
import com.github.elimxim.flashcardsinspace.repository.E2eFlashcardRepository
import com.github.elimxim.flashcardsinspace.repository.E2eUserRepository
import com.github.elimxim.flashcardsinspace.repository.E2eVerificationIntentRepository
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/e2e")
class E2eController(
    private val verificationIntentRepository: E2eVerificationIntentRepository,
    private val chronodayRepository: E2eChronodayRepository,
    private val flashcardRepository: E2eFlashcardRepository,
    private val userRepository: E2eUserRepository,
) {
    @GetMapping("/verification-code")
    fun lastCode(@RequestParam email: String): String? =
        verificationIntentRepository.findFirstByEmailAndCodeIsNotNullOrderByIdDesc(email).code

    @PostMapping("/flashcard-sets/{setId}/days-passed")
    fun daysPassed(@PathVariable setId: Long, @RequestParam days: Int) {
        chronodayRepository.moveToPast(setId, days)
        flashcardRepository.moveToPast(setId, days)
    }

    @PostMapping("/flashcard-sets/{setId}/flashcards/stage")
    fun moveToStage(
        @PathVariable setId: Long,
        @RequestParam ids: List<Long>,
        @RequestParam stage: FlashcardStage,
    ) = flashcardRepository.moveToStage(setId, ids, stage)

    @PostMapping("/users/commander")
    fun makeCommander(@RequestParam email: String) =
        userRepository.changeRoles(email, "ASTRONAUT,COMMANDER")
}
