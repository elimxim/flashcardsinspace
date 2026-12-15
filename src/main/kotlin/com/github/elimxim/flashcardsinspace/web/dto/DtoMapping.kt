package com.github.elimxim.flashcardsinspace.web.dto

import com.github.elimxim.flashcardsinspace.entity.*
import com.github.elimxim.flashcardsinspace.util.getMetadataFieldName
import org.springframework.data.domain.Page
import java.time.Duration

fun User.toDto() = UserDto(
    id = id,
    name = name,
    email = email,
    emailVerified = emailVerified,
    roles = roles.split(",").toList(),
    registeredAt = registeredAt,
    timezone = timezone,
    languageId = language.id,
)

fun Language.toDto() = LanguageDto(
    id = id,
    name = name,
    code = code,
)

fun FlashcardSet.toDto() = FlashcardSetDto(
    id = id,
    name = name,
    status = status.name,
    languageId = language.id,
    createdAt = createdAt,
    startedAt = startedAt,
    lastUpdatedAt = lastUpdatedAt,
)

fun Flashcard.toDto() = FlashcardDto(
    id = id,
    frontSide = frontSide,
    backSide = backSide,
    stage = stage.name,
    timesReviewed = timesReviewed,
    reviewHistory = reviewHistory.toDto(),
    creationDate = creationDate,
    lastReviewDate = lastReviewDate,
    lastUpdatedAt = lastUpdatedAt,
)

fun <T : Any> Page<T>.toDto() = PageDto(
    content = content,
    totalPages = totalPages,
    last = isLast,
)

fun ReviewHistory.toDto() = ReviewHistoryDto(
    history = history.map { it.toDto() }
)

fun ReviewInfo.toDto() = ReviewInfoDto(
    stage = stage.name,
    reviewDate = reviewDate,
)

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

fun ReviewSessionMetadata.toDto(): Map<String, Any>? = when (this) {
    is QuizMetadata -> {
        buildMap {
            getMetadataFieldName(QuizMetadata::stages)?.let { put(it, stages) }
            getMetadataFieldName(QuizMetadata::round)?.let { put(it, round) }
            getMetadataFieldName(QuizMetadata::nextRoundFlashcardIds)?.let { put(it, nextRoundFlashcardIds) }
            getMetadataFieldName(QuizMetadata::currRoundFlashcardIds)?.let { put(it, currRoundFlashcardIds) }
            getMetadataFieldName(QuizMetadata::overallCorrectCount)?.let { put(it, overallCorrectCount) }
            getMetadataFieldName(QuizMetadata::overallIncorrectCount)?.let { put(it, overallIncorrectCount) }
            getMetadataFieldName(QuizMetadata::elapsedTotalTime)?.let { put(it, elapsedTotalTime) }
        }
    }

    is SelectedMetadata -> {
        buildMap {
            getMetadataFieldName(SelectedMetadata::selectedFlashcardIds)?.let { put(it, selectedFlashcardIds) }
        }
    }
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
    maxAttempts = maxAttempts,
    maxPerDay = maxPerDay,
    createdAt = createdAt,
    lastUpdatedAt = lastUpdatedAt,
    settings = settingsDto(),
)

fun UserTaskState.toDto() = UserTaskStateDto(
    nextRunAt = nextRunAt,
    failedAttempts = failedAttempts,
    lastSucceededAt = lastSucceededAt,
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
        s1Count = s1Count,
        initialized = initialized,
    )
}
