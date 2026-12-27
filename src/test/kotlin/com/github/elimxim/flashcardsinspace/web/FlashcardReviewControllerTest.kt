package com.github.elimxim.flashcardsinspace.web

import com.github.elimxim.flashcardsinspace.entity.User
import com.github.elimxim.flashcardsinspace.entity.repository.UserRepository
import com.github.elimxim.flashcardsinspace.security.JwtService
import com.github.elimxim.flashcardsinspace.service.FlashcardReviewService
import com.github.elimxim.flashcardsinspace.web.dto.FlashcardDto
import com.github.elimxim.flashcardsinspace.web.dto.FlashcardSessionBulkUpdateResponse
import com.github.elimxim.flashcardsinspace.web.dto.FlashcardSessionUpdateResponse
import com.github.elimxim.flashcardsinspace.web.dto.ReviewHistoryDto
import com.github.elimxim.flashcardsinspace.web.dto.ReviewSessionDto
import io.mockk.every
import io.mockk.mockk
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.mockito.ArgumentMatchers.anyLong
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
import org.springframework.test.web.servlet.put
import java.time.LocalDate
import java.time.ZonedDateTime
import kotlin.test.Test

@WebMvcTest(FlashcardReviewController::class)
class FlashcardReviewControllerTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockitoBean
    private lateinit var flashcardReviewService: FlashcardReviewService

    @MockitoBean
    private lateinit var jwtService: JwtService

    @MockitoBean
    private lateinit var userRepository: UserRepository

    private val mockUser: User = mockk(relaxed = true) {
        every { emailVerified } returns true
        every { id } returns 1L
    }

    @Nested
    @DisplayName("PUT /api/flashcard-sets/{setId}/review-sessions/{sessionId}/flashcards/{id}")
    inner class UpdateFlashcardInSession {

        @Test
        fun `should return the session alongside the flashcard fields`() {
            given(flashcardReviewService.updateInSession(any(), anyLong(), anyLong(), anyLong(), any()))
                .willReturn(FlashcardSessionUpdateResponse(flashcardDto(10L), reviewSessionDto(7L)))

            val result = mockMvc.put("/api/flashcard-sets/1/review-sessions/7/flashcards/10") {
                with(user(mockUser))
                with(csrf())
                contentType = MediaType.APPLICATION_JSON
                content = "{\"reviewRequest\":{\"reviewDate\":\"2025-01-01\",\"toStage\":\"S2\"}," +
                        "\"sessionRequest\":{\"elapsedTime\":\"42\",\"flashcardIds\":[{\"id\":10}]}}"
            }.andExpect {
                status { isOk() }
            }.andReturn()

            assertThat(result.response.contentAsString)
                .contains("\"id\":10")
                .contains("\"session\":{\"id\":7")
                .doesNotContain("\"flashcard\"")
            then(flashcardReviewService).should().updateInSession(
                any(),
                eq(1L),
                eq(10L),
                eq(7L),
                argThat { reviewRequest?.toStage == "S2" && sessionRequest?.elapsedTime == "42" },
            )
        }
    }

    @Nested
    @DisplayName("PUT /api/flashcard-sets/{setId}/review-sessions/{sessionId}/flashcards/bulk")
    inner class UpdateFlashcardsInSessionBulk {

        @Test
        fun `should pass the session along and return it with the flashcards`() {
            given(flashcardReviewService.updateInSessionBulk(any(), anyLong(), anyLong(), any()))
                .willReturn(FlashcardSessionBulkUpdateResponse(listOf(flashcardDto(1L)), reviewSessionDto(7L)))

            val result = mockMvc.put("/api/flashcard-sets/1/review-sessions/7/flashcards/bulk") {
                with(user(mockUser))
                with(csrf())
                contentType = MediaType.APPLICATION_JSON
                content = "{\"items\":[{\"id\":1,\"reviewRequest\":{\"reviewDate\":\"2025-01-01\",\"toStage\":\"S1\"}}]," +
                        "\"sessionRequest\":{\"elapsedTime\":\"42\",\"flashcardIds\":[{\"id\":\"1\"}]}}"
            }.andExpect {
                status { isOk() }
            }.andReturn()

            assertThat(result.response.contentAsString)
                .contains("\"flashcards\":[{\"id\":1")
                .contains("\"session\":{\"id\":7")
            then(flashcardReviewService).should().updateInSessionBulk(
                any(),
                eq(1L),
                eq(7L),
                argThat { items?.map { it.reviewRequest?.toStage } == listOf("S1") && sessionRequest?.elapsedTime == "42" },
            )
        }
    }
}

private fun flashcardDto(id: Long) = FlashcardDto(
    id = id,
    frontSide = "front $id",
    backSide = "back $id",
    stage = "S1",
    timesReviewed = 0,
    timesAttempted = 0,
    reviewHistory = ReviewHistoryDto(history = emptyList()),
    creationDate = LocalDate.of(2024, 1, 1),
    lastReviewDate = null,
    lastUpdatedAt = null,
)

private fun reviewSessionDto(id: Long) = ReviewSessionDto(
    id = id,
    type = "LIGHTSPEED",
    flashcardIds = listOf(1L),
    elapsedTime = 42,
    startedAt = ZonedDateTime.parse("2024-01-01T00:00:00Z"),
    finishedAt = null,
    lastUpdatedAt = null,
    metadata = null,
)
