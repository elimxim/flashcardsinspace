package com.github.elimxim.flashcardsinspace.service.validation

import com.github.elimxim.flashcardsinspace.shared.exception.HttpInvalidRequestFieldsException
import com.github.elimxim.flashcardsinspace.shared.validation.RequestValidator
import com.github.elimxim.flashcardsinspace.web.dto.UserTimezoneUpdateRequest
import com.github.elimxim.flashcardsinspace.web.dto.toValid
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.NullAndEmptySource
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import kotlin.test.Test

@SpringBootTest
class UserTimezoneUpdateRequestValidatorTest {
    @Autowired
    lateinit var validator: RequestValidator

    @Test
    fun `should pass validation if timezone is valid`() {
        val request = UserTimezoneUpdateRequest(timezone = "Asia/Tokyo")

        val validRequest = validator.validate(request, UserTimezoneUpdateRequest::toValid)

        assertThat(validRequest.timezone).isEqualTo("Asia/Tokyo")
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = ["Mars/Olympus_Mons", "not a zone"])
    fun `should fail validation if timezone is missing or unknown`(timezone: String?) {
        val request = UserTimezoneUpdateRequest(timezone = timezone)

        val exception = assertThrows<HttpInvalidRequestFieldsException> {
            validator.validate(request, UserTimezoneUpdateRequest::toValid)
        }

        assertThat(exception.fields).containsExactly("timezone")
    }

    @Test
    fun `should escape the invalid value it logs`() {
        val request = UserTimezoneUpdateRequest(timezone = "Fake/Zone\nINFO forged log line")

        val exception = assertThrows<HttpInvalidRequestFieldsException> {
            validator.validate(request, UserTimezoneUpdateRequest::toValid)
        }

        assertThat(exception.message).contains("Fake/Zone\\nINFO forged log line")
        assertThat(exception.message).doesNotContain("\n")
    }
}
