package com.github.elimxim.flashcardsinspace.service.validation

import com.github.elimxim.flashcardsinspace.entity.FlashcardsLaunchOrderField
import com.github.elimxim.flashcardsinspace.entity.SortDirection
import com.github.elimxim.flashcardsinspace.entity.UserTaskStatus
import com.github.elimxim.flashcardsinspace.entity.UserTaskType
import com.github.elimxim.flashcardsinspace.security.normalize
import com.github.elimxim.flashcardsinspace.web.dto.FlashcardsLaunchOrderDto
import com.github.elimxim.flashcardsinspace.web.dto.FlashcardsLaunchSettingsDto
import com.github.elimxim.flashcardsinspace.web.dto.UserTaskRequest
import com.github.elimxim.flashcardsinspace.web.dto.UserTaskScheduleDayDto
import com.github.elimxim.flashcardsinspace.web.dto.UserTaskStatusRequest
import com.github.elimxim.flashcardsinspace.web.dto.toValid
import com.github.elimxim.flashcardsinspace.web.exception.HttpInvalidRequestFieldsException
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import java.time.DayOfWeek
import java.time.LocalTime

@SpringBootTest
class UserTaskRequestValidatorTest {
    @Autowired
    lateinit var validator: RequestValidator

    @Test
    fun `should pass validation if request is valid`() {
        val request = request(
            name = "Morning Launch",
            settings = settings(s1Limit = "20", order = order("FRONT_SIDE", "DESC")),
            maxAttempts = "2",
        )

        val validRequest = validator.validate(request, UserTaskRequest::toValid)

        assertThat(validRequest.type).isEqualTo(UserTaskType.FLASHCARDS_LAUNCH)
        assertThat(validRequest.name).isEqualTo("Morning Launch")
        assertThat(validRequest.schedule.days)
            .containsExactly(UserTaskScheduleDayDto(DayOfWeek.MONDAY, listOf(LocalTime.of(9, 0))))
        assertThat(validRequest.settings).isEqualTo(
            FlashcardsLaunchSettingsDto(
                count = 10,
                s1Limit = 20,
                order = FlashcardsLaunchOrderDto(FlashcardsLaunchOrderField.FRONT_SIDE, SortDirection.DESC),
            )
        )
        assertThat(validRequest.maxAttempts).isEqualTo(2)
    }

    @Test
    fun `should leave optional fields empty`() {
        val validRequest = validator.validate(request(settings = settings(order = order("CREATED", null))), UserTaskRequest::toValid)

        assertThat(validRequest.name).isNull()
        assertThat(validRequest.settings).isEqualTo(
            FlashcardsLaunchSettingsDto(
                count = 10,
                s1Limit = null,
                order = FlashcardsLaunchOrderDto(FlashcardsLaunchOrderField.CREATED, null),
            )
        )
        assertThat(validRequest.maxAttempts).isNull()
    }

    @Test
    fun `should accept untrimmed values once normalized`() {
        val request = request(schedule = schedule(day(" FRIDAY ", " 18:30 "))).normalize()

        val validRequest = validator.validate(request, UserTaskRequest::toValid)

        assertThat(validRequest.schedule.days)
            .containsExactly(UserTaskScheduleDayDto(DayOfWeek.FRIDAY, listOf(LocalTime.of(18, 30))))
    }

    @Test
    fun `should fail validation if type is missing or unknown`() {
        assertInvalid(request(type = null), "type")
        assertInvalid(request(type = "LAUNDRY"), "type")
    }

    @Test
    fun `should fail validation if name is blank or has forbidden characters`() {
        assertInvalid(request(name = ""), "name")
        assertInvalid(request(name = "   "), "name")
        assertInvalid(request(name = "<script>"), "name")
    }

    @Test
    fun `should fail validation if schedule is missing or has no days`() {
        assertInvalid(request(schedule = null), "schedule")
        assertInvalid(request(schedule = UserTaskRequest.Schedule(days = null)), "days")
        assertInvalid(request(schedule = schedule()), "days")
    }

    @Test
    fun `should fail validation if a weekday is missing or unknown`() {
        assertInvalid(request(schedule = schedule(day(null, "09:00"))), "day")
        assertInvalid(request(schedule = schedule(day("FUNDAY", "09:00"))), "day")
    }

