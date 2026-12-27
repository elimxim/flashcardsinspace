package com.github.elimxim.flashcardsinspace.tasks

import com.github.elimxim.flashcardsinspace.entity.FlashcardsLaunchUserTask
import com.github.elimxim.flashcardsinspace.entity.repository.UserTaskRepository
import com.github.elimxim.flashcardsinspace.entity.repository.UserTaskRunRepository
import com.github.elimxim.flashcardsinspace.entity.repository.UserTaskStateRepository
import com.github.elimxim.flashcardsinspace.entity.UserTaskType
import com.github.elimxim.flashcardsinspace.flashcards.FlashcardSetService
import com.github.elimxim.flashcardsinspace.IntegrationTest
import com.github.elimxim.flashcardsinspace.service.task.UserTaskEngine
import com.github.elimxim.flashcardsinspace.service.task.UserTaskExecutor
import com.github.elimxim.flashcardsinspace.service.task.UserTaskOutcome
import com.github.elimxim.flashcardsinspace.service.task.UserTaskProperties
import com.github.elimxim.flashcardsinspace.service.task.UserTaskService
import com.github.elimxim.flashcardsinspace.TestData
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.data.domain.Pageable
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.transaction.PlatformTransactionManager
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

/** The app's own engine is off in the tests, so tasks run only when a test calls [UserTaskEngine.poll] */
@IntegrationTest
class UserTaskEngineIntegrationTest @Autowired constructor(
    private val testData: TestData,
    private val jdbcTemplate: JdbcTemplate,
    private val userTaskService: UserTaskService,
    private val flashcardSetService: FlashcardSetService,
    private val userTaskRepository: UserTaskRepository,
    private val userTaskStateRepository: UserTaskStateRepository,
    private val userTaskRunRepository: UserTaskRunRepository,
    private val userTaskProperties: UserTaskProperties,
    private val transactionManager: PlatformTransactionManager,
    executors: List<UserTaskExecutor<*>>,
) {
    private val engine = engine(executors)
    private val owner = testData.user()
    private val setId = testData.flashcardSet(owner)
    private val ids = testData.flashcards(owner, setId, count = 3)

    // far from now, so that it never comes before a retry
    private val time = LocalTime.now(ZoneOffset.UTC).plusHours(12).truncatedTo(ChronoUnit.HOURS)
    private val taskId = userTaskService.create(owner, setId, testData.launchTaskRequest(count = 2, time.toString())).id

    @Test
    fun `should launch flashcards once when a task is due`() {
        engine.poll()
        assertThat(runs()).isEmpty()

        makeDue()
        engine.poll()
        engine.poll()

        assertThat(stages()).containsExactly("S1", "S1", "WR")
        assertThat(testData.text("SELECT status FROM flashcard_set WHERE id = ?", setId)).isEqualTo("ACTIVE")
        val run = runs().single()
        assertThat(run.status).isEqualTo("SUCCEEDED")
        assertThat(testData.text("SELECT result ->> 'flashcardIds' FROM user_task_run WHERE id = ?", run.id))
            .isEqualTo(ids.take(2).toString())
        assertThat(testData.text("SELECT result ->> 'initialized' FROM user_task_run WHERE id = ?", run.id)).isEqualTo("true")
        assertThat(nextRunTime("UTC")).isEqualTo(time.toString())
    }

    @Test
    fun `should count a failed run and repeat it`() {
        val failing = object : UserTaskExecutor<FlashcardsLaunchUserTask> {
            override val taskType = UserTaskType.FLASHCARDS_LAUNCH
            override fun execute(task: FlashcardsLaunchUserTask): UserTaskOutcome = error("Out of fuel")
        }

        makeDue()
        engine(listOf(failing)).poll()

        assertThat(runs().map { it.status to it.attempt }).containsExactly("FAILED" to 1)
        assertThat(testData.text("SELECT error FROM user_task_run WHERE user_task_id = ?", taskId)).contains("Out of fuel")
        assertThat(failedAttempts()).isEqualTo(1)
        assertThat(testData.number(
            "SELECT count(*) FROM user_task_state WHERE user_task_id = ? AND next_run_at < now() + interval '1 hour'", taskId
        )).isEqualTo(1)

        makeDue()
        engine.poll()

        assertThat(runs().map { it.status to it.attempt }).containsExactly("SUCCEEDED" to 2, "FAILED" to 1)
        assertThat(failedAttempts()).isZero()
        assertThat(nextRunTime("UTC")).isEqualTo(time.toString())
    }

    @Test
    fun `should not launch flashcards of a suspended set`() {
        testData.launch(owner, setId, ids.take(1))
        jdbcTemplate.update("UPDATE flashcard_set SET status = 'SUSPENDED' WHERE id = ?", setId)

        makeDue()
        engine.poll()

        assertThat(runs().map { it.status to it.reason }).containsExactly("SKIPPED" to "SET_SUSPENDED")
        assertThat(stages()).containsExactly("S1", "WR", "WR")
    }

    @Test
    fun `should not run a task of an archived set`() {
        testData.flashcards(owner, setId, count = 30)
        flashcardSetService.remove(owner, setId)

        makeDue()
        engine.poll()

        assertThat(testData.number("SELECT count(*) FROM user_task_run WHERE user_task_id = ?", taskId)).isZero()
        assertThat(testData.text("SELECT next_run_at FROM user_task_state WHERE user_task_id = ?", taskId)).isNull()
        assertThat(stages()).containsOnly("WR")
    }

    @Test
    fun `should move the next run when the schedule or the user's timezone changes`() {
        val newTime = time.plusHours(1).toString()
        userTaskService.update(owner, setId, taskId, testData.launchTaskRequest(count = 2, newTime))
        val shown = userTaskService.getState(owner, setId, taskId).nextRunAt

        engine.poll()
        assertThat(nextRunTime("UTC")).isEqualTo(newTime)
        assertThat(userTaskService.getState(owner, setId, taskId).nextRunAt?.toInstant()).isEqualTo(shown?.toInstant())

        jdbcTemplate.update("UPDATE astro_user SET timezone = 'Asia/Tokyo' WHERE id = ?", owner.id)
        engine.poll()
        assertThat(nextRunTime("Asia/Tokyo")).isEqualTo(newTime)
        assertThat(runs()).isEmpty()
    }

    private fun engine(executors: List<UserTaskExecutor<*>>) = UserTaskEngine(
        userTaskRepository, userTaskStateRepository, userTaskRunRepository, userTaskProperties, executors, transactionManager,
    )

    private fun makeDue() {
        jdbcTemplate.update("UPDATE user_task_state SET next_run_at = now() - interval '1 minute' WHERE user_task_id = ?", taskId)
    }

    private fun runs() = userTaskService.getRuns(owner, setId, taskId, Pageable.unpaged()).content

    private fun stages(): List<String?> = ids.map { testData.text("SELECT stage FROM flashcard WHERE id = ?", it) }

    private fun failedAttempts() = testData.number("SELECT failed_attempts FROM user_task_state WHERE user_task_id = ?", taskId)

    private fun nextRunTime(timezone: String) = testData.text(
        "SELECT to_char(next_run_at AT TIME ZONE ?, 'HH24:MI') FROM user_task_state WHERE user_task_id = ?", timezone, taskId
    )
}
