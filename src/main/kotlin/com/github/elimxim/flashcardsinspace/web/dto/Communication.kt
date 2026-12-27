package com.github.elimxim.flashcardsinspace.web.dto

import com.fasterxml.jackson.annotation.JsonSubTypes
import com.fasterxml.jackson.annotation.JsonTypeInfo
import com.github.elimxim.flashcardsinspace.entity.*
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardDto
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardId
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardReviewUpdateRequest
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardSetDto
import com.github.elimxim.flashcardsinspace.flashcards.ValidFlashcardReviewUpdateRequest
import com.github.elimxim.flashcardsinspace.shared.validation.*
import jakarta.validation.Valid
import jakarta.validation.constraints.*
import java.time.DayOfWeek

class ChronodayId(
    @field:NotNull
    @field:Pattern(regexp = "^\\d+$")
    var id: String? = null,
)

class FlashcardSessionUpdateRequest(
    @field:NotNull
    @field:Valid
    var reviewRequest: FlashcardReviewUpdateRequest? = null,
    @field:NotNull
    @field:Valid
    var sessionRequest: ReviewSessionUpdateRequest? = null,
)

data class ValidFlashcardSessionUpdateRequest(
    val reviewRequest: ValidFlashcardReviewUpdateRequest,
    val sessionRequest: ValidReviewSessionUpdateRequest,
)

class FlashcardSessionBulkUpdateRequest(
    @field:NotNull
    @field:Size(min = 1)
    var items: List<@Valid Item>? = null,
    @field:NotNull
    @field:Valid
    var sessionRequest: ReviewSessionUpdateRequest? = null,
) {
    class Item(
        @field:NotNull
        @field:Pattern(regexp = "^\\d+$")
        var id: String? = null,
        @field:NotNull
        @field:Valid
        var reviewRequest: FlashcardReviewUpdateRequest? = null,
    )
}

data class ValidFlashcardSessionBulkUpdateRequest(
    val items: List<Item>,
    val sessionRequest: ValidReviewSessionUpdateRequest,
) {
    data class Item(val id: Long, val reviewRequest: ValidFlashcardReviewUpdateRequest)
}

data class FlashcardSessionBulkUpdateResponse(
    val flashcards: List<FlashcardDto>,
    val session: ReviewSessionDto,
)

class FlashcardPictureThumbnailsRequest(
    @field:NotNull
    @field:Size(min = 1, max = MAX_THUMBNAILS_PER_REQUEST)
    var ids: List<@Valid FlashcardId>? = null,
)

const val MAX_THUMBNAILS_PER_REQUEST = 100

data class ValidFlashcardPictureThumbnailsRequest(
    val ids: List<Long>,
)

data class ChronoSyncResponse(
    val currDay: ChronodayDto,
    val chronodays: List<ChronodayDto>,
    val dayStreak: DayStreakDto,
)

class ChronoBulkUpdateRequest(
    @field:NotNull
    @field:Size(min = 1)
    var ids: List<@Valid ChronodayId> = emptyList(),
    @field:NotNull
    @field:ValidEnum(ChronodayStatus::class)
    var status: String? = null,
)

data class ValidChronoBulkUpdateRequest(
    val ids: List<Long>,
    val status: ChronodayStatus,
)

data class ChronoUpdateResponse(
    val chronodays: List<ChronodayDto>,
    val dayStreak: DayStreakDto,
)

data class FlashcardSetSuspendResponse(
    val flashcardSet: FlashcardSetDto,
    val currDay: ChronodayDto,
    val chronodays: List<ChronodayDto>,
)

data class ReviewSessionCreateRequest(
    @field:NotNull
    @field:NotBlank
    @field:ValidEnum(ReviewSessionType::class)
    var type: String? = null,
    @field:NotNull
    @field:NotBlank
    @field:Pattern(regexp = "^\\d+$")
    var chronodayId: String? = null,
    @field:Valid
    var metadata: ReviewSessionMetadataRequest? = null,
)

data class ValidReviewSessionCreateRequest(
    val type: ReviewSessionType,
    val chronodayId: Long,
    val metadata: ValidReviewSessionMetadata?,
)

data class ReviewSessionUpdateRequest(
    @field:NotNull
    @field:NotBlank
    @field:Pattern(regexp = "^\\d+$")
    var elapsedTime: String? = null,
    var flashcardIds: List<@Valid FlashcardId>? = null,
    @field:Pattern(regexp = "^(true|false)$")
    var finished: String? = null,
    @field:Valid
    var metadata: ReviewSessionMetadataRequest? = null,
)

