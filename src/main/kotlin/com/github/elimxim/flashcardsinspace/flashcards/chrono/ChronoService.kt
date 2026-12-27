package com.github.elimxim.flashcardsinspace.flashcards.chrono

import com.github.elimxim.flashcardsinspace.flashcards.chrono.lightspeed.LightspeedService
import com.github.elimxim.flashcardsinspace.flashcards.chrono.streak.DayStreakRepository
import com.github.elimxim.flashcardsinspace.flashcards.chrono.streak.DayStreakService
import com.github.elimxim.flashcardsinspace.flashcards.set.FlashcardSet
import com.github.elimxim.flashcardsinspace.flashcards.set.FlashcardSetRepository
import com.github.elimxim.flashcardsinspace.flashcards.set.FlashcardSetService
import com.github.elimxim.flashcardsinspace.flashcards.set.isNotStarted
import com.github.elimxim.flashcardsinspace.flashcards.set.isSuspended
import com.github.elimxim.flashcardsinspace.flashcards.verifyNotSuspended
import com.github.elimxim.flashcardsinspace.flashcards.verifyUserCanUse
import com.github.elimxim.flashcardsinspace.shared.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.shared.exception.HttpBadRequestException
import com.github.elimxim.flashcardsinspace.shared.exception.HttpInternalServerErrorException
import com.github.elimxim.flashcardsinspace.shared.exception.HttpNotFoundException
import com.github.elimxim.flashcardsinspace.shared.util.executeNotNull
import com.github.elimxim.flashcardsinspace.shared.util.trimOneLine
import com.github.elimxim.flashcardsinspace.shared.validation.RequestValidator
import com.github.elimxim.flashcardsinspace.shared.withFlashcardSetLock
import com.github.elimxim.flashcardsinspace.user.User
import com.github.elimxim.flashcardsinspace.user.checkVerified
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.support.TransactionTemplate
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

private val log = LoggerFactory.getLogger(ChronoService::class.java)

enum class ChronoSyncDay { NEXT, PREV }

