package com.github.elimxim.flashcardsinspace.flashcards

import com.github.elimxim.flashcardsinspace.auth.token.JwtService
import com.github.elimxim.flashcardsinspace.user.User
import com.github.elimxim.flashcardsinspace.user.UserRepository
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
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest
import org.springframework.http.MediaType
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.delete
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.patch
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.put
import java.time.LocalDate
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
            given(flashcardService.getAll(anyLong(), any())).willReturn(page)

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
            given(flashcardService.getAll(anyLong(), any())).willReturn(page)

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
            given(flashcardService.getAll(anyLong(), any())).willReturn(page)

            mockMvc.get("/api/flashcard-sets/1/flashcards") {
                with(user(mockUser))
            }.andExpect {
                status { isOk() }
            }

            then(flashcardService).should().getAll(anyLong(), argThat { pageSize == 256 })
        }
    }

    @Nested
    @DisplayName("PATCH /api/flashcard-sets/{setId}/flashcards/{id}")
    inner class UpdateFlashcardContent {

        @Test
        fun `should return the updated flashcard`() {
            given(flashcardService.updateContent(anyLong(), anyLong(), any())).willReturn(flashcardDto(1L))

            mockMvc.patch("/api/flashcard-sets/1/flashcards/1") {
                with(user(mockUser))
                with(csrf())
                contentType = MediaType.APPLICATION_JSON
                content = "{\"frontSide\":\"front\",\"backSide\":\"back\"}"
            }.andExpect {
                status { isOk() }
                jsonPath("$.id") { value(1) }
            }

            then(flashcardService).should().updateContent(
                eq(1L),
                eq(1L),
                argThat { frontSide == "front" && backSide == "back" },
            )
        }
    }

    @Nested
    @DisplayName("POST /api/flashcard-sets/{setId}/flashcards")
    inner class AddFlashcard {

        @Test
        fun `should return the created flashcard`() {
            given(flashcardService.add(anyLong(), any()))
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

            then(flashcardService).should().add(eq(1L), argThat { stage == "S3" && draft == null })
        }

        @Test
        fun `should pass on that it is a draft`() {
            given(flashcardService.add(anyLong(), any()))
                .willReturn(FlashcardCreationResponse(flashcardDto(1L)))

            mockMvc.post("/api/flashcard-sets/1/flashcards") {
                with(user(mockUser))
                with(csrf())
                contentType = MediaType.APPLICATION_JSON
                content = "{\"stage\":\"WR\",\"creationDate\":\"2025-01-01\",\"draft\":true}"
            }.andExpect { status { isOk() } }

            then(flashcardService).should().add(eq(1L), argThat { draft == true })
        }
    }

    @Nested
    @DisplayName("PUT /api/flashcard-sets/{setId}/flashcards/{id}/publish")
    inner class PublishFlashcard {

        @Test
        fun `should publish the flashcard without a body`() {
            mockMvc.put("/api/flashcard-sets/1/flashcards/2/publish") {
                with(user(mockUser))
                with(csrf())
            }.andExpect { status { isNoContent() } }

            then(flashcardService).should().publish(1L, 2L)
        }
    }

    @Nested
    @DisplayName("POST /api/flashcard-sets/{setId}/flashcards/bulk")
    inner class AddFlashcardsBulk {

        @Test
        fun `should return the created flashcards`() {
            given(flashcardService.addBulk(anyLong(), any()))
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
            given(flashcardService.launch(anyLong(), any()))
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
                eq(1L),
                argThat { ids?.map { it.id } == listOf("1", "2") },
            )
        }
    }

    @Nested
    @DisplayName("POST /api/flashcard-sets/{setId}/flashcards/move-back")
    inner class MoveFlashcardsBack {

        @Test
        fun `should return the moved flashcards`() {
            given(flashcardService.moveBack(anyLong(), any()))
                .willReturn(FlashcardMoveBackResponse(listOf(flashcardDto(1L))))

            mockMvc.post("/api/flashcard-sets/1/flashcards/move-back") {
                with(user(mockUser))
                with(csrf())
                contentType = MediaType.APPLICATION_JSON
                content = "{\"ids\":[{\"id\":1}],\"reviewDate\":\"2025-01-01\"}"
            }.andExpect {
                status { isOk() }
                jsonPath("$.flashcards.length()") { value(1) }
            }

            then(flashcardService).should().moveBack(
                eq(1L),
                argThat { ids?.map { it.id } == listOf("1") && reviewDate == "2025-01-01" },
            )
        }
    }

    @Nested
    @DisplayName("PATCH /api/flashcard-sets/{setId}/flashcards/bulk")
    inner class UpdateFlashcardsContentBulk {

        @Test
        fun `should return the updated flashcards`() {
            given(flashcardService.updateContentBulk(anyLong(), any()))
                .willReturn(FlashcardContentBulkUpdateResponse(listOf(flashcardDto(1L), flashcardDto(2L))))

            mockMvc.patch("/api/flashcard-sets/1/flashcards/bulk") {
                with(user(mockUser))
                with(csrf())
                contentType = MediaType.APPLICATION_JSON
                content = "{\"items\":[{\"id\":1,\"contentRequest\":{\"frontSide\":\"one\"}}," +
                        "{\"id\":2,\"contentRequest\":{\"frontSide\":\"two\"}}]}"
            }.andExpect {
                status { isOk() }
                jsonPath("$.flashcards.length()") { value(2) }
            }

            then(flashcardService).should().updateContentBulk(
                eq(1L),
                argThat { items?.map { it.contentRequest?.frontSide } == listOf("one", "two") },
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

            then(flashcardService).should().removeBulk(anyLong(), argThat { ids == null })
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
