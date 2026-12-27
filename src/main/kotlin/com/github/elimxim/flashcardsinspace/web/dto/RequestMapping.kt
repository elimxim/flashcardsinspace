package com.github.elimxim.flashcardsinspace.web.dto

import com.github.elimxim.flashcardsinspace.entity.*
import com.github.elimxim.flashcardsinspace.flashcards.toValid
import java.time.DayOfWeek
import java.time.LocalTime

fun FlashcardSessionUpdateRequest.toValid() = ValidFlashcardSessionUpdateRequest(
    reviewRequest = reviewRequest!!.toValid(),
    sessionRequest = sessionRequest!!.toValid(),
)

fun FlashcardSessionBulkUpdateRequest.toValid() = ValidFlashcardSessionBulkUpdateRequest(
    items = items!!.map {
        ValidFlashcardSessionBulkUpdateRequest.Item(
            id = it.id!!.toLong(),
            reviewRequest = it.reviewRequest!!.toValid(),
        )
    },
    sessionRequest = sessionRequest!!.toValid(),
)

fun FlashcardPictureThumbnailsRequest.toValid() = ValidFlashcardPictureThumbnailsRequest(
    ids = ids!!.map { it.id!!.toLong() }.distinct(),
)

fun ChronoBulkUpdateRequest.toValid() = ValidChronoBulkUpdateRequest(
    ids = ids.map { it.id!!.toLong() },
    status = ChronodayStatus.valueOf(status!!),
)

fun ReviewSessionCreateRequest.toValid() = ValidReviewSessionCreateRequest(
    type = ReviewSessionType.valueOf(type!!),
    chronodayId = chronodayId!!.toLong(),
    metadata = metadata?.toValid(),
)

fun ReviewSessionUpdateRequest.toValid() = ValidReviewSessionUpdateRequest(
    elapsedTime = elapsedTime!!.toLong(),
    flashcardIds = flashcardIds?.map { it.id!!.toLong() }?.toSet() ?: emptySet(),
    finished = finished?.toBoolean() ?: false,
    metadata = metadata?.toValid(),
)

fun ReviewSessionMetadataRequest.toValid(): ValidReviewSessionMetadata = when (this) {
    is QuizMetadataRequest -> ValidQuizMetadata(
        stages = stages.orEmpty().toSet(),
        currRoundFlashcardIds = currRoundFlashcardIds.toIds(),
        nextRoundFlashcardIds = nextRoundFlashcardIds.toIds(),
        overallCorrectCount = overallCorrectCount?.toInt(),
        overallIncorrectCount = overallIncorrectCount?.toInt(),
        elapsedTotalTime = elapsedTotalTime?.toLong(),
    )

    is SelectedMetadataRequest -> ValidSelectedMetadata(
        selectedFlashcardIds = selectedFlashcardIds.toIds(),
    )
}

private fun List<String>?.toIds(): Set<Long> = orEmpty().map { it.toLong() }.toSet()

fun UserTaskRequest.toValid() = ValidUserTaskRequest(
    type = UserTaskType.valueOf(type!!),
    name = name,
    status = status?.let { UserTaskStatus.valueOf(it) },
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

fun UserTaskLatestRunRequest.toValid() = ValidUserTaskLatestRunRequest(
    type = UserTaskType.valueOf(type!!),
    status = UserTaskRunStatus.valueOf(status!!),
)
