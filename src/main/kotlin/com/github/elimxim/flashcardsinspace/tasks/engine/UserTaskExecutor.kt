package com.github.elimxim.flashcardsinspace.tasks.engine

import com.github.elimxim.flashcardsinspace.tasks.UserTask
import com.github.elimxim.flashcardsinspace.tasks.UserTaskType

interface UserTaskExecutor<T : UserTask> {
    val taskType: UserTaskType
    fun execute(task: T): UserTaskOutcome
}
