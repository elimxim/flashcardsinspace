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

fun FlashcardContentUpdateRequest.normalize() = FlashcardContentUpdateRequest(
    frontSide = frontSide?.normalize(),
    backSide = backSide?.normalize(),
)

fun FlashcardReviewUpdateRequest.normalize() = FlashcardReviewUpdateRequest(
    reviewDate = reviewDate?.normalize(),
    fromStage = fromStage?.normalize(),
    toStage = toStage?.normalize(),
)

fun FlashcardSessionUpdateRequest.normalize() = FlashcardSessionUpdateRequest(
    reviewRequest = reviewRequest?.normalize(),
    sessionRequest = sessionRequest?.normalize(),
)

fun FlashcardContentBulkUpdateRequest.normalize() = FlashcardContentBulkUpdateRequest(
    items = items?.map {
        FlashcardContentBulkUpdateRequest.Item(
            id = it.id?.normalize(),
            contentRequest = it.contentRequest?.normalize(),
        )
    },
)

fun FlashcardSessionBulkUpdateRequest.normalize() = FlashcardSessionBulkUpdateRequest(
    items = items?.map {
        FlashcardSessionBulkUpdateRequest.Item(
            id = it.id?.normalize(),
            reviewRequest = it.reviewRequest?.normalize(),
        )
    },
    sessionRequest = sessionRequest?.normalize(),
)

fun FlashcardMoveBackRequest.normalize() = FlashcardMoveBackRequest(
    ids = ids?.map { FlashcardId(it.id?.normalize()) },
    reviewDate = reviewDate?.normalize(),
)

fun FlashcardBulkRemovalRequest.normalize() = FlashcardBulkRemovalRequest(
    ids = ids?.map { FlashcardId(it.id?.normalize()) },
)

fun FlashcardLaunchRequest.normalize() = FlashcardLaunchRequest(
    ids = ids?.map { FlashcardId(it.id?.normalize()) },
)

fun FlashcardPictureThumbnailsRequest.normalize() = FlashcardPictureThumbnailsRequest(
    ids = ids?.map { FlashcardId(it.id?.normalize()) },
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
    ids = ids.map { ChronodayId(it.id?.normalize()) },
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
    metadata = metadata?.normalize(),
)

fun ReviewSessionUpdateRequest.normalize() = ReviewSessionUpdateRequest(
    elapsedTime = elapsedTime?.normalize(),
    flashcardIds = flashcardIds?.map { FlashcardId(it.id?.normalize()) },
    finished = finished?.normalize(),
    metadata = metadata?.normalize(),
)

fun ReviewSessionMetadataRequest.normalize(): ReviewSessionMetadataRequest = when (this) {
    is QuizMetadataRequest -> QuizMetadataRequest(
        stages = stages?.map { it.normalize() },
        currRoundFlashcardIds = currRoundFlashcardIds?.map { it.normalize() },
        nextRoundFlashcardIds = nextRoundFlashcardIds?.map { it.normalize() },
        overallCorrectCount = overallCorrectCount?.normalize(),
        overallIncorrectCount = overallIncorrectCount?.normalize(),
        elapsedTotalTime = elapsedTotalTime?.normalize(),
    )

    is SelectedMetadataRequest -> SelectedMetadataRequest(
        selectedFlashcardIds = selectedFlashcardIds?.map { it.normalize() },
    )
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
)

fun UserTaskStatusRequest.normalize() = UserTaskStatusRequest(
    status = status?.normalize(),
)
