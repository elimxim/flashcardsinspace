package com.github.elimxim.flashcardsinspace.shared.validation

import com.github.elimxim.flashcardsinspace.tasks.UserTaskStatus
import com.github.elimxim.flashcardsinspace.tasks.engine.UserTaskRunStatus
import jakarta.validation.Validation
import jakarta.validation.ValidationException
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

@Suppress("unused") // the validator reads the properties
class EnumValidatorTest {
    private class Request(
        @field:ValidEnum(UserTaskRunStatus::class)
        val status: String?,
    )

    private class ListRequest(
        val statuses: List<@ValidEnum(UserTaskRunStatus::class) String>?,
    )

    object FailedRun : EnumExclusion(UserTaskRunStatus.FAILED)

    private class ExcludingRequest(
        @field:ValidEnum(UserTaskRunStatus::class, exclude = [FailedRun::class])
        val status: String?,
    )

    object ValueOfAnotherEnum : EnumExclusion(UserTaskStatus.ARCHIVED)

    private class WrongRequest(
        @field:ValidEnum(UserTaskRunStatus::class, exclude = [ValueOfAnotherEnum::class])
        val status: String?,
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
    fun `should refuse an excluded value and not name it as allowed`() {
        val violations = validator.validate(ExcludingRequest(UserTaskRunStatus.FAILED.name))

        assertThat(violations.map { it.message }).containsExactly("FAILED is not one of SUCCEEDED, SKIPPED")
        assertThat(validator.validate(ExcludingRequest(UserTaskRunStatus.SKIPPED.name))).isEmpty()
    }

    @Test
    fun `should not allow to exclude a value of another enum`() {
        val exception = assertThrows<ValidationException> {
            validator.validate(WrongRequest(UserTaskRunStatus.SKIPPED.name))
        }

        assertThat(exception).hasRootCauseInstanceOf(IllegalArgumentException::class.java)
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
