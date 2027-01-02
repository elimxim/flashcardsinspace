package com.github.elimxim.flashcardsinspace.user

import com.github.elimxim.flashcardsinspace.shared.exception.HttpInvalidRequestFieldsException
import com.github.elimxim.flashcardsinspace.shared.validation.RequestValidator
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest

@SpringBootTest
class UserUpdateRequestValidatorTest {
    @Autowired
    lateinit var validator: RequestValidator

    @Test
    fun `should pass validation if request is valid`() {
        val longestName = "Nova_42-x ".repeat(7).take(64)

        assertThat(validate(UserUpdateRequest(name = "Stacy", languageId = "2")))
            .isEqualTo(ValidUserUpdateRequest("Stacy", 2L))
        assertThat(validate(UserUpdateRequest(name = longestName)).name).isEqualTo(longestName)
    }

    @Test
    fun `should leave out the values that are not sent`() {
        assertThat(validate(UserUpdateRequest(name = "Stacy"))).isEqualTo(ValidUserUpdateRequest("Stacy", null))
        assertThat(validate(UserUpdateRequest(languageId = "2"))).isEqualTo(ValidUserUpdateRequest(null, 2L))
        assertThat(validate(UserUpdateRequest())).isEqualTo(ValidUserUpdateRequest(null, null))
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "   ", "Stacy!", "<b>Stacy</b>"])
    fun `should fail validation if name is blank or has forbidden characters`(name: String) {
        assertInvalid(UserUpdateRequest(name = name), "name")
    }

    @Test
    fun `should fail validation if name is too long`() {
        assertInvalid(UserUpdateRequest(name = "S".repeat(65)), "name")
    }

    @ParameterizedTest
    @ValueSource(strings = ["", " ", "abc", "-1"])
    fun `should fail validation if languageId is not a number`(languageId: String) {
        assertInvalid(UserUpdateRequest(languageId = languageId), "languageId")
    }

    private fun validate(request: UserUpdateRequest) = validator.validate(request, UserUpdateRequest::toValid)

    private fun assertInvalid(request: UserUpdateRequest, field: String) {
        val exception = assertThrows<HttpInvalidRequestFieldsException> { validate(request) }

        assertThat(exception.fields).containsExactly(field)
    }
}
