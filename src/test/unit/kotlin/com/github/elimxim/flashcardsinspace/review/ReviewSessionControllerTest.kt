package com.github.elimxim.flashcardsinspace.review

import com.github.elimxim.flashcardsinspace.auth.token.JwtService
import com.github.elimxim.flashcardsinspace.user.User
import com.github.elimxim.flashcardsinspace.user.UserRepository
import io.mockk.every
import io.mockk.mockk
import java.time.ZonedDateTime
import org.junit.jupiter.api.Test
import org.mockito.BDDMockito.given
import org.mockito.BDDMockito.then
import org.mockito.kotlin.any
import org.mockito.kotlin.argThat
import org.mockito.kotlin.eq
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.http.MediaType
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.patch

@WebMvcTest(ReviewSessionController::class)
class ReviewSessionControllerTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockitoBean
    private lateinit var reviewSessionService: ReviewSessionService

    @MockitoBean
    private lateinit var jwtService: JwtService

    @MockitoBean
    private lateinit var userRepository: UserRepository

    private val mockUser: User = mockk(relaxed = true) {
        every { emailVerified } returns true
        every { id } returns 1L
    }

    @Test
    fun `should return the updated session`() {
        given(reviewSessionService.updateReviewSession(eq(1L), eq(7L), any<ReviewSessionUpdateRequest>()))
            .willReturn(sessionDto)

        patch(SESSION, """{"elapsedTime": 42, "flashcardIds": [{"id": 10}]}""").andExpect {
            status { isOk() }
            jsonPath("$.id") { value(7) }
        }

        then(reviewSessionService).should().updateReviewSession(
            eq(1L),
            eq(7L),
            argThat<ReviewSessionUpdateRequest> {
                elapsedTime == "42" && flashcardIds?.map { it.id } == listOf("10") && finished == null && metadata == null
            },
        )
    }

    @Test
    fun `should return no content for a repeated finish`() {
        given(reviewSessionService.updateReviewSession(eq(1L), eq(7L), any<ReviewSessionUpdateRequest>()))
            .willReturn(null)

        patch(SESSION, """{"elapsedTime": 42, "finished": true}""").andExpect {
            status { isNoContent() }
            content { string("") }
        }
    }

    private fun patch(path: String, json: String): ResultActionsDsl = mockMvc.patch(path) {
        with(user(mockUser))
        with(csrf())
        contentType = MediaType.APPLICATION_JSON
        content = json
    }
}

private const val SESSION = "/api/flashcard-sets/1/review-sessions/7"

private val sessionDto = ReviewSessionDto(
    id = 7L,
    type = "LIGHTSPEED",
    flashcardIds = listOf(10L),
    elapsedTime = 42,
    startedAt = ZonedDateTime.parse("2024-01-01T00:00:00Z"),
    finishedAt = null,
    lastUpdatedAt = null,
    metadata = null,
)
