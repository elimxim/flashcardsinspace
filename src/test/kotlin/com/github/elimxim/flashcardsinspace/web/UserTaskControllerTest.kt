package com.github.elimxim.flashcardsinspace.web

import com.github.elimxim.flashcardsinspace.entity.User
import com.github.elimxim.flashcardsinspace.entity.UserTask
import com.github.elimxim.flashcardsinspace.entity.repository.UserRepository
import com.github.elimxim.flashcardsinspace.security.JwtService
import com.github.elimxim.flashcardsinspace.service.task.UserTaskService
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Test
import org.mockito.ArgumentMatchers.anyLong
import org.mockito.BDDMockito.given
import org.mockito.kotlin.any
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.http.MediaType
import org.springframework.orm.ObjectOptimisticLockingFailureException
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.put

@WebMvcTest(UserTaskController::class)
class UserTaskControllerTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @MockitoBean
    private lateinit var userTaskService: UserTaskService

    @MockitoBean
    private lateinit var jwtService: JwtService

    @MockitoBean
    private lateinit var userRepository: UserRepository

    private val mockUser: User = mockk(relaxed = true) {
        every { emailVerified } returns true
        every { id } returns 1L
    }

    @Test
    fun `should return 409 when another request changed the task at the same time`() {
        given(userTaskService.update(any(), anyLong(), anyLong(), any()))
            .willThrow(ObjectOptimisticLockingFailureException(UserTask::class.java, 7L))

        mockMvc.put("/api/flashcard-sets/1/tasks/7") {
            with(user(mockUser))
            with(csrf())
            contentType = MediaType.APPLICATION_JSON
            content = "{}"
        }.andExpect {
            status { isConflict() }
            jsonPath("$.errorCode") { value("CMD409") }
        }
    }
}
