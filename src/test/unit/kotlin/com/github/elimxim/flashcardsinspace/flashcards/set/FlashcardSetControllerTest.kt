package com.github.elimxim.flashcardsinspace.flashcards.set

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

@WebMvcTest(FlashcardSetController::class)
class FlashcardSetControllerTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockitoBean
    private lateinit var flashcardSetService: FlashcardSetService

    @MockitoBean
    private lateinit var jwtService: JwtService

    @MockitoBean
    private lateinit var userRepository: UserRepository

    private val mockUser: User = mockk(relaxed = true) {
        every { emailVerified } returns true
        every { id } returns 1L
    }

    @Test
    fun `should pass only what is sent to the service`() {
        given(flashcardSetService.update(eq(7L), any())).willReturn(flashcardSetDto)

        patch("/api/flashcard-sets/7", """{"name": " Stars "}""").andExpect {
            status { isOk() }
            jsonPath("$.id") { value(7) }
        }

        then(flashcardSetService).should().update(
            eq(7L),
            argThat { name == "Stars" && languageId == null && status == null && startedAt == null },
        )
    }

    private fun patch(path: String, json: String): ResultActionsDsl = mockMvc.patch(path) {
        with(user(mockUser))
        with(csrf())
        contentType = MediaType.APPLICATION_JSON
        content = json
    }
}

private val flashcardSetDto = FlashcardSetDto(
    id = 7L,
    name = "Stars",
    status = "ACTIVE",
    languageId = 1L,
    createdAt = ZonedDateTime.parse("2024-01-01T00:00:00Z"),
    startedAt = null,
    lastUpdatedAt = null,
)
