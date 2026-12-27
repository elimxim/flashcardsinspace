package com.github.elimxim.flashcardsinspace.shared.web

import ch.qos.logback.classic.Logger
import ch.qos.logback.classic.spi.ILoggingEvent
import ch.qos.logback.core.read.ListAppender
import jakarta.servlet.FilterChain
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.slf4j.LoggerFactory
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse
import tools.jackson.databind.json.JsonMapper

class RequestLoggingFilterTest {

    private val filter = RequestLoggingFilter(JsonMapper())
    private val logger = LoggerFactory.getLogger(RequestLoggingFilter::class.java) as Logger
    private val appender = ListAppender<ILoggingEvent>()

    @BeforeEach
    fun setUp() {
        appender.start()
        logger.addAppender(appender)
    }

    @AfterEach
    fun tearDown() {
        logger.detachAppender(appender)
    }

    @ParameterizedTest
    @ValueSource(strings = ["/auth/signup", "/auth/login", "/auth/password-reset", "/auth/verification/code"])
    fun `should not log the body of an auth request`(path: String) {
        val message = logged(path, """{"secret":"Passw0rd!","code":"123456"}""")

        assertThat(message).contains("POST $path", "HIDDEN").doesNotContain("Passw0rd!", "123456")
    }

    @Test
    fun `should not log the body of a malformed auth request`() {
        val message = logged("/auth/login", """{"secret":"Passw0rd!"""")

        assertThat(message).contains("HIDDEN").doesNotContain("Passw0rd!")
    }

    @Test
    fun `should not log the body when the auth path is encoded`() {
        val message = logged("/auth/login", """{"secret":"Passw0rd!"}""", uri = "/%61uth/login")

        assertThat(message).contains("HIDDEN").doesNotContain("Passw0rd!")
    }

    @Test
    fun `should log the body of other requests`() {
        val message = logged("/api/flashcard-sets", """{"name":"Spanish"}""")

        assertThat(message).contains(""""name":"Spanish"""")
    }

    @ParameterizedTest
    @ValueSource(strings = ["cookie", "Cookie", "COOKIE"])
    fun `should not log cookies whatever the case of the header name`(headerName: String) {
        val headers = mapOf(headerName to "accessToken=token-value", "Origin" to "https://example.com")

        val message = logged("/api/flashcard-sets", "{}", headers = headers)

        assertThat(message).contains("https://example.com").doesNotContain("token-value")
    }

    private fun logged(
        path: String,
        body: String,
        uri: String = path,
        headers: Map<String, String> = emptyMap(),
    ): String {
        val request = MockHttpServletRequest("POST", uri).apply {
            servletPath = path
            contentType = "application/json"
            setContent(body.toByteArray())
            headers.forEach { (name, value) -> addHeader(name, value) }
        }
        val readBody = FilterChain { req, _ -> req.inputStream.readAllBytes() }

        filter.doFilter(request, MockHttpServletResponse(), readBody)

        return appender.list.single().formattedMessage
    }
}
