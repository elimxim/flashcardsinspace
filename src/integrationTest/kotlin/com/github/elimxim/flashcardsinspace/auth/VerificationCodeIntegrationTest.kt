package com.github.elimxim.flashcardsinspace.auth

import com.github.elimxim.flashcardsinspace.entity.VerificationType
import com.github.elimxim.flashcardsinspace.IntegrationTest
import com.github.elimxim.flashcardsinspace.TestData
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.post

@IntegrationTest
class VerificationCodeIntegrationTest @Autowired constructor(
    private val mockMvc: MockMvc,
    private val testData: TestData,
) {
    @Test
    fun `should find the user by an email in capital letters`() {
        val user = testData.user()
        val type = VerificationType.PASSWORD_RESET_REQUEST.name

        mockMvc.post("/auth/verification/request") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"email": " ${user.email.uppercase()} ", "type": "$type"}"""
        }.andExpect {
            status { isOk() }
            jsonPath("$.type") { value(type) }
        }
    }
}
