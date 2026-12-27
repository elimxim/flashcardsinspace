package com.github.elimxim.flashcardsinspace.review

import com.github.elimxim.flashcardsinspace.IntegrationTest
import com.github.elimxim.flashcardsinspace.TestData
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.MediaType
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.put

@IntegrationTest
class FlashcardReviewIntegrationTest @Autowired constructor(
    private val mockMvc: MockMvc,
    private val testData: TestData,
) {
    private val owner = testData.user()
    private val setId = testData.flashcardSet(owner)
    private val ids = testData.flashcards(owner, setId, count = 2).also { testData.launch(owner, setId, it) }
    private val sessionId = testData.reviewSession(owner, setId)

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

    private fun review(id: Long) = put(
        "/review-sessions/$sessionId/flashcards/$id",
        """{"reviewRequest": $REVIEW, "sessionRequest": ${sessionRequest(listOf(id))}}""",
    )

    private fun reviewBulk(): ResultActionsDsl {
        val items = ids.joinToString { """{"id": "$it", "reviewRequest": $REVIEW}""" }
        return put(
            "/review-sessions/$sessionId/flashcards/bulk",
            """{"items": [$items], "sessionRequest": ${sessionRequest(ids)}}""",
        )
    }

    private fun finishSession() {
        put("/review-sessions/$sessionId", sessionRequest(emptyList())).andExpect { status { isOk() } }
    }

    /** Finishes the session too, which is possible only once */
    private fun sessionRequest(ids: List<Long>): String {
        val flashcardIds = ids.joinToString { """{"id": "$it"}""" }
        return """{"elapsedTime": 1000, "flashcardIds": [$flashcardIds], "finished": true}"""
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

    private fun sessionFlashcards(): Long =
        testData.number("SELECT coalesce(cardinality(flashcard_ids), 0) FROM review_session WHERE id = ?", sessionId)
}

private const val REVIEW = """{"reviewDate": "2026-12-02", "fromStage": "S1", "toStage": "S2"}"""
