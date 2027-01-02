package com.github.elimxim.flashcardsinspace.shared.dev

import io.mockk.every
import io.mockk.mockk
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.boot.test.system.CapturedOutput
import org.springframework.boot.test.system.OutputCaptureExtension
import org.springframework.web.method.HandlerMethod
import org.springframework.web.servlet.mvc.method.RequestMappingInfo
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping

@ExtendWith(OutputCaptureExtension::class)
class ResponseLatencyPropertiesCheckerTest {
    private val handlerMapping = mockk<RequestMappingHandlerMapping> {
        every { handlerMethods } returns mapOf(
            mockk<RequestMappingInfo>() to HandlerMethod(PictureController(), "fetchPicture"),
        )
    }
    private val checker = ResponseLatencyPropertiesChecker(handlerMapping)

    @Test
    fun `should warn about an unknown controller`(output: CapturedOutput) {
        check(ControllerLatencyProperties("PicturesController"))

        assertThat(output).containsOnlyOnce("there is no controller or method PicturesController")
    }

    @Test
    fun `should warn about an unknown method of a known controller`(output: CapturedOutput) {
        check(controllerWithMethods("PictureController", "fetchPicture", "fetchNothing"))

        assertThat(output).containsOnlyOnce("there is no controller or method")
        assertThat(output).contains("there is no controller or method PictureController#fetchNothing")
    }

    @Test
    fun `should not warn about known controllers and methods`(output: CapturedOutput) {
        check(controllerWithMethods("PictureController", "fetchPicture"))

        assertThat(output).doesNotContain("there is no controller or method")
    }

    private fun check(controller: ControllerLatencyProperties) =
        checker.onLoad(DevProperties(ResponseLatencyProperties(controllers = listOf(controller))))

    private fun controllerWithMethods(name: String, vararg methods: String) =
        ControllerLatencyProperties(name, methods = methods.map { MethodLatencyProperties(it) })

    @Suppress("unused")
    private class PictureController {
        fun fetchPicture() = Unit
    }
}
