package com.github.elimxim.flashcardsinspace.web

import com.github.elimxim.flashcardsinspace.entity.User
import com.github.elimxim.flashcardsinspace.entity.repository.UserRepository
import com.github.elimxim.flashcardsinspace.security.JwtService
import com.github.elimxim.flashcardsinspace.service.FlashcardService
import com.github.elimxim.flashcardsinspace.web.dto.FlashcardBulkCreationResponse
import com.github.elimxim.flashcardsinspace.web.dto.FlashcardBulkUpdateResponse
import com.github.elimxim.flashcardsinspace.web.dto.FlashcardCreationResponse
import com.github.elimxim.flashcardsinspace.web.dto.FlashcardDto
import com.github.elimxim.flashcardsinspace.web.dto.FlashcardLaunchResponse
import com.github.elimxim.flashcardsinspace.web.dto.FlashcardUpdateResponse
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
import org.mockito.kotlin.anyOrNull
import org.mockito.kotlin.argThat
import org.mockito.kotlin.eq
import org.mockito.kotlin.isNull
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest
import org.springframework.http.MediaType
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.delete
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.put
import java.time.LocalDate
import java.time.ZonedDateTime
import kotlin.test.Test

@WebMvcTest(FlashcardController::class)
class FlashcardControllerTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockitoBean
    private lateinit var flashcardService: FlashcardService

    @MockitoBean
    private lateinit var jwtService: JwtService

    @MockitoBean
    private lateinit var userRepository: UserRepository

    private val mockUser: User = mockk(relaxed = true) {
        every { emailVerified } returns true
        every { id } returns 1L
    }

    @Nested
    @DisplayName("GET /api/flashcard-sets/{setId}/flashcards")
    inner class GetFlashcards {

        @Test
        fun `should return 200 with page content when total fits in one page`() {
            val flashcards = listOf(flashcardDto(1L), flashcardDto(2L))
            val page = PageImpl(flashcards, PageRequest.of(0, 256), flashcards.size.toLong())
            given(flashcardService.getAll(any(), anyLong(), any())).willReturn(page)

            val result = mockMvc.get("/api/flashcard-sets/1/flashcards") {
                with(user(mockUser))
            }.andExpect {
                status { isOk() }
            }.andReturn()

            assertThat(result.response.contentAsString)
                .contains("\"last\":true")
                .contains("\"totalPages\":1")
        }

        @Test
        fun `should return last=false when total exceeds page size`() {
            val flashcards = (1..256).map { flashcardDto(it.toLong()) }
            val page = PageImpl(flashcards, PageRequest.of(0, 256), 512L)
            given(flashcardService.getAll(any(), anyLong(), any())).willReturn(page)

            val result = mockMvc.get("/api/flashcard-sets/1/flashcards") {
                with(user(mockUser))
            }.andExpect {
                status { isOk() }
            }.andReturn()

            assertThat(result.response.contentAsString)
                .contains("\"last\":false")
                .contains("\"totalPages\":2")
        }

        @Test
        fun `should use default page size of 256 when no params given`() {
            val page = PageImpl<FlashcardDto>(emptyList(), PageRequest.of(0, 256), 0L)
            given(flashcardService.getAll(any(), anyLong(), any())).willReturn(page)

            mockMvc.get("/api/flashcard-sets/1/flashcards") {
                with(user(mockUser))
            }.andExpect {
                status { isOk() }
            }

            then(flashcardService).should().getAll(any(), anyLong(), argThat { pageSize == 256 })
        }
    }

    @Nested
    @DisplayName("PUT /api/flashcard-sets/{setId}/flashcards/{id}")
    inner class UpdateFlashcard {

        @Test
        fun `should return flashcard fields at the top level when no session is attached`() {
            given(flashcardService.update(any(), anyLong(), anyLong(), any(), anyOrNull()))
                .willReturn(FlashcardUpdateResponse(flashcardDto(1L)))

            val result = mockMvc.put("/api/flashcard-sets/1/flashcards/1") {
                with(user(mockUser))
                with(csrf())
                contentType = MediaType.APPLICATION_JSON
                content = "{\"stage\":\"S2\"}"
            }.andExpect {
                status { isOk() }
            }.andReturn()

            assertThat(result.response.contentAsString)
                .contains("\"id\":1")
                .contains("\"stage\":\"S1\"")
                .doesNotContain("\"flashcard\"")
                .doesNotContain("\"session\"")
        }

        @Test
        fun `should return the session alongside the flashcard fields when a session is attached`() {
            given(flashcardService.update(any(), anyLong(), anyLong(), any(), anyOrNull()))
                .willReturn(FlashcardUpdateResponse(flashcardDto(1L), reviewSessionDto(7L)))

            val result = mockMvc.put("/api/flashcard-sets/1/flashcards/1?sessionId=7") {
                with(user(mockUser))
                with(csrf())
                contentType = MediaType.APPLICATION_JSON
                content = "{\"stage\":\"S2\",\"sessionRequest\":{\"elapsedTime\":\"42\"}}"
            }.andExpect {
                status { isOk() }
            }.andReturn()

            assertThat(result.response.contentAsString)
                .contains("\"id\":1")
                .contains("\"session\":{\"id\":7")
                .doesNotContain("\"flashcard\"")
        }
    }

    @Nested
    @DisplayName("POST /api/flashcard-sets/{setId}/flashcards")
    inner class AddFlashcard {

        @Test
        fun `should return the created flashcard`() {
            given(flashcardService.add(any(), anyLong(), any()))
                .willReturn(FlashcardCreationResponse(flashcardDto(1L)))

            mockMvc.post("/api/flashcard-sets/1/flashcards") {
                with(user(mockUser))
                with(csrf())
                contentType = MediaType.APPLICATION_JSON
                content = "{\"frontSide\":\"front\",\"stage\":\"S3\",\"creationDate\":\"2025-01-01\"}"
            }.andExpect {
                status { isOk() }
                jsonPath("$.flashcard.id") { value(1) }
            }

            then(flashcardService).should().add(any(), eq(1L), argThat { stage == "S3" })
        }
    }

    @Nested
    @DisplayName("POST /api/flashcard-sets/{setId}/flashcards/bulk")
    inner class AddFlashcardsBulk {

        @Test
        fun `should return the created flashcards`() {
            given(flashcardService.addBulk(any(), anyLong(), any()))
                .willReturn(FlashcardBulkCreationResponse(listOf(flashcardDto(1L), flashcardDto(2L))))

            mockMvc.post("/api/flashcard-sets/1/flashcards/bulk") {
                with(user(mockUser))
                with(csrf())
                contentType = MediaType.APPLICATION_JSON
                content = "{\"requests\":[" +
                        "{\"frontSide\":\"one\",\"stage\":\"S3\",\"creationDate\":\"2025-01-01\"}," +
                        "{\"frontSide\":\"two\",\"creationDate\":\"2025-01-01\"}]}"
            }.andExpect {
                status { isOk() }
                jsonPath("$.flashcards.length()") { value(2) }
            }

            then(flashcardService).should().addBulk(
                any(),
                eq(1L),
                argThat { requests?.map { it.frontSide } == listOf("one", "two") },
            )
        }
    }

    @Nested
    @DisplayName("POST /api/flashcard-sets/{setId}/flashcards/launch")
    inner class LaunchFlashcards {

        @Test
        fun `should return the launched flashcards and whether the set was started`() {
            given(flashcardService.launch(any(), anyLong(), any()))
                .willReturn(FlashcardLaunchResponse(listOf(flashcardDto(1L), flashcardDto(2L)), listOf(1L, 2L), initialized = true))

            val result = mockMvc.post("/api/flashcard-sets/1/flashcards/launch") {
                with(user(mockUser))
                with(csrf())
                contentType = MediaType.APPLICATION_JSON
                content = "{\"ids\":[{\"id\":\"1\"},{\"id\":\"2\"}]}"
            }.andExpect {
                status { isOk() }
            }.andReturn()

            assertThat(result.response.contentAsString)
                .contains("\"flashcards\":[{\"id\":1")
                .contains("{\"id\":2")
                .contains("\"initialized\":true")
            then(flashcardService).should().launch(
                any(),
                eq(1L),
                argThat { ids?.map { it.id } == listOf("1", "2") },
            )
        }
    }

    @Nested
    @DisplayName("PUT /api/flashcard-sets/{setId}/flashcards/bulk")
    inner class UpdateFlashcardsBulk {

        @Test
        fun `should return the updated flashcards`() {
            given(flashcardService.updateBulk(any(), anyLong(), any(), anyOrNull()))
                .willReturn(FlashcardBulkUpdateResponse(listOf(flashcardDto(1L), flashcardDto(2L))))

            val result = mockMvc.put("/api/flashcard-sets/1/flashcards/bulk") {
                with(user(mockUser))
                with(csrf())
                contentType = MediaType.APPLICATION_JSON
                content = "{\"requests\":[{\"id\":1,\"flashcard\":{\"stage\":\"S1\"}}," +
                        "{\"id\":2,\"flashcard\":{\"stage\":\"S1\"}}]}"
            }.andExpect {
                status { isOk() }
            }.andReturn()

            assertThat(result.response.contentAsString)
                .contains("\"flashcards\":[{\"id\":1")
                .contains("{\"id\":2")
                .doesNotContain("\"session\"")
            then(flashcardService).should().updateBulk(
                any(),
                anyLong(),
                argThat { requests?.map { it.id } == listOf("1", "2") },
                isNull(),
            )
        }

        @Test
        fun `should pass the session along and return it when a session is attached`() {
            given(flashcardService.updateBulk(any(), anyLong(), any(), anyOrNull()))
                .willReturn(FlashcardBulkUpdateResponse(listOf(flashcardDto(1L)), reviewSessionDto(7L)))

            val result = mockMvc.put("/api/flashcard-sets/1/flashcards/bulk?sessionId=7") {
                with(user(mockUser))
                with(csrf())
                contentType = MediaType.APPLICATION_JSON
                content = "{\"requests\":[{\"id\":1,\"flashcard\":{\"stage\":\"S1\"}}]," +
                        "\"sessionRequest\":{\"elapsedTime\":\"42\",\"flashcardIds\":[{\"id\":\"1\"}]}}"
            }.andExpect {
                status { isOk() }
            }.andReturn()

            assertThat(result.response.contentAsString)
                .contains("\"flashcards\":[{\"id\":1")
                .contains("\"session\":{\"id\":7")
            then(flashcardService).should().updateBulk(
                any(),
                anyLong(),
                argThat { sessionRequest?.elapsedTime == "42" },
                eq(7L),
            )
        }
    }

    @Nested
    @DisplayName("DELETE /api/flashcard-sets/{setId}/flashcards/bulk")
    inner class RemoveFlashcardsBulk {

        @Test
        fun `should pass comma-separated ids to the service`() {
            mockMvc.delete("/api/flashcard-sets/1/flashcards/bulk?ids=1,2") {
                with(user(mockUser))
                with(csrf())
            }.andExpect {
                status { isOk() }
            }

            then(flashcardService).should().removeBulk(
                any(),
                anyLong(),
                argThat { ids?.map { it.id } == listOf("1", "2") },
            )
        }

        @Test
        fun `should pass repeated ids to the service`() {
            mockMvc.delete("/api/flashcard-sets/1/flashcards/bulk?ids=1&ids=2") {
                with(user(mockUser))
                with(csrf())
            }.andExpect {
                status { isOk() }
            }

            then(flashcardService).should().removeBulk(
                any(),
                anyLong(),
                argThat { ids?.map { it.id } == listOf("1", "2") },
            )
        }

        @Test
        fun `should leave the ids for the validator to reject when they are missing`() {
            mockMvc.delete("/api/flashcard-sets/1/flashcards/bulk") {
                with(user(mockUser))
                with(csrf())
            }.andExpect {
                status { isOk() }
            }

            then(flashcardService).should().removeBulk(any(), anyLong(), argThat { ids == null })
        }
    }
}

private fun flashcardDto(id: Long) = FlashcardDto(
    id = id,
    frontSide = "front $id",
    backSide = "back $id",
    stage = "S1",
    timesReviewed = 0,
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
