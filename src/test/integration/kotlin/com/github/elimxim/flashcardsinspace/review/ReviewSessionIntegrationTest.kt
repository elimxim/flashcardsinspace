package com.github.elimxim.flashcardsinspace.review

import com.github.elimxim.flashcardsinspace.IntegrationTest
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardService
import com.github.elimxim.flashcardsinspace.simultaneously
import com.github.elimxim.flashcardsinspace.TestData
import com.github.elimxim.flashcardsinspace.user.User
import com.jayway.jsonpath.JsonPath
import java.util.concurrent.ConcurrentLinkedQueue
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.request

@IntegrationTest
class ReviewSessionIntegrationTest @Autowired constructor(
    private val mockMvc: MockMvc,
    private val testData: TestData,
    private val jdbcTemplate: JdbcTemplate,
    private val flashcardService: FlashcardService,
) {
    private val owner = testData.user()
    private val setId = testData.flashcardSet(owner)
    private val ids = testData.flashcards(setId, count = 3)

    @Test
    fun `should create, update and finish a session`() {
        val id = createdId("LIGHTSPEED")
        get("/$id").andExpect {
            status { isOk() }
            jsonPath("$.type") { value("LIGHTSPEED") }
            jsonPath("$.flashcardIds.length()") { value(0) }
            jsonPath("$.finishedAt") { value(null) }
            jsonPath("$.metadata") { value(null) }
        }

        update(id, ids.take(1), elapsedTime = 1000).andExpect { status { isOk() } }
        update(id, ids.drop(1), elapsedTime = 2000, finished = true).andExpect { status { isOk() } }

        get("/$id").andExpect {
            jsonPath("$.flashcardIds.length()") { value(3) }
            jsonPath("$.elapsedTime") { value(2000) }
            jsonPath("$.finishedAt") { isNotEmpty() }
        }
    }

    @Test
    fun `should accept a repeated finish and change nothing`() {
        val id = createdId("LIGHTSPEED")
        update(id, ids.take(1), elapsedTime = 2000, finished = true).andExpect { status { isOk() } }
        val finished = row(id)

        update(id, ids, elapsedTime = 3000, finished = true).andExpect {
            status { isNoContent() }
            content { string("") }
        }

        assertThat(row(id)).isEqualTo(finished)
    }

    @Test
    fun `should play a quiz until no flashcards are left`() {
        assertNoUncompletedQuiz()
        val first = createdId("QUIZ", """{"type": "QUIZ", "stages": ["S1"], "currRoundFlashcardIds": [${ids.quoted()}]}""")
        assertLatestQuiz(first)

        val results = """{"type": "QUIZ", "nextRoundFlashcardIds": ["${ids.last()}"], "overallCorrectCount": "2",
            "overallIncorrectCount": "1", "elapsedTotalTime": "1000"}"""
        update(first, ids, elapsedTime = 1000, metadata = results).andExpect { status { isOk() } }
        assertLatestQuiz(first)

        val second = id(
            post("/$first/children", createRequest("QUIZ")).andExpect {
                status { isOk() }
                jsonPath("$.metadata.round") { value(2) }
                jsonPath("$.metadata.stages[0]") { value("S1") }
                jsonPath("$.metadata.currRoundFlashcardIds.length()") { value(1) }
                jsonPath("$.metadata.currRoundFlashcardIds[0]") { value(ids.last()) }
                jsonPath("$.metadata.nextRoundFlashcardIds.length()") { value(0) }
                jsonPath("$.metadata.overallCorrectCount") { value(2) }
                jsonPath("$.metadata.overallIncorrectCount") { value(1) }
                jsonPath("$.metadata.elapsedTotalTime") { value(1000) }
            }
        )
        get("/$first").andExpect { jsonPath("$.finishedAt") { isNotEmpty() } }
        assertLatestQuiz(second)

        update(second, ids.takeLast(1), elapsedTime = 500, finished = true).andExpect { status { isOk() } }
        assertNoUncompletedQuiz()
    }

    @Test
    fun `should offer an unfinished quiz for 30 days`() {
        val id = createdId("QUIZ", """{"type": "QUIZ", "currRoundFlashcardIds": [${ids.quoted()}]}""")

        startDaysAgo(id, 29)
        assertLatestQuiz(id)

        startDaysAgo(id, 31)
        assertNoUncompletedQuiz()
    }

    @Test
    fun `should keep only the metadata of the session type`() {
        val quiz = """{"type": "QUIZ", "currRoundFlashcardIds": [${ids.quoted()}]}"""
        val selected = """{"type": "SELECTED", "selectedFlashcardIds": [${ids.quoted()}]}"""

        get("/${createdId("SELECTED", selected)}").andExpect {
            jsonPath("$.metadata.selectedFlashcardIds.length()") { value(3) }
        }
        val sessions = count()

        assertRefused(post("", createRequest("SELECTED", quiz)), 400, "SMM400")
        assertRefused(post("", createRequest("QUIZ", selected)), 400, "SMM400")
        assertRefused(post("", createRequest("SELECTED")), 400, "SFI400")
        assertRefused(post("", createRequest("UNKNOWN")), 400, "IRF400")
        assertRefused(post("/${createdId("QUIZ", quiz)}/children", createRequest("LIGHTSPEED")), 400, "STM400")
        assertThat(count()).isEqualTo(sessions + 1)
    }

    @Test
    fun `should refuse another user and an unknown session`() {
        val id = createdId("QUIZ")
        val another = testData.user()

        listOf(
            post("", createRequest("LIGHTSPEED"), another),
            post("/$id/children", createRequest("QUIZ"), another),
            update(id, ids, elapsedTime = 1000, by = another),
            get("/$id", another),
            get("/latest-uncompleted-quiz", another),
        ).forEach { it.andExpect { status { isForbidden() } } }
        assertRefused(get("/${id + 1_000_000}"), 404, "RES404")

        assertThat(count()).isEqualTo(1)
        get("/$id").andExpect { jsonPath("$.elapsedTime") { value(0) } }
    }

    @Test
    fun `should refuse a session and a day of another set`() {
        val id = createdId("LIGHTSPEED")
        val anotherSetId = testData.flashcardSet(owner)
        val flashcardId = testData.flashcards(anotherSetId, count = 1).single()
        val update = """{"elapsedTime": 1000, "flashcardIds": [{"id": "$flashcardId"}]}"""
        val review = """{"reviewDate": "2026-12-02", "fromStage": "S1", "toStage": "S2"}"""

        listOf(
            send(HttpMethod.GET, "/$id", null, owner, anotherSetId),
            send(HttpMethod.PATCH, "/$id", update, owner, anotherSetId),
            send(HttpMethod.POST, "/$id/children", createRequest("LIGHTSPEED"), owner, anotherSetId),
            send(
                HttpMethod.PUT, "/$id/flashcards/$flashcardId",
                """{"reviewRequest": $review, "sessionRequest": $update}""", owner, anotherSetId,
            ),
            send(
                HttpMethod.PUT, "/$id/flashcards/bulk",
                """{"items": [{"id": "$flashcardId", "reviewRequest": $review}], "sessionRequest": $update}""",
                owner, anotherSetId,
            ),
        ).forEach { assertRefused(it, 404, "RES404") }
        assertRefused(send(HttpMethod.POST, "", createRequest("LIGHTSPEED"), owner, anotherSetId), 404, "CHR404")

        assertThat(testData.number("SELECT times_reviewed FROM flashcard WHERE id = ?", flashcardId)).isZero()
        get("/$id").andExpect { jsonPath("$.elapsedTime") { value(0) } }
    }

    @Test
    fun `should refuse the flashcards of another set in a session`() {
        val id = createdId("QUIZ", """{"type": "QUIZ", "currRoundFlashcardIds": [${ids.quoted()}]}""")
        val foreignId = testData.flashcards(testData.flashcardSet(testData.user()), count = 1).single()
        val currRound = """{"type": "QUIZ", "currRoundFlashcardIds": ["$foreignId"]}"""
        val nextRound = """{"type": "QUIZ", "nextRoundFlashcardIds": ["$foreignId"]}"""

        assertRefused(update(id, ids + foreignId, elapsedTime = 1000), 404, "FLA404")
        assertRefused(update(id, ids, elapsedTime = 1000, metadata = nextRound), 404, "FLA404")
        assertRefused(post("", createRequest("QUIZ", currRound)), 404, "FLA404")

        assertThat(count()).isEqualTo(1)
        get("/$id").andExpect {
            jsonPath("$.flashcardIds.length()") { value(0) }
            jsonPath("$.elapsedTime") { value(0) }
        }
    }

    @Test
    fun `should finish a session with a flashcard that was removed meanwhile`() {
        val id = createdId("LIGHTSPEED")
        flashcardService.remove(setId, ids.first())

        update(id, ids, elapsedTime = 1000, finished = true).andExpect { status { isOk() } }

        get("/$id").andExpect { jsonPath("$.finishedAt") { isNotEmpty() } }
    }

    @Test
    fun `should keep every flashcard when a session is updated several times at the same moment`() {
        val id = createdId("LIGHTSPEED")
        val left = ConcurrentLinkedQueue(ids)

        val statuses = simultaneously(times = 3) {
            update(id, listOf(left.remove()), elapsedTime = 1000).andReturn().response.status
        }

        assertThat(statuses).containsOnly(200)
        get("/$id").andExpect { jsonPath("$.flashcardIds.length()") { value(3) } }
    }

    @Test
    fun `should finish a session once when it's finished several times at the same moment`() {
        val id = createdId("LIGHTSPEED")

        val statuses = simultaneously(times = 5) {
            update(id, ids, elapsedTime = 1000, finished = true).andReturn().response.status
        }

        assertThat(statuses).containsOnlyOnce(200)
        assertThat(statuses - 200).hasSize(4).containsOnly(204)
    }

    @Test
    fun `should start one next round when it's requested several times`() {
        val id = createdId("QUIZ")

        val children = simultaneously(times = 5) { id(post("/$id/children", createRequest("QUIZ"))) }.toSet()

        assertThat(children).hasSize(1)
        assertThat(count()).isEqualTo(2)

        update(children.single(), ids, elapsedTime = 1000, finished = true).andExpect { status { isOk() } }
        assertThat(id(post("/$id/children", createRequest("QUIZ")))).isNotIn(children)
    }

    private fun assertLatestQuiz(id: Long) {
        get("/latest-uncompleted-quiz").andExpect {
            status { isOk() }
            jsonPath("$.id") { value(id) }
        }
    }

    private fun assertNoUncompletedQuiz() {
        get("/latest-uncompleted-quiz").andExpect { status { isNoContent() } }
    }

    private fun assertRefused(result: ResultActionsDsl, status: Int, code: String) {
        result.andExpect {
            status { isEqualTo(status) }
            jsonPath("$.errorCode") { value(code) }
        }
    }

    private fun createdId(type: String, metadata: String? = null): Long =
        id(post("", createRequest(type, metadata)).andExpect { status { isOk() } })

    private fun id(result: ResultActionsDsl): Long =
        JsonPath.read<Number>(result.andReturn().response.contentAsString, "$.id").toLong()

    private fun createRequest(type: String, metadata: String? = null) =
        """{"type": "$type", "chronodayId": "${testData.lastChronodayId(setId)}", "metadata": $metadata}"""

    private fun update(
        id: Long,
        flashcardIds: List<Long>,
        elapsedTime: Long,
        finished: Boolean = false,
        metadata: String? = null,
        by: User = owner,
    ): ResultActionsDsl {
        val flashcards = flashcardIds.joinToString { """{"id": "$it"}""" }
        return send(
            HttpMethod.PATCH,
            "/$id",
            """{"elapsedTime": $elapsedTime, "flashcardIds": [$flashcards], "finished": $finished, "metadata": $metadata}""",
            by,
        )
    }

    private fun get(path: String, by: User = owner) = send(HttpMethod.GET, path, null, by)

    private fun post(path: String, body: String, by: User = owner) = send(HttpMethod.POST, path, body, by)

    private fun send(
        method: HttpMethod,
        path: String,
        body: String?,
        by: User,
        setId: Long = this.setId,
    ): ResultActionsDsl =
        mockMvc.request(method, "/api/flashcard-sets/$setId/review-sessions$path") {
            with(user(by))
            if (body != null) {
                contentType = MediaType.APPLICATION_JSON
                content = body
            }
        }

    private fun startDaysAgo(id: Long, days: Int) {
        jdbcTemplate.update("UPDATE review_session SET started_at = now() - make_interval(days => ?) WHERE id = ?", days, id)
    }

    private fun row(id: Long) =
        testData.text("SELECT concat_ws('|', elapsed_time, flashcard_ids, finished_at, last_updated_at) FROM review_session WHERE id = ?", id)

    private fun count() = testData.number("SELECT count(*) FROM review_session WHERE flashcard_set_id = ?", setId)

    private fun List<Long>.quoted() = joinToString { "\"$it\"" }
}
