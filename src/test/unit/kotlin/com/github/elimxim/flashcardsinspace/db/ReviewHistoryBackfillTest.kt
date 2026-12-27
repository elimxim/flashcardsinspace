package com.github.elimxim.flashcardsinspace.db

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import tools.jackson.databind.json.JsonMapper

class ReviewHistoryBackfillTest {
    private val jsonMapper = JsonMapper()

    @Test
    fun `should level every stage down to the one reviewed at`() {
        val backfilled = backfillReviewHistory(history("S2", "S3", "S4", "S5", "S6", "S7", "SP", "WR"))

        assertHistory(backfilled, "S1", "S2", "S3", "S4", "S5", "S6", "S7", "SP")
        assertThat(backfilled?.timesAttempted).isZero()
    }

    @Test
    fun `should restore the stage of a wrong answer from the entry before and count the attempt`() {
        val backfilled = backfillReviewHistory(history("S2", "S1", "S1", "S2", "S3", "S1"))

        assertHistory(backfilled, "S1", "S2", "S1", "S1", "S2", "S3")
        assertThat(backfilled?.timesAttempted).isEqualTo(3)
    }

    @Test
    fun `should put a wrong answer right after a launch at S1`() {
        assertHistory(backfillReviewHistory(history("S1", "S2")), "S1", "S1")
        assertHistory(backfillReviewHistory(history("SP", "WR", "S1")), "S7", "SP", "S1")
    }

    @Test
    fun `should leave a flashcard without reviews alone`() {
        assertHistory(backfillReviewHistory(history()))
        assertThat(backfillReviewHistory("{}")).isNull()
    }

    private fun assertHistory(backfilled: BackfilledHistory?, vararg stages: String) {
        assertThat(jsonMapper.readTree(backfilled?.json)).isEqualTo(jsonMapper.readTree(history(*stages)))
    }

    private fun history(vararg stages: String): String = stages
        .mapIndexed { i, stage -> """{"stage": "$stage", "reviewDate": "2026-01-0${i + 1}"}""" }
        .joinToString(prefix = """{"history": [""", postfix = "]}")
}