@Service
class ChronoService(
    private val flashcardSetService: FlashcardSetService,
    private val flashcardSetRepository: FlashcardSetRepository,
    private val lightspeedService: LightspeedService,
    private val requestValidator: RequestValidator,
    private val dayStreakService: DayStreakService,
    private val dayStreakRepository: DayStreakRepository,
    private val chronodayRepository: ChronodayRepository,
    transactionManager: PlatformTransactionManager,
) {
    private val transactionTemplate = TransactionTemplate(transactionManager)

    fun sync(user: User, setId: Long): ChronoSyncResponse = withFlashcardSetLock(setId) {
        transactionTemplate.executeNotNull { syncInTransaction(user, setId) }
    }

    private fun syncInTransaction(user: User, setId: Long): ChronoSyncResponse {
        log.info("Syncing chronodays for flashcard set $setId, timezone: ${user.timezone}")
        user.checkVerified()
        val flashcardSet = flashcardSetService.getEntity(setId)
        flashcardSet.verifyUserCanUse(user)

        val datetimeInUserZone = ZonedDateTime.now(ZoneId.of(user.timezone))
        val currDate = datetimeInUserZone.toLocalDate()

        val lastDate = flashcardSet.chronodays.lastChronoday()?.chronodate
            ?: throw HttpInternalServerErrorException(
                ApiErrorCode.LCF500,
                "Flashcard set $setId has no chronodays"
            )

        // the last day can be ahead of today: the user moved to the next day or west since it was added
        val updatedFlashcardSet = if (currDate.isAfter(lastDate)) {
            val status = when {
                flashcardSet.isNotStarted() -> ChronodayStatus.PRELAUNCH
                flashcardSet.isSuspended() -> ChronodayStatus.OFF
                else -> ChronodayStatus.NOT_STARTED
            }

            lastDate.plusDays(1).datesUntil(currDate.plusDays(1)).forEach {
                flashcardSet.chronodays.add(
                    Chronoday(
                        chronodate = it,
                        status = status,
                        flashcardSet = flashcardSet,
                    )
                )
            }

            flashcardSetRepository.save(flashcardSet)
        } else flashcardSet

        dayStreakService.calcDayStreak(updatedFlashcardSet, updatedFlashcardSet.chronodays)

        val dayStreak = updatedFlashcardSet.dayStreak?.toDto() ?: DayStreakDto(0, currDate)
        val (currDay, chronodays) = applySchedule(updatedFlashcardSet)
        return ChronoSyncResponse(
            currDay = currDay,
            chronodays = chronodays,
            dayStreak = dayStreak,
        )
    }

    fun syncDay(user: User, setId: Long, day: ChronoSyncDay) = withFlashcardSetLock(setId) {
        transactionTemplate.executeWithoutResult { syncDayInTransaction(user, setId, day) }
    }

    private fun syncDayInTransaction(user: User, setId: Long, day: ChronoSyncDay) {
        log.info("Syncing day $day for flashcard set $setId")
        user.checkVerified()
        val flashcardSet = flashcardSetService.getEntity(setId)
        flashcardSet.verifyUserCanUse(user)
        flashcardSet.verifyNotSuspended()

        if (flashcardSet.isNotStarted()) {
            throw HttpBadRequestException(ApiErrorCode.FSI400, "Flashcard set $setId is not started")
        }

        val lastChronoday = flashcardSet.chronodays.lastChronoday()
            ?: throw HttpBadRequestException(ApiErrorCode.CDN400, "Flashcard set $setId has no chronodays")

        if (flashcardSet.flashcards.isEmpty()) {
            throw HttpBadRequestException(ApiErrorCode.FNC400, "Flashcard set $setId has no flashcards")
        }

        when (day) {
            ChronoSyncDay.NEXT -> {
                val chronoday = Chronoday(
                    chronodate = lastChronoday.chronodate.plusDays(1),
                    status = ChronodayStatus.NOT_STARTED,
                    flashcardSet = flashcardSet,
                )

                flashcardSet.chronodays.add(chronoday)
            }

            ChronoSyncDay.PREV -> {
                val hasReviews = flashcardSet.flashcards.any {
                    it.lastReviewDate != null && !lastChronoday.chronodate.isAfter(it.lastReviewDate)
                }

                if (hasReviews) {
                    throw HttpBadRequestException(
                        ApiErrorCode.CDU400,
                        """
                        Can't remove last chronoday ${lastChronoday.id} from 
                        flashcard set $setId with flashcards get reviewed on this date
                        """.trimOneLine()
                    )
                } else if (lastChronoday.isOff() || lastChronoday.isInitial() || lastChronoday.isPrelaunch()) {
                    throw HttpBadRequestException(
                        ApiErrorCode.CDO400,
                        """
                        Can't remove last chronoday ${lastChronoday.id} from 
                        flashcard set $setId with status ${lastChronoday.status}
                        """.trimOneLine()
                    )
                }

                val dayStreak = flashcardSet.dayStreak
                if (dayStreak != null && dayStreak.lastDay.id == lastChronoday.id) {
                    val prevChronoday = flashcardSet.chronodays
                        .filter { it.id != lastChronoday.id }
                        .lastChronoday()

                    if (prevChronoday != null) {
                        dayStreak.streak -= 1
                        dayStreak.lastDay = prevChronoday
                    }

                    dayStreakRepository.save(dayStreak)
                }

                flashcardSet.chronodays.remove(lastChronoday)
            }
        }

        flashcardSetRepository.save(flashcardSet)
    }

    fun bulkUpdate(user: User, setId: Long, request: ChronoBulkUpdateRequest): ChronoUpdateResponse =
        withFlashcardSetLock(setId) {
            transactionTemplate.executeNotNull { bulkUpdateInTransaction(user, setId, request) }
        }

    private fun bulkUpdateInTransaction(
        user: User,
        setId: Long,
        request: ChronoBulkUpdateRequest,
    ): ChronoUpdateResponse {
        log.info("Bulk updating chronodays for flashcard set $setId")
        user.checkVerified()
        val flashcardSet = flashcardSetService.getEntity(setId)
        flashcardSet.verifyUserCanUse(user)
        flashcardSet.verifyNotSuspended()
        val validRequest = requestValidator.validate(request, ChronoBulkUpdateRequest::toValid)

        val chronodaysToUpdate = flashcardSet.chronodays
            .filter { it.id in validRequest.ids }
            .sortedChronologically()
            .toMutableList()

        val unschedulable = chronodaysToUpdate.filter { it.isInitial() || it.isPrelaunch() }.map { it.id }
        if (validRequest.status in UNSCHEDULED_STATUSES || unschedulable.isNotEmpty()) {
            throw HttpBadRequestException(
                ApiErrorCode.CDS400,
                """
                Can't set status ${validRequest.status} to chronodays ${validRequest.ids}
                of flashcard set $setId: days $unschedulable are before its schedule
                """.trimOneLine()
            )
        }

        val updatedFlashcardSet = if (chronodaysToUpdate.isNotEmpty()) {
            chronodaysToUpdate.forEach { it.status = validRequest.status }
            dayStreakService.calcDayStreak(flashcardSet, flashcardSet.chronodays)
            flashcardSetRepository.save(flashcardSet)
        } else flashcardSet

        val dayStreak = updatedFlashcardSet.dayStreak?.toDto() ?: DayStreakDto(0, LocalDate.now())
        val schedule = lightspeedService.createSchedule(flashcardSet, updatedFlashcardSet.chronodays, daysAhead = 0)
        val updatedDays = schedule.filter { it.id in validRequest.ids }

        return ChronoUpdateResponse(
            chronodays = updatedDays,
            dayStreak = dayStreak,
        )
    }

    @Transactional(readOnly = true)
    fun getEntity(setId: Long, id: Long): Chronoday {
        return chronodayRepository.findById(id).filter { it.flashcardSet.id == setId }.orElseThrow {
            HttpNotFoundException(ApiErrorCode.CHR404, "Chronoday $id of flashcard set $setId not found")
        }
    }

    private fun applySchedule(flashcardSet: FlashcardSet): Pair<ChronodayDto, List<ChronodayDto>> {
        val schedule = lightspeedService.createSchedule(flashcardSet, flashcardSet.chronodays)
        val lastChronoDate = flashcardSet.chronodays.lastChronoday()?.chronodate
        // the schedule is in chronological order: on a CREATED + INITIAL date, INITIAL is the last
        val currDay = schedule.lastOrNull { it.chronodate.isEqual(lastChronoDate) }
            ?: throw HttpInternalServerErrorException(
                ApiErrorCode.LCF500,
                """
                Can't find last chrono day $lastChronoDate
                in schedule for flashcard set ${flashcardSet.id}
                """.trimOneLine()
            )
        return currDay to schedule
    }
}
