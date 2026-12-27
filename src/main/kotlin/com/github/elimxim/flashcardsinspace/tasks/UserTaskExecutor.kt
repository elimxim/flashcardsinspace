package com.github.elimxim.flashcardsinspace.tasks


interface UserTaskExecutor<T : UserTask> {
    val taskType: UserTaskType
    fun execute(task: T): UserTaskOutcome
}
