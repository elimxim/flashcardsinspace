package com.github.elimxim.flashcardsinspace.review

import com.github.elimxim.flashcardsinspace.IntegrationTest
import com.github.elimxim.flashcardsinspace.simultaneously
import com.github.elimxim.flashcardsinspace.TestData
import java.util.concurrent.ConcurrentLinkedQueue
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.MediaType
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.patch
import org.springframework.test.web.servlet.put

@IntegrationTest
class FlashcardReviewIntegrationTest @Autowired constructor(
    private val mockMvc: MockMvc,
    private val testData: TestData,
) {
    private val owner = testData.user()
    private val setId = testData.flashcardSet(owner)
    private val ids = testData.flashcards(setId, count = 2).also { testData.launch(setId, it) }
    private val sessionId = testData.reviewSession(setId)

    @Test
    fun `should save a review together with the session`() {
        review(ids.first()).andExpect { status { isOk() } }

        assertThat(reviewedIds()).containsExactly(ids.first())
        assertThat(sessionFlashcards()).isEqualTo(1)
    }

    @Test
    fun `should save reviews in bulk together with the session`() {
        reviewBulk().andExpect { status { isOk() } }

        assertThat(reviewedIds()).containsExactlyElementsOf(ids)
        assertThat(sessionFlashcards()).isEqualTo(2)
    }

    @Test
    fun `should not save a review when the session can't be updated`() {
        finishSession()

        review(ids.first()).andExpectFinishedAlready()

        assertThat(reviewedIds()).isEmpty()
        assertThat(sessionFlashcards()).isZero()
    }

    @Test
    fun `should not save reviews in bulk when the session can't be updated`() {
        finishSession()

        reviewBulk().andExpectFinishedAlready()

        assertThat(reviewedIds()).isEmpty()
        assertThat(sessionFlashcards()).isZero()
    }

    @Test
    fun `should count a repeated Lightspeed answer once`() {
        repeat(2) { reviewBulk(finished = false).andExpect { status { isOk() } } }

        assertThat(reviewedIds()).containsExactlyElementsOf(ids)
        assertThat(ids.map { historySize(it) }).containsOnly(1)
        assertThat(sessionFlashcards()).isEqualTo(2)
    }

    @Test
    fun `should save all answers sent at the same moment`() {
        val left = ConcurrentLinkedQueue(ids)

        val statuses = simultaneously(times = 2) {
            reviewBulk(listOf(left.remove()), finished = false).andReturn().response.status
        }

        assertThat(statuses).containsOnly(200)
        assertThat(reviewedIds()).containsExactlyElementsOf(ids)
        assertThat(sessionFlashcards()).isEqualTo(2)
    }

    @Test
    fun `should save nothing when one flashcard of a bulk is wrong`() {
        val anotherSetId = testData.flashcardSet(owner)
        val anotherSetFlashcard = testData.flashcards(anotherSetId, count = 1).single()

        reviewBulk(ids + anotherSetFlashcard).andExpect { status { is4xxClientError() } }

        assertThat(reviewedIds()).isEmpty()
        assertThat(sessionFlashcards()).isZero()
        assertThat(historySize(anotherSetFlashcard)).isZero()
    }

    @ParameterizedTest
    @ValueSource(strings = ["WAITING_ROOM", "ATTEMPTED", "OUTER_SPACE", "QUIZ", "SELECTED"])
    fun `should keep the stages outside Lightspeed and count a review once per session`(type: String) {
        val metadata = if (type == "SELECTED") SelectedMetadataRequest(ids.map { it.toString() }) else null
        val sessions = List(2) { testData.reviewSession(setId, type, metadata) }

        sessions.forEach { session ->
            repeat(2) { reviewBulk(session = session, finished = false).andExpect { status { isOk() } } }
        }

        assertThat(ids.map { historySize(it) }).containsOnly(2)
        val untouched = "SELECT count(*) FROM flashcard WHERE id = ? AND stage = 'S1' AND last_review_date IS NULL " +
            "AND times_reviewed = 2 AND times_attempted = 0"
        assertThat(ids.map { testData.number(untouched, it) }).containsOnly(1)
    }

    private fun review(id: Long) = put(
        "/review-sessions/$sessionId/flashcards/$id",
        """{"reviewRequest": $REVIEW, "sessionRequest": ${sessionRequest(listOf(id))}}""",
    )

    private fun reviewBulk(
        ids: List<Long> = this.ids,
        session: Long = sessionId,
        finished: Boolean = true,
    ): ResultActionsDsl {
        val items = ids.joinToString { """{"id": "$it", "reviewRequest": $REVIEW}""" }
        return put(
            "/review-sessions/$session/flashcards/bulk",
            """{"items": [$items], "sessionRequest": ${sessionRequest(ids, finished)}}""",
        )
    }

    private fun finishSession() {
        mockMvc.patch("/api/flashcard-sets/$setId/review-sessions/$sessionId") {
            with(user(owner))
            contentType = MediaType.APPLICATION_JSON
            content = sessionRequest(emptyList())
        }.andExpect { status { isOk() } }
    }

    /** A review can't finish a session that is finished already */
    private fun sessionRequest(ids: List<Long>, finished: Boolean = true): String {
        val flashcardIds = ids.joinToString { """{"id": "$it"}""" }
        return """{"elapsedTime": 1000, "flashcardIds": [$flashcardIds], "finished": $finished}"""
    }

    private fun put(path: String, body: String): ResultActionsDsl =
        mockMvc.put("/api/flashcard-sets/$setId$path") {
            with(user(owner))
            contentType = MediaType.APPLICATION_JSON
            content = body
        }

    private fun ResultActionsDsl.andExpectFinishedAlready() = andExpect {
        status { isBadRequest() }
        jsonPath("$.errorCode") { value("SAF400") }
    }

    private fun reviewedIds(): List<Long> = ids.filter {
        testData.number("SELECT count(*) FROM flashcard WHERE id = ? AND stage = 'S2' AND times_reviewed = 1", it) == 1L
    }

    private fun historySize(id: Long): Long =
        testData.number("SELECT jsonb_array_length(review_history -> 'history') FROM flashcard WHERE id = ?", id)

    private fun sessionFlashcards(): Long =
        testData.number("SELECT coalesce(cardinality(flashcard_ids), 0) FROM review_session WHERE id = ?", sessionId)
}

private const val REVIEW = """{"reviewDate": "2026-12-02", "fromStage": "S1", "toStage": "S2"}"""
