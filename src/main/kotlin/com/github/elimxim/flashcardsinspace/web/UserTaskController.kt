package com.github.elimxim.flashcardsinspace.web

import com.github.elimxim.flashcardsinspace.entity.User
import com.github.elimxim.flashcardsinspace.security.normalize
import com.github.elimxim.flashcardsinspace.service.task.UserTaskService
import com.github.elimxim.flashcardsinspace.util.withLoggingContext
import com.github.elimxim.flashcardsinspace.web.dto.*
import org.springframework.data.domain.Pageable
import org.springframework.data.web.PageableDefault
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.stereotype.Controller
import org.springframework.web.bind.annotation.*

@Controller
@RequestMapping("/api/flashcard-sets/{setId:\\d+}/tasks")
class UserTaskController(
    private val userTaskService: UserTaskService,
) {

    @GetMapping
    fun getTasks(
        @AuthenticationPrincipal user: User,
        @PathVariable setId: Long,
    ): ResponseEntity<List<UserTaskDto>> = withLoggingContext(user) {
        return ResponseEntity.ok(userTaskService.getAll(user, setId))
    }

    @PostMapping
    fun createTask(
        @AuthenticationPrincipal user: User,
        @PathVariable setId: Long,
        @RequestBody request: UserTaskRequest,
    ): ResponseEntity<UserTaskDto> = withLoggingContext(user) {
        return ResponseEntity.ok(userTaskService.create(user, setId, request.normalize()))
    }

    @PutMapping("/{id:\\d+}")
    fun updateTask(
        @AuthenticationPrincipal user: User,
        @PathVariable setId: Long,
        @PathVariable id: Long,
        @RequestBody request: UserTaskRequest,
    ): ResponseEntity<UserTaskDto> = withLoggingContext(user) {
        return ResponseEntity.ok(userTaskService.update(user, setId, id, request.normalize()))
    }

    @PutMapping("/{id:\\d+}/status")
    fun changeTaskStatus(
        @AuthenticationPrincipal user: User,
        @PathVariable setId: Long,
        @PathVariable id: Long,
        @RequestBody request: UserTaskStatusRequest,
    ): ResponseEntity<UserTaskDto> = withLoggingContext(user) {
        return ResponseEntity.ok(userTaskService.changeStatus(user, setId, id, request.normalize()))
    }

    @DeleteMapping("/{id:\\d+}")
    fun removeTask(
        @AuthenticationPrincipal user: User,
        @PathVariable setId: Long,
        @PathVariable id: Long,
    ): ResponseEntity<Unit> = withLoggingContext(user) {
        userTaskService.remove(user, setId, id)
        return ResponseEntity.noContent().build()
    }

    @GetMapping("/{id:\\d+}/state")
    fun getTaskState(
        @AuthenticationPrincipal user: User,
        @PathVariable setId: Long,
        @PathVariable id: Long,
    ): ResponseEntity<UserTaskStateDto> = withLoggingContext(user) {
        return ResponseEntity.ok(userTaskService.getState(user, setId, id))
    }

    @GetMapping("/runs/latest")
    fun getLatestTaskRun(
        @AuthenticationPrincipal user: User,
        @PathVariable setId: Long,
        @RequestParam(required = false) type: String?,
        @RequestParam(required = false) status: String?,
    ): ResponseEntity<UserTaskRunDto> = withLoggingContext(user) {
        val request = UserTaskLatestRunRequest(type = type?.normalize(), status = status?.normalize())
        val run = userTaskService.getLatestRun(user, setId, request)
        return if (run != null) ResponseEntity.ok(run) else ResponseEntity.noContent().build()
    }

    @GetMapping("/{id:\\d+}/runs")
    fun getTaskRuns(
        @AuthenticationPrincipal user: User,
        @PathVariable setId: Long,
        @PathVariable id: Long,
        @PageableDefault(size = 64) pageable: Pageable,
    ): ResponseEntity<PageDto<UserTaskRunDto>> = withLoggingContext(user) {
        return ResponseEntity.ok(userTaskService.getRuns(user, setId, id, pageable).toDto())
    }
}
