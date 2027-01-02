package com.github.elimxim.flashcardsinspace.tasks

import com.github.elimxim.flashcardsinspace.shared.exception.HttpInvalidRequestFieldsException
import com.github.elimxim.flashcardsinspace.shared.validation.RequestValidator
import com.github.elimxim.flashcardsinspace.tasks.launch.FlashcardsLaunchOrderField
import com.github.elimxim.flashcardsinspace.tasks.launch.SortDirection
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
        )

        val validRequest = validator.validate(request, UserTaskCreateRequest::toValid)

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
    }

    @Test
    fun `should leave optional fields empty`() {
        val validRequest = validator.validate(request(settings = settings(order = order("CREATED", null))), UserTaskCreateRequest::toValid)

        assertThat(validRequest.name).isNull()
        assertThat(validRequest.settings).isEqualTo(
            FlashcardsLaunchSettingsDto(
                count = 10,
                s1Limit = null,
                order = FlashcardsLaunchOrderDto(FlashcardsLaunchOrderField.CREATED, null),
            )
        )
    }

    @Test
    fun `should accept untrimmed values once normalized`() {
        val request = request(schedule = schedule(day(" FRIDAY ", " 18:30 "))).normalize()

        val validRequest = validator.validate(request, UserTaskCreateRequest::toValid)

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
    fun `should accept only a status a user can set`() {
        val frozen = request().apply { status = " FROZEN " }.normalize()

        assertThat(validator.validate(frozen, UserTaskCreateRequest::toValid).status).isEqualTo(UserTaskStatus.FROZEN)
        assertThat(validator.validate(request().apply { status = "ACTIVE" }, UserTaskCreateRequest::toValid).status)
            .isEqualTo(UserTaskStatus.ACTIVE)
        assertThat(validator.validate(request(), UserTaskCreateRequest::toValid).status).isNull()
        assertInvalid(request().apply { status = "ARCHIVED" }, "status")
        assertInvalid(request().apply { status = "" }, "status")
    }

    @Test
    fun `should fail validation if schedule is missing or has no days`() {
        assertInvalid(request(schedule = null), "schedule")
        assertInvalid(request(schedule = UserTaskScheduleRequest(days = null)), "days")
        assertInvalid(request(schedule = schedule()), "days")
    }

    @Test
    fun `should fail validation if a weekday is missing or unknown`() {
        assertInvalid(request(schedule = schedule(day(null, "09:00"))), "day")
        assertInvalid(request(schedule = schedule(day("FUNDAY", "09:00"))), "day")
    }

    @Test
    fun `should fail validation if a day has no times or a time isn't HH mm`() {
        assertInvalid(request(schedule = schedule(UserTaskScheduleDayRequest("MONDAY", null))), "times")
        assertInvalid(request(schedule = schedule(day("MONDAY"))), "times")
        assertInvalid(request(schedule = schedule(day("MONDAY", "24:00"))), "times")
        assertInvalid(request(schedule = schedule(day("MONDAY", "09:00", "9:00"))), "times")
    }

    @Test
    fun `should leave the marks a time sits on to the service`() {
        // the schedule step is config, checked by UserTaskService
        val validRequest = validator.validate(request(schedule = schedule(day("MONDAY", "09:15"))), UserTaskCreateRequest::toValid)

        assertThat(validRequest.schedule.days.single().times).containsExactly(LocalTime.of(9, 15))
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
    fun `should leave out what an update doesn't send`() {
        assertThat(validateUpdate(UserTaskUpdateRequest(status = "FROZEN")))
            .isEqualTo(ValidUserTaskUpdateRequest(status = UserTaskStatus.FROZEN))
        assertThat(validateUpdate(UserTaskUpdateRequest("FLASHCARDS_LAUNCH", settings = settings())).settings)
            .isEqualTo(validator.validate(request(), UserTaskCreateRequest::toValid).settings)
        assertThat(validateUpdate(UserTaskUpdateRequest(schedule = schedule(day(" MONDAY ", " 09:00 "))).normalize()).schedule)
            .isEqualTo(validator.validate(request(), UserTaskCreateRequest::toValid).schedule)
    }

    @Test
    fun `should fail validation if an update sends something incorrect`() {
        assertInvalidUpdate(UserTaskUpdateRequest(type = "LAUNDRY"), "type")
        assertInvalidUpdate(UserTaskUpdateRequest(name = "   "), "name")
        assertInvalidUpdate(UserTaskUpdateRequest(status = "ARCHIVED"), "status")
        assertInvalidUpdate(UserTaskUpdateRequest(schedule = schedule()), "days")
        assertInvalidUpdate(UserTaskUpdateRequest(settings = settings(count = null)), "count")
    }

    private fun validateUpdate(request: UserTaskUpdateRequest) =
        validator.validate(request, UserTaskUpdateRequest::toValid)

    private fun assertInvalidUpdate(request: UserTaskUpdateRequest, field: String) {
        val exception = assertThrows<HttpInvalidRequestFieldsException> { validateUpdate(request) }

        assertThat(exception.fields).containsExactly(field)
    }

    private fun assertInvalid(request: UserTaskCreateRequest, field: String) {
        val exception = assertThrows<HttpInvalidRequestFieldsException> {
            validator.validate(request, UserTaskCreateRequest::toValid)
        }

        assertThat(exception.fields).containsExactly(field)
    }

    private fun request(
        type: String? = "FLASHCARDS_LAUNCH",
        name: String? = null,
        schedule: UserTaskScheduleRequest? = schedule(day("MONDAY", "09:00")),
        settings: FlashcardsLaunchSettingsRequest? = settings(),
    ) = UserTaskCreateRequest(
        type = type,
        name = name,
        schedule = schedule,
        settings = settings,
    )

    private fun schedule(vararg days: UserTaskScheduleDayRequest) = UserTaskScheduleRequest(days = days.toList())

    private fun day(day: String?, vararg times: String) = UserTaskScheduleDayRequest(day = day, times = times.toList())

    private fun settings(
        count: String? = "10",
        s1Limit: String? = null,
        order: FlashcardsLaunchOrderRequest? = order("RANDOM", null),
    ) = FlashcardsLaunchSettingsRequest(
        count = count,
        s1Limit = s1Limit,
        order = order,
    )

    private fun order(field: String?, direction: String?) = FlashcardsLaunchOrderRequest(field = field, direction = direction)
}
