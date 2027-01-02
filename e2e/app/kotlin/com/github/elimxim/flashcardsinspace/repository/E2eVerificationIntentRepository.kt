package com.github.elimxim.flashcardsinspace.repository

import com.github.elimxim.flashcardsinspace.auth.verification.VerificationIntent
import org.springframework.data.repository.Repository

interface E2eVerificationIntentRepository : Repository<VerificationIntent, Long> {
    fun findFirstByEmailAndCodeIsNotNullOrderByIdDesc(email: String): VerificationIntent
}
