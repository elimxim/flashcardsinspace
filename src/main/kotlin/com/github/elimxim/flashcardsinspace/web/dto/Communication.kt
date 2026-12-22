package com.github.elimxim.flashcardsinspace.web.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonSubTypes
import com.fasterxml.jackson.annotation.JsonTypeInfo
import com.github.elimxim.flashcardsinspace.entity.*
import com.github.elimxim.flashcardsinspace.security.ConfidentialLength
import com.github.elimxim.flashcardsinspace.security.ConfidentialPattern
import com.github.elimxim.flashcardsinspace.security.PASSWORD_REGEX
import com.github.elimxim.flashcardsinspace.security.Password
import com.github.elimxim.flashcardsinspace.security.RequiredConfidential
import com.github.elimxim.flashcardsinspace.service.validation.*
import jakarta.validation.Valid
import jakarta.validation.constraints.*
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZonedDateTime

class SignUpRequest(
    @field:NotNull
    @field:NotBlank
    @field:Email
    var email: String? = null,
    @field:NotNull
    @field:NotBlank
    @field:Size(max = 64)
    @field:Pattern(regexp = "^[A-Za-z0-9 _-]+$")
    var name: String? = null,
    @field:RequiredConfidential
    @field:ConfidentialLength(min = 6, max = 64)
    @field:ConfidentialPattern(regexp = PASSWORD_REGEX)
    var secret: Password? = null,
    @field:NotNull
    @field:NotBlank
    @field:Pattern(regexp = "^\\d+$")
    var languageId: String? = null,
    @field:NotNull
    @field:NotBlank
    @field:Size(max = 50)
    @field:ValidTimezone
    var timezone: String? = null,
)

data class ValidSignUpRequest(
    val email: String,
    val name: String,
    val secret: Password,
    val languageId: Long,
    val timezone: String,
)

class LoginRequest(
    @field:NotNull
    @field:NotBlank
    @field:Email
    var email: String? = null,
    @field:RequiredConfidential
    var secret: Password? = null,
    @field:NotNull
    @field:NotBlank
    @field:Size(max = 50)
    @field:ValidTimezone
    var timezone: String? = null,
)

data class ValidLoginRequest(
    val email: String,
    val secret: Password,
    val timezone: String,
)

class UserTimezoneUpdateRequest(
    @field:NotNull
    @field:NotBlank
    @field:Size(max = 50)
    @field:ValidTimezone
    var timezone: String? = null,
)

data class ValidUserTimezoneUpdateRequest(
    val timezone: String,
)

class FlashcardCreationRequest(
    @field:Size(max = 512)
    var frontSide: String? = null,
    @field:Size(max = 512)
    var backSide: String? = null,
    @field:NotNull
    @field:NotBlank
    @field:ValidEnum(FlashcardStage::class)
    var stage: String? = null,
    @field:NotNull
    @field:NotBlank
    @field:IsoLocalDate
    var creationDate: String? = null,
)

data class ValidFlashcardCreationRequest(
    val frontSide: String? = null,
    val backSide: String? = null,
    val stage: FlashcardStage,
    val creationDate: LocalDate,
)

class FlashcardUpdateRequest(
    @field:Size(max = 512)
    var frontSide: String? = null,
    @field:Size(max = 512)
    var backSide: String? = null,
    @field:ValidEnum(FlashcardStage::class)
    var stage: String? = null,
    @field:Pattern(regexp = "^\\d+$")
    var timesReviewed: String? = null,
    @field:Valid
    var reviewHistory: ReviewHistory? = null,
    @field:IsoLocalDate
    var lastReviewDate: String? = null,
    @field:Valid
    var sessionRequest: ReviewSessionUpdateRequest? = null,
) {
    class ReviewHistory(
        var history: List<@Valid ReviewInfo> = emptyList()
    )

    class ReviewInfo(
        @field:NotNull
        @field:NotBlank
        @field:ValidEnum(FlashcardStage::class)
        var stage: String? = null,
        @field:NotNull
        @field:NotBlank
        @field:IsoLocalDate
        var reviewDate: String? = null,
    )
}