data class ValidReviewSessionUpdateRequest(
    val elapsedTime: Long,
    val flashcardIds: Set<Long>,
    val finished: Boolean,
    val metadata: ValidReviewSessionMetadata?,
)

@JsonTypeInfo(
    use = JsonTypeInfo.Id.NAME,
    include = JsonTypeInfo.As.PROPERTY,
    property = "type",
)
@JsonSubTypes(
    JsonSubTypes.Type(value = QuizMetadataRequest::class, name = "QUIZ"),
    JsonSubTypes.Type(value = SelectedMetadataRequest::class, name = "SELECTED"),
)
sealed interface ReviewSessionMetadataRequest

class QuizMetadataRequest(
    var stages: List<String>? = null,
    var currRoundFlashcardIds: List<@Pattern(regexp = "^\\d+$") String>? = null,
    var nextRoundFlashcardIds: List<@Pattern(regexp = "^\\d+$") String>? = null,
    @field:Pattern(regexp = "^\\d{1,9}$")
    var overallCorrectCount: String? = null,
    @field:Pattern(regexp = "^\\d{1,9}$")
    var overallIncorrectCount: String? = null,
    @field:Pattern(regexp = "^\\d+$")
    var elapsedTotalTime: String? = null,
) : ReviewSessionMetadataRequest

class SelectedMetadataRequest(
    var selectedFlashcardIds: List<@Pattern(regexp = "^\\d+$") String>? = null,
) : ReviewSessionMetadataRequest

sealed interface ValidReviewSessionMetadata

data class ValidQuizMetadata(
    val stages: Set<String> = emptySet(),
    val currRoundFlashcardIds: Set<Long> = emptySet(),
    val nextRoundFlashcardIds: Set<Long> = emptySet(),
    val overallCorrectCount: Int? = null,
    val overallIncorrectCount: Int? = null,
    val elapsedTotalTime: Long? = null,
) : ValidReviewSessionMetadata

data class ValidSelectedMetadata(
    val selectedFlashcardIds: Set<Long> = emptySet(),
) : ValidReviewSessionMetadata

object ArchivedTask : EnumExclusion(UserTaskStatus.ARCHIVED)

class UserTaskRequest(
    @field:NotNull
    @field:ValidEnum(UserTaskType::class)
    var type: String? = null,
    @field:Size(max = 64)
    @field:Pattern(regexp = "^(?=.*[A-Za-z0-9_-])[A-Za-z0-9 _-]+$")
    var name: String? = null,
    @field:ValidEnum(UserTaskStatus::class, exclude = [ArchivedTask::class])
    var status: String? = null,
    @field:NotNull
    @field:Valid
    var schedule: Schedule? = null,
    @JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        include = JsonTypeInfo.As.EXTERNAL_PROPERTY,
        property = "type",
        visible = true,
        defaultImpl = Void::class,
    )
    @field:NotNull
    @field:Valid
    var settings: Settings? = null,
) {
    class Schedule(
        @field:NotNull
        @field:Size(min = 1, max = 7)
        var days: List<@Valid Day>? = null,
    )

    class Day(
        @field:NotNull
        @field:ValidEnum(DayOfWeek::class)
        var day: String? = null,
        @field:NotNull
        @field:Size(min = 1, max = 24)
        var times: List<@ValidScheduleTime String>? = null,
    )

    @JsonSubTypes(JsonSubTypes.Type(value = FlashcardsLaunchSettings::class, name = "FLASHCARDS_LAUNCH"))
    sealed interface Settings

    class FlashcardsLaunchSettings(
        @field:NotNull
        @field:Pattern(regexp = "^[1-9]\\d{0,2}$")
        var count: String? = null,
        @field:Pattern(regexp = "^\\d{1,4}$")
        var s1Limit: String? = null,
        @field:NotNull
        @field:Valid
        var order: FlashcardsLaunchOrder? = null,
    ) : Settings

    class FlashcardsLaunchOrder(
        @field:NotNull
        @field:ValidEnum(FlashcardsLaunchOrderField::class)
        var field: String? = null,
        @field:ValidEnum(SortDirection::class)
        var direction: String? = null,
    )
}

data class ValidUserTaskRequest(
    val type: UserTaskType,
    val name: String?,
    val status: UserTaskStatus?,
    val schedule: UserTaskScheduleDto,
    val settings: UserTaskSettingsDto,
)

class UserTaskLatestRunRequest(
    @field:NotNull
    @field:ValidEnum(UserTaskType::class)
    var type: String? = null,
    @field:NotNull
    @field:ValidEnum(UserTaskRunStatus::class)
    var status: String? = null,
)

data class ValidUserTaskLatestRunRequest(
    val type: UserTaskType,
    val status: UserTaskRunStatus,
)
