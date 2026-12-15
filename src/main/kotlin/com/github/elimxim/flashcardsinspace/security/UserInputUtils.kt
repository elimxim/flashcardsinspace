package com.github.elimxim.flashcardsinspace.security

import com.github.elimxim.flashcardsinspace.web.dto.*
import org.apache.commons.text.StringEscapeUtils

fun String.escapeHtml(): String = StringEscapeUtils.escapeHtml4(this)
fun String.escapeJava(): String = StringEscapeUtils.escapeJava(this)
fun String.normalize(): String = this.trim()
fun Secret.normalize(): Secret = Secret(this.unmasked().normalize())
fun Password.normalize(): Password = Password(this.unmasked().normalize())

fun SignUpRequest.normalize() = SignUpRequest(
    email = email?.normalize()?.lowercase(),
    name = name?.normalize(),
    secret = secret?.normalize(),
    languageId = languageId?.normalize(),
    timezone = timezone?.normalize(),
)

fun LoginRequest.normalize() = LoginRequest(
    email = email?.normalize()?.lowercase(),
    secret = secret?.normalize(),
    timezone = timezone?.normalize(),
)

fun FlashcardCreationRequest.normalize() = FlashcardCreationRequest(
    frontSide = frontSide?.normalize(),
    backSide = backSide?.normalize(),
    stage = stage?.normalize(),
    creationDate = creationDate?.normalize(),
)

fun FlashcardBulkCreationRequest.normalize() = FlashcardBulkCreationRequest(
    requests = requests?.map { it.normalize() },
)

fun FlashcardUpdateRequest.normalize() = FlashcardUpdateRequest(
    frontSide = frontSide?.normalize(),
    backSide = backSide?.normalize(),
    stage = stage?.normalize(),
    timesReviewed = timesReviewed?.normalize(),
    reviewHistory = FlashcardUpdateRequest.ReviewHistory(
        history = reviewHistory?.history.orEmpty().map {
            FlashcardUpdateRequest.ReviewInfo(
                stage = it.stage?.normalize(),
                reviewDate = it.reviewDate?.normalize(),
            )
        }
    ),
    lastReviewDate = lastReviewDate?.normalize(),
    sessionRequest = sessionRequest?.normalize(),
)

fun FlashcardBulkUpdateRequest.normalize() = FlashcardBulkUpdateRequest(
    requests = requests?.map {
        FlashcardBulkUpdateRequest.Item(id = it.id?.normalize(), flashcard = it.flashcard?.normalize())
    },
    sessionRequest = sessionRequest?.normalize(),
)

fun FlashcardBulkRemovalRequest.normalize() = FlashcardBulkRemovalRequest(
    ids = ids?.map { FlashcardBulkRemovalRequest.FlashcardId(it.id?.normalize()) },
)

fun FlashcardLaunchRequest.normalize() = FlashcardLaunchRequest(
    ids = ids?.map { FlashcardLaunchRequest.FlashcardId(it.id?.normalize()) },
)

fun FlashcardPictureThumbnailsRequest.normalize() = FlashcardPictureThumbnailsRequest(
    ids = ids?.map { FlashcardPictureThumbnailsRequest.FlashcardId(it.id?.normalize()) },
)

fun FlashcardSetCreationRequest.normalize() = FlashcardSetCreationRequest(
    name = name?.normalize(),
    languageId = languageId?.normalize(),
)

fun FlashcardSetUpdateRequest.normalize() = FlashcardSetUpdateRequest(
    name = name?.normalize(),
    status = status?.normalize(),
    languageId = languageId?.normalize(),
    startedAt = startedAt?.normalize(),
)

fun ChronoBulkUpdateRequest.normalize() = ChronoBulkUpdateRequest(
    ids = ids.map { ChronoBulkUpdateRequest.ChronodayId(it.id?.normalize()) },
    status = status?.normalize(),
)

fun UserTimezoneUpdateRequest.normalize() = UserTimezoneUpdateRequest(
    timezone = timezone?.normalize(),
)

fun UserUpdateRequest.normalize() = UserUpdateRequest(
    name = name?.normalize(),
    languageId = languageId?.normalize(),
)

fun ReviewSessionCreateRequest.normalize() = ReviewSessionCreateRequest(
    type = type?.normalize(),
    chronodayId = chronodayId?.normalize(),
    metadata = metadata?.map { (k, v) -> k.normalize() to normalizeReviewSessionMetadataValue(v) }?.toMap(),
)

fun ReviewSessionUpdateRequest.normalize() = ReviewSessionUpdateRequest(
    elapsedTime = elapsedTime?.normalize(),
    flashcardIds = flashcardIds?.map { ReviewSessionUpdateRequest.FlashcardId(it.id?.normalize()) },
    finished = finished?.normalize(),
    metadata = metadata?.map { (k, v) -> k.normalize() to normalizeReviewSessionMetadataValue(v) }?.toMap(),
)

private fun normalizeReviewSessionMetadataValue(value: Any): Any {
    return when (value) {
        is String -> value.normalize()
        is List<*> -> value.map { v -> v?.let { normalizeReviewSessionMetadataValue(it) } }
        is Map<*, *> -> value.map { (k, v) ->
            (if (k is String) k.normalize() else k) to (if (v != null) normalizeReviewSessionMetadataValue(v) else v)
        }.toMap()

        else -> value
    }
}

fun VerificationIntentRequest.normalize() = VerificationIntentRequest(
    email = email?.normalize(),
    type = type?.normalize(),
)

fun EmailChangeRequest.normalize() = EmailChangeRequest(
    email = email?.normalize()?.lowercase(),
)

fun VerificationCodeRequest.normalize() = VerificationCodeRequest(
    code = code?.normalize(),
)

fun PasswordResetRequest.normalize() = PasswordResetRequest(
    secret = secret?.normalize(),
)


fun UserTaskRequest.normalize() = UserTaskRequest(
    type = type?.normalize(),
    name = name?.normalize(),
    schedule = schedule?.let { schedule ->
        UserTaskRequest.Schedule(
            days = schedule.days?.map {
                UserTaskRequest.Day(
                    day = it.day?.normalize(),
                    times = it.times?.map { time -> time.normalize() },
                )
            },
        )
    },
    settings = when (val settings = settings) {
        is UserTaskRequest.FlashcardsLaunchSettings -> UserTaskRequest.FlashcardsLaunchSettings(
            count = settings.count?.normalize(),
            s1Limit = settings.s1Limit?.normalize(),
            order = settings.order?.let {
                UserTaskRequest.FlashcardsLaunchOrder(
                    field = it.field?.normalize(),
                    direction = it.direction?.normalize(),
                )
            },
        )

        null -> null
    },
    maxAttempts = maxAttempts?.normalize(),
)

fun UserTaskStatusRequest.normalize() = UserTaskStatusRequest(
    status = status?.normalize(),
)
