package com.github.elimxim.flashcardsinspace

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get

@IntegrationTest
class AppIntegrationTest @Autowired constructor(
    private val mockMvc: MockMvc,
    private val testData: TestData,
) {
    @Test
    fun `should save flashcards in the database Liquibase created`() {
        val user = testData.user()
        val setId = testData.flashcardSet(user)

        testData.flashcards(user, setId, count = 2)

        assertThat(testData.number("SELECT count(*) FROM flashcard WHERE flashcard_set_id = ?", setId)).isEqualTo(2)
    }

    @ParameterizedTest
    @ValueSource(strings = ["/api/flashcard-sets", "/API/flashcard-sets"])
    fun `should refuse API requests without a login, in any letter case`(path: String) {
        mockMvc.get(path).andExpect { status { isForbidden() } }
    }
}
