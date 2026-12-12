package com.github.elimxim.flashcardsinspace.service

import com.github.elimxim.flashcardsinspace.entity.Chronoday
import com.github.elimxim.flashcardsinspace.entity.ChronodayStatus
import com.github.elimxim.flashcardsinspace.entity.FlashcardSet
import com.github.elimxim.flashcardsinspace.entity.repository.FlashcardSetRepository
import com.github.elimxim.flashcardsinspace.web.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.web.exception.HttpBadRequestException
import org.slf4j.LoggerFactory.getLogger
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.ZoneId
import java.time.ZonedDateTime

private val log = getLogger(FlashcardSetInitService::class.java)

@Service
class FlashcardSetInitService(
    private val flashcardSetRepository: FlashcardSetRepository,
) {

    /**
     * Starts the set's schedule: today in the user's timezone becomes its INITIAL day,
     * which has no stages, so the first Lightspeed review is tomorrow.
     */
    @Transactional
    fun init(flashcardSet: FlashcardSet) {
        log.info("Initializing flashcard set ${flashcardSet.id}")
        if (flashcardSet.chronodays.isNotEmpty()) {
            throw HttpBadRequestException(
                ApiErrorCode.SAS400,
                "Flashcard set ${flashcardSet.id} is already started"
            )
        }

        val now = ZonedDateTime.now()
        val today = now.withZoneSameInstant(ZoneId.of(flashcardSet.user.timezone)).toLocalDate()
        flashcardSet.startedAt = now
        flashcardSet.chronodays.add(
            Chronoday(
                chronodate = today,
                status = ChronodayStatus.INITIAL,
                flashcardSet = flashcardSet,
            )
        )
        flashcardSetRepository.save(flashcardSet)
    }
}
