package com.github.elimxim.flashcardsinspace.service.validation

import com.github.elimxim.flashcardsinspace.entity.ChronodayStatus
import com.github.elimxim.flashcardsinspace.shared.exception.HttpInvalidRequestFieldsException
import com.github.elimxim.flashcardsinspace.shared.validation.RequestValidator
import com.github.elimxim.flashcardsinspace.web.dto.ChronoBulkUpdateRequest
import com.github.elimxim.flashcardsinspace.web.dto.ChronodayId
import com.github.elimxim.flashcardsinspace.web.dto.toValid
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest

@SpringBootTest
class ChronoBulkUpdateRequestValidatorTest {
    @Autowired
    private lateinit var validator: RequestValidator

    @Test
    fun `should pass validation if request is valid`() {
        val request = validRequest()

        val validRequest = validator.validate(request, ChronoBulkUpdateRequest::toValid)

        assertThat(validRequest.ids).containsExactly(1L, 2L, 3L)
        assertThat(validRequest.status).isEqualTo(ChronodayStatus.IN_PROGRESS)
    }

    @Test
    fun `should fail validation if ids is empty`() {
        val request = validRequest().apply {
            ids = emptyList()
        }

        val exception = assertThrows<HttpInvalidRequestFieldsException> {
            validator.validate(request, ChronoBulkUpdateRequest::toValid)
        }

        assertThat(exception.fields).containsExactly("ids")
    }

    @Test
    fun `should fail validation if ids contains non-numeric value`() {
        val request = validRequest().apply {
            ids = listOf(
                ChronodayId("1"),
                ChronodayId("abc"),
                ChronodayId("3"),
            )
        }

        val exception = assertThrows<HttpInvalidRequestFieldsException> {
            validator.validate(request, ChronoBulkUpdateRequest::toValid)
        }

        assertThat(exception.fields).containsExactly("id")
    }

    @Test
    fun `should fail validation if status is null`() {
        val request = validRequest().apply {
            status = null
        }

        val exception = assertThrows<HttpInvalidRequestFieldsException> {
            validator.validate(request, ChronoBulkUpdateRequest::toValid)
        }

        assertThat(exception.fields).containsExactly("status")
    }

    @Test
    fun `should fail validation if status is blank`() {
        val request = validRequest().apply {
            status = " "
        }

        val exception = assertThrows<HttpInvalidRequestFieldsException> {
            validator.validate(request, ChronoBulkUpdateRequest::toValid)
        }

        assertThat(exception.fields).containsExactly("status")
    }

    @Test
    fun `should fail validation if status is invalid`() {
        val request = validRequest().apply {
            status = "INVALID_STATUS"
        }

        val exception = assertThrows<HttpInvalidRequestFieldsException> {
            validator.validate(request, ChronoBulkUpdateRequest::toValid)
        }

        assertThat(exception.fields).containsExactly("status")
    }

    @Test
    fun `should fail validation if all fields are invalid`() {
        val request = validRequest().apply {
            ids = listOf(
                ChronodayId("a")
            )
            status = ""
        }

        val exception = assertThrows<HttpInvalidRequestFieldsException> {
            validator.validate(request, ChronoBulkUpdateRequest::toValid)
        }

        assertThat(exception.fields).containsExactlyInAnyOrder("id", "status")
    }

    private fun validRequest(): ChronoBulkUpdateRequest {
        return ChronoBulkUpdateRequest().apply {
            ids = listOf(
                ChronodayId("1"),
                ChronodayId("2"),
                ChronodayId("3"),
            )
            status = "IN_PROGRESS"
        }
    }
}
