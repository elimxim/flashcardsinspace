package com.github.elimxim.flashcardsinspace.shared.dev

import io.mockk.every
import io.mockk.mockk
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.mock.web.MockFilterChain
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse
import org.springframework.web.HttpRequestMethodNotSupportedException
import org.springframework.web.method.HandlerMethod
import org.springframework.web.servlet.HandlerExecutionChain
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping
import kotlin.system.measureTimeMillis

class ResponseLatencyFilterTest {
    private val properties = ResponseLatencyProperties(
        enabled = true,
        defaultDelayMs = 100,
        controllers = listOf(
            ControllerLatencyProperties(
                name = "PictureController",
                delayMs = 500,
                methods = listOf(MethodLatencyProperties("fetchPicture", 3_000)),
            ),
        ),
    )
    private val liveSource = mockk<DevPropertiesLiveSource>()
    private val handlerMapping = mockk<RequestMappingHandlerMapping>()
    private val filter = ResponseLatencyFilter(handlerMapping, liveSource)

    init {
        useProperties(properties)
        every { handlerMapping.getHandler(any()) } answers {
            when (firstArg<MockHttpServletRequest>().requestURI) {
                "/picture" -> handler("fetchPicture")
                "/metadata" -> handler("getMetadata")
                "/wrong-method" -> throw HttpRequestMethodNotSupportedException("DELETE")
                else -> null
            }
        }
    }

    @Test
    fun `should find the delay of the method that answers the request`() {
        assertThat(delayMsOf("/picture")).isEqualTo(3_000)
        assertThat(delayMsOf("/metadata")).isEqualTo(500)
    }

    @Test
    fun `should use the default delay when no controller answers the request`() {
        assertThat(delayMsOf("/index.html")).isEqualTo(100)
        assertThat(delayMsOf("/wrong-method")).isEqualTo(100)
    }

    @Test
    fun `should delay nothing when it is turned off`() {
        useProperties(properties.copy(enabled = false))

        assertThat(delayMsOf("/picture")).isZero()
        assertThat(delayMsOf("/index.html")).isZero()
    }

    @Test
    fun `should use the new delay as soon as the properties change`() {
        assertThat(delayMsOf("/index.html")).isEqualTo(100)

        useProperties(properties.copy(defaultDelayMs = 200))
        assertThat(delayMsOf("/index.html")).isEqualTo(200)
    }

    @Test
    fun `should pass the request on after the delay`() {
        val request = MockHttpServletRequest("GET", "/index.html")
        val chain = MockFilterChain()

        val elapsed = measureTimeMillis { filter.doFilter(request, MockHttpServletResponse(), chain) }

        assertThat(elapsed).isGreaterThanOrEqualTo(100)
        assertThat(chain.request).isSameAs(request)
    }

    @Test
    fun `should pass the request on when it is turned off`() {
        useProperties(properties.copy(enabled = false))
        val request = MockHttpServletRequest("GET", "/picture")
        val chain = MockFilterChain()

        filter.doFilter(request, MockHttpServletResponse(), chain)

        assertThat(chain.request).isSameAs(request)
    }

    private fun delayMsOf(uri: String) = filter.delayMsOf(MockHttpServletRequest("GET", uri))

    private fun useProperties(responseLatency: ResponseLatencyProperties) {
        every { liveSource.properties } returns DevProperties(responseLatency)
    }

    private fun handler(method: String) = HandlerExecutionChain(HandlerMethod(PictureController(), method))

    @Suppress("unused")
    private class PictureController {
        fun fetchPicture() = Unit
        fun getMetadata() = Unit
    }
}
