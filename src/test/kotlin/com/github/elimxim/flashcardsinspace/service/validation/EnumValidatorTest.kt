package com.github.elimxim.flashcardsinspace.service.validation

import com.github.elimxim.flashcardsinspace.entity.UserTaskRunStatus
import jakarta.validation.Validation
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class EnumValidatorTest {
    private class Request(
        @field:ValidEnum(UserTaskRunStatus::class)
        val status: String?,
    )

    private class ListRequest(
        val statuses: List<@ValidEnum(UserTaskRunStatus::class) String>?,
    )

    private val validator = Validation.buildDefaultValidatorFactory().validator

    @Test
    fun `should accept a name of the enum or null`() {
        assertThat(validator.validate(Request("SKIPPED"))).isEmpty()
        assertThat(validator.validate(Request(null))).isEmpty()
    }

    @Test
    fun `should name the rejected value and the allowed ones`() {
        val violations = validator.validate(Request("DONE"))

        assertThat(violations.map { it.message }).containsExactly("DONE is not one of SUCCEEDED, SKIPPED, FAILED")
    }

    @Test
    fun `should not read the rejected value as a template`() {
        val violations = validator.validate(Request("\${1 + 1} {allowed}"))

        assertThat(violations.map { it.message })
            .containsExactly("\${1 + 1} {allowed} is not one of SUCCEEDED, SKIPPED, FAILED")
    }

    @Test
    fun `should check every element of a list`() {
        val violations = validator.validate(ListRequest(listOf("SKIPPED", "DONE", "FAILED")))

        assertThat(violations.map { it.message }).containsExactly("DONE is not one of SUCCEEDED, SKIPPED, FAILED")
        assertThat(validator.validate(ListRequest(null))).isEmpty()
    }
}
