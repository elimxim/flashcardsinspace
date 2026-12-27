package com.github.elimxim.flashcardsinspace.db

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import tools.jackson.databind.json.JsonMapper

class StageRenameMigrationTest {
    private val jsonMapper = JsonMapper()

    @Test
    fun `should rename the old stages in a review history`() {
        val json = """
            {"history": [
                {"stage": "S7", "reviewDate": "2026-01-01"},
                {"stage": "OUTER_SPACE", "reviewDate": "2026-03-01"}
            ]}
        """

        val renamed = renameHistoryStages(json)

        assertThat(jsonMapper.readTree(renamed)).isEqualTo(
            jsonMapper.readTree(
                """
                {"history": [
                    {"stage": "S7", "reviewDate": "2026-01-01"},
                    {"stage": "SP", "reviewDate": "2026-03-01"}
                ]}
                """
            )
        )
    }

    @Test
    fun `should rename the old stages of a quiz and keep the rest`() {
        val json = """{"type": "QUIZ", "stages": ["UNKNOWN", "ATTEMPTED", "OUTER_SPACE"], "round": 2}"""

        val renamed = renameQuizStages(json)

        assertThat(jsonMapper.readTree(renamed)).isEqualTo(
            jsonMapper.readTree("""{"type": "QUIZ", "stages": ["WR", "AT", "SP"], "round": 2}""")
        )
    }

    @Test
    fun `should leave json without old stages unchanged`() {
        assertThat(renameHistoryStages("""{"history": [{"stage": "S1", "reviewDate": "2026-01-01"}]}""")).isNull()
        assertThat(renameQuizStages("""{"type": "QUIZ", "stages": ["AT", "S1"]}""")).isNull()
        assertThat(renameQuizStages("""{"type": "SELECTED", "selectedFlashcardIds": [1, 2]}""")).isNull()
    }

    @Test
    fun `should not rename a stage name that is only a text`() {
        val json = """{"type": "QUIZ", "note": "OUTER_SPACE", "stages": ["S1"]}"""

        assertThat(renameQuizStages(json)).isNull()
    }
}
