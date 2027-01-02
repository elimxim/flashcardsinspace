package com.github.elimxim.flashcardsinspace.flashcards

import com.github.elimxim.flashcardsinspace.IntegrationTest
import com.github.elimxim.flashcardsinspace.TestData
import com.github.elimxim.flashcardsinspace.user.User
import com.jayway.jsonpath.DocumentContext
import com.jayway.jsonpath.JsonPath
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
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors

@IntegrationTest
class FlashcardIntegrationTest @Autowired constructor(
    private val mockMvc: MockMvc,
    private val testData: TestData,
    private val jdbcTemplate: JdbcTemplate,
) {
    private val owner = testData.user()
    private val setId = testData.flashcardSet(owner)

    @Test
    fun `should add flashcards to the Waiting Room`() {
        send(HttpMethod.POST, "", flashcardJson("Mars")).andExpect {
            status { isOk() }
            jsonPath("$.flashcard.frontSide") { value("Mars") }
            jsonPath("$.flashcard.stage") { value("WR") }
        }
        send(HttpMethod.POST, "/bulk", """{"requests": [${flashcardJson("Venus")}, ${flashcardJson("Earth")}]}""")
            .andExpect {
                status { isOk() }
                jsonPath("$.flashcards.length()") { value(2) }
            }

        assertThat(rows()).containsExactly("Mars|back|WR|0", "Venus|back|WR|0", "Earth|back|WR|0")
    }

    @Test
    fun `should add nothing when one flashcard of a bulk is invalid`() {
        val tooLong = flashcardJson("a".repeat(513))

        send(HttpMethod.POST, "/bulk", """{"requests": [${flashcardJson("Venus")}, $tooLong]}""")
            .andExpect { status { isBadRequest() } }

        assertThat(rows()).isEmpty()
    }

    @Test
    fun `should return every flashcard once over all pages`() {
        val ids = testData.flashcards(setId, 5)

        val pages = (0..2).map { page("?size=2&page=$it") }

        assertThat(pages.flatMap { it.ids() }).containsExactlyElementsOf(ids)
        assertThat(pages.map { it.read<Boolean>("$.last") }).containsExactly(false, false, true)
        assertThat(pages.first().read<Int>("$.totalPages")).isEqualTo(3)
    }

    @Test
    fun `should return every flashcard once when some change between the pages`() {
        val ids = testData.flashcards(setId, 600)

        val firstPage = page("?page=0").ids()
        ids.take(100).forEach {
            send(HttpMethod.PATCH, "/$it", """{"frontSide": "Mars"}""").andExpect { status { isOk() } }
        }
        val otherPages = (1..2).flatMap { page("?page=$it").ids() }

        assertThat(firstPage + otherPages).containsExactlyElementsOf(ids)
    }

    @Test
    fun `should edit the text and keep the progress`() {
        val (first, second, third) = testData.flashcards(setId, 3)
        testData.launch(setId, listOf(first))

        send(HttpMethod.PATCH, "/$first", """{"frontSide": "Mars"}""").andExpect {
            status { isOk() }
            jsonPath("$.frontSide") { value("Mars") }
        }
        send(
            HttpMethod.PATCH, "/bulk",
            """{"items": [
                {"id": "$third", "contentRequest": {"backSide": "Earth"}},
                {"id": "$second", "contentRequest": {"frontSide": "Venus"}}
            ]}"""
        ).andExpect {
            status { isOk() }
            jsonPath("$.flashcards[0].id") { value(third) }
            jsonPath("$.flashcards[1].id") { value(second) }
        }

        assertThat(rows()).containsExactly("Mars|back 1|S1|0", "Venus|back 2|WR|0", "front 3|Earth|WR|0")
    }

    @Test
    fun `should remove flashcards with their audio and pictures`() {
        val ids = testData.flashcards(setId, 4)
        ids.forEach {
            testData.audio(setId, it)
            testData.picture(setId, it)
        }

        send(HttpMethod.DELETE, "/${ids[0]}").andExpect { status { isOk() } }
        send(HttpMethod.DELETE, "/bulk?ids=${ids[1]},${ids[2]}").andExpect { status { isOk() } }

        assertThat(rows()).containsExactly("front 4|back 4|WR|0")
        listOf("flashcard_audio", "flashcard_picture", "flashcard_picture_thumbnail").forEach { table ->
            val sql = "SELECT flashcard_id FROM $table WHERE flashcard_id IN (${ids.joinToString()})"
            assertThat(jdbcTemplate.queryForList(sql, Long::class.java)).describedAs(table).containsExactly(ids[3])
        }
    }

    @Test
    fun `should change nothing when one flashcard of a bulk is in another set`() {
        val id = testData.flashcards(setId, 1).single()
        val anotherSetId = testData.flashcardSet(owner)
        val anotherId = testData.flashcards(anotherSetId, 1).single()
        val ids = """[{"id": "$id"}, {"id": "$anotherId"}]"""

        send(
            HttpMethod.PATCH, "/bulk",
            """{"items": [
                {"id": "$id", "contentRequest": {"frontSide": "Mars"}},
                {"id": "$anotherId", "contentRequest": {"frontSide": "Mars"}}
            ]}"""
        ).andExpect { status { isNotFound() } }
        send(HttpMethod.DELETE, "/bulk?ids=$id,$anotherId").andExpect { status { isNotFound() } }
        send(HttpMethod.POST, "/launch", """{"ids": $ids}""").andExpect { status { isNotFound() } }
        send(HttpMethod.POST, "/move-back", """{"ids": $ids, "reviewDate": "2026-12-27"}""")
            .andExpect { status { isNotFound() } }

        assertThat(rows()).containsExactly("front 1|back 1|WR|0")
        assertThat(rows(anotherSetId)).containsExactly("front 1|back 1|WR|0")
        assertThat(days()).containsExactly("CREATED")
    }

    @Test
    fun `should start the set with the first launch only`() {
        val (first, second) = testData.flashcards(setId, 3)

        launch(first).andExpect {
            status { isOk() }
            jsonPath("$.launchedIds[0]") { value(first) }
            jsonPath("$.initialized") { value(true) }
        }
        launch(second).andExpect {
            status { isOk() }
            jsonPath("$.launchedIds[0]") { value(second) }
            jsonPath("$.initialized") { value(false) }
        }

        assertThat(rows()).containsExactly("front 1|back 1|S1|0", "front 2|back 2|S1|0", "front 3|back 3|WR|0")
        assertThat(days()).containsExactly("CREATED", "INITIAL")
        assertThat(testData.text("SELECT started_at FROM flashcard_set WHERE id = ?", setId)).isNotNull()
    }

    @Test
    fun `should start the set once when flashcards are launched at the same moment`() {
        val ids = testData.flashcards(setId, 8)
        val start = CountDownLatch(1)

        val statuses = Executors.newFixedThreadPool(ids.size).use { executor ->
            val launches = ids.map { id ->
                executor.submit<Int> {
                    start.await()
                    launch(id).andReturn().response.status
                }
            }
            start.countDown()
            launches.map { it.get() }
        }

        assertThat(statuses).containsOnly(200)
        assertThat(days()).containsExactly("CREATED", "INITIAL")
        assertThat(rows()).allMatch { "|S1|" in it }
    }

    @Test
    fun `should move flashcards from Outer Space back to the Waiting Room`() {
        val (first, second) = testData.flashcards(setId, 2)
        testData.launch(setId, listOf(first, second))
        jdbcTemplate.update("UPDATE flashcard SET stage = 'SP' WHERE id = ?", first)

        send(
            HttpMethod.POST, "/move-back",
            """{"ids": [{"id": "$first"}, {"id": "$second"}], "reviewDate": "2026-12-27"}"""
        ).andExpect { status { isOk() } }

        assertThat(rows()).containsExactly("front 1|back 1|WR|1", "front 2|back 2|S1|0")
    }

    @Test
    fun `should give another user no access`() {
        val id = testData.flashcards(setId, 1).single()
        val ids = """[{"id": "$id"}]"""
        val anotherUser = testData.user()

        listOf(
            Triple(HttpMethod.GET, "", ""),
            Triple(HttpMethod.POST, "", flashcardJson("Mars")),
            Triple(HttpMethod.POST, "/bulk", """{"requests": [${flashcardJson("Mars")}]}"""),
            Triple(HttpMethod.PATCH, "/$id", """{"frontSide": "Mars"}"""),
            Triple(HttpMethod.PATCH, "/bulk", """{"items": [{"id": "$id", "contentRequest": {"frontSide": "Mars"}}]}"""),
            Triple(HttpMethod.DELETE, "/$id", ""),
            Triple(HttpMethod.DELETE, "/bulk?ids=$id", ""),
            Triple(HttpMethod.POST, "/launch", """{"ids": $ids}"""),
            Triple(HttpMethod.POST, "/move-back", """{"ids": $ids, "reviewDate": "2026-12-27"}"""),
        ).forEach { (method, path, json) ->
            assertThat(send(method, path, json, anotherUser).andReturn().response.status)
                .describedAs("$method $path").isEqualTo(403)
        }

        assertThat(rows()).containsExactly("front 1|back 1|WR|0")
        assertThat(days()).containsExactly("CREATED")
    }

    private fun page(query: String): DocumentContext =
        JsonPath.parse(send(HttpMethod.GET, query).andReturn().response.contentAsString)

    private fun DocumentContext.ids(): List<Long> = read<List<Int>>("$.content[*].id").map { it.toLong() }

    private fun launch(id: Long) = send(HttpMethod.POST, "/launch", """{"ids": [{"id": "$id"}]}""")

    private fun flashcardJson(front: String) =
        """{"frontSide": "$front", "backSide": "back", "stage": "S1", "creationDate": "2026-12-01"}"""

    private fun send(method: HttpMethod, path: String, json: String = "", by: User = owner): ResultActionsDsl =
        mockMvc.request(method, "/api/flashcard-sets/$setId/flashcards$path") {
            with(user(by))
            contentType = MediaType.APPLICATION_JSON
            content = json
        }

    private fun rows(ofSet: Long = setId): List<String> = jdbcTemplate.queryForList(
        """
        SELECT concat_ws('|', front_side, back_side, stage, times_reviewed)
        FROM flashcard WHERE flashcard_set_id = ? ORDER BY id
        """,
        String::class.java,
        ofSet,
    ).filterNotNull()

    private fun days(): List<String> = jdbcTemplate.queryForList(
        "SELECT status FROM chronoday WHERE flashcard_set_id = ? ORDER BY chronodate, id", String::class.java, setId
    ).filterNotNull()
}
