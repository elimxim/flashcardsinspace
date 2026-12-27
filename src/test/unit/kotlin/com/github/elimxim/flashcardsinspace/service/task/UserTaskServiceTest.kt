package com.github.elimxim.flashcardsinspace.service.task

import com.github.elimxim.flashcardsinspace.entity.*
import com.github.elimxim.flashcardsinspace.entity.repository.UserTaskRepository
import com.github.elimxim.flashcardsinspace.entity.repository.UserTaskRunRepository
import com.github.elimxim.flashcardsinspace.entity.repository.UserTaskStateRepository
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardSet
import com.github.elimxim.flashcardsinspace.flashcards.VerificationService
import com.github.elimxim.flashcardsinspace.shared.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.shared.exception.HttpBadRequestException
import com.github.elimxim.flashcardsinspace.shared.exception.HttpConflictException
import com.github.elimxim.flashcardsinspace.shared.exception.HttpInvalidRequestFieldsException
import com.github.elimxim.flashcardsinspace.shared.exception.HttpNotFoundException
import com.github.elimxim.flashcardsinspace.shared.validation.RequestValidator
import com.github.elimxim.flashcardsinspace.user.User
import com.github.elimxim.flashcardsinspace.web.dto.FlashcardsLaunchOrderDto
import com.github.elimxim.flashcardsinspace.web.dto.FlashcardsLaunchSettingsDto
import com.github.elimxim.flashcardsinspace.web.dto.UserTaskLimitsDto
import com.github.elimxim.flashcardsinspace.web.dto.UserTaskRequest
import com.github.elimxim.flashcardsinspace.web.dto.UserTaskLatestRunRequest
import com.github.elimxim.flashcardsinspace.web.dto.UserTaskScheduleDayDto
import com.github.elimxim.flashcardsinspace.web.dto.UserTaskScheduleDto
import com.github.elimxim.flashcardsinspace.web.dto.ValidUserTaskRequest
import com.github.elimxim.flashcardsinspace.web.dto.ValidUserTaskLatestRunRequest
import com.github.elimxim.flashcardsinspace.web.dto.toValid
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.spyk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.entry
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.data.domain.Limit
import java.time.DayOfWeek
import java.time.DayOfWeek.MONDAY
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.util.*

private const val SET_ID = 1L
private const val TASK_ID = 7L

class UserTaskServiceTest {
    private val requestValidator = mockk<RequestValidator>()
    private val userTaskRepository = mockk<UserTaskRepository>(relaxed = true)
    private val userTaskStateRepository = mockk<UserTaskStateRepository>(relaxed = true)
    private val userTaskRunRepository = mockk<UserTaskRunRepository>(relaxed = true)
    // real task lookup through userTaskRepository; the set lookup is stubbed below
    private val verificationService = spyk(VerificationService(mockk(), mockk()))

    private val properties = UserTaskProperties()

    private val service = UserTaskService(
        requestValidator = requestValidator,
        userTaskRepository = userTaskRepository,
        userTaskStateRepository = userTaskStateRepository,
        userTaskRunRepository = userTaskRunRepository,
        verificationService = verificationService,
        userTaskProperties = properties,
        transactionManager = mockk(relaxed = true),
    )

    private val user = mockk<User>(relaxed = true) {
        every { emailVerified } returns true
    }
    private val flashcardSet = mockk<FlashcardSet> {
        every { id } returns SET_ID
        every { user.timezone } returns "UTC"
    }
    private val request = UserTaskRequest()

    @BeforeEach
    fun setUp() {
        every { verificationService.getVerifiedFlashcardSet(user, SET_ID) } returns flashcardSet
        every { userTaskRepository.findAllByFlashcardSetAndStatusNot(flashcardSet, UserTaskStatus.ARCHIVED) } returns
                emptyList()
        every { userTaskRepository.save(any<UserTask>()) } answers { firstArg() }
        every { userTaskStateRepository.save(any<UserTaskState>()) } answers { firstArg() }
        every { userTaskStateRepository.findById(any()) } returns Optional.empty()
        givenRequest(count = 5)
    }

    @Test
    fun `should return the set's latest run of the type and status`() {
        val request = latestRunRequest()
        every {
            userTaskRunRepository.findSetRunsLatestFirst(
                SET_ID, UserTaskType.FLASHCARDS_LAUNCH, UserTaskRunStatus.SUCCEEDED, Limit.of(1),
            )
        } returns listOf(run(7L, ZonedDateTime.now()))

        val run = service.getLatestRun(user, SET_ID, request)

        assertThat(run?.id).isEqualTo(7L)
    }

