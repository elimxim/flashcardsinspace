package com.github.elimxim.flashcardsinspace.web.dto

import com.fasterxml.jackson.annotation.JsonInclude
import com.github.elimxim.flashcardsinspace.entity.*
import com.github.elimxim.flashcardsinspace.security.ConfidentialLength
import com.github.elimxim.flashcardsinspace.security.ConfidentialPattern
import com.github.elimxim.flashcardsinspace.security.PASSWORD_REGEX
import com.github.elimxim.flashcardsinspace.security.Password
import com.github.elimxim.flashcardsinspace.security.RequiredConfidential
import com.github.elimxim.flashcardsinspace.service.validation.*
import jakarta.validation.Valid
import jakarta.validation.constraints.*
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

interface ValidatableRequest<V : Any> {
    fun toValidRequest(): V
}

class SignUpRequest(
    @field:NotNull
    @field:NotBlank
    @field:Email
    var email: String? = null,
    @field:NotNull
    @field:NotBlank
    @field:Size(max = 64)
    @field:Pattern(regexp="^[A-Za-z0-9 _-]+$")
    var name: String? = null,
    @field:RequiredConfidential
    @field:ConfidentialLength(min = 6, max = 64)
    @field:ConfidentialPattern(regexp = PASSWORD_REGEX)
    var secret: Password? = null,
    @field:NotNull
    @field:NotBlank
    @field:Pattern(regexp="^\\d+$")
    var languageId: String? = null,
    @field:NotNull
    @field:NotBlank
    @field:Size(max = 50)
    @field:ValidTimezone
    var timezone: String? = null,
) : ValidatableRequest<ValidSignUpRequest> {
    override fun toValidRequest() = ValidSignUpRequest(
        email = email!!,
        name = name!!,
        secret = secret!!,
        languageId = languageId!!.toLong(),
        timezone = timezone!!,
    )
}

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
) : ValidatableRequest<ValidLoginRequest> {
    override fun toValidRequest() = ValidLoginRequest(
        email = email!!,
        secret = secret!!,
        timezone = timezone!!,
    )
}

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
) : ValidatableRequest<ValidUserTimezoneUpdateRequest> {
    override fun toValidRequest() = ValidUserTimezoneUpdateRequest(
        timezone = timezone!!,
    )
}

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
    @field:ValidFlashcardStage
    var stage: String? = null,
    @field:NotNull
    @field:NotBlank
    @field:IsoLocalDate
    var creationDate: String? = null,
) : ValidatableRequest<ValidFlashcardCreationRequest> {
    override fun toValidRequest() = ValidFlashcardCreationRequest(
        frontSide = frontSide,
        backSide = backSide,
        stage = FlashcardStage.valueOf(stage!!),
        creationDate = LocalDate.parse(creationDate!!, DateTimeFormatter.ISO_LOCAL_DATE),
    )
}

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
    @field:ValidFlashcardStage
    var stage: String? = null,
    @field:Pattern(regexp="^\\d+$")
    var timesReviewed: String? = null,
    @field:Valid
    var reviewHistory: ReviewHistory? = null,
    @field:IsoLocalDate
    var lastReviewDate: String? = null,
    @field:Valid
    var sessionRequest: ReviewSessionUpdateRequest? = null,
) : ValidatableRequest<ValidFlashcardUpdateRequest> {
    override fun toValidRequest() = ValidFlashcardUpdateRequest(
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
        sessionRequest = sessionRequest?.toValidRequest()
    )

    class ReviewHistory(
        var history: List<@Valid ReviewInfo> = emptyList()
    )

    class ReviewInfo(
        @field:NotNull
        @field:NotBlank
        @field:ValidFlashcardStage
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
) : ValidatableRequest<ValidFlashcardBulkCreationRequest> {
    override fun toValidRequest() = ValidFlashcardBulkCreationRequest(
        requests = requests!!.map { it.toValidRequest() },
    )
}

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
) : ValidatableRequest<ValidFlashcardBulkUpdateRequest> {
    override fun toValidRequest() = ValidFlashcardBulkUpdateRequest(
        requests = requests!!.map {
            ValidFlashcardBulkUpdateRequest.Item(id = it.id!!.toLong(), flashcard = it.flashcard!!.toValidRequest())
        },
    )

    class Item(
        @field:NotNull
        @field:Pattern(regexp="^\\d+$")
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
) : ValidatableRequest<ValidFlashcardBulkRemovalRequest> {
    override fun toValidRequest() = ValidFlashcardBulkRemovalRequest(
        ids = ids!!.map { it.id!!.toLong() }.distinct(),
    )

    class FlashcardId(
        @field:NotNull
        @field:Pattern(regexp="^\\d+$")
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
) : ValidatableRequest<ValidFlashcardLaunchRequest> {
    override fun toValidRequest() = ValidFlashcardLaunchRequest(
        ids = ids!!.map { it.id!!.toLong() }.distinct(),
    )

    class FlashcardId(
        @field:NotNull
        @field:Pattern(regexp="^\\d+$")
        var id: String? = null,
    )
}

data class ValidFlashcardLaunchRequest(
    val ids: List<Long>,
)

data class FlashcardLaunchResponse(
    val flashcards: List<FlashcardDto>,
    val initialized: Boolean,
)

class FlashcardPictureThumbnailsRequest(
    @field:NotNull
    @field:Size(min = 1, max = MAX_THUMBNAILS_PER_REQUEST)
    var ids: List<@Valid FlashcardId>? = null,
) : ValidatableRequest<ValidFlashcardPictureThumbnailsRequest> {
    override fun toValidRequest() = ValidFlashcardPictureThumbnailsRequest(
        ids = ids!!.map { it.id!!.toLong() }.distinct(),
    )

    class FlashcardId(
        @field:NotNull
        @field:Pattern(regexp="^\\d+$")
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
    @field:Pattern(regexp="^[A-Za-z0-9 _-]+$")
    var name: String? = null,
    @field:NotNull
    @field:NotBlank
    @field:Pattern(regexp="^\\d+$")
    var languageId: String? = null,
) : ValidatableRequest<ValidFlashcardSetCreationRequest> {
    override fun toValidRequest() = ValidFlashcardSetCreationRequest(
        name = name!!,
        languageId = languageId!!.toLong(),
    )
}

data class ValidFlashcardSetCreationRequest(
    val name: String,
    val languageId: Long,
)

class FlashcardSetUpdateRequest(
    @field:Size(max = 64)
    @field:Pattern(regexp="^[A-Za-z0-9 _-]+$")
    var name: String? = null,
    @field:ValidFlashcardSetStatus
    var status: String? = null,
    @field:Pattern(regexp="^\\d+$")
    var languageId: String? = null,
    @field:IsoZonedDateTime
    var startedAt: String? = null,
) : ValidatableRequest<ValidFlashcardSetUpdateRequest> {
    override fun toValidRequest() = ValidFlashcardSetUpdateRequest(
        name = name,
        status = status?.let { FlashcardSetStatus.valueOf(it) },
        languageId = languageId?.toLong(),
        startedAt = startedAt?.let { ZonedDateTime.parse(it, DateTimeFormatter.ISO_ZONED_DATE_TIME) },
    )
}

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
    @field:ValidChronodayStatus
    var status: String? = null,
) : ValidatableRequest<ValidChronoBulkUpdateRequest> {
    override fun toValidRequest() = ValidChronoBulkUpdateRequest(
        ids = ids.map { it.id!!.toLong() },
        status = ChronodayStatus.valueOf(status!!),
    )

    class ChronodayId(
        @field:NotNull
        @field:Pattern(regexp="^\\d+$")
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
    @field:Pattern(regexp="^[A-Za-z0-9 _-]+$")
    var name: String? = null,
    @field:NotNull
    @field:NotBlank
    @field:Pattern(regexp="^\\d+$")
    var languageId: String? = null,
) : ValidatableRequest<ValidUserUpdateRequest> {
    override fun toValidRequest() = ValidUserUpdateRequest(
        name = name!!,
        languageId = languageId!!.toLong(),
    )
}

data class ValidUserUpdateRequest(
    val name: String,
    val languageId: Long,
)

data class ReviewSessionCreateRequest(
    @field:NotNull
    @field:NotBlank
    @field:ValidReviewSessionType
    var type: String? = null,
    @field:NotNull
    @field:NotBlank
    @field:Pattern(regexp="^\\d+$")
    var chronodayId: String? = null,
    @field:ValidMetadata
    var metadata: Map<String, Any>? = null,
) : ValidatableRequest<ValidReviewSessionCreateRequest> {
    override fun toValidRequest() = ValidReviewSessionCreateRequest(
        type = ReviewSessionType.valueOf(type!!),
        chronodayId = chronodayId!!.toLong(),
        metadata = metadata ?: emptyMap(),
    )
}

data class ValidReviewSessionCreateRequest(
    val type: ReviewSessionType,
    val chronodayId: Long,
    val metadata: Map<String, Any>,
)

data class ReviewSessionUpdateRequest(
    @field:NotNull
    @field:NotBlank
    @field:Pattern(regexp="^\\d+$")
    var elapsedTime: String? = null,
    var flashcardIds: List<@Valid FlashcardId>? = null,
    @field:Pattern(regexp="^(true|false)$")
    var finished: String? = null,
    @field:ValidMetadata
    var metadata: Map<String, Any>? = null,
) : ValidatableRequest<ValidReviewSessionUpdateRequest> {
    override fun toValidRequest() = ValidReviewSessionUpdateRequest(
        elapsedTime = elapsedTime!!.toLong(),
        flashcardIds = flashcardIds?.map { it.id!!.toLong() }?.toSet() ?: emptySet(),
        finished = finished?.toBoolean() ?: false,
        metadata = metadata ?: emptyMap(),
    )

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
    @field:ValidVerificationType
    var type: String? = null,
) : ValidatableRequest<ValidVerificationIntentRequest> {
    override fun toValidRequest() = ValidVerificationIntentRequest(
        email = email!!,
        type = VerificationType.valueOf(type!!),
    )
}

data class ValidVerificationIntentRequest(
    val email: String,
    val type: VerificationType,
)

class EmailChangeRequest(
    @field:NotNull
    @field:NotBlank
    @field:Email
    var email: String? = null,
) : ValidatableRequest<ValidEmailChangeRequest> {
    override fun toValidRequest() = ValidEmailChangeRequest(
        email = email!!,
    )
}

data class ValidEmailChangeRequest(
    val email: String,
)

class VerificationCodeRequest(
    @field:NotNull
    @field:NotBlank
    @field:Pattern(regexp = "^\\d+$")
    var code: String? = null,
) : ValidatableRequest<ValidVerificationCodeRequest> {
    override fun toValidRequest() = ValidVerificationCodeRequest(
        code = code!!,
    )
}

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
) : ValidatableRequest<ValidPasswordResetRequest> {
    override fun toValidRequest() = ValidPasswordResetRequest(
        secret = secret!!,
    )
}

class ValidPasswordResetRequest(
    val secret: Password,
)