data class ValidFlashcardUpdateRequest(
    val frontSide: String? = null,
    val backSide: String? = null,
    val stage: FlashcardStage? = null,
    val timesReviewed: Int? = null,
    val reviewHistory: ReviewHistory? = null,
    val lastReviewDate: LocalDate? = null,
    val sessionRequest: ValidReviewSessionUpdateRequest? = null,
) {
    data class ReviewHistory(val history: List<ReviewInfo>)
    data class ReviewInfo(val stage: FlashcardStage, val reviewDate: LocalDate)
}

class FlashcardBulkCreationRequest(
    @field:NotNull
    @field:Size(min = 1)
    var requests: List<@Valid FlashcardCreationRequest>? = null,
)

class ValidFlashcardBulkCreationRequest(
    val requests: List<ValidFlashcardCreationRequest>
)

@ValidFlashcardBulkUpdate
class FlashcardBulkUpdateRequest(
    @field:NotNull
    @field:Size(min = 1)
    var requests: List<@Valid Item>? = null,
    @field:Valid
    var sessionRequest: ReviewSessionUpdateRequest? = null,
) {
    class Item(
        @field:NotNull
        @field:Pattern(regexp = "^\\d+$")
        var id: String? = null,
        @field:NotNull
        @field:Valid
        var flashcard: FlashcardUpdateRequest? = null,
    )
}

data class ValidFlashcardBulkUpdateRequest(
    val requests: List<Item>,
) {
    data class Item(val id: Long, val flashcard: ValidFlashcardUpdateRequest)
}

data class FlashcardBulkUpdateResponse(
    val flashcards: List<FlashcardDto>,
    @field:JsonInclude(JsonInclude.Include.NON_NULL)
    val session: ReviewSessionDto? = null,
)

class FlashcardBulkRemovalRequest(
    @field:NotNull
    @field:Size(min = 1)
    var ids: List<@Valid FlashcardId>? = null,
) {
    class FlashcardId(
        @field:NotNull
        @field:Pattern(regexp = "^\\d+$")
        var id: String? = null,
    )
}

data class ValidFlashcardBulkRemovalRequest(
    val ids: List<Long>,
)

class FlashcardLaunchRequest(
    @field:NotNull
    @field:Size(min = 1)
    var ids: List<@Valid FlashcardId>? = null,
) {
    class FlashcardId(
        @field:NotNull
        @field:Pattern(regexp = "^\\d+$")
        var id: String? = null,
    )
}

data class ValidFlashcardLaunchRequest(
    val ids: List<Long>,
)

data class FlashcardLaunchResponse(
    // very requested flashcard as it is now
    val flashcards: List<FlashcardDto>,
    // the ones this launch actually moved
    val launchedIds: List<Long>,
    val initialized: Boolean,
)

class FlashcardPictureThumbnailsRequest(
    @field:NotNull
    @field:Size(min = 1, max = MAX_THUMBNAILS_PER_REQUEST)
    var ids: List<@Valid FlashcardId>? = null,
) {
    class FlashcardId(
        @field:NotNull
        @field:Pattern(regexp = "^\\d+$")
        var id: String? = null,
    )
}

const val MAX_THUMBNAILS_PER_REQUEST = 100

data class ValidFlashcardPictureThumbnailsRequest(
    val ids: List<Long>,
)

class FlashcardSetCreationRequest(
    @field:NotNull
    @field:NotBlank
    @field:Size(max = 64)
    @field:Pattern(regexp = "^[A-Za-z0-9 _-]+$")
    var name: String? = null,
    @field:NotNull
    @field:NotBlank
    @field:Pattern(regexp = "^\\d+$")
    var languageId: String? = null,
)

data class ValidFlashcardSetCreationRequest(
    val name: String,
    val languageId: Long,
)

class FlashcardSetUpdateRequest(
    @field:Size(max = 64)
    @field:Pattern(regexp = "^[A-Za-z0-9 _-]+$")
    var name: String? = null,
    @field:ValidEnum(FlashcardSetStatus::class)
    var status: String? = null,
    @field:Pattern(regexp = "^\\d+$")
    var languageId: String? = null,
    @field:IsoZonedDateTime
    var startedAt: String? = null,
)

class ValidFlashcardSetUpdateRequest(
    val name: String? = null,
    val status: FlashcardSetStatus? = null,
    val languageId: Long? = null,
    val startedAt: ZonedDateTime? = null,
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
) {
    class ChronodayId(
        @field:NotNull
        @field:Pattern(regexp = "^\\d+$")
        var id: String? = null,
    )
}

