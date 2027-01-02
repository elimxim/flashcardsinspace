package com.github.elimxim.flashcardsinspace.auth.security

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.http.HttpHeaders
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.options
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping

private const val ORIGIN = "http://localhost:5174"

@SpringBootTest(properties = ["app.security.enabled=true", "app.security.cors.allowed-origins=$ORIGIN"])
@AutoConfigureMockMvc
class CorsTest @Autowired constructor(
    private val mockMvc: MockMvc,
    @Qualifier("requestMappingHandlerMapping")
    private val handlerMapping: RequestMappingHandlerMapping,
) {
    @Test
    fun `should allow every method that the endpoints use`() {
        val methods = handlerMapping.handlerMethods.keys.flatMap { it.methodsCondition.methods }.map { it.name }.toSet()
        assertThat(methods).contains("PATCH", "PUT")

        val refused = methods.filter { preflight(it, ORIGIN) != 200 }

        assertThat(refused).isEmpty()
    }

    @Test
    fun `should refuse an unknown origin`() {
        assertThat(preflight("PATCH", "http://example.com")).isEqualTo(403)
    }

    private fun preflight(method: String, origin: String) = mockMvc.options("/api/users") {
        header(HttpHeaders.ORIGIN, origin)
        header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, method)
    }.andReturn().response.status
}
