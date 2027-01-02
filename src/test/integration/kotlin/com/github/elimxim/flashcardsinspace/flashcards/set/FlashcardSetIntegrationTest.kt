package com.github.elimxim.flashcardsinspace.flashcards.set

import com.github.elimxim.flashcardsinspace.IntegrationTest
import com.github.elimxim.flashcardsinspace.TestData
import com.github.elimxim.flashcardsinspace.user.User
import com.jayway.jsonpath.JsonPath
import org.assertj.core.api.Assertions.assertThat
import org.hamcrest.Matchers.containsInAnyOrder
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.request

@IntegrationTest
class FlashcardSetIntegrationTest @Autowired constructor(
    private val mockMvc: MockMvc,
    private val testData: TestData,
) {
    private val owner = testData.user()
    private val languageId = owner.language.id

    @Test
    fun `should create an empty set that is not started`() {
        val response = send(HttpMethod.POST, "", """{"name": "Planets", "languageId": "$languageId"}""").andExpect {
            status { isOk() }
            jsonPath("$.name") { value("Planets") }
            jsonPath("$.status") { value("ACTIVE") }
            jsonPath("$.languageId") { value(languageId) }
            jsonPath("$.startedAt") { value(null) }
        }.andReturn().response.contentAsString
        val setId = JsonPath.read<Number>(response, "$.id").toLong()

        send(HttpMethod.GET, "/$setId").andExpect {
            status { isOk() }
            jsonPath("$.name") { value("Planets") }
        }
        assertThat(testData.text("SELECT string_agg(status, ',') FROM chronoday WHERE flashcard_set_id = ?", setId))
            .isEqualTo("CREATED")
    }

    @Test
    fun `should list the sets of the current user without the archived ones`() {
        val emptySetId = testData.flashcardSet(owner)
        val setId = testData.flashcardSet(owner)
        testData.flashcards(setId, 2)
        val archivedSetId = testData.flashcardSet(owner)
        testData.flashcards(archivedSetId, 30)
        send(HttpMethod.DELETE, "/$archivedSetId").andExpect { status { isOk() } }
        testData.flashcardSet(testData.user())

        send(HttpMethod.GET, "").andExpect {
            status { isOk() }
            jsonPath("$[*].id") { value(containsIds(emptySetId, setId)) }
        }
        send(HttpMethod.GET, "/extra").andExpect {
            status { isOk() }
            jsonPath("$[*].id") { value(containsIds(emptySetId, setId)) }
            jsonPath("$[?(@.id == $emptySetId)].flashcardsNumber") { value(0) }
            jsonPath("$[?(@.id == $setId)].flashcardsNumber") { value(2) }
        }
    }

    @Test
    fun `should save a new name and language`() {
        val setId = testData.flashcardSet(owner)
        val anotherSetId = testData.flashcardSet(owner)
        val anotherLanguageId = testData.number("SELECT max(id) FROM language")
        assertThat(anotherLanguageId).isNotEqualTo(languageId)

        send(HttpMethod.PATCH, "/$setId", """{"name": "Stars", "languageId": "$anotherLanguageId"}""").andExpect {
            status { isOk() }
            jsonPath("$.name") { value("Stars") }
            jsonPath("$.languageId") { value(anotherLanguageId) }
        }

        assertThat(row(setId)).isEqualTo("Stars|ACTIVE|$anotherLanguageId")
        assertThat(row(anotherSetId)).isEqualTo("Planets|ACTIVE|$languageId")
    }

    @Test
    fun `should keep the values that are not sent`() {
        val setId = testData.flashcardSet(owner)
        val anotherLanguageId = testData.number("SELECT max(id) FROM language")

        send(HttpMethod.PATCH, "/$setId", """{"languageId": "$anotherLanguageId"}""").andExpect { status { isOk() } }
        assertThat(row(setId)).isEqualTo("Planets|ACTIVE|$anotherLanguageId")

        send(HttpMethod.PATCH, "/$setId", """{"name": "Stars"}""").andExpect { status { isOk() } }
        assertThat(row(setId)).isEqualTo("Stars|ACTIVE|$anotherLanguageId")

        send(HttpMethod.PATCH, "/$setId", "{}").andExpect { status { isOk() } }
        assertThat(row(setId)).isEqualTo("Stars|ACTIVE|$anotherLanguageId")
    }

    @Test
    fun `should save nothing from an invalid request`() {
        val setId = testData.flashcardSet(owner)

        send(HttpMethod.POST, "", """{"name": "", "languageId": "$languageId"}""")
            .andExpect { status { isBadRequest() } }
        send(HttpMethod.PATCH, "/$setId", """{"name": "<b>Stars</b>"}""")
            .andExpect { status { isBadRequest() } }
        send(HttpMethod.PATCH, "/$setId", """{"name": "Stars", "languageId": "0"}""")
            .andExpect { status { isNotFound() } }

        assertThat(testData.number("SELECT count(*) FROM flashcard_set WHERE user_id = ?", owner.id)).isEqualTo(1)
        assertThat(row(setId)).isEqualTo("Planets|ACTIVE|$languageId")
    }

    @Test
    fun `should not show or change a set of another user`() {
        val setId = testData.flashcardSet(owner)
        val anotherUser = testData.user()

        send(HttpMethod.GET, "/$setId", by = anotherUser).andExpect { status { isForbidden() } }
        send(HttpMethod.PATCH, "/$setId", """{"name": "Stars"}""", anotherUser)
            .andExpect { status { isForbidden() } }

        assertThat(row(setId)).isEqualTo("Planets|ACTIVE|$languageId")
    }

    private fun containsIds(vararg ids: Long) =
        containsInAnyOrder(*ids.map { it.toInt() }.toTypedArray())

    private fun send(method: HttpMethod, path: String, json: String = "", by: User = owner): ResultActionsDsl =
        mockMvc.request(method, "/api/flashcard-sets$path") {
            with(user(by))
            contentType = MediaType.APPLICATION_JSON
            content = json
        }

    private fun row(setId: Long) =
        testData.text("SELECT concat_ws('|', name, status, language_id) FROM flashcard_set WHERE id = ?", setId)
}