    @Test
    fun `should fail validation if a day has no times or a time isn't HH mm`() {
        assertInvalid(request(schedule = schedule(UserTaskRequest.Day("MONDAY", null))), "times")
        assertInvalid(request(schedule = schedule(day("MONDAY"))), "times")
        assertInvalid(request(schedule = schedule(day("MONDAY", "24:00"))), "times")
        assertInvalid(request(schedule = schedule(day("MONDAY", "09:00", "9:00"))), "times")
    }

    @Test
    fun `should fail validation if a time isn't on a 10-minute mark`() {
        assertInvalid(request(schedule = schedule(day("MONDAY", "09:15"))), "times")
        assertInvalid(request(schedule = schedule(day("MONDAY", "09:28"))), "times")
    }

    @Test
    fun `should fail validation if settings are missing`() {
        assertInvalid(request(settings = null), "settings")
    }

    @Test
    fun `should fail validation if count is out of range`() {
        assertInvalid(request(settings = settings(count = null)), "count")
        assertInvalid(request(settings = settings(count = "0")), "count")
        assertInvalid(request(settings = settings(count = "1000")), "count")
        assertInvalid(request(settings = settings(count = "-1")), "count")
    }

    @Test
    fun `should fail validation if s1Limit is not a number`() {
        assertInvalid(request(settings = settings(s1Limit = "-1")), "s1Limit")
        assertInvalid(request(settings = settings(s1Limit = "abc")), "s1Limit")
    }

    @Test
    fun `should fail validation if order is missing or unknown`() {
        assertInvalid(request(settings = settings(order = null)), "order")
        assertInvalid(request(settings = settings(order = order(null, "ASC"))), "field")
        assertInvalid(request(settings = settings(order = order("SIDEWAYS", "ASC"))), "field")
        assertInvalid(request(settings = settings(order = order("CREATED", "UP"))), "direction")
    }

    @Test
    fun `should fail validation if maxAttempts is out of range`() {
        assertInvalid(request(maxAttempts = "0"), "maxAttempts")
        assertInvalid(request(maxAttempts = "6"), "maxAttempts")
    }

    @Test
    fun `should accept only active and frozen statuses`() {
        assertThat(validator.validate(UserTaskStatusRequest("FROZEN"), UserTaskStatusRequest::toValid).status).isEqualTo(UserTaskStatus.FROZEN)
        assertThat(validator.validate(UserTaskStatusRequest("ACTIVE"), UserTaskStatusRequest::toValid).status).isEqualTo(UserTaskStatus.ACTIVE)
        assertInvalid(UserTaskStatusRequest("ARCHIVED"), "status")
        assertInvalid(UserTaskStatusRequest(null), "status")
    }

    private fun assertInvalid(request: UserTaskRequest, field: String) =
        assertInvalid(field) { validator.validate(request, UserTaskRequest::toValid) }

    private fun assertInvalid(request: UserTaskStatusRequest, field: String) =
        assertInvalid(field) { validator.validate(request, UserTaskStatusRequest::toValid) }

    private fun assertInvalid(field: String, validate: () -> Any) {
        val exception = assertThrows<HttpInvalidRequestFieldsException> { validate() }

        assertThat(exception.fields).containsExactly(field)
    }

    private fun request(
        type: String? = "FLASHCARDS_LAUNCH",
        name: String? = null,
        schedule: UserTaskRequest.Schedule? = schedule(day("MONDAY", "09:00")),
        settings: UserTaskRequest.FlashcardsLaunchSettings? = settings(),
        maxAttempts: String? = null,
    ) = UserTaskRequest(
        type = type,
        name = name,
        schedule = schedule,
        settings = settings,
        maxAttempts = maxAttempts,
    )

    private fun schedule(vararg days: UserTaskRequest.Day) = UserTaskRequest.Schedule(days = days.toList())

    private fun day(day: String?, vararg times: String) = UserTaskRequest.Day(day = day, times = times.toList())

    private fun settings(
        count: String? = "10",
        s1Limit: String? = null,
        order: UserTaskRequest.FlashcardsLaunchOrder? = order("RANDOM", null),
    ) = UserTaskRequest.FlashcardsLaunchSettings(
        count = count,
        s1Limit = s1Limit,
        order = order,
    )

    private fun order(field: String?, direction: String?) = UserTaskRequest.FlashcardsLaunchOrder(field = field, direction = direction)
}
