package com.github.elimxim.flashcardsinspace.service.validation

import com.github.elimxim.flashcardsinspace.shared.exception.HttpInvalidRequestFieldsException
import com.github.elimxim.flashcardsinspace.shared.validation.RequestValidator
import com.github.elimxim.flashcardsinspace.web.dto.FlashcardBulkCreationRequest
import com.github.elimxim.flashcardsinspace.web.dto.FlashcardCreationRequest
import com.github.elimxim.flashcardsinspace.web.dto.toValid
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest

@SpringBootTest
class FlashcardBulkCreationRequestValidatorTest {
    @Autowired
    lateinit var validator: RequestValidator

    @Test
    fun `should pass validation if request is valid`() {
        val request = validRequest()

        val validRequest = validator.validate(request, FlashcardBulkCreationRequest::toValid)

        assertThat(validRequest.requests).hasSize(2)
        assertThat(validRequest.requests[0].frontSide).isEqualTo("Front 1")
        assertThat(validRequest.requests[0].backSide).isEqualTo("Back 1")
        assertThat(validRequest.requests[1].frontSide).isEqualTo("Front 2")
        assertThat(validRequest.requests[1].backSide).isEqualTo("Back 2")
    }

    @Test
    fun `should fail validation if requests list is null`() {
        val request = FlashcardBulkCreationRequest(requests = null)

        val exception = assertThrows<HttpInvalidRequestFieldsException> {
            validator.validate(request, FlashcardBulkCreationRequest::toValid)
        }

        assertThat(exception.fields).containsExactly("requests")
    }

    @Test
    fun `should fail validation if requests list is empty`() {
        val request = FlashcardBulkCreationRequest(requests = emptyList())

        val exception = assertThrows<HttpInvalidRequestFieldsException> {
            validator.validate(request, FlashcardBulkCreationRequest::toValid)
        }

        assertThat(exception.fields).containsExactly("requests")
    }

    @Test
    fun `should pass validation if an item has null frontSide (picture-only side)`() {
        // Text may be null when the side carries a picture instead (picture XOR text).
        val request = FlashcardBulkCreationRequest(
            requests = listOf(
                FlashcardCreationRequest(
                    frontSide = null,
                    backSide = "Back",
                    stage = "S1",
                    creationDate = "2025-01-01",
                )
            )
        )

        val validRequest = validator.validate(request, FlashcardBulkCreationRequest::toValid)

        assertThat(validRequest.requests).hasSize(1)
        assertThat(validRequest.requests[0].frontSide).isNull()
    }

    @Test
    fun `should pass validation if an item has blank backSide (picture-only side)`() {
        // Text may be blank/null when the side carries a picture instead (picture XOR text).
        val request = FlashcardBulkCreationRequest(
            requests = listOf(
                FlashcardCreationRequest(
                    frontSide = "Front",
                    backSide = "   ",
                    stage = "S1",
                    creationDate = "2025-01-01",
                )
            )
        )

        val validRequest = validator.validate(request, FlashcardBulkCreationRequest::toValid)

        assertThat(validRequest.requests).hasSize(1)
        assertThat(validRequest.requests[0].backSide).isEqualTo("   ")
    }

    @Test
    fun `should fail validation if an item frontSide exceeds 512 characters`() {
        val request = FlashcardBulkCreationRequest(
            requests = listOf(
                FlashcardCreationRequest(
                    frontSide = "a".repeat(513),
                    backSide = "Back",
                    stage = "S1",
                    creationDate = "2025-01-01",
                )
            )
        )

        val exception = assertThrows<HttpInvalidRequestFieldsException> {
            validator.validate(request, FlashcardBulkCreationRequest::toValid)
        }

        assertThat(exception.fields).containsExactly("frontSide")
    }

    @Test
    fun `should fail validation if an item backSide exceeds 512 characters`() {
        val request = FlashcardBulkCreationRequest(
            requests = listOf(
                FlashcardCreationRequest(
                    frontSide = "Front",
                    backSide = "b".repeat(513),
                    stage = "S1",
                    creationDate = "2025-01-01",
                )
            )
        )

        val exception = assertThrows<HttpInvalidRequestFieldsException> {
            validator.validate(request, FlashcardBulkCreationRequest::toValid)
        }

        assertThat(exception.fields).containsExactly("backSide")
    }

    private fun validRequest() = FlashcardBulkCreationRequest(
        requests = listOf(
            FlashcardCreationRequest(
                frontSide = "Front 1",
                backSide = "Back 1",
                stage = "S1",
                creationDate = "2025-01-01",
            ),
            FlashcardCreationRequest(
                frontSide = "Front 2",
                backSide = "Back 2",
                stage = "S1",
                creationDate = "2025-01-01",
            ),
        )
    )
}
