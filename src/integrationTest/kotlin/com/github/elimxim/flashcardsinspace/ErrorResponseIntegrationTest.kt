package com.github.elimxim.flashcardsinspace

import com.github.elimxim.flashcardsinspace.web.exception.ApiErrorCode
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.MediaType
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post

@IntegrationTest
class ErrorResponseIntegrationTest @Autowired constructor(
    private val mockMvc: MockMvc,
    private val testData: TestData,
) {
    @Test
    fun `should return 404 without a body for an unknown API path`() {
        mockMvc.get("/api/unknown") {
            with(user(testData.user()))
        }.andExpect {
            status { isNotFound() }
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
}
