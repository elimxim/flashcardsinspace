package com.github.elimxim.flashcardsinspace.tasks

import com.fasterxml.jackson.annotation.JsonSubTypes
import com.fasterxml.jackson.annotation.JsonTypeInfo
import com.github.elimxim.flashcardsinspace.shared.security.normalize
import com.github.elimxim.flashcardsinspace.shared.validation.*
import com.github.elimxim.flashcardsinspace.tasks.engine.UserTaskRunStatus
import com.github.elimxim.flashcardsinspace.tasks.launch.FlashcardsLaunchOrderField
import com.github.elimxim.flashcardsinspace.tasks.launch.SortDirection
import jakarta.validation.constraints.*
import jakarta.validation.Valid
import java.time.DayOfWeek
import java.time.LocalTime

object ArchivedTask : EnumExclusion(UserTaskStatus.ARCHIVED)

class UserTaskCreateRequest(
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
    var schedule: UserTaskScheduleRequest? = null,
    @JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        include = JsonTypeInfo.As.EXTERNAL_PROPERTY,
        property = "type",
        visible = true,
        defaultImpl = Void::class,
    )
    @field:NotNull
    @field:Valid
    var settings: UserTaskSettingsRequest? = null,
)

data class ValidUserTaskCreateRequest(
    val type: UserTaskType,
    val name: String?,
    val status: UserTaskStatus?,
    val schedule: UserTaskScheduleDto,
    val settings: UserTaskSettingsDto,
)

class UserTaskUpdateRequest(
    @field:ValidEnum(UserTaskType::class)
    var type: String? = null,
    @field:Size(max = 64)
    @field:Pattern(regexp = "^(?=.*[A-Za-z0-9_-])[A-Za-z0-9 _-]+$")
    var name: String? = null,
    @field:ValidEnum(UserTaskStatus::class, exclude = [ArchivedTask::class])
    var status: String? = null,
    @field:Valid
    var schedule: UserTaskScheduleRequest? = null,
    @JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        include = JsonTypeInfo.As.EXTERNAL_PROPERTY,
        property = "type",
        visible = true,
        defaultImpl = Void::class,
    )
    @field:Valid
    var settings: UserTaskSettingsRequest? = null,
)

data class ValidUserTaskUpdateRequest(
    val type: UserTaskType? = null,
    val name: String? = null,
    val status: UserTaskStatus? = null,
    val schedule: UserTaskScheduleDto? = null,
    val settings: UserTaskSettingsDto? = null,
)

class UserTaskScheduleRequest(
    @field:NotNull
    @field:Size(min = 1, max = 7)
    var days: List<@Valid UserTaskScheduleDayRequest>? = null,
)

class UserTaskScheduleDayRequest(
    @field:NotNull
    @field:ValidEnum(DayOfWeek::class)
    var day: String? = null,
    @field:NotNull
    @field:Size(min = 1, max = 24)
    var times: List<@ValidScheduleTime String>? = null,
)

@JsonSubTypes(JsonSubTypes.Type(value = FlashcardsLaunchSettingsRequest::class, name = "FLASHCARDS_LAUNCH"))
sealed interface UserTaskSettingsRequest

class FlashcardsLaunchSettingsRequest(
    @field:NotNull
    @field:Pattern(regexp = "^[1-9]\\d{0,2}$")
    var count: String? = null,
    @field:Pattern(regexp = "^\\d{1,4}$")
    var s1Limit: String? = null,
    @field:NotNull
    @field:Valid
    var order: FlashcardsLaunchOrderRequest? = null,
) : UserTaskSettingsRequest

class FlashcardsLaunchOrderRequest(
    @field:NotNull
    @field:ValidEnum(FlashcardsLaunchOrderField::class)
    var field: String? = null,
    @field:ValidEnum(SortDirection::class)
    var direction: String? = null,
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

fun UserTaskCreateRequest.toValid() = ValidUserTaskCreateRequest(
    type = UserTaskType.valueOf(type!!),
    name = name,
    status = status?.let { UserTaskStatus.valueOf(it) },
    schedule = schedule!!.toDto(),
    settings = settings!!.toDto(),
)

fun UserTaskUpdateRequest.toValid() = ValidUserTaskUpdateRequest(
    type = type?.let { UserTaskType.valueOf(it) },
    name = name,
    status = status?.let { UserTaskStatus.valueOf(it) },
    schedule = schedule?.toDto(),
    settings = settings?.toDto(),
)

fun UserTaskSettingsRequest.toDto(): UserTaskSettingsDto = when (this) {
    is FlashcardsLaunchSettingsRequest -> toDto()
}

fun UserTaskScheduleRequest.toDto() = UserTaskScheduleDto(
    days = days!!.map { it.toDto() }
)

fun UserTaskScheduleDayRequest.toDto() = UserTaskScheduleDayDto(
    day = DayOfWeek.valueOf(day!!),
    times = times!!.map { time -> LocalTime.parse(time, SCHEDULE_TIME_FORMAT) },
)

fun FlashcardsLaunchSettingsRequest.toDto() = FlashcardsLaunchSettingsDto(
    count = count!!.toInt(),
    s1Limit = s1Limit?.toInt(),
    order = order!!.toDto(),
)

fun FlashcardsLaunchOrderRequest.toDto() = FlashcardsLaunchOrderDto(
    field = FlashcardsLaunchOrderField.valueOf(field!!),
    direction = direction?.let { SortDirection.valueOf(it) },
)

fun UserTaskLatestRunRequest.toValid() = ValidUserTaskLatestRunRequest(
    type = UserTaskType.valueOf(type!!),
    status = UserTaskRunStatus.valueOf(status!!),
)

fun UserTaskCreateRequest.normalize() = UserTaskCreateRequest(
    type = type?.normalize(),
    name = name?.normalize(),
    status = status?.normalize(),
    schedule = schedule?.normalize(),
    settings = settings?.normalize(),
)

fun UserTaskUpdateRequest.normalize() = UserTaskUpdateRequest(
    type = type?.normalize(),
    name = name?.normalize(),
    status = status?.normalize(),
    schedule = schedule?.normalize(),
    settings = settings?.normalize(),
)

private fun UserTaskScheduleRequest.normalize() = UserTaskScheduleRequest(
    days = days?.map {
        UserTaskScheduleDayRequest(
            day = it.day?.normalize(),
            times = it.times?.map { time -> time.normalize() },
        )
    },
)

private fun UserTaskSettingsRequest.normalize(): UserTaskSettingsRequest = when (this) {
    is FlashcardsLaunchSettingsRequest -> FlashcardsLaunchSettingsRequest(
        count = count?.normalize(),
        s1Limit = s1Limit?.normalize(),
        order = order?.let {
            FlashcardsLaunchOrderRequest(
                field = it.field?.normalize(),
                direction = it.direction?.normalize(),
            )
        },
    )
}