    @Test
    fun `should return no latest run when the set has none`() {
        val request = latestRunRequest()
        every { userTaskRunRepository.findSetRunsLatestFirst(any(), any(), any(), any()) } returns emptyList()

        val run = service.getLatestRun(user, SET_ID, request)

        assertThat(run).isNull()
    }

    private fun run(id: Long, finishedAt: ZonedDateTime) = UserTaskRun(
        id = id,
        status = UserTaskRunStatus.SUCCEEDED,
        attempt = 1,
        scheduledAt = finishedAt,
        startedAt = finishedAt,
        finishedAt = finishedAt,
        result = FlashcardsLaunchRunResult(flashcardIds = listOf(1L, 2L), initialized = false),
        userTask = mockk(relaxed = true),
    )

    private fun latestRunRequest(): UserTaskLatestRunRequest {
        val request = UserTaskLatestRunRequest()
        every { requestValidator.validate(request, UserTaskLatestRunRequest::toValid) } returns
                ValidUserTaskLatestRunRequest(UserTaskType.FLASHCARDS_LAUNCH, UserTaskRunStatus.SUCCEEDED)
        return request
    }

    @Test
    fun `should create an active task with a synced state`() {
        val state = slot<UserTaskState>()
        every { userTaskStateRepository.save(capture(state)) } answers { firstArg() }

        val dto = service.create(user, SET_ID, request)

        assertThat(dto.status).isEqualTo(UserTaskStatus.ACTIVE.name)
        assertThat(state.captured.taskVersion).isEqualTo(0)
        assertThat(state.captured.timezone).isEqualTo("UTC")
        val nextRunAt = state.captured.nextRunAt?.withZoneSameInstant(ZoneOffset.UTC)
        assertThat(nextRunAt?.dayOfWeek).isEqualTo(DayOfWeek.MONDAY)
        assertThat(nextRunAt?.toLocalTime()).isEqualTo(LocalTime.of(9, 0))
        assertThat(dto.schedule.days).containsExactly(UserTaskScheduleDayDto(DayOfWeek.MONDAY, listOf(LocalTime.of(9, 0))))
    }

    @Test
    fun `should show the next run of a change the engine hasn't healed yet`() {
        val task = givenTask(task())
        val staleState = UserTaskState(userTask = task, taskVersion = -1, timezone = "UTC")
        every { userTaskStateRepository.findById(TASK_ID) } returns Optional.of(staleState)

        val dto = service.getState(user, SET_ID, TASK_ID)

        assertThat(dto.nextRunAt?.withZoneSameInstant(ZoneOffset.UTC)?.dayOfWeek).isEqualTo(DayOfWeek.MONDAY)
        assertThat(dto.failedAttempts).isEqualTo(0)
    }

    @Test
    fun `should name a task when the request leaves the name out`() {
        givenRequest(count = 5, name = null)

        val dto = service.create(user, SET_ID, request)

        assertThat(dto.name).isNotBlank()
    }

    @Test
    fun `should sort ascending when the request has no direction`() {
        givenRequest(count = 5, order = FlashcardsLaunchOrderDto(FlashcardsLaunchOrderField.FRONT_SIDE, null))

        val dto = service.create(user, SET_ID, request)

        assertThat((dto.settings as FlashcardsLaunchSettingsDto).order)
            .isEqualTo(FlashcardsLaunchOrderDto(FlashcardsLaunchOrderField.FRONT_SIDE, SortDirection.ASC))
    }

    @Test
    fun `should ignore a direction sent with the random order`() {
        givenRequest(count = 5, order = FlashcardsLaunchOrderDto(FlashcardsLaunchOrderField.RANDOM, SortDirection.DESC))

        val dto = service.create(user, SET_ID, request)

        assertThat((dto.settings as FlashcardsLaunchSettingsDto).order)
            .isEqualTo(FlashcardsLaunchOrderDto(FlashcardsLaunchOrderField.RANDOM, null))
    }

    @Test
    fun `should refuse a second flashcards launch task in a set`() {
        every {
            userTaskRepository.existsByFlashcardSetAndTypeAndStatusNot(
                flashcardSet, UserTaskType.FLASHCARDS_LAUNCH, UserTaskStatus.ARCHIVED
            )
        } returns true

        val exception = assertThrows<HttpConflictException> {
            service.create(user, SET_ID, request)
        }

        assertThat(exception.apiErrorCode).isEqualTo(ApiErrorCode.UTE409)
    }

