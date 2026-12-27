package com.github.elimxim.flashcardsinspace.tasks.engine

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import tools.jackson.databind.json.JsonMapper

class UserTaskRunResultJsonTest {
    // a plain mapper, like the one Hibernate stores results with: Jackson 3 ignores unknown fields by default,
    // so stored results keep loading after a field is removed
    private val jsonMapper = JsonMapper.builder().findAndAddModules().build()

    @Test
    fun `should read a stored result with a field it no longer has`() {
        val json = """{"type":"FLASHCARDS_LAUNCH","flashcardIds":[1,2],"s1Count":3,"initialized":true}"""

        val result = jsonMapper.readValue(json, UserTaskRunResult::class.java)

        assertThat(result).isEqualTo(FlashcardsLaunchRunResult(flashcardIds = listOf(1L, 2L), initialized = true))
    }
}
