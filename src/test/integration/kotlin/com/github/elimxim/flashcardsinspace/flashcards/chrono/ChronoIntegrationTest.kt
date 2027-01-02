package com.github.elimxim.flashcardsinspace.flashcards.chrono

import com.github.elimxim.flashcardsinspace.IntegrationTest
import com.github.elimxim.flashcardsinspace.TestData
import com.github.elimxim.flashcardsinspace.simultaneously
import com.github.elimxim.flashcardsinspace.user.User
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.request
import java.time.LocalDate
import java.time.ZoneOffset

@IntegrationTest
class ChronoIntegrationTest @Autowired constructor(
    private val mockMvc: MockMvc,
    private val testData: TestData,
) {
    private val owner = testData.user()
    private val setId = testData.flashcardSet(owner)
    private val flashcardIds = testData.flashcards(setId, 2)
    private val today = LocalDate.now(ZoneOffset.UTC)

    @Test
    fun `should lead a set from its creation through the prelaunch days to its schedule`() {
        testData.moveToPast(setId, days = 2)

        sync().andExpect {
            status { isOk() }
            jsonPath("$.currDay.chronodate") { value(today.toString()) }
            jsonPath("$.currDay.status") { value("PRELAUNCH") }
            jsonPath("$.currDay.seqNumber") { value(null) }
            jsonPath("$.chronodays.length()") { value(3) }
        }
        assertThat(timeline()).isEqualTo("CREATED PRELAUNCH PRELAUNCH")

        testData.launch(setId, flashcardIds)
        assertThat(timeline()).isEqualTo("CREATED PRELAUNCH INITIAL")

        testData.moveToPast(setId, days = 1)
        sync().andExpect {
            jsonPath("$.currDay.chronodate") { value(today.toString()) }
            jsonPath("$.currDay.status") { value("NOT_STARTED") }
            jsonPath("$.currDay.seqNumber") { value(1) }
            jsonPath("$.currDay.stages") { value("S1") }
        }
        assertThat(timeline()).isEqualTo("CREATED PRELAUNCH INITIAL NOT_STARTED")
    }

    @Test
    fun `should add the missed days once`() {
        startYesterday()
        testData.moveToPast(setId, days = 3)

        repeat(2) { sync().andExpect { status { isOk() } } }

        assertThat(timeline())
            .isEqualTo("CREATED INITIAL NOT_STARTED NOT_STARTED NOT_STARTED NOT_STARTED")
        assertThat(testData.text("SELECT max(chronodate) FROM chronoday WHERE flashcard_set_id = ?", setId))
            .isEqualTo(today.toString())
    }

    @Test
    fun `should add a day once when it is synced several times at the same moment`() {
        testData.launch(setId, flashcardIds)
        testData.moveToPast(setId, days = 1)

        val statuses = simultaneously(times = 5) { sync().andReturn().response.status }

        assertThat(statuses).containsOnly(200)
        assertThat(timeline()).isEqualTo("CREATED INITIAL NOT_STARTED")
        sync().andExpect { status { isOk() } }
    }

    @Test
    fun `should not suspend a set through its settings`() {
        send(HttpMethod.PATCH, "", """{"status": "SUSPENDED"}""").andExpect {
            status { isBadRequest() }
            jsonPath("$.errorCode") { value("IRF400") }
        }
        assertThat(testData.text("SELECT status FROM flashcard_set WHERE id = ?", setId)).isEqualTo("ACTIVE")
    }

    @Test
    fun `should count the completed days in a row and start again after a missed one`() {
        startYesterday()
        complete().andExpect {
            status { isOk() }
            jsonPath("$.chronodays[0].status") { value("COMPLETED") }
            jsonPath("$.dayStreak.streak") { value(1) }
            jsonPath("$.dayStreak.lastDate") { value(today.toString()) }
        }
        complete().andExpect { jsonPath("$.dayStreak.streak") { value(1) } }

        testData.moveToPast(setId, days = 1)
        sync().andExpect { jsonPath("$.dayStreak.streak") { value(1) } }
        complete().andExpect { jsonPath("$.dayStreak.streak") { value(2) } }

        testData.moveToPast(setId, days = 2)
        sync().andExpect { jsonPath("$.dayStreak.streak") { value(0) } }
        complete().andExpect { jsonPath("$.dayStreak.streak") { value(1) } }
    }

    @Test
    fun `should have only days off while a set is suspended and keep its streak`() {
        startYesterday()
        complete()
        testData.moveToPast(setId, days = 1)
        sync()

        send(HttpMethod.POST, "/suspend", """{"status": "SUSPENDED"}""").andExpect {
            status { isOk() }
            jsonPath("$.flashcardSet.status") { value("SUSPENDED") }
            jsonPath("$.currDay.status") { value("OFF") }
        }
        testData.moveToPast(setId, days = 2)
        sync().andExpect {
            jsonPath("$.currDay.status") { value("OFF") }
            jsonPath("$.currDay.stages.length()") { value(0) }
            jsonPath("$.dayStreak.streak") { value(1) }
        }
        assertThat(timeline()).isEqualTo("CREATED INITIAL COMPLETED OFF OFF OFF")

        assertRefused(complete(), "FSS400")
        val waitingId = testData.flashcards(setId, 1).single()
        assertRefused(
            send(HttpMethod.POST, "/flashcards/launch", """{"ids": [{"id": "$waitingId"}]}"""), "FSS400",
        )

        send(HttpMethod.PATCH, "", """{"status": "ACTIVE"}""").andExpect { status { isOk() } }
        testData.moveToPast(setId, days = 1)
        sync().andExpect { jsonPath("$.currDay.status") { value("NOT_STARTED") } }
        complete().andExpect { jsonPath("$.dayStreak.streak") { value(2) } }
    }

    @Test
    fun `should count the whole vacation as days off although the set wasn't opened during it`() {
        startYesterday()
        complete()
        repeat(2) { send(HttpMethod.POST, "/suspend").andExpect { status { isOk() } } }
        testData.moveToPast(setId, days = 2)

        send(HttpMethod.PATCH, "", "{\"status\": \"ACTIVE\"}").andExpect { status { isOk() } }
        assertThat(timeline()).isEqualTo("CREATED INITIAL COMPLETED OFF OFF")

        testData.moveToPast(setId, days = 1)
        sync().andExpect { jsonPath("$.dayStreak.streak") { value(1) } }
        complete().andExpect { jsonPath("$.dayStreak.streak") { value(2) } }
    }

    @Test
    fun `should not change the days before the schedule`() {
        startYesterday()
        val before = timeline()
        val initialDayId =
            testData.number("SELECT id FROM chronoday WHERE flashcard_set_id = ? AND status = 'INITIAL'", setId)

        assertRefused(update(initialDayId, "COMPLETED"), "CDS400")
        assertRefused(update(testData.lastChronodayId(setId), "INITIAL"), "CDS400")
        update(testData.lastChronodayId(setId), "DONE").andExpect { status { isBadRequest() } }

        assertThat(timeline()).isEqualTo(before)
    }

    @Test
    fun `should not change a day of another set`() {
        startYesterday()
        val anotherSetId = testData.flashcardSet(owner)
        testData.launch(anotherSetId, testData.flashcards(anotherSetId, 1))
        testData.moveToPast(anotherSetId, days = 1)
        sync(anotherSetId)

        update(testData.lastChronodayId(anotherSetId), "COMPLETED").andExpect {
            status { isNotFound() }
            jsonPath("$.errorCode") { value("CHR404") }
        }

        assertThat(timeline(anotherSetId)).isEqualTo("CREATED INITIAL NOT_STARTED")
    }

    @Test
    fun `should let only a commander add and remove the last day`() {
        startYesterday()
        val before = timeline()
        for (path in listOf("/chrono/sync/next", "/chrono/sync/prev")) {
            send(HttpMethod.POST, path).andExpect {
                status { isForbidden() }
                content { string("") }
            }
            assertThat(timeline()).isEqualTo(before)
        }

        val commander = testData.user(roles = "ASTRONAUT,COMMANDER")
        val commanderSetId = testData.flashcardSet(commander)
        testData.launch(commanderSetId, testData.flashcards(commanderSetId, 1))

        send(HttpMethod.POST, "/chrono/sync/next", id = commanderSetId, by = commander)
            .andExpect { status { isOk() } }
        assertThat(timeline(commanderSetId)).isEqualTo("CREATED INITIAL NOT_STARTED")
        send(HttpMethod.POST, "/chrono/sync/prev", id = commanderSetId, by = commander)
            .andExpect { status { isOk() } }
        assertThat(timeline(commanderSetId)).isEqualTo("CREATED INITIAL")
    }

    @Test
    fun `should refuse the timeline of another user`() {
        startYesterday()
        val before = timeline()
        testData.moveToPast(setId, days = 1)
        val dayId = testData.lastChronodayId(setId)
        val anotherUser = testData.user()

        sync(by = anotherUser).andExpect { status { isForbidden() } }
        update(dayId, "COMPLETED", by = anotherUser).andExpect { status { isForbidden() } }
        send(HttpMethod.POST, "/suspend", by = anotherUser).andExpect { status { isForbidden() } }

        assertThat(timeline()).isEqualTo(before)
        assertThat(testData.text("SELECT status FROM flashcard_set WHERE id = ?", setId)).isEqualTo("ACTIVE")
    }

    private fun startYesterday() {
        testData.launch(setId, flashcardIds)
        testData.moveToPast(setId, days = 1)
        sync().andExpect { status { isOk() } }
    }

    private fun sync(id: Long = setId, by: User = owner) = send(HttpMethod.POST, "/chrono/sync", id = id, by = by)

    private fun complete() = update(testData.lastChronodayId(setId), "COMPLETED")

    private fun update(dayId: Long, status: String, by: User = owner) =
        send(HttpMethod.PATCH, "/chrono/bulk", """{"ids": [{"id": "$dayId"}], "status": "$status"}""", by = by)

    private fun assertRefused(result: ResultActionsDsl, code: String) {
        result.andExpect {
            status { isBadRequest() }
            jsonPath("$.errorCode") { value(code) }
        }
    }

    private fun send(
        method: HttpMethod,
        path: String,
        json: String = "{}",
        id: Long = setId,
        by: User = owner,
    ): ResultActionsDsl = mockMvc.request(method, "/api/flashcard-sets/$id$path") {
        with(user(by))
        contentType = MediaType.APPLICATION_JSON
        content = json
    }

    private fun timeline(id: Long = setId) = testData.text(
        """
        SELECT string_agg(status, ' ' ORDER BY chronodate, status = 'INITIAL')
        FROM chronoday WHERE flashcard_set_id = ?
        """,
        id,
    )
}
