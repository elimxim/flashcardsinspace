package com.github.elimxim.flashcardsinspace.service.task

import com.github.elimxim.flashcardsinspace.entity.UserTask
import com.github.elimxim.flashcardsinspace.entity.UserTaskType

interface UserTaskExecutor<T : UserTask> {
    val taskType: UserTaskType
    fun execute(task: T): UserTaskOutcome
}
