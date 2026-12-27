package com.github.elimxim.flashcardsinspace.service.validation

import com.github.elimxim.flashcardsinspace.shared.exception.HttpInvalidRequestFieldsException
import com.github.elimxim.flashcardsinspace.shared.validation.RequestValidator
import com.github.elimxim.flashcardsinspace.web.dto.FlashcardId
import com.github.elimxim.flashcardsinspace.web.dto.FlashcardLaunchRequest
import com.github.elimxim.flashcardsinspace.web.dto.toValid
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest

@SpringBootTest
class FlashcardLaunchRequestValidatorTest {
    @Autowired
    lateinit var validator: RequestValidator

    @Test
    fun `should pass validation if request is valid`() {
        val request = request("1", "2", "3")

        val validRequest = validator.validate(request, FlashcardLaunchRequest::toValid)

        assertThat(validRequest.ids).containsExactly(1L, 2L, 3L)
    }

    @Test
    fun `should drop repeated ids`() {
        val request = request("1", "2", "1")

        val validRequest = validator.validate(request, FlashcardLaunchRequest::toValid)

        assertThat(validRequest.ids).containsExactly(1L, 2L)
    }

    @Test
    fun `should fail validation if ids is null`() {
        val request = FlashcardLaunchRequest(ids = null)

        val exception = assertThrows<HttpInvalidRequestFieldsException> {
            validator.validate(request, FlashcardLaunchRequest::toValid)
        }

        assertThat(exception.fields).containsExactly("ids")
    }

    @Test
    fun `should fail validation if ids is empty`() {
        val request = FlashcardLaunchRequest(ids = emptyList())

        val exception = assertThrows<HttpInvalidRequestFieldsException> {
            validator.validate(request, FlashcardLaunchRequest::toValid)
        }

        assertThat(exception.fields).containsExactly("ids")
    }

    @Test
    fun `should fail validation if an id is not numeric`() {
        val request = request("1", "abc")

        val exception = assertThrows<HttpInvalidRequestFieldsException> {
            validator.validate(request, FlashcardLaunchRequest::toValid)
        }

        assertThat(exception.fields).containsExactly("id")
    }

    private fun request(vararg ids: String) = FlashcardLaunchRequest(
        ids = ids.map { FlashcardId(it) },
    )
}
