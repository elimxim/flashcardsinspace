package com.github.elimxim.flashcardsinspace.flashcards.set

import com.github.elimxim.flashcardsinspace.IntegrationTest
import com.github.elimxim.flashcardsinspace.TestData
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.http.HttpMethod
import org.springframework.http.HttpMethod.DELETE
import org.springframework.http.HttpMethod.GET
import org.springframework.http.HttpMethod.PATCH
import org.springframework.http.HttpMethod.POST
import org.springframework.http.HttpMethod.PUT
import org.springframework.http.MediaType
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.MvcResult
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping
import org.springframework.web.util.ServletRequestPathUtils
import tools.jackson.databind.json.JsonMapper

@IntegrationTest
class ArchivedFlashcardSetIntegrationTest @Autowired constructor(
    private val mockMvc: MockMvc,
    private val testData: TestData,
    private val jsonMapper: JsonMapper,
    @Qualifier("requestMappingHandlerMapping")
    private val handlerMapping: RequestMappingHandlerMapping,
) {
    private val owner = testData.user()
    private val setId = testData.flashcardSet(owner)

    @Test
    fun `should answer every request to an archived set as if it didn't exist`() {
        val ids = testData.flashcards(setId, 30)
        val id = ids.first()
        val audio = "/flashcards/$id/audio"
        val audioId = testData.audio(setId, id)
        val picture = "/flashcards/$id/picture"
        val pictureId = testData.picture(setId, id)
        testData.launch(setId, listOf(id))
        val dayId = testData.lastChronodayId(setId)
        val sessionId = testData.reviewSession(setId)
        val taskId = testData.launchTask(setId)
        val task = jsonMapper.writeValueAsString(testData.launchTaskCreateRequest())
        val flashcard = """{"frontSide": "Mars", "stage": "WR", "creationDate": "2026-12-01"}"""
        val text = """{"frontSide": "Mars"}"""
        val session = """{"type": "LIGHTSPEED", "chronodayId": "$dayId"}"""
        val sessionUpdate = """{"elapsedTime": 1000, "flashcardIds": [{"id": "$id"}]}"""
        val review = """{"reviewDate": "2026-12-02", "fromStage": "S1", "toStage": "S2"}"""
        assertThat(send(json(DELETE, "")).response.status).isEqualTo(200)
        assertThat(setStatus()).isEqualTo("ARCHIVED")

        val results = listOf(
            json(GET, ""),
            json(PATCH, "", """{"status": "ACTIVE"}"""),
            json(POST, "/suspend", "{}"),
            json(GET, "/flashcards"),
            json(POST, "/flashcards", flashcard),
            json(PATCH, "/flashcards/$id", text),
            json(PUT, "/flashcards/$id/publish"),
            json(DELETE, "/flashcards/$id"),
            json(POST, "/flashcards/bulk", """{"requests": [$flashcard]}"""),
            json(PATCH, "/flashcards/bulk", """{"items": [{"id": "$id", "contentRequest": $text}]}"""),
            json(DELETE, "/flashcards/bulk?ids=$id"),
            json(POST, "/flashcards/launch", """{"ids": [{"id": "${ids[1]}"}]}"""),
            json(POST, "/flashcards/move-back", """{"ids": [{"id": "$id"}], "reviewDate": "2026-12-02"}"""),
            json(GET, "/audios/metadata"),
            file("$audio?side=FRONT"),
            json(GET, "$audio?side=FRONT"),
            json(GET, "$audio/$audioId"),
            json(DELETE, "$audio/$audioId"),
            json(GET, "/pictures/metadata"),
            json(GET, "/pictures/thumbnails?side=FRONT&ids=$id"),
            file("$picture?side=FRONT"),
            json(GET, "$picture?side=FRONT"),
            json(GET, "$picture/$pictureId"),
            json(DELETE, "$picture/$pictureId"),
            json(POST, "/chrono/sync"),
            json(POST, "/chrono/sync/next"),
            json(POST, "/chrono/sync/prev"),
            json(PATCH, "/chrono/bulk", """{"ids": [{"id": "$dayId"}], "status": "COMPLETED"}"""),
            json(POST, "/review-sessions", session),
            json(GET, "/review-sessions/$sessionId"),
            json(PATCH, "/review-sessions/$sessionId", sessionUpdate),
            json(POST, "/review-sessions/$sessionId/children", session),
            json(GET, "/review-sessions/latest-uncompleted-quiz"),
            json(
                PUT, "/review-sessions/$sessionId/flashcards/$id",
                """{"reviewRequest": $review, "sessionRequest": $sessionUpdate}"""
            ),
            json(
                PUT, "/review-sessions/$sessionId/flashcards/bulk",
                """{"items": [{"id": "$id", "reviewRequest": $review}], "sessionRequest": $sessionUpdate}"""
            ),
            json(GET, "/tasks"),
            json(POST, "/tasks", task),
            json(PATCH, "/tasks/$taskId", task),
            json(DELETE, "/tasks/$taskId"),
            json(GET, "/tasks/$taskId/state"),
            json(GET, "/tasks/$taskId/runs"),
            json(GET, "/tasks/runs/latest?type=FLASHCARDS_LAUNCH&status=SUCCEEDED"),
        ).map { send(it) }

        assertThat(results.filterNot { it.isSetNotFound() }.map { "${it.endpoint()} ${it.response.status}" }).isEmpty()
        // removing a set again is allowed: FlashcardSetRemovalIntegrationTest
        assertThat(results.map { it.endpoint() } + "DELETE $SET").containsExactlyInAnyOrderElementsOf(setEndpoints())
        assertThat(setStatus()).isEqualTo("ARCHIVED")
        assertThat(testData.number("SELECT count(*) FROM flashcard WHERE flashcard_set_id = ?", setId)).isEqualTo(30)
    }

    private fun json(method: HttpMethod, path: String, json: String = ""): MockHttpServletRequestBuilder =
        request(method, "/api/flashcard-sets/$setId$path").contentType(MediaType.APPLICATION_JSON).content(json)

    private fun file(path: String) =
        multipart("/api/flashcard-sets/$setId$path").file("file", byteArrayOf(1, 2, 3))

    /** As an admin, because only they can move a set to another day */
    private fun send(request: AbstractMockHttpServletRequestBuilder<*>): MvcResult {
        val admin = UsernamePasswordAuthenticationToken(owner, null, listOf(SimpleGrantedAuthority("COMMANDER")))
        return mockMvc.perform(request.with(authentication(admin))).andReturn()
    }

    private fun MvcResult.isSetNotFound() = response.status == 404 && "FSE404" in response.contentAsString

    /** Found by the request, because a refused one never reaches Spring MVC */
    private fun MvcResult.endpoint(): String {
        ServletRequestPathUtils.parseAndCache(request)
        val info = handlerMapping.handlerMethods.keys.firstNotNullOf { it.getMatchingCondition(request) }
        return endpoint(request.method.orEmpty(), info.patternValues.single())
    }

    private fun setEndpoints(): List<String> = handlerMapping.handlerMethods.keys.flatMap { info ->
        info.patternValues.filter { it.startsWith("/api/flashcard-sets/{") }.flatMap { pattern ->
            info.methodsCondition.methods.map { endpoint(it.name, pattern) }
        }
    }

    /** The variable of the set is named id or setId */
    private fun endpoint(method: String, pattern: String) =
        "$method ${pattern.replace(Regex("""\{[^}]*}"""), "{}")}"

    private fun setStatus() = testData.text("SELECT status FROM flashcard_set WHERE id = ?", setId)
}

private const val SET = "/api/flashcard-sets/{}"
