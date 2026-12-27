package com.github.elimxim.flashcardsinspace.tasks

import com.github.elimxim.flashcardsinspace.tasks.launch.FlashcardsLaunchOrder
import com.github.elimxim.flashcardsinspace.tasks.launch.FlashcardsLaunchOrderField
import com.github.elimxim.flashcardsinspace.tasks.launch.FlashcardsLaunchSettings
import com.github.elimxim.flashcardsinspace.tasks.launch.FlashcardsLaunchUserTask
import io.mockk.mockk
import jakarta.persistence.DiscriminatorValue
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider
import org.springframework.core.type.filter.AssignableTypeFilter
import java.time.ZonedDateTime

/** Hibernate picks a task's class from @DiscriminatorValue; the code compares [UserTask.type] */
class UserTaskDiscriminatorTest {

    @Test
    fun `should have one task class per type, named after it`() {
        val scanner = ClassPathScanningCandidateComponentProvider(false).apply {
            addIncludeFilter(AssignableTypeFilter(UserTask::class.java))
        }
        val discriminators = scanner.findCandidateComponents(UserTask::class.java.packageName)
            .map { Class.forName(it.beanClassName).getAnnotation(DiscriminatorValue::class.java)?.value }

        assertThat(discriminators).containsExactlyInAnyOrderElementsOf(UserTaskType.entries.map { it.name })
    }

    @Test
    fun `should give a flashcards launch task the type of its class`() {
        val task = FlashcardsLaunchUserTask(
            name = "Autopilot",
            schedule = UserTaskSchedule(),
            createdAt = ZonedDateTime.now(),
            flashcardSet = mockk(),
            settings = FlashcardsLaunchSettings(
                count = 1,
                order = FlashcardsLaunchOrder(FlashcardsLaunchOrderField.RANDOM, null),
            ),
        )

        assertThat(task.type.name)
            .isEqualTo(FlashcardsLaunchUserTask::class.java.getAnnotation(DiscriminatorValue::class.java).value)
    }
}
