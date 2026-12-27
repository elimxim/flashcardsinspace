package com.github.elimxim.flashcardsinspace.tasks

import com.fasterxml.jackson.annotation.JsonSubTypes
import com.fasterxml.jackson.annotation.JsonTypeInfo
import com.github.elimxim.flashcardsinspace.shared.security.normalize
import com.github.elimxim.flashcardsinspace.shared.validation.*
import com.github.elimxim.flashcardsinspace.tasks.engine.UserTaskRunStatus
import com.github.elimxim.flashcardsinspace.tasks.launch.FlashcardsLaunchOrder
import com.github.elimxim.flashcardsinspace.tasks.launch.FlashcardsLaunchOrderField
import com.github.elimxim.flashcardsinspace.tasks.launch.FlashcardsLaunchSettings
import com.github.elimxim.flashcardsinspace.tasks.launch.SortDirection
import jakarta.validation.constraints.*
import jakarta.validation.Valid
import java.time.DayOfWeek
import java.time.LocalTime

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

fun UserTaskRequest.normalize() = UserTaskRequest(
    type = type?.normalize(),
    name = name?.normalize(),
    status = status?.normalize(),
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
