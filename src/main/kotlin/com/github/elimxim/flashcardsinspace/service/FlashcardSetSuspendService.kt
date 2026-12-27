package com.github.elimxim.flashcardsinspace.service

import com.github.elimxim.flashcardsinspace.entity.*
import com.github.elimxim.flashcardsinspace.entity.repository.FlashcardSetRepository
import com.github.elimxim.flashcardsinspace.shared.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.shared.exception.HttpBadRequestException
import com.github.elimxim.flashcardsinspace.shared.exception.HttpInternalServerErrorException
import com.github.elimxim.flashcardsinspace.shared.util.trimOneLine
import com.github.elimxim.flashcardsinspace.shared.validation.RequestValidator
import com.github.elimxim.flashcardsinspace.user.checkVerified
import com.github.elimxim.flashcardsinspace.user.User
import com.github.elimxim.flashcardsinspace.util.verifyNotArchived
import com.github.elimxim.flashcardsinspace.util.verifyUserHasAccess
import com.github.elimxim.flashcardsinspace.web.dto.FlashcardSetSuspendResponse
import com.github.elimxim.flashcardsinspace.web.dto.FlashcardSetUpdateRequest
import com.github.elimxim.flashcardsinspace.web.dto.toDto
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import com.github.elimxim.flashcardsinspace.web.dto.toValid

private val log = LoggerFactory.getLogger(FlashcardSetSuspendService::class.java)

@Service
class FlashcardSetSuspendService(
    private val flashcardSetService: FlashcardSetService,
    private val flashcardSetRepository: FlashcardSetRepository,
    private val requestValidator: RequestValidator,
    private val lightspeedService: LightspeedService,
) {
    @Transactional
    fun suspend(user: User, id: Long, request: FlashcardSetUpdateRequest): FlashcardSetSuspendResponse {
        log.info("Suspending flashcard set $id")
        user.checkVerified()
        val flashcardSet = flashcardSetService.getEntity(id)
        flashcardSet.verifyUserHasAccess(user)
        flashcardSet.verifyNotArchived()
        val validRequest = requestValidator.validate(request, FlashcardSetUpdateRequest::toValid)

        if (flashcardSet.isSuspended()) {
            throw HttpBadRequestException(ApiErrorCode.FAS400, "Flashcard set $id is already suspended")
        }

        if (flashcardSet.isNotStarted()) {
            throw HttpBadRequestException(ApiErrorCode.FSI400, "Flashcard set $id is not started")
        }

        val lastChronoday = flashcardSet.chronodays.lastChronoday()
            ?: throw HttpBadRequestException(ApiErrorCode.FNC400, "Flashcard set $id has no chronodays")

        flashcardSetService.mergeFlashcardSet(flashcardSet, validRequest)
        flashcardSet.status = FlashcardSetStatus.SUSPENDED

        if (lastChronoday.status == ChronodayStatus.NOT_STARTED) {
            lastChronoday.status = ChronodayStatus.OFF
        }

        val updatedFlashcardSet = flashcardSetRepository.save(flashcardSet)
        val schedule = lightspeedService.createSchedule(updatedFlashcardSet,updatedFlashcardSet.chronodays)

        // the schedule is in chronological order: on a CREATED + INITIAL date, INITIAL is the last
        val currDay = schedule.lastOrNull { it.chronodate.isEqual(lastChronoday.chronodate) }
            ?: throw HttpInternalServerErrorException(
                ApiErrorCode.LCF500,
                """
                Can't find last chrono day ${lastChronoday.chronodate}
                in schedule for flashcard set ${flashcardSet.id}
                """.trimOneLine()
            )

        return FlashcardSetSuspendResponse(
            flashcardSet = updatedFlashcardSet.toDto(),
            chronodays = schedule,
            currDay = currDay
        )
    }
}
