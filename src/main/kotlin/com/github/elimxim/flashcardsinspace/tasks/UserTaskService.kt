package com.github.elimxim.flashcardsinspace.tasks

import com.github.elimxim.flashcardsinspace.flashcards.set.FlashcardSet
import com.github.elimxim.flashcardsinspace.flashcards.set.FlashcardSetService
import com.github.elimxim.flashcardsinspace.flashcards.set.verifyNotArchived
import com.github.elimxim.flashcardsinspace.shared.exception.ApiErrorCode
import com.github.elimxim.flashcardsinspace.shared.exception.HttpConflictException
import com.github.elimxim.flashcardsinspace.shared.exception.HttpInvalidRequestFieldsException
import com.github.elimxim.flashcardsinspace.shared.exception.HttpNotFoundException
import com.github.elimxim.flashcardsinspace.shared.security.escapeJava
import com.github.elimxim.flashcardsinspace.shared.util.executeNotNull
import com.github.elimxim.flashcardsinspace.shared.validation.RequestValidator
import com.github.elimxim.flashcardsinspace.shared.validation.verifyOffset
import com.github.elimxim.flashcardsinspace.shared.withFlashcardSetLock
import com.github.elimxim.flashcardsinspace.shared.withUserTaskLock
import com.github.elimxim.flashcardsinspace.tasks.config.UserTaskProperties
import com.github.elimxim.flashcardsinspace.tasks.config.limitsOf
import com.github.elimxim.flashcardsinspace.tasks.engine.UserTaskRunRepository
import com.github.elimxim.flashcardsinspace.tasks.launch.FlashcardsLaunchUserTask
import org.slf4j.LoggerFactory
import org.springframework.data.domain.Limit
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.support.TransactionTemplate
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime
import kotlin.jvm.optionals.getOrNull

private val log = LoggerFactory.getLogger(UserTaskService::class.java)

@Service
class UserTaskService(
    private val requestValidator: RequestValidator,
    private val userTaskRepository: UserTaskRepository,
    private val userTaskStateRepository: UserTaskStateRepository,
    private val userTaskRunRepository: UserTaskRunRepository,
    private val flashcardSetService: FlashcardSetService,
    private val userTaskProperties: UserTaskProperties,
    transactionManager: PlatformTransactionManager,
) {
    private val transactionTemplate = TransactionTemplate(transactionManager)

    @Transactional(readOnly = true)
    fun getAll(setId: Long): List<UserTaskDto> {
        val flashcardSet = flashcardSetService.getEntity(setId)
        return userTaskRepository.findAllByFlashcardSetAndStatusNot(flashcardSet, UserTaskStatus.ARCHIVED)
            .sortedBy { it.id }
            .map { it.toDto() }
    }

    fun getLimits(): Map<String, UserTaskLimitsDto> = UserTaskType.entries.associate { type ->
        type.name to UserTaskLimitsDto(
            maxPerDay = userTaskProperties.limitsOf(type).maxPerDay,
            scheduleStepMinutes = userTaskProperties.scheduleStepMinutes,
            minScheduleGapMinutes = userTaskProperties.minScheduleGapMinutes,
        )
    }

    @Transactional(readOnly = true)
    fun getState(setId: Long, id: Long): UserTaskStateDto {
        val task = getUserTask(setId, id)
        val state = userTaskStateRepository.findById(id).getOrNull() ?: initialTaskState(task)
        return healedStateCopy(state, task, ZonedDateTime.now()).toDto()
    }

    fun create(setId: Long, request: UserTaskCreateRequest): UserTaskDto = withFlashcardSetLock(setId) {
        transactionTemplate.executeNotNull { createInternal(setId, request) }
    }

    private fun createInternal(setId: Long, request: UserTaskCreateRequest): UserTaskDto {
        log.info("Creating a ${request.type?.escapeJava()} task for set $setId")

        val validRequest = requestValidator.validate(request, UserTaskCreateRequest::toValid)
        val flashcardSet = flashcardSetService.getEntity(setId)

        checkIfTaskExists(flashcardSet, validRequest)

        val task = when (val settings = validRequest.settings) {
            is FlashcardsLaunchSettingsDto -> FlashcardsLaunchUserTask(
                name = validRequest.name ?: randomTaskName(),
                schedule = validRequest.schedule.toEntity(),
                createdAt = ZonedDateTime.now(),
                flashcardSet = flashcardSet,
                settings = settings.toEntity(),
            )
        }

        validRequest.status?.let { task.status = it }

        checkIfScheduleIsCorrect(validRequest.schedule, task.type, userTaskProperties)

        val savedTask = userTaskRepository.save(task)

        userTaskStateRepository.save(initialTaskState(savedTask))
        log.info("Created ${savedTask.type} task ${savedTask.id}")
        return savedTask.toDto()
    }

    @Transactional
    fun update(setId: Long, id: Long, request: UserTaskUpdateRequest): UserTaskDto {
        log.info("Updating task $id for set $setId")

        val validRequest = requestValidator.validate(request, UserTaskUpdateRequest::toValid)
        val task = getUserTask(setId, id)

        task.verifyNotArchived()

        if (validRequest.type != null && validRequest.type != task.type) {
            throw HttpInvalidRequestFieldsException(
                listOf("type"),
                "Task $id is ${task.type}, not ${validRequest.type}",
            )
        }

        validRequest.schedule?.let { checkIfScheduleIsCorrect(it, task.type, userTaskProperties) }

        val changed = mergeUserTask(task, validRequest)
        if (changed) {
            task.lastUpdatedAt = ZonedDateTime.now()
        }

        return task.toDto()
    }

    private fun mergeUserTask(task: UserTask, req: ValidUserTaskUpdateRequest): Boolean {
        var changed = false
        if (req.name != null && task.name != req.name) {
            task.name = req.name
            changed = true
        }

        if (req.status != null && task.status != req.status) {
            task.status = req.status
            changed = true
        }

        val schedule = req.schedule?.toEntity()
        if (schedule != null && task.schedule != schedule) {
            task.schedule = schedule
            changed = true
        }

        when (task) {
            is FlashcardsLaunchUserTask -> {
                val settings = (req.settings as FlashcardsLaunchSettingsDto?)?.toEntity()
                if (settings != null && task.settings != settings) {
                    task.settings = settings
                    changed = true
                }
            }
        }

        return changed
    }

    fun remove(setId: Long, id: Long) = withUserTaskLock(id) {
        transactionTemplate.executeWithoutResult {
            val task = getUserTask(setId, id)

            if (userTaskRunRepository.existsByUserTask(task)) {
                log.info("Archiving task $id for set $setId")
                val now = ZonedDateTime.now()
                task.status = UserTaskStatus.ARCHIVED
                // a repeated request keeps the first time
                task.archivedAt = task.archivedAt ?: now
                task.lastUpdatedAt = now
            } else {
                log.info("Removing task $id for set $setId")
                userTaskStateRepository.deleteById(id)
                userTaskRepository.delete(task)
            }
        }
    }

    @Transactional(readOnly = true)
    fun getLatestRun(setId: Long, request: UserTaskLatestRunRequest): UserTaskRunDto? {
        val validRequest = requestValidator.validate(request, UserTaskLatestRunRequest::toValid)
        return userTaskRunRepository
            .findSetRunsLatestFirst(setId, validRequest.type, validRequest.status, Limit.of(1))
            .firstOrNull()
            ?.toDto()
    }

    @Transactional(readOnly = true)
    fun getRuns(setId: Long, id: Long, pageable: Pageable): Page<UserTaskRunDto> {
        pageable.verifyOffset()
        val task = getUserTask(setId, id)
        return userTaskRunRepository.findAllByUserTaskOrderByStartedAtDescIdDesc(task, pageable).map { it.toDto() }
    }

    private fun getUserTask(setId: Long, id: Long): UserTask {
        val task = userTaskRepository.findByIdAndFlashcardSetId(id, setId)
            ?: throw HttpNotFoundException(ApiErrorCode.UTN404, "Task $id not found in set $setId")
        task.flashcardSet.verifyNotArchived()
        return task
    }

    private fun checkIfTaskExists(flashcardSet: FlashcardSet, req: ValidUserTaskCreateRequest) {
        val exists = userTaskRepository.existsByFlashcardSetAndTypeAndStatusNot(
            flashcardSet, req.type, UserTaskStatus.ARCHIVED
        )

        if (exists)
            throw HttpConflictException(
                ApiErrorCode.UTE409,
                "Set ${flashcardSet.id} already has a ${req.type} task"
            )
    }
}

