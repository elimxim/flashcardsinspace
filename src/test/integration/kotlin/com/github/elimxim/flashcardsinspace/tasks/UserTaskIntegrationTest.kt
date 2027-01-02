package com.github.elimxim.flashcardsinspace.tasks

import com.github.elimxim.flashcardsinspace.IntegrationTest
import com.github.elimxim.flashcardsinspace.simultaneously
import com.github.elimxim.flashcardsinspace.TestData
import com.github.elimxim.flashcardsinspace.user.User
import com.jayway.jsonpath.JsonPath
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.orm.ObjectOptimisticLockingFailureException
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.request
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionTemplate
import java.util.concurrent.CompletableFuture

@IntegrationTest
class UserTaskIntegrationTest @Autowired constructor(
    private val mockMvc: MockMvc,
    private val testData: TestData,
    private val userTaskService: UserTaskService,
    transactionManager: PlatformTransactionManager,
) {
    private val transactionTemplate = TransactionTemplate(transactionManager)
    private val owner = testData.user()
    private val setId = testData.flashcardSet(owner)

    @Test
    fun `should create, change and remove a launch schedule`() {
        val id = createdId()
        send(HttpMethod.GET, "").andExpect {
            status { isOk() }
            jsonPath("$.length()") { value(1) }
            jsonPath("$[0].id") { value(id) }
            jsonPath("$[0].status") { value("ACTIVE") }
            jsonPath("$[0].schedule.days[0].day") { value("MONDAY") }
            jsonPath("$[0].schedule.days[0].times[0]") { value("09:00") }
            jsonPath("$[0].settings.count") { value(5) }
            jsonPath("$[0].settings.s1Limit") { value(20) }
            jsonPath("$[0].settings.order.field") { value("CREATED") }
        }
        send(HttpMethod.GET, "/$id/state").andExpect { jsonPath("$.nextRunAt") { isNotEmpty() } }

        send(HttpMethod.PATCH, "/$id", request(name = "Changed", status = "FROZEN", count = 7)).andExpect {
            status { isOk() }
            jsonPath("$.name") { value("Changed") }
            jsonPath("$.settings.count") { value(7) }
        }
        send(HttpMethod.GET, "").andExpect {
            jsonPath("$[0].status") { value("FROZEN") }
            jsonPath("$[0].settings.count") { value(7) }
        }
        send(HttpMethod.GET, "/$id/state").andExpect { jsonPath("$.nextRunAt") { value(null) } }

        send(HttpMethod.DELETE, "/$id").andExpect { status { isNoContent() } }
        assertThat(testData.number("SELECT count(*) FROM user_task WHERE id = ?", id)).isZero()
        assertThat(testData.number("SELECT count(*) FROM user_task_state WHERE user_task_id = ?", id)).isZero()
    }

    @Test
    fun `should keep the values of a schedule that are not sent`() {
        val id = createdId()

        send(HttpMethod.PATCH, "/$id", """{"status": "FROZEN"}""").andExpect { status { isOk() } }
        send(HttpMethod.GET, "").andExpect {
            jsonPath("$[0].status") { value("FROZEN") }
            jsonPath("$[0].name") { value("Launch") }
            jsonPath("$[0].schedule.days[0].times[0]") { value("09:00") }
            jsonPath("$[0].settings.count") { value(5) }
            jsonPath("$[0].settings.s1Limit") { value(20) }
        }

        val settings = """{"count": "7", "order": {"field": "CREATED", "direction": "ASC"}}"""
        send(HttpMethod.PATCH, "/$id", """{"type": "FLASHCARDS_LAUNCH", "settings": $settings}""").andExpect { status { isOk() } }
        send(HttpMethod.GET, "").andExpect {
            jsonPath("$[0].status") { value("FROZEN") }
            jsonPath("$[0].schedule.days[0].day") { value("MONDAY") }
            jsonPath("$[0].settings.count") { value(7) }
            // replaced as a whole, and without a limit means no limit
            jsonPath("$[0].settings.s1Limit") { value(null) }
        }
    }

    @Test
    fun `should keep the runs of a removed task and let the set have a new one`() {
        val id = createdId()
        testData.taskRun(id)

        send(HttpMethod.DELETE, "/$id").andExpect { status { isNoContent() } }
        assertThat(testData.text("SELECT status FROM user_task WHERE id = ?", id)).isEqualTo("ARCHIVED")
        assertThat(testData.text("SELECT archived_at FROM user_task WHERE id = ?", id)).isNotNull()
        send(HttpMethod.GET, "").andExpect { jsonPath("$.length()") { value(0) } }
        assertRefused(send(HttpMethod.PATCH, "/$id", request()), 400, "UTA400")

        createdId()
        send(HttpMethod.GET, "/$id/runs").andExpect {
            status { isOk() }
            jsonPath("$.content.length()") { value(1) }
        }
        send(HttpMethod.GET, "/runs/latest?type=FLASHCARDS_LAUNCH&status=SUCCEEDED").andExpect { status { isOk() } }
        send(HttpMethod.GET, "/runs/latest?type=FLASHCARDS_LAUNCH&status=FAILED").andExpect { status { isNoContent() } }
    }

    @Test
    fun `should create one task when several are requested at the same moment`() {
        val statuses = simultaneously(5) { send(HttpMethod.POST, "", request()).andReturn().response.status }

        assertThat(statuses).containsExactlyInAnyOrder(200, 409, 409, 409, 409)
        assertThat(testData.number("SELECT count(*) FROM user_task WHERE flashcard_set_id = ?", setId)).isEqualTo(1)
    }

    @Test
    fun `should not overwrite a change made at the same time`() {
        val id = createdId()

        assertThatThrownBy {
            transactionTemplate.executeWithoutResult {
                userTaskService.update(setId, id, testData.launchTaskUpdateRequest(count = 9))
                // saved before the change above is
                CompletableFuture.supplyAsync { send(HttpMethod.PATCH, "/$id", request(count = 8)) }.join()
                    .andExpect { status { isOk() } }
            }
        }.isInstanceOf(ObjectOptimisticLockingFailureException::class.java)

        send(HttpMethod.GET, "").andExpect { jsonPath("$[0].settings.count") { value(8) } }
    }

    @Test
    fun `should refuse an invalid task and change nothing`() {
        val id = createdId()

        listOf(
            request(status = "ARCHIVED"),
            request(count = 0),
            request(time = "09:05"),
            request(day = "SOMEDAY"),
            """{"type": "FLASHCARDS_LAUNCH"}""",
            """{"status": "FROZEN", "settings": {"count": "7", "order": {"field": "CREATED"}}}""",
            """{"type": "FLASHCARDS_LAUNCH", "settings": {"count": "7"}}""",
        ).forEach { assertRefused(send(HttpMethod.PATCH, "/$id", it), 400, "IRF400") }

        send(HttpMethod.GET, "").andExpect {
            jsonPath("$[0].status") { value("ACTIVE") }
            jsonPath("$[0].settings.count") { value(5) }
            jsonPath("$[0].lastUpdatedAt") { value(null) }
        }
    }

    @Test
    fun `should refuse another user and a task of another set`() {
        val id = createdId()
        val requests = listOf(
            HttpMethod.PATCH to "/$id", HttpMethod.DELETE to "/$id", HttpMethod.GET to "/$id/state", HttpMethod.GET to "/$id/runs",
        )

        val another = testData.user()
        requests.forEach { (method, path) ->
            send(method, path, request(), by = another).andExpect { status { isForbidden() } }
        }
        send(HttpMethod.GET, "", by = another).andExpect { status { isForbidden() } }

        val otherSetId = testData.flashcardSet(owner)
        requests.forEach { (method, path) ->
            assertRefused(send(method, path, request(count = 9), setId = otherSetId), 404, "UTN404")
        }

        send(HttpMethod.GET, "").andExpect { jsonPath("$[0].settings.count") { value(5) } }
    }

    @Test
    fun `should return the limits of the tasks to a logged-in user only`() {
        val path = "/api/properties/tasks/limits"

        mockMvc.get(path) { with(user(owner)) }.andExpect {
            status { isOk() }
            jsonPath("$.FLASHCARDS_LAUNCH.maxPerDay") { value(1) }
        }
        mockMvc.get(path).andExpect { status { isUnauthorized() } }
    }

    private fun createdId(): Long {
        val result = send(HttpMethod.POST, "", request()).andExpect { status { isOk() } }
        return JsonPath.read<Number>(result.andReturn().response.contentAsString, "$.id").toLong()
    }

    private fun request(
        name: String = "Launch",
        status: String = "ACTIVE",
        day: String = "MONDAY",
        time: String = "09:00",
        count: Int = 5,
    ) = """{"type": "FLASHCARDS_LAUNCH", "name": "$name", "status": "$status",
        "schedule": {"days": [{"day": "$day", "times": ["$time"]}]},
        "settings": {"count": "$count", "s1Limit": "20", "order": {"field": "CREATED", "direction": "ASC"}}}"""

    private fun assertRefused(result: ResultActionsDsl, status: Int, code: String) {
        result.andExpect {
            status { isEqualTo(status) }
            jsonPath("$.errorCode") { value(code) }
        }
    }

    private fun send(
        method: HttpMethod,
        path: String,
        body: String? = null,
        by: User = owner,
        setId: Long = this.setId,
    ): ResultActionsDsl =
        mockMvc.request(method, "/api/flashcard-sets/$setId/tasks$path") {
            with(user(by))
            contentType = MediaType.APPLICATION_JSON
            content = body
        }
}
