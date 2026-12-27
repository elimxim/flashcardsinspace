package com.github.elimxim.flashcardsinspace.web.dto

import com.github.elimxim.flashcardsinspace.entity.*
import java.time.Duration

fun FlashcardAudio.toDto() = FlashcardAudioDto(
    id = id,
    side = side.name,
    mimeType = mimeType,
    audioSize = audioSize,
    flashcardId = flashcard.id,
    uploadedAt = uploadedAt,
)

fun FlashcardPicture.toDto() = FlashcardPictureDto(
    id = id,
    side = side.name,
    mimeType = mimeType,
    pictureSize = pictureSize,
    width = width,
    height = height,
    flashcardId = flashcard.id,
    uploadedAt = uploadedAt,
)

fun ReviewSession.toDto() = ReviewSessionDto(
    id = id,
    type = type.name,
    flashcardIds = flashcardIds?.toList() ?: emptyList(),
    elapsedTime = elapsedTime,
    startedAt = startedAt,
    finishedAt = finishedAt,
    lastUpdatedAt = lastUpdatedAt,
    metadata = metadata?.toDto(),
)

fun ReviewSessionMetadata.toDto(): ReviewSessionMetadataDto = when (this) {
    is QuizMetadata -> QuizMetadataDto(
        stages = stages,
        round = round,
        nextRoundFlashcardIds = nextRoundFlashcardIds,
        currRoundFlashcardIds = currRoundFlashcardIds,
        overallCorrectCount = overallCorrectCount,
        overallIncorrectCount = overallIncorrectCount,
        elapsedTotalTime = elapsedTotalTime,
    )

    is SelectedMetadata -> SelectedMetadataDto(
        selectedFlashcardIds = selectedFlashcardIds,
    )
}

fun DayStreak.toDto() = DayStreakDto(
    streak = streak,
    lastDate = lastDay.chronodate,
)

fun UserTask.toDto() = UserTaskDto(
    id = id,
    type = type.name,
    name = name,
    status = status.name,
    schedule = schedule.toDto(),
    createdAt = createdAt,
    lastUpdatedAt = lastUpdatedAt,
    settings = settingsDto(),
)

fun UserTaskState.toDto() = UserTaskStateDto(
    nextRunAt = nextRunAt,
    failedAttempts = failedAttempts,
)

private fun UserTask.settingsDto(): UserTaskSettingsDto = when (this) {
    is FlashcardsLaunchUserTask -> FlashcardsLaunchSettingsDto(
        count = settings.count,
        s1Limit = settings.s1Limit,
        order = FlashcardsLaunchOrderDto(
            field = settings.order.field,
            direction = settings.order.direction,
        ),
    )

    else -> error("Unknown user task type: $type")
}

fun UserTaskSchedule.toDto() = UserTaskScheduleDto(
    days = days.keys
        .sorted()
        .map { day -> UserTaskScheduleDayDto(day = day, times = timesOn(day)) },
)

fun UserTaskRun.toDto() = UserTaskRunDto(
    id = id,
    status = status.name,
    reason = reason?.name,
    attempt = attempt,
    scheduledAt = scheduledAt,
    startedAt = startedAt,
    finishedAt = finishedAt,
    durationMs = Duration.between(startedAt, finishedAt).toMillis(),
    result = result?.toDto(),
)

fun UserTaskRunResult.toDto(): UserTaskRunResultDto = when (this) {
    is FlashcardsLaunchRunResult -> FlashcardsLaunchRunResultDto(
        flashcardIds = flashcardIds,
        initialized = initialized,
    )
}
