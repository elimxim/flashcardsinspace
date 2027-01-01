package com.github.elimxim.flashcardsinspace.flashcards.chrono

import com.github.elimxim.flashcardsinspace.auth.token.JwtService
import com.github.elimxim.flashcardsinspace.user.User
import com.github.elimxim.flashcardsinspace.user.UserRepository
import io.mockk.every
import io.mockk.mockk
import java.time.LocalDate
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

@WebMvcTest(ChronoController::class)
class ChronoControllerTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockitoBean
    private lateinit var chronoService: ChronoService

    @MockitoBean
    private lateinit var jwtService: JwtService

    @MockitoBean
    private lateinit var userRepository: UserRepository

    private val mockUser: User = mockk(relaxed = true) {
        every { emailVerified } returns true
        every { id } returns 1L
    }

    @Test
    fun `should return the changed days`() {
        val day = ChronodayDto(7L, LocalDate.of(2024, 1, 1), seqNumber = 1, status = "COMPLETED", stages = listOf("S1"))
        given(chronoService.bulkUpdate(eq(1L), any()))
            .willReturn(ChronoUpdateResponse(listOf(day), DayStreakDto(1, day.chronodate)))

        patch("/api/flashcard-sets/1/chrono/bulk", """{"ids": [{"id": 7}], "status": " COMPLETED "}""").andExpect {
            status { isOk() }
            jsonPath("$.chronodays[0].id") { value(7) }
            jsonPath("$.dayStreak.streak") { value(1) }
        }

        then(chronoService).should().bulkUpdate(
            eq(1L),
            argThat { ids?.map { it.id } == listOf("7") && status == "COMPLETED" },
        )
    }

    private fun patch(path: String, json: String): ResultActionsDsl = mockMvc.patch(path) {
        with(user(mockUser))
        with(csrf())
        contentType = MediaType.APPLICATION_JSON
        content = json
    }
}
