package com.github.elimxim.flashcardsinspace

import com.github.elimxim.flashcardsinspace.repository.E2eChronodayRepository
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
) {
    @GetMapping("/verification-code")
    fun lastCode(@RequestParam email: String): String? =
        verificationIntentRepository.findFirstByEmailAndCodeIsNotNullOrderByIdDesc(email).code

    @PostMapping("/flashcard-sets/{setId}/days-passed")
    fun daysPassed(@PathVariable setId: Long, @RequestParam days: Int) =
        chronodayRepository.moveToPast(setId, days)
}
