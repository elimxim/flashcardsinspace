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
import tools.jackson.databind.json.JsonMapper
import java.time.DayOfWeek
import java.time.LocalTime

@SpringBootTest
class UserTaskRequestJsonTest {
    @Autowired
    lateinit var jsonMapper: JsonMapper

    @Autowired
    lateinit var requestValidator: RequestValidator

    @Test
    fun `should read the settings class the type names`() {
        val request = read(
            """
            {
              "type": "FLASHCARDS_LAUNCH",
              "schedule": { "days": [{ "day": "MONDAY", "times": ["09:00"] }] },
              "settings": { "count": "10", "s1Limit": "30", "order": { "field": "CREATED", "direction": "DESC" } }
            }
            """
        )

        assertThat(request.type).isEqualTo("FLASHCARDS_LAUNCH")
        val settings = request.settings as FlashcardsLaunchSettingsRequest
        assertThat(settings.count).isEqualTo("10")
        assertThat(settings.s1Limit).isEqualTo("30")
        assertThat(settings.order?.field).isEqualTo("CREATED")
        assertThat(settings.order?.direction).isEqualTo("DESC")
    }

    @Test
    fun `should read the settings whether they come before or after the type`() {
        val request = read("""{ "settings": { "count": "5" }, "type": "FLASHCARDS_LAUNCH" }""")

        assertThat(request.type).isEqualTo("FLASHCARDS_LAUNCH")
        assertThat((request.settings as FlashcardsLaunchSettingsRequest).count).isEqualTo("5")
    }

    @Test
    fun `should read no settings for an unknown or missing type`() {
        // a missing type reads as Jackson's fallback id "Void", which fails validation like any unknown type
        listOf(
            """{ "type": "LAUNDRY", "settings": { "count": "5" } }""",
            """{ "settings": { "count": "5" } }""",
        ).forEach { json ->
            val request = read(json)

            assertThat(request.settings).isNull()
            val exception = assertThrows<HttpInvalidRequestFieldsException> { requestValidator.validate(request, UserTaskCreateRequest::toValid) }
            assertThat(exception.fields).contains("type", "settings")
        }
    }

    @Test
    fun `should read an update with the settings and their type, or without both`() {
        val withSettings = readUpdate("""{ "type": "FLASHCARDS_LAUNCH", "settings": { "count": "5" } }""")
        val statusOnly = readUpdate("""{ "status": "FROZEN" }""")

        assertThat((withSettings.settings as FlashcardsLaunchSettingsRequest).count).isEqualTo("5")
        assertThat(statusOnly.status).isEqualTo("FROZEN")
        assertThat(statusOnly.type).isNull()
        assertThat(statusOnly.settings).isNull()
    }

    @Test
    fun `should refuse the settings of an update when their type is missing or unknown`() {
        listOf(
            """{ "settings": { "count": "5" } }""",
            """{ "type": null, "settings": { "count": "5" } }""",
            """{ "type": "LAUNDRY", "settings": { "count": "5" } }""",
        ).forEach { json ->
            val exception = assertThrows<HttpInvalidRequestFieldsException>(json) {
                requestValidator.validate(readUpdate(json), UserTaskUpdateRequest::toValid)
            }
            assertThat(exception.fields).containsExactly("type")
        }
    }

    private fun readUpdate(json: String) = jsonMapper.readValue(json, UserTaskUpdateRequest::class.java)

    @Test
    fun `should write the schedule and order in the shape requests use`() {
        val schedule = UserTaskScheduleDto(
            days = listOf(UserTaskScheduleDayDto(DayOfWeek.MONDAY, listOf(LocalTime.of(9, 0), LocalTime.of(18, 30)))),
        )
        val order = FlashcardsLaunchOrderDto(FlashcardsLaunchOrderField.CREATED, SortDirection.DESC)

        assertThat(jsonMapper.writeValueAsString(schedule))
            .isEqualTo("""{"days":[{"day":"MONDAY","times":["09:00","18:30"]}]}""")
        assertThat(jsonMapper.writeValueAsString(order))
            .isEqualTo("""{"field":"CREATED","direction":"DESC"}""")
    }

    private fun read(json: String) = jsonMapper.readValue(json, UserTaskCreateRequest::class.java)
}