    @Test
    fun `should update a task and leave its state to the engine`() {
        val task = givenTask(task())
        givenRequest(count = 10, schedule = listOf(DayOfWeek.FRIDAY to listOf("18:00")))

        service.update(user, SET_ID, TASK_ID, request)

        assertThat(task.settings.count).isEqualTo(10)
        assertThat(task.schedule.days.keys).containsExactly(DayOfWeek.FRIDAY)
        assertThat(task.lastUpdatedAt).isNotNull()
        verify(exactly = 0) { userTaskStateRepository.save(any()) }
    }

    @Test
    fun `should create a frozen task without a next run`() {
        val state = slot<UserTaskState>()
        every { userTaskStateRepository.save(capture(state)) } answers { firstArg() }
        givenRequest(count = 5, status = UserTaskStatus.FROZEN)

        val dto = service.create(user, SET_ID, request)

        assertThat(dto.status).isEqualTo(UserTaskStatus.FROZEN.name)
        assertThat(state.captured.nextRunAt).isNull()
    }

    @Test
    fun `should update the settings and the status together`() {
        val task = givenTask(task())
        givenRequest(count = 10, status = UserTaskStatus.FROZEN)

        service.update(user, SET_ID, TASK_ID, request)

        assertThat(task.settings.count).isEqualTo(10)
        assertThat(task.status).isEqualTo(UserTaskStatus.FROZEN)
        assertThat(task.lastUpdatedAt).isNotNull()
    }

    @Test
    fun `should freeze and unfreeze a task`() {
        val task = givenTask(task())

        givenRequest(count = 5, status = UserTaskStatus.FROZEN)
        service.update(user, SET_ID, TASK_ID, request)

        assertThat(task.status).isEqualTo(UserTaskStatus.FROZEN)
        assertThat(task.lastUpdatedAt).isNotNull()

        givenRequest(count = 5, status = UserTaskStatus.ACTIVE)
        service.update(user, SET_ID, TASK_ID, request)

        assertThat(task.status).isEqualTo(UserTaskStatus.ACTIVE)
        verify(exactly = 0) { userTaskStateRepository.save(any()) }
    }

    @Test
    fun `should keep the status when the update leaves it out`() {
        val task = givenTask(task().apply { status = UserTaskStatus.FROZEN })
        givenRequest(count = 10)

        service.update(user, SET_ID, TASK_ID, request)

        assertThat(task.status).isEqualTo(UserTaskStatus.FROZEN)
    }

    @Test
    fun `should not touch a task when nothing changed`() {
        val task = givenTask(task())

        service.update(user, SET_ID, TASK_ID, request)

        assertThat(task.lastUpdatedAt).isNull()
    }

    @Test
    fun `should keep the name when the update leaves it out`() {
        val task = givenTask(task())
        givenRequest(count = 5, name = null)

        service.update(user, SET_ID, TASK_ID, request)

        assertThat(task.name).isEqualTo("Autopilot")
        assertThat(task.lastUpdatedAt).isNull()
    }

    @Test
    fun `should refuse to update an archived task`() {
        givenTask(task().apply { status = UserTaskStatus.ARCHIVED })

        val exception = assertThrows<HttpBadRequestException> {
            service.update(user, SET_ID, TASK_ID, request)
        }

        assertThat(exception.apiErrorCode).isEqualTo(ApiErrorCode.UTA400)
    }

    @Test
    fun `should refuse a weekday that appears twice`() {
        givenRequest(
            count = 5,
            schedule = listOf(DayOfWeek.MONDAY to listOf("09:00"), DayOfWeek.MONDAY to listOf("10:00")),
        )

        val exception = assertThrows<HttpInvalidRequestFieldsException> {
            service.create(user, SET_ID, request)
        }

        assertThat(exception.fields).containsExactly("day")
    }

    @Test
    fun `should refuse times less than an hour apart`() {
        // a once-a-day task: only times on neighbouring days can be this close
        givenRequest(count = 5, schedule = listOf(DayOfWeek.MONDAY to listOf("23:30"), DayOfWeek.TUESDAY to listOf("00:20")))

        val exception = assertThrows<HttpInvalidRequestFieldsException> {
            service.create(user, SET_ID, request)
        }

        assertThat(exception.fields).containsExactly("times")
    }

    @Test
    fun `should refuse times less than an hour apart across the end of the week`() {
        givenRequest(
            count = 5,
            schedule = listOf(DayOfWeek.MONDAY to listOf("00:10"), DayOfWeek.SUNDAY to listOf("23:30")),
        )

        val exception = assertThrows<HttpInvalidRequestFieldsException> {
            service.create(user, SET_ID, request)
        }

        assertThat(exception.fields).containsExactly("times")
    }

