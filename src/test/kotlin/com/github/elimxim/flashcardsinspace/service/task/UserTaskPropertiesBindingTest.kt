package com.github.elimxim.flashcardsinspace.service.task

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.boot.context.properties.bind.Binder
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource

class UserTaskPropertiesBindingTest {

    @Test
    fun `should bind a list of retry delays`() {
        assertThat(bind("app.tasks.retry-delay-minutes" to "10, 20, 40").retryDelayMinutes).containsExactly(10, 20, 40)
    }

    @Test
    fun `should bind a single retry delay as a list of one`() {
        assertThat(bind("app.tasks.retry-delay-minutes" to "15").retryDelayMinutes).containsExactly(15)
    }

    @Test
    fun `should bind the limits of a task type`() {
        assertThat(bind("app.tasks.flashcards-launch.max-per-day" to "3").flashcardsLaunch.maxPerDay).isEqualTo(3)
    }

    private fun bind(vararg properties: Pair<String, String>): UserTaskProperties =
        Binder(MapConfigurationPropertySource(properties.toMap()))
            .bind("app.tasks", UserTaskProperties::class.java)
            .get()
}
