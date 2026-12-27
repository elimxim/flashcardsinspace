package com.github.elimxim.flashcardsinspace.web.dto

import com.fasterxml.jackson.annotation.JsonSubTypes
import com.fasterxml.jackson.annotation.JsonTypeInfo
import com.github.elimxim.flashcardsinspace.entity.*
import com.github.elimxim.flashcardsinspace.shared.validation.*
import jakarta.validation.Valid
import jakarta.validation.constraints.*
import java.time.DayOfWeek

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