    @Test
    fun `should refuse the same time twice on a weekday`() {
        givenRequest(count = 5, schedule = listOf(DayOfWeek.MONDAY to listOf("09:00", "09:00")))

        val exception = assertThrows<HttpInvalidRequestFieldsException> {
            service.create(user, SET_ID, request)
        }

        assertThat(exception.fields).containsExactly("times")
    }

    @Test
    fun `should refuse more than one time a day for a once-a-day task`() {
        givenRequest(count = 5, schedule = listOf(DayOfWeek.MONDAY to listOf("09:00", "18:00")))

        val exception = assertThrows<HttpInvalidRequestFieldsException> {
            service.create(user, SET_ID, request)
        }

        assertThat(exception.fields).containsExactly("schedule")
    }

    @Test
    fun `should give a new frozen task no next run`() {
        val task = launchTask(mapOf(MONDAY to listOf(LocalTime.parse("18:00")))).apply {
            status = UserTaskStatus.FROZEN
        }

        assertThat(initialTaskState(task).nextRunAt).isNull()
    }

    @Test
    fun `should plan a new task's first run from when it was created`() {
        // created on Tuesday 2026-12-01, by a user in Berlin
        val task = launchTask(mapOf(MONDAY to listOf(LocalTime.parse("09:00"))), timezone = "Europe/Berlin")

        val state = initialTaskState(task)

        assertThat(state.nextRunAt).isEqualTo(utc(7, 8))
        assertThat(state.taskVersion).isEqualTo(task.version)
        assertThat(state.timezone).isEqualTo("Europe/Berlin")
    }

    @Test
    fun `should accept times exactly an hour apart`() {
        val days = listOf(
            UserTaskScheduleDayDto(MONDAY, listOf(LocalTime.parse("23:30"))),
            UserTaskScheduleDayDto(DayOfWeek.TUESDAY, listOf(LocalTime.parse("00:30"))),
        )

        assertThat(hasTimesTooClose(days, 60)).isFalse()
    }

    @Test
    fun `should find times too close on neighbouring weekdays`() {
        val days = listOf(
            UserTaskScheduleDayDto(DayOfWeek.TUESDAY, listOf(LocalTime.parse("00:20"))),
            UserTaskScheduleDayDto(MONDAY, listOf(LocalTime.parse("23:30"))),
        )

        assertThat(hasTimesTooClose(days, 60)).isTrue()
    }

    @Test
    fun `should measure times against the configured gap`() {
        val days = listOf(UserTaskScheduleDayDto(MONDAY, listOf(LocalTime.parse("09:00"), LocalTime.parse("10:30"))))

        assertThat(hasTimesTooClose(days, 90)).isFalse()
        assertThat(hasTimesTooClose(days, 100)).isTrue()
    }

    @Test
    fun `should accept a single time and the same time every day`() {
        val once = listOf(UserTaskScheduleDayDto(MONDAY, listOf(LocalTime.parse("09:00"))))
        val daily = DayOfWeek.entries.map { UserTaskScheduleDayDto(it, listOf(LocalTime.parse("09:00"))) }

        assertThat(hasTimesTooClose(once, 60)).isFalse()
        assertThat(hasTimesTooClose(daily, 60)).isFalse()
    }

    @Test
    fun `should accept a correct schedule`() {
        val schedule = UserTaskScheduleDto(
            days = listOf(
                UserTaskScheduleDayDto(MONDAY, listOf(LocalTime.parse("09:00"))),
                UserTaskScheduleDayDto(DayOfWeek.FRIDAY, listOf(LocalTime.parse("18:30"))),
            ),
        )

        checkIfScheduleIsCorrect(schedule, UserTaskType.FLASHCARDS_LAUNCH, UserTaskProperties())
    }

    @Test
    fun `should refuse a time off the configured marks`() {
        val schedule = UserTaskScheduleDto(days = listOf(UserTaskScheduleDayDto(MONDAY, listOf(LocalTime.parse("09:15")))))

        val exception = assertThrows<HttpInvalidRequestFieldsException> {
            checkIfScheduleIsCorrect(schedule, UserTaskType.FLASHCARDS_LAUNCH, UserTaskProperties(scheduleStepMinutes = 10))
        }

        assertThat(exception.fields).containsExactly("times")
        checkIfScheduleIsCorrect(schedule, UserTaskType.FLASHCARDS_LAUNCH, UserTaskProperties(scheduleStepMinutes = 15))
    }

    @Test
    fun `should accept as many times a day as the config allows`() {
        val schedule = UserTaskScheduleDto(
            days = listOf(UserTaskScheduleDayDto(MONDAY, listOf(LocalTime.parse("09:00"), LocalTime.parse("18:00")))),
        )

        checkIfScheduleIsCorrect(schedule, UserTaskType.FLASHCARDS_LAUNCH, UserTaskProperties(flashcardsLaunch = UserTaskLimits(maxPerDay = 2)))
    }

