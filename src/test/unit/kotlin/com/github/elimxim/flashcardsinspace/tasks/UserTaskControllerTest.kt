package com.github.elimxim.flashcardsinspace.tasks

import com.github.elimxim.flashcardsinspace.auth.token.JwtService
import com.github.elimxim.flashcardsinspace.tasks.launch.FlashcardsLaunchOrderField
import com.github.elimxim.flashcardsinspace.user.User
import com.github.elimxim.flashcardsinspace.user.UserRepository
import io.mockk.every
import io.mockk.mockk
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.ZonedDateTime
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.mockito.ArgumentMatchers.anyLong
import org.mockito.BDDMockito.given
import org.mockito.BDDMockito.then
import org.mockito.kotlin.any
import org.mockito.kotlin.argThat
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.eq
import org.mockito.kotlin.times
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.data.domain.Pageable
import org.springframework.data.domain.PageImpl
import org.springframework.http.MediaType
import org.springframework.orm.ObjectOptimisticLockingFailureException
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.delete
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.patch
import org.springframework.test.web.servlet.post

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
    fun `should pass the request to the service when a task is created`() {
        val request = argumentCaptor<UserTaskCreateRequest>()
        given(userTaskService.create(eq(1L), request.capture())).willReturn(task)

        mockMvc.post("/api/flashcard-sets/1/tasks") {
            with(user(mockUser))
            with(csrf())
            contentType = MediaType.APPLICATION_JSON
            content = """{"type": "FLASHCARDS_LAUNCH", "name": " Launch ",
                "schedule": {"days": [{"day": "MONDAY", "times": ["09:00"]}]},
                "settings": {"count": "5", "order": {"field": "CREATED", "direction": "ASC"}}}"""
        }.andExpect {
            status { isOk() }
            jsonPath("$.id") { value(7) }
            jsonPath("$.schedule.days[0].times[0]") { value("09:00") }
            jsonPath("$.settings.count") { value(5) }
        }

        val sent = request.firstValue
        assertThat(sent.name).isEqualTo("Launch")
        assertThat(sent.schedule?.days?.single()?.times).containsExactly("09:00")
        assertThat((sent.settings as FlashcardsLaunchSettingsRequest).order?.field).isEqualTo("CREATED")
    }

    @Test
    fun `should return the tasks and the state of one`() {
        given(userTaskService.getAll(eq(1L))).willReturn(listOf(task))
        given(userTaskService.getState(eq(1L), eq(7L))).willReturn(UserTaskStateDto(nextRunAt = null, failedAttempts = 2))

        get("").andExpect {
            status { isOk() }
            jsonPath("$.length()") { value(1) }
            jsonPath("$[0].name") { value("Launch") }
        }
        get("/7/state").andExpect {
            status { isOk() }
            jsonPath("$.failedAttempts") { value(2) }
        }
    }

    @Test
    fun `should return a page of runs`() {
        given(userTaskService.getRuns(eq(1L), eq(7L), any()))
            .willAnswer { PageImpl(listOf(run), it.getArgument(2), 5) }

        get("/7/runs?page=1&size=2").andExpect {
            status { isOk() }
            jsonPath("$.content[0].status") { value("SUCCEEDED") }
        }
        get("/7/runs").andExpect { status { isOk() } }

        val pageable = argumentCaptor<Pageable>()
        then(userTaskService).should(times(2)).getRuns(eq(1L), eq(7L), pageable.capture())
        assertThat(pageable.allValues.map { it.pageNumber to it.pageSize }).containsExactly(1 to 2, 0 to 64)
    }

    @Test
    fun `should return no content when the set has no such run`() {
        given(userTaskService.getLatestRun(eq(1L), argThat { status == "SUCCEEDED" })).willReturn(run)

        get("/runs/latest?type=FLASHCARDS_LAUNCH&status=SUCCEEDED").andExpect {
            status { isOk() }
            jsonPath("$.durationMs") { value(1000) }
        }
        get("/runs/latest?type=FLASHCARDS_LAUNCH&status=FAILED").andExpect { status { isNoContent() } }
    }

    @Test
    fun `should return no content when a task is removed`() {
        mockMvc.delete("/api/flashcard-sets/1/tasks/7") {
            with(user(mockUser))
            with(csrf())
        }.andExpect { status { isNoContent() } }

        then(userTaskService).should().remove(eq(1L), eq(7L))
    }

    @Test
    fun `should pass only what is sent to the service when a task is updated`() {
        val request = argumentCaptor<UserTaskUpdateRequest>()
        given(userTaskService.update(eq(1L), eq(7L), request.capture())).willReturn(task)

        mockMvc.patch("/api/flashcard-sets/1/tasks/7") {
            with(user(mockUser))
            with(csrf())
            contentType = MediaType.APPLICATION_JSON
            content = """{"name": " Launch "}"""
        }.andExpect {
            status { isOk() }
            jsonPath("$.id") { value(7) }
        }

        val sent = request.firstValue
        assertThat(sent.name).isEqualTo("Launch")
        assertThat(listOf(sent.type, sent.status, sent.schedule, sent.settings)).containsOnlyNulls()
    }

    @Test
    fun `should return 409 when another request changed the task at the same time`() {
        given(userTaskService.update(anyLong(), anyLong(), any()))
            .willThrow(ObjectOptimisticLockingFailureException(UserTask::class.java, 7L))

        mockMvc.patch("/api/flashcard-sets/1/tasks/7") {
            with(user(mockUser))
            with(csrf())
            contentType = MediaType.APPLICATION_JSON
            content = "{}"
        }.andExpect {
            status { isConflict() }
            jsonPath("$.errorCode") { value("CMD409") }
        }
    }

    private fun get(path: String) = mockMvc.get("/api/flashcard-sets/1/tasks$path") { with(user(mockUser)) }

    private val now = ZonedDateTime.now()

    private val task = UserTaskDto(
        id = 7,
        type = "FLASHCARDS_LAUNCH",
        name = "Launch",
        status = "ACTIVE",
        schedule = UserTaskScheduleDto(listOf(UserTaskScheduleDayDto(DayOfWeek.MONDAY, listOf(LocalTime.of(9, 0))))),
        createdAt = now,
        lastUpdatedAt = null,
        settings = FlashcardsLaunchSettingsDto(5, null, FlashcardsLaunchOrderDto(FlashcardsLaunchOrderField.CREATED, null)),
    )

    private val run = UserTaskRunDto(
        id = 9,
        status = "SUCCEEDED",
        reason = null,
        attempt = 1,
        scheduledAt = now,
        startedAt = now,
        finishedAt = now.plusSeconds(1),
        durationMs = 1000,
        result = null,
    )
}
