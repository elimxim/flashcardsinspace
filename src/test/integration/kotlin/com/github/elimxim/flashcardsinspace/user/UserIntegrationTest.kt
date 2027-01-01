package com.github.elimxim.flashcardsinspace.user

import com.github.elimxim.flashcardsinspace.IntegrationTest
import com.github.elimxim.flashcardsinspace.TestData
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.MediaType
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.patch
import org.springframework.test.web.servlet.put

@IntegrationTest
class UserIntegrationTest @Autowired constructor(
    private val mockMvc: MockMvc,
    private val testData: TestData,
) {
    private val stacy = testData.user()
    private val anotherUser = testData.user()

    @Test
    fun `should return the current user without the password`() {
        mockMvc.get("/api/users/me") { with(user(stacy)) }.andExpect {
            status { isOk() }
            jsonPath("$.id") { value(stacy.id) }
            jsonPath("$.email") { value(stacy.email) }
            jsonPath("$.name") { value("Stacy") }
            jsonPath("$.roles[0]") { value("ASTRONAUT") }
            jsonPath("$.timezone") { value("UTC") }
            jsonPath("$.languageId") { value(stacy.language.id) }
            jsonPath("$.secret") { doesNotExist() }
            jsonPath("$.password") { doesNotExist() }
        }
    }

    @Test
    fun `should save the name and the language of the current user only`() {
        val anotherUserRow = row(anotherUser)
        val languageId = testData.number("SELECT max(id) FROM language")
        assertThat(languageId).isNotEqualTo(stacy.language.id)

        patch("/api/users", """{"name": "Anastasia", "languageId": "$languageId"}""").andExpect {
            status { isOk() }
            jsonPath("$.name") { value("Anastasia") }
            jsonPath("$.languageId") { value(languageId) }
        }

        assertThat(row(stacy)).isEqualTo("Anastasia|$languageId|UTC")
        assertThat(row(anotherUser)).isEqualTo(anotherUserRow)
    }

    @Test
    fun `should keep the values that are not sent`() {
        val languageId = testData.number("SELECT max(id) FROM language")

        patch("/api/users", """{"languageId": "$languageId"}""").andExpect { status { isOk() } }
        assertThat(row(stacy)).isEqualTo("Stacy|$languageId|UTC")

        patch("/api/users", """{"name": "Anastasia"}""").andExpect { status { isOk() } }
        assertThat(row(stacy)).isEqualTo("Anastasia|$languageId|UTC")
    }

    @Test
    fun `should save the timezone of the current user only`() {
        val anotherUserRow = row(anotherUser)

        put("/api/users/me/timezone", """{"timezone": "Asia/Tokyo"}""").andExpect {
            status { isOk() }
            jsonPath("$.timezone") { value("Asia/Tokyo") }
        }

        assertThat(row(stacy)).isEqualTo("Stacy|${stacy.language.id}|Asia/Tokyo")
        assertThat(row(anotherUser)).isEqualTo(anotherUserRow)
    }

    @Test
    fun `should save nothing from an invalid request`() {
        val rowBefore = row(stacy)

        patch("/api/users", """{"name": "<b>Stacy</b>", "languageId": "${stacy.language.id}"}""")
            .andExpect { status { isBadRequest() } }
        patch("/api/users", """{"name": " "}""")
            .andExpect { status { isBadRequest() } }
        patch("/api/users", """{"name": "Anastasia", "languageId": "0"}""")
            .andExpect { status { isNotFound() } }
        put("/api/users/me/timezone", """{"timezone": "Mars/Olympus"}""")
            .andExpect { status { isBadRequest() } }

        assertThat(row(stacy)).isEqualTo(rowBefore)
    }

    private fun patch(url: String, json: String): ResultActionsDsl = mockMvc.patch(url) {
        with(user(stacy))
        contentType = MediaType.APPLICATION_JSON
        content = json
    }

    private fun put(url: String, json: String): ResultActionsDsl = mockMvc.put(url) {
        with(user(stacy))
        contentType = MediaType.APPLICATION_JSON
        content = json
    }

    private fun row(user: User) = testData.text(
        "SELECT concat_ws('|', name, language_id, timezone) FROM astro_user WHERE id = ?", user.id
    )
}
