package com.github.elimxim.flashcardsinspace.service

import com.github.elimxim.flashcardsinspace.entity.Chronoday
import com.github.elimxim.flashcardsinspace.entity.ChronodayStatus
import com.github.elimxim.flashcardsinspace.entity.FlashcardSet
import com.github.elimxim.flashcardsinspace.entity.isCreated
import com.github.elimxim.flashcardsinspace.entity.isInitial
import com.github.elimxim.flashcardsinspace.entity.isStarted
import com.github.elimxim.flashcardsinspace.entity.lastChronoday
import com.github.elimxim.flashcardsinspace.entity.repository.FlashcardSetRepository
import com.github.elimxim.flashcardsinspace.shared.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.shared.exception.HttpBadRequestException
import org.slf4j.LoggerFactory.getLogger
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

private val log = getLogger(FlashcardSetInitService::class.java)

@Service
class FlashcardSetInitService(
    private val flashcardSetRepository: FlashcardSetRepository,
) {

    /**
     * Starts the set's schedule: today in the user's timezone becomes its INITIAL day,
     * which has no stages, so the first Lightspeed review is tomorrow. The days since
     * the set was created stay before it as CREATED and PRELAUNCH days.
     */
    @Transactional
    fun init(flashcardSet: FlashcardSet) {
        log.info("Initializing flashcard set ${flashcardSet.id}")
        // startedAt and the INITIAL day go together; check both so a set never gets two INITIAL days
        if (flashcardSet.isStarted() || flashcardSet.chronodays.any { it.isInitial() }) {
            throw HttpBadRequestException(
                ApiErrorCode.SAS400,
                "Flashcard set ${flashcardSet.id} is already started"
            )
        }

        val lastChronoday = flashcardSet.chronodays.lastChronoday()
            ?: throw HttpBadRequestException(
                ApiErrorCode.CDN400,
                "Flashcard set ${flashcardSet.id} has no chronodays"
            )

        val now = ZonedDateTime.now()
        val today = now.withZoneSameInstant(ZoneId.of(flashcardSet.user.timezone)).toLocalDate()
        flashcardSet.startedAt = now

        // Chronodates are in the user's timezone: if they have moved west since the last day
        // was added, that day is ahead of today, and INITIAL must not come before it.
        val initialDate = maxOf(today, lastChronoday.chronodate)
        when {
            // no chrono sync since the last day: the days in between are still before the launch
            lastChronoday.chronodate.isBefore(initialDate) -> {
                lastChronoday.chronodate.plusDays(1).datesUntil(initialDate).forEach {
                    addDay(flashcardSet, it, ChronodayStatus.PRELAUNCH)
                }
                addDay(flashcardSet, initialDate, ChronodayStatus.INITIAL)
            }

            // started on the day it was created: the CREATED day stays, INITIAL shares its date
            lastChronoday.isCreated() -> {
                addDay(flashcardSet, initialDate, ChronodayStatus.INITIAL)
            }

            else -> {
                lastChronoday.status = ChronodayStatus.INITIAL
            }
        }
        flashcardSetRepository.save(flashcardSet)
    }

    private fun addDay(flashcardSet: FlashcardSet, date: LocalDate, status: ChronodayStatus) =
        flashcardSet.chronodays.add(
            Chronoday(
                chronodate = date,
                status = status,
                flashcardSet = flashcardSet,
            )
        )
}
