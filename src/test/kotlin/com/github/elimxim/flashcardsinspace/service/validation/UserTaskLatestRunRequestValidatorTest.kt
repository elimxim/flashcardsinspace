package com.github.elimxim.flashcardsinspace.service.validation

import com.github.elimxim.flashcardsinspace.entity.UserTaskRunStatus
import com.github.elimxim.flashcardsinspace.entity.UserTaskType
import com.github.elimxim.flashcardsinspace.shared.exception.HttpInvalidRequestFieldsException
import com.github.elimxim.flashcardsinspace.shared.validation.RequestValidator
import com.github.elimxim.flashcardsinspace.web.dto.UserTaskLatestRunRequest
import com.github.elimxim.flashcardsinspace.web.dto.toValid
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest

@SpringBootTest
class UserTaskLatestRunRequestValidatorTest {
    @Autowired
    lateinit var validator: RequestValidator

    @Test
    fun `should pass validation with a type and a status`() {
        val request = UserTaskLatestRunRequest(type = "FLASHCARDS_LAUNCH", status = "SUCCEEDED")

        val validRequest = validator.validate(request, UserTaskLatestRunRequest::toValid)

        assertThat(validRequest.type).isEqualTo(UserTaskType.FLASHCARDS_LAUNCH)
        assertThat(validRequest.status).isEqualTo(UserTaskRunStatus.SUCCEEDED)
    }

    @Test
    fun `should fail validation if type is null`() {
        val request = UserTaskLatestRunRequest(type = null, status = "SUCCEEDED")

        val exception = assertThrows<HttpInvalidRequestFieldsException> {
            validator.validate(request, UserTaskLatestRunRequest::toValid)
        }

        assertThat(exception.fields).containsExactly("type")
    }

    @Test
    fun `should fail validation if type is unknown`() {
        val request = UserTaskLatestRunRequest(type = "LAUNCH", status = "SUCCEEDED")

        val exception = assertThrows<HttpInvalidRequestFieldsException> {
            validator.validate(request, UserTaskLatestRunRequest::toValid)
        }

        assertThat(exception.fields).containsExactly("type")
    }

    @Test
    fun `should fail validation if status is null`() {
        val request = UserTaskLatestRunRequest(type = "FLASHCARDS_LAUNCH", status = null)

        val exception = assertThrows<HttpInvalidRequestFieldsException> {
            validator.validate(request, UserTaskLatestRunRequest::toValid)
        }

        assertThat(exception.fields).containsExactly("status")
    }

    @Test
    fun `should fail validation if status is unknown`() {
        val request = UserTaskLatestRunRequest(type = "FLASHCARDS_LAUNCH", status = "DONE")

        val exception = assertThrows<HttpInvalidRequestFieldsException> {
            validator.validate(request, UserTaskLatestRunRequest::toValid)
        }

        assertThat(exception.fields).containsExactly("status")
        assertThat(exception.message).contains("DONE is not one of SUCCEEDED, SKIPPED, FAILED")
    }
}
