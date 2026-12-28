package com.github.elimxim.flashcardsinspace.shared.exception

import com.github.elimxim.flashcardsinspace.IntegrationTest
import com.github.elimxim.flashcardsinspace.TestData
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.multipart
import org.springframework.test.web.servlet.patch
import org.springframework.test.web.servlet.post

@IntegrationTest
class ErrorResponseIntegrationTest @Autowired constructor(
    private val mockMvc: MockMvc,
    private val testData: TestData,
) {
    @Test
    fun `should return 403 without a body for an API path without a security rule`() {
        mockMvc.get("/api/unknown") {
            with(user(testData.user()))
        }.andExpect {
            status { isForbidden() }
            content { string("") }
        }
    }

    @Test
    fun `should return the error body for an invalid request`() {
        mockMvc.post("/api/flashcard-sets") {
            with(user(testData.user()))
            contentType = MediaType.APPLICATION_JSON
            content = """{"name": ""}"""
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.timestamp") { isString() }
            jsonPath("$.statusCode") { value(400) }
            jsonPath("$.statusError") { value("Bad Request") }
            jsonPath("$.errorCode") { value(ApiErrorCode.IRF400.name) }
        }
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "{\"name\": ", "[1]"])
    fun `should return 400 for JSON that can't be read`(json: String) {
        mockMvc.post("/api/flashcard-sets") {
            with(user(testData.user()))
            contentType = MediaType.APPLICATION_JSON
            content = json
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.errorCode") { value(ApiErrorCode.IRF400.name) }
        }
    }

    @Test
    fun `should return 400 for a number that is too big`() {
        val user = testData.user()
        val setId = testData.flashcardSet(user)
        val number = "9".repeat(19)

        listOf(
            "/api/flashcard-sets" to """{"name": "Planets", "languageId": "$number"}""",
            "/api/flashcard-sets/$setId/review-sessions" to """{"type": "QUIZ", "chronodayId": "1",
                "metadata": {"type": "QUIZ", "currRoundFlashcardIds": ["$number"]}}""",
        ).forEach { (path, json) ->
            mockMvc.post(path) {
                with(user(user))
                contentType = MediaType.APPLICATION_JSON
                content = json
            }.andExpect {
                status { isBadRequest() }
                jsonPath("$.errorCode") { value(ApiErrorCode.IRF400.name) }
            }
        }
    }

    @ParameterizedTest
    @ValueSource(strings = ["sort=unknown", "page=2000000000&size=2000"])
    fun `should return 400 for a page that can't be loaded`(query: String) {
        val user = testData.user()
        val setId = testData.flashcardSet(user)
        val taskId = testData.launchTask(setId)

        listOf("flashcards", "tasks/$taskId/runs").forEach { path ->
            mockMvc.get("/api/flashcard-sets/$setId/$path?$query") {
                with(user(user))
            }.andExpect {
                status { isBadRequest() }
                jsonPath("$.errorCode") { value(ApiErrorCode.IRF400.name) }
            }
        }
    }

    @Test
    fun `should return 400 when the file is missing`() {
        val user = testData.user()
        val setId = testData.flashcardSet(user)
        val flashcardId = testData.flashcards(setId, count = 1).single()

        mockMvc.multipart("/api/flashcard-sets/$setId/flashcards/$flashcardId/audio") {
            with(user(user))
            param("side", "FRONT")
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.errorCode") { value(ApiErrorCode.IRF400.name) }
        }
    }

    @Test
    fun `should return 405 with the allowed methods for a wrong method`() {
        mockMvc.patch("/api/flashcard-sets") {
            with(user(testData.user()))
        }.andExpect {
            status { isMethodNotAllowed() }
            header { exists(HttpHeaders.ALLOW) }
            content { string("") }
        }
    }

    @Test
    fun `should return 415 for a wrong content type`() {
        mockMvc.post("/api/flashcard-sets") {
            with(user(testData.user()))
            contentType = MediaType.TEXT_PLAIN
            content = "name"
        }.andExpect {
            status { isUnsupportedMediaType() }
            content { string("") }
        }
    }
}