internal fun checkIfScheduleIsCorrect(schedule: UserTaskScheduleDto, type: UserTaskType, properties: UserTaskProperties) {
    val limits = properties.limitsOf(type)
    val days = schedule.days

    if (days.map { it.day }.toSet().size != days.size)
        throw HttpInvalidRequestFieldsException(listOf("day"), "A weekday appears in the schedule more than once")

    if (days.any { day -> day.times.any { it.minute % properties.scheduleStepMinutes != 0 } })
        throw HttpInvalidRequestFieldsException(
            listOf("times"),
            "Scheduled times must sit on ${properties.scheduleStepMinutes}-minute marks",
        )

    if (days.any { it.times.toSet().size != it.times.size })
        throw HttpInvalidRequestFieldsException(listOf("times"), "A weekday has the same time more than once")

    if (days.any { it.times.size > limits.maxPerDay })
        throw HttpInvalidRequestFieldsException(
            listOf("schedule"),
            "A $type task runs at most ${limits.maxPerDay} times a day",
        )

    if (hasTimesTooClose(days, properties.minScheduleGapMinutes))
        throw HttpInvalidRequestFieldsException(
            listOf("times"),
            "Scheduled times must be at least ${properties.minScheduleGapMinutes} minutes apart",
        )
}

private val SOME_MONDAY: LocalDate = LocalDate.of(2024, 1, 1)

internal fun hasTimesTooClose(days: List<UserTaskScheduleDayDto>, minGapMinutes: Int): Boolean {
    val times = days
        .flatMap { day -> day.times.map { time -> SOME_MONDAY.with(day.day).atTime(time) } }
        .sorted()

    if (times.size < 2) return false

    val pairs = times.zipWithNext() + (times.last() to times.first().plusWeeks(1))
    return pairs.any { (time, next) -> Duration.between(time, next).toMinutes() < minGapMinutes }
}


internal fun initialTaskState(task: UserTask): UserTaskState = UserTaskState(
    userTask = task,
    nextRunAt = if (task.isActive()) taskRunTime(task, task.changedAt()) else null,
    taskVersion = task.version,
    timezone = task.userTimezone(),
)
