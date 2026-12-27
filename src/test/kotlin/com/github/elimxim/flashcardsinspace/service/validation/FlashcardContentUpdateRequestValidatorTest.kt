package com.github.elimxim.flashcardsinspace.service.validation

import com.github.elimxim.flashcardsinspace.shared.exception.HttpInvalidRequestFieldsException
import com.github.elimxim.flashcardsinspace.shared.validation.RequestValidator
import com.github.elimxim.flashcardsinspace.web.dto.FlashcardContentUpdateRequest
import com.github.elimxim.flashcardsinspace.web.dto.toValid
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest

@SpringBootTest
class FlashcardContentUpdateRequestValidatorTest {
    @Autowired
    private lateinit var validator: RequestValidator

    @Test
    fun `should pass validation if request is valid`() {
        val request = FlashcardContentUpdateRequest(frontSide = "front", backSide = "back")

        val validRequest = validator.validate(request, FlashcardContentUpdateRequest::toValid)

        assertThat(validRequest.frontSide).isEqualTo("front")
        assertThat(validRequest.backSide).isEqualTo("back")
    }

    @Test
    fun `should fail validation if a side is too long`() {
        val request = FlashcardContentUpdateRequest(frontSide = "a".repeat(513), backSide = "b".repeat(513))

        val exception = assertThrows<HttpInvalidRequestFieldsException> {
            validator.validate(request, FlashcardContentUpdateRequest::toValid)
        }

        assertThat(exception.fields).containsExactlyInAnyOrder("frontSide", "backSide")
    }
}
