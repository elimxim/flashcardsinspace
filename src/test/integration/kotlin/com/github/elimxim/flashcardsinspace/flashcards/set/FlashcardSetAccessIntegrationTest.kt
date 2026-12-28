package com.github.elimxim.flashcardsinspace.flashcards.set

import com.github.elimxim.flashcardsinspace.IntegrationTest
import com.github.elimxim.flashcardsinspace.TestData
import com.github.elimxim.flashcardsinspace.user.User
import com.github.elimxim.flashcardsinspace.user.UserRepository
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.http.HttpMethod
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping

/**
 * Calls every endpoint of a set without a body, so only the security rules can give these answers:
 * a controller would refuse many of the requests as invalid. A new endpoint is covered by itself.
 */
@IntegrationTest
class FlashcardSetAccessIntegrationTest @Autowired constructor(
    private val mockMvc: MockMvc,
    private val testData: TestData,
    private val userRepository: UserRepository,
    @Qualifier("requestMappingHandlerMapping")
    private val handlerMapping: RequestMappingHandlerMapping,
) {
    private val owner = testData.user()
    private val setId = testData.flashcardSet(owner)

    @Test
    fun `should refuse every request of another user, even an admin`() {
        val admin = testData.user(roles = "ASTRONAUT,COMMANDER")

        assertRefused(setId, by = admin, "403 FSU403")
    }

    @Test
    fun `should refuse every request in any letter case`() {
        assertRefused(setId, by = testData.user(), "403 FSU403") { it.replace("/api/flashcard-sets", "/API/Flashcard-Sets") }
    }

    @Test
    fun `should refuse every request of an owner without a verified email`() {
        owner.emailVerified = false
        val unverified = userRepository.save(owner)

        assertRefused(setId, by = unverified, "403 UFO403")
    }

    @Test
    fun `should not find a set that doesn't exist`() {
        assertRefused(setId = Long.MAX_VALUE, by = owner, "404 FSE404")
    }

    @Test
    fun `should refuse every request without a login`() {
        assertRefused(setId, by = null, "401 ")
    }

    @Test
    fun `should refuse a set id that is not a number`() {
        assertThat(send(HttpMethod.GET, "/api/flashcard-sets/abc/flashcards", owner)).isEqualTo("403 ")
        assertThat(send(HttpMethod.GET, "/api/flashcard-sets/${"9".repeat(30)}", owner)).isEqualTo("403 ")
    }

    @Test
    fun `should let the owner in`() {
        assertThat(send(HttpMethod.GET, "/api/flashcard-sets/$setId", owner)).startsWith("200")
        assertThat(send(HttpMethod.GET, "/api/flashcard-sets/$setId/flashcards", owner)).startsWith("200")
    }

    private fun assertRefused(setId: Long, by: User?, expected: String, changePath: (String) -> String = { it }) {
        val endpoints = setEndpoints()
        assertThat(endpoints).isNotEmpty()

        val answers = endpoints.associate { (method, pattern) ->
            val path = pattern.replaceFirst(VARIABLE, setId.toString()).replace(VARIABLE, "1")
            "$method $pattern" to send(method, changePath(path), by)
        }

        assertThat(answers.filterValues { it != expected }).isEmpty()
    }

    /** The status and the error code */
    private fun send(method: HttpMethod, path: String, by: User?): String {
        val response = mockMvc.request(method, path) {
            by?.let { with(user(it)) }
        }.andReturn().response
        val errorCode = Regex(""""errorCode":"(\w+)"""").find(response.contentAsString)?.groupValues?.get(1)
        return "${response.status} ${errorCode.orEmpty()}"
    }

    private fun setEndpoints(): List<Pair<HttpMethod, String>> = handlerMapping.handlerMethods.keys.flatMap { info ->
        info.patternValues.filter { it.startsWith("/api/flashcard-sets/{") }.flatMap { pattern ->
            info.methodsCondition.methods.map { it.asHttpMethod() to pattern }
        }
    }
}

private val VARIABLE = Regex("""\{[^}]*}""")
