package com.github.elimxim.flashcardsinspace.language

import com.github.elimxim.flashcardsinspace.IntegrationTest
import com.github.elimxim.flashcardsinspace.TestData
import org.hamcrest.Matchers.hasItem
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpHeaders
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get

@IntegrationTest
class LanguageIntegrationTest @Autowired constructor(
    private val mockMvc: MockMvc,
    private val testData: TestData,
) {
    @Test
    fun `should return all languages without a login`() {
        val count = testData.number("SELECT count(*) FROM language").toInt()
        val spanishId = testData.number("SELECT id FROM language WHERE code = 'es'").toInt()

        mockMvc.get("/api-public/languages").andExpect {
            status { isOk() }
            header { string(HttpHeaders.CACHE_CONTROL, "max-age=2592000, public") }
            jsonPath("$.length()") { value(count) }
            jsonPath("$") { value(hasItem(mapOf("id" to spanishId, "name" to "Spanish", "code" to "es"))) }
        }
    }
}
