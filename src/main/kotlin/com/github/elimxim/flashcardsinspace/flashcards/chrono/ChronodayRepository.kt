package com.github.elimxim.flashcardsinspace.flashcards.chrono

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface ChronodayRepository : JpaRepository<Chronoday, Long>