data class ValidChronoBulkUpdateRequest(
    val ids: List<Long>,
    val status: ChronodayStatus,
)

data class ChronoUpdateResponse(
    val chronodays: List<ChronodayDto>,
    val dayStreak: DayStreakDto,
)

data class FlashcardCreationResponse(
    val flashcard: FlashcardDto,
)

data class FlashcardBulkCreationResponse(
    val flashcards: List<FlashcardDto>,
)

data class FlashcardSetSuspendResponse(
    val flashcardSet: FlashcardSetDto,
    val currDay: ChronodayDto,
    val chronodays: List<ChronodayDto>,
)

data class UserUpdateRequest(
    @field:NotNull
    @field:NotBlank
    @field:Size(max = 64)
    @field:Pattern(regexp = "^[A-Za-z0-9 _-]+$")
    var name: String? = null,
    @field:NotNull
    @field:NotBlank
    @field:Pattern(regexp = "^\\d+$")
    var languageId: String? = null,
)

data class ValidUserUpdateRequest(
    val name: String,
    val languageId: Long,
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
    // FIXME: a typed class per session type instead of a map, picked by the sibling type through
    //  @JsonTypeInfo(include = EXTERNAL_PROPERTY, property = "type"), like UserTaskRequest.settings
    @field:ValidMetadata
    var metadata: Map<String, Any>? = null,
)

data class ValidReviewSessionCreateRequest(
    val type: ReviewSessionType,
    val chronodayId: Long,
    val metadata: Map<String, Any>,
)

data class ReviewSessionUpdateRequest(
    @field:NotNull
    @field:NotBlank
    @field:Pattern(regexp = "^\\d+$")
    var elapsedTime: String? = null,
    var flashcardIds: List<@Valid FlashcardId>? = null,
    @field:Pattern(regexp = "^(true|false)$")
    var finished: String? = null,
    // FIXME: a typed class per session type instead of a map, like UserTaskRequest.settings; this request
    //  has no type, so the metadata would carry its own (@JsonTypeInfo(include = PROPERTY)) or the request one
    @field:ValidMetadata
    var metadata: Map<String, Any>? = null,
) {
    class FlashcardId(
        @field:NotNull
        @field:NotBlank
        @field:Pattern(regexp = "^\\d+$")
        var id: String? = null,
    )
}

data class ValidReviewSessionUpdateRequest(
    val elapsedTime: Long,
    val flashcardIds: Set<Long>,
    val finished: Boolean,
    val metadata: Map<String, Any>,
)

class VerificationIntentRequest(
    @field:NotNull
    @field:NotBlank
    @field:Email
    var email: String? = null,
    @field:NotNull
    @field:NotBlank
    @field:ValidEnum(VerificationType::class)
    var type: String? = null,
)

data class ValidVerificationIntentRequest(
    val email: String,
    val type: VerificationType,
)

class EmailChangeRequest(
    @field:NotNull
    @field:NotBlank
    @field:Email
    var email: String? = null,
)

data class ValidEmailChangeRequest(
    val email: String,
)

class VerificationCodeRequest(
    @field:NotNull
    @field:NotBlank
    @field:Pattern(regexp = "^\\d+$")
    var code: String? = null,
)

data class ValidVerificationCodeRequest(
    val code: String,
)

data class VerificationIntentResponse(
    val result: String,
    val type: String? = null,
    val attempts: Int? = null,
)

class PasswordResetRequest(
    @field:RequiredConfidential
    @field:ConfidentialLength(min = 6, max = 64)
    @field:ConfidentialPattern(regexp = PASSWORD_REGEX)
    var secret: Password? = null,
)

class ValidPasswordResetRequest(
    val secret: Password,
)

class UserTaskRequest(
    @field:NotNull
    @field:ValidEnum(UserTaskType::class)
    var type: String? = null,
    @field:Size(max = 64)
    @field:Pattern(regexp = "^(?=.*[A-Za-z0-9_-])[A-Za-z0-9 _-]+$")
    var name: String? = null,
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
    val schedule: UserTaskScheduleDto,
    val settings: UserTaskSettingsDto,
)

class UserTaskStatusRequest(
    @field:NotNull
    @field:Pattern(regexp = "^(ACTIVE|FROZEN)$")
    var status: String? = null,
)

data class ValidUserTaskStatusRequest(
    val status: UserTaskStatus,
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
