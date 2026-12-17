package com.github.elimxim.flashcardsinspace.web

import com.github.elimxim.flashcardsinspace.service.task.UserTaskService
import com.github.elimxim.flashcardsinspace.web.dto.UserTaskLimitsDto
import org.springframework.http.ResponseEntity
import org.springframework.stereotype.Controller
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping

@Controller
@RequestMapping("/api/properties")
class PropertiesController(
    private val userTaskService: UserTaskService,
) {

    @GetMapping("/tasks/limits")
    fun getLimits(): ResponseEntity<Map<String, UserTaskLimitsDto>> {
        return ResponseEntity.ok(userTaskService.getLimits())
    }
}
