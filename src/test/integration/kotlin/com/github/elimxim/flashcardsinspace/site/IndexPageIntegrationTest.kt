package com.github.elimxim.flashcardsinspace.site

import com.github.elimxim.flashcardsinspace.IntegrationTest
import com.github.elimxim.flashcardsinspace.auth.token.ACCESS_TOKEN_COOKIE
import jakarta.servlet.http.Cookie
import org.hamcrest.Matchers.containsString
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.MockMvc

/** The pages come from `static/index.html` of the test resources, as the frontend isn't built for these tests */
@IntegrationTest
class IndexPageIntegrationTest @Autowired constructor(
    private val mockMvc: MockMvc,
) {
    @ParameterizedTest
    @ValueSource(strings = ["/", "/login", "/control-panel"])
    fun `should open a page without a login`(path: String) {
        listOf(null, Cookie(ACCESS_TOKEN_COOKIE, "broken")).forEach { cookie ->
            mockMvc.get(path) {
                cookie?.let { cookie(it) }
            }.andExpect {
                status { isOk() }
                content { contentTypeCompatibleWith(MediaType.TEXT_HTML) }
                content { string(containsString("<div id=\"app\">")) }
            }
        }
    }

    @Test
    fun `should give a public page its own title and address`() {
        mockMvc.get("/website-guide").andExpect {
            content { string(containsString("<title>In-Depth Tutorial | Flashcards in Space</title>")) }
            content { string(containsString("href=\"https://flashcardsinspace.com/website-guide\"")) }
        }
    }

    @ParameterizedTest
    @ValueSource(strings = ["/unknown", "/website-guide/extra", "/assets/unknown.js"])
    fun `should return 404 for an unknown page`(path: String) {
        mockMvc.get(path).andExpect { status { isNotFound() } }
    }
}