    @Test
    fun `should refuse more times a day than the config allows`() {
        val schedule = UserTaskScheduleDto(
            days = listOf(
                UserTaskScheduleDayDto(
                    MONDAY,
                    listOf(LocalTime.parse("09:00"), LocalTime.parse("13:00"), LocalTime.parse("18:00")),
                ),
            ),
        )

        val exception = assertThrows<HttpInvalidRequestFieldsException> {
            checkIfScheduleIsCorrect(schedule, UserTaskType.FLASHCARDS_LAUNCH, UserTaskProperties(flashcardsLaunch = UserTaskLimits(maxPerDay = 2)))
        }

        assertThat(exception.fields).containsExactly("schedule")
    }

    @Test
    fun `should give the limits of every task type from the config`() {
        val configured = UserTaskService(
            requestValidator = requestValidator,
            userTaskRepository = userTaskRepository,
            userTaskStateRepository = userTaskStateRepository,
            userTaskRunRepository = userTaskRunRepository,
            verificationService = verificationService,
            userTaskProperties = UserTaskProperties(
                scheduleStepMinutes = 15,
                minScheduleGapMinutes = 90,
                flashcardsLaunch = UserTaskLimits(maxPerDay = 3),
            ),
            transactionManager = mockk(relaxed = true),
        )

        assertThat(configured.getLimits()).containsExactly(
            entry("FLASHCARDS_LAUNCH", UserTaskLimitsDto(maxPerDay = 3, scheduleStepMinutes = 15, minScheduleGapMinutes = 90)),
        )
    }

    @Test
    fun `should not find a task of another set`() {
        givenTask(task(flashcardSet = mockk { every { id } returns 99L }))

        val exception = assertThrows<HttpNotFoundException> {
            service.update(user, SET_ID, TASK_ID, request)
        }

        assertThat(exception.apiErrorCode).isEqualTo(ApiErrorCode.UTN404)
    }

    @Test
    fun `should archive a task that has runs`() {
        val task = givenTask(task())
        every { userTaskRunRepository.existsByUserTask(task) } returns true

        service.remove(user, SET_ID, TASK_ID)

        assertThat(task.status).isEqualTo(UserTaskStatus.ARCHIVED)
        assertThat(task.archivedAt).isNotNull()
        verify(exactly = 0) { userTaskRepository.delete(any()) }
    }

    @Test
    fun `should remove a task that never ran`() {
        val task = givenTask(task())
        every { userTaskRunRepository.existsByUserTask(task) } returns false

        service.remove(user, SET_ID, TASK_ID)

        verify { userTaskStateRepository.deleteById(TASK_ID) }
        verify { userTaskRepository.delete(task) }
    }

    private fun givenTask(task: FlashcardsLaunchUserTask): FlashcardsLaunchUserTask {
        every { userTaskRepository.findById(TASK_ID) } returns Optional.of(task)
        return task
    }

    private fun givenRequest(
        count: Int,
        schedule: List<Pair<DayOfWeek, List<String>>> = listOf(DayOfWeek.MONDAY to listOf("09:00")),
        name: String? = "Autopilot",
        order: FlashcardsLaunchOrderDto = FlashcardsLaunchOrderDto(FlashcardsLaunchOrderField.CREATED, null),
        status: UserTaskStatus? = null,
    ) {
        every { requestValidator.validate(request, UserTaskRequest::toValid) } returns ValidUserTaskRequest(
            type = UserTaskType.FLASHCARDS_LAUNCH,
            name = name,
            status = status,
            schedule = UserTaskScheduleDto(
                days = schedule.map { (day, times) ->
                    UserTaskScheduleDayDto(day, times.map { LocalTime.parse(it) })
                },
            ),
            settings = FlashcardsLaunchSettingsDto(count = count, s1Limit = null, order = order),
        )
    }

    private fun task(flashcardSet: FlashcardSet = this.flashcardSet) = FlashcardsLaunchUserTask(
        name = "Autopilot",
        schedule = UserTaskSchedule(mapOf(DayOfWeek.MONDAY to listOf(LocalTime.parse("09:00")))),
        createdAt = ZonedDateTime.now().minusDays(1),
        flashcardSet = flashcardSet,
        settings = FlashcardsLaunchSettings(
            count = 5,
            order = FlashcardsLaunchOrder(FlashcardsLaunchOrderField.CREATED, SortDirection.ASC),
        ),
    )
}
