package com.github.elimxim.flashcardsinspace.config

import com.github.elimxim.flashcardsinspace.service.task.UserTaskLimits
import com.github.elimxim.flashcardsinspace.service.task.UserTaskProperties
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.validation.BeanPropertyBindingResult

class UserTaskPropertiesValidatorTest {
    private val validator = UserTaskPropertiesValidator()

    @Test
    fun `should accept the defaults`() {
        assertThat(rejectedFields(UserTaskProperties())).isEmpty()
    }

    @Test
    fun `should accept a step that splits an hour`() {
        assertThat(rejectedFields(UserTaskProperties(scheduleStepMinutes = 15, retryDelayMinutes = listOf(15)))).isEmpty()
    }

    @Test
    fun `should refuse a step that doesn't split an hour or isn't positive`() {
        listOf(0, -10, 7, 45, 60).forEach { step ->
            assertThat(rejectedFields(UserTaskProperties(scheduleStepMinutes = step, retryDelayMinutes = listOf(10))))
                .describedAs("step $step")
                .contains("scheduleStepMinutes")
        }
    }

    @Test
    fun `should refuse numbers that aren't positive`() {
        val properties = UserTaskProperties(
            minScheduleGapMinutes = 0,
            maxParallelRuns = -1,
            maxAttempts = 0,
            flashcardsLaunch = UserTaskLimits(maxPerDay = 0),
        )

        assertThat(rejectedFields(properties)).containsExactlyInAnyOrder(
            "minScheduleGapMinutes",
            "maxParallelRuns",
            "maxAttempts",
            "flashcardsLaunch.maxPerDay",
        )
    }

    @Test
    fun `should refuse retries without delays, or with delays that aren't positive`() {
        assertThat(rejectedFields(UserTaskProperties(retryDelayMinutes = emptyList()))).containsExactly("retryDelayMinutes")
        assertThat(rejectedFields(UserTaskProperties(retryDelayMinutes = listOf(10, 0)))).containsExactly("retryDelayMinutes")
        assertThat(rejectedFields(UserTaskProperties(retryDelayMinutes = listOf(-10)))).containsExactly("retryDelayMinutes")
    }

    @Test
    fun `should need no delays without retries`() {
        assertThat(rejectedFields(UserTaskProperties(maxAttempts = 1, retryDelayMinutes = emptyList()))).isEmpty()
    }

    @Test
    fun `should accept a delay off the marks`() {
        // the retry is rounded to the nearest mark
        assertThat(rejectedFields(UserTaskProperties(retryDelayMinutes = listOf(10, 25)))).isEmpty()
    }

    @Test
    fun `should refuse retries that don't end before the next scheduled time`() {
        // 2 retries of 30 minutes each reach the next time, 60 minutes later
        val properties = UserTaskProperties(maxAttempts = 3, retryDelayMinutes = listOf(30), minScheduleGapMinutes = 60)

        assertThat(rejectedFields(properties)).containsExactly("retryDelayMinutes")
    }

    @Test
    fun `should repeat the last delay when adding up the retries`() {
        // 10 + 20 + 20 + 20 = 70 minutes
        val tooLong = UserTaskProperties(maxAttempts = 5, retryDelayMinutes = listOf(10, 20), minScheduleGapMinutes = 70)
        val fitting = UserTaskProperties(maxAttempts = 5, retryDelayMinutes = listOf(10, 20), minScheduleGapMinutes = 80)

        assertThat(rejectedFields(tooLong)).containsExactly("retryDelayMinutes")
        assertThat(rejectedFields(fitting)).isEmpty()
    }

    @Test
    fun `should refuse more times a day than fit at the least gap`() {
        val fitting = UserTaskProperties(minScheduleGapMinutes = 60, flashcardsLaunch = UserTaskLimits(maxPerDay = 24))
        val tooMany = UserTaskProperties(minScheduleGapMinutes = 60, flashcardsLaunch = UserTaskLimits(maxPerDay = 25))

        assertThat(rejectedFields(fitting)).isEmpty()
        assertThat(rejectedFields(tooMany)).containsExactly("flashcardsLaunch.maxPerDay")
    }

    private fun rejectedFields(properties: UserTaskProperties): List<String> {
        val errors = BeanPropertyBindingResult(properties, "app.tasks")
        validator.validate(properties, errors)
        return errors.fieldErrors.map { it.field }
    }
}
