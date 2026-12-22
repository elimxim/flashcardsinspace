package com.github.elimxim.flashcardsinspace.web.dto

import com.github.elimxim.flashcardsinspace.entity.*
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

fun SignUpRequest.toValid() = ValidSignUpRequest(
    email = email!!,
    name = name!!,
    secret = secret!!,
    languageId = languageId!!.toLong(),
    timezone = timezone!!,
)

fun LoginRequest.toValid() = ValidLoginRequest(
    email = email!!,
    secret = secret!!,
    timezone = timezone!!,
)

fun UserTimezoneUpdateRequest.toValid() = ValidUserTimezoneUpdateRequest(
    timezone = timezone!!,
)

fun FlashcardCreationRequest.toValid() = ValidFlashcardCreationRequest(
    frontSide = frontSide,
    backSide = backSide,
    stage = FlashcardStage.valueOf(stage!!),
    creationDate = LocalDate.parse(creationDate!!, DateTimeFormatter.ISO_LOCAL_DATE),
)

fun FlashcardUpdateRequest.toValid() = ValidFlashcardUpdateRequest(
    frontSide = frontSide,
    backSide = backSide,
    stage = stage?.let { FlashcardStage.valueOf(it) },
    timesReviewed = timesReviewed?.toInt(),
    reviewHistory = reviewHistory?.let {
        ValidFlashcardUpdateRequest.ReviewHistory(
            history = it.history.map { info ->
                ValidFlashcardUpdateRequest.ReviewInfo(
                    stage = FlashcardStage.valueOf(info.stage!!),
                    reviewDate = LocalDate.parse(info.reviewDate!!, DateTimeFormatter.ISO_LOCAL_DATE),
                )
            }
        )
    },
    lastReviewDate = lastReviewDate?.let { LocalDate.parse(it, DateTimeFormatter.ISO_LOCAL_DATE) },
    sessionRequest = sessionRequest?.toValid()
)

fun FlashcardBulkCreationRequest.toValid() = ValidFlashcardBulkCreationRequest(
    requests = requests!!.map { it.toValid() },
)

fun FlashcardBulkUpdateRequest.toValid() = ValidFlashcardBulkUpdateRequest(
    requests = requests!!.map {
        ValidFlashcardBulkUpdateRequest.Item(id = it.id!!.toLong(), flashcard = it.flashcard!!.toValid())
    },
)

fun FlashcardBulkRemovalRequest.toValid() = ValidFlashcardBulkRemovalRequest(
    ids = ids!!.map { it.id!!.toLong() }.distinct(),
)

fun FlashcardLaunchRequest.toValid() = ValidFlashcardLaunchRequest(
    ids = ids!!.map { it.id!!.toLong() }.distinct(),
)

fun FlashcardPictureThumbnailsRequest.toValid() = ValidFlashcardPictureThumbnailsRequest(
    ids = ids!!.map { it.id!!.toLong() }.distinct(),
)

fun FlashcardSetCreationRequest.toValid() = ValidFlashcardSetCreationRequest(
    name = name!!,
    languageId = languageId!!.toLong(),
)

fun FlashcardSetUpdateRequest.toValid() = ValidFlashcardSetUpdateRequest(
    name = name,
    status = status?.let { FlashcardSetStatus.valueOf(it) },
    languageId = languageId?.toLong(),
    startedAt = startedAt?.let { ZonedDateTime.parse(it, DateTimeFormatter.ISO_ZONED_DATE_TIME) },
)

fun ChronoBulkUpdateRequest.toValid() = ValidChronoBulkUpdateRequest(
    ids = ids.map { it.id!!.toLong() },
    status = ChronodayStatus.valueOf(status!!),
)

fun UserUpdateRequest.toValid() = ValidUserUpdateRequest(
    name = name!!,
    languageId = languageId!!.toLong(),
)

fun ReviewSessionCreateRequest.toValid() = ValidReviewSessionCreateRequest(
    type = ReviewSessionType.valueOf(type!!),
    chronodayId = chronodayId!!.toLong(),
    metadata = metadata ?: emptyMap(),
)

fun ReviewSessionUpdateRequest.toValid() = ValidReviewSessionUpdateRequest(
    elapsedTime = elapsedTime!!.toLong(),
    flashcardIds = flashcardIds?.map { it.id!!.toLong() }?.toSet() ?: emptySet(),
    finished = finished?.toBoolean() ?: false,
    metadata = metadata ?: emptyMap(),
)

fun VerificationIntentRequest.toValid() = ValidVerificationIntentRequest(
    email = email!!,
    type = VerificationType.valueOf(type!!),
)

fun EmailChangeRequest.toValid() = ValidEmailChangeRequest(
    email = email!!,
)

fun VerificationCodeRequest.toValid() = ValidVerificationCodeRequest(
    code = code!!,
)

fun PasswordResetRequest.toValid() = ValidPasswordResetRequest(
    secret = secret!!,
)

fun UserTaskRequest.toValid() = ValidUserTaskRequest(
    type = UserTaskType.valueOf(type!!),
    name = name,
    schedule = schedule!!.toDto(),
    settings = when (val settings = settings!!) {
        is UserTaskRequest.FlashcardsLaunchSettings -> settings.toDto()
    },
)

fun UserTaskRequest.Schedule.toDto() = UserTaskScheduleDto(
    days = days!!.map { it.toDto() }
)

fun UserTaskRequest.Day.toDto() = UserTaskScheduleDayDto(
    day = DayOfWeek.valueOf(day!!),
    times = times!!.map { time -> LocalTime.parse(time, SCHEDULE_TIME_FORMAT) },
)

fun UserTaskRequest.FlashcardsLaunchSettings.toDto() = FlashcardsLaunchSettingsDto(
    count = count!!.toInt(),
    s1Limit = s1Limit?.toInt(),
    order = order!!.toDto(),
)

fun UserTaskRequest.FlashcardsLaunchOrder.toDto() = FlashcardsLaunchOrderDto(
    field = FlashcardsLaunchOrderField.valueOf(field!!),
    direction = direction?.let { SortDirection.valueOf(it) },
)

fun UserTaskStatusRequest.toValid() = ValidUserTaskStatusRequest(
    status = UserTaskStatus.valueOf(status!!),
)

fun UserTaskLatestRunRequest.toValid() = ValidUserTaskLatestRunRequest(
    type = UserTaskType.valueOf(type!!),
    status = UserTaskRunStatus.valueOf(status!!),
)
