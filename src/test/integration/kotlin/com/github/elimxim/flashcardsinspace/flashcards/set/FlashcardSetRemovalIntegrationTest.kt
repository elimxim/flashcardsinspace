package com.github.elimxim.flashcardsinspace.flashcards.set

import com.github.elimxim.flashcardsinspace.IntegrationTest
import com.github.elimxim.flashcardsinspace.TestData
import com.github.elimxim.flashcardsinspace.user.User
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.MediaType
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.delete
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.put

@IntegrationTest
class FlashcardSetRemovalIntegrationTest @Autowired constructor(
    private val mockMvc: MockMvc,
    private val testData: TestData,
) {
    private val owner = testData.user()

    @Test
    fun `should delete a small set with everything in it and keep another set`() {
        val setId = usedSet(flashcards = 29)
        val anotherSetId = usedSet(flashcards = 2)
        val anotherSetRows = rowsOf(anotherSetId)
        assertThat(rowsOf(setId)).doesNotContainValue(0)
        assertThat(anotherSetRows).doesNotContainValue(0)

        remove(setId, owner).andExpect { status { isOk() } }

        assertThat(rowsOf(setId).values).containsOnly(0)
        assertThat(rowsOf(anotherSetId)).isEqualTo(anotherSetRows)
    }

    @Test
    fun `should archive a large set with its tasks and keep its data`() {
        val setId = usedSet(flashcards = 30)
        val rows = rowsOf(setId)
        assertThat(rows).doesNotContainValue(0)

        remove(setId, owner).andExpect { status { isOk() } }

        assertThat(rowsOf(setId)).isEqualTo(rows)
        assertThat(setStatus(setId)).isEqualTo("ARCHIVED")
        assertThat(setArchivedAt(setId)).isNotNull()
        assertThat(taskStatus(setId)).isEqualTo("ARCHIVED")
        assertThat(taskArchivedAt(setId)).isNotNull()
    }

    @Test
    fun `should keep the archive time when a large set is removed again`() {
        val setId = usedSet(flashcards = 30)
        remove(setId, owner).andExpect { status { isOk() } }
        val setArchivedAt = setArchivedAt(setId)
        val taskArchivedAt = taskArchivedAt(setId)

        remove(setId, owner).andExpect { status { isOk() } }

        assertThat(setArchivedAt(setId)).isEqualTo(setArchivedAt)
        assertThat(taskArchivedAt(setId)).isEqualTo(taskArchivedAt)
    }

    @Test
    fun `should not bring back an archived set`() {
        val setId = usedSet(flashcards = 30)
        remove(setId, owner).andExpect { status { isOk() } }

        mockMvc.put("/api/flashcard-sets/$setId") {
            with(user(owner))
            contentType = MediaType.APPLICATION_JSON
            content = """{"status": "ACTIVE"}"""
        }.andExpect { status { isNotFound() } }
        mockMvc.post("/api/flashcard-sets/$setId/suspend") {
            with(user(owner))
            contentType = MediaType.APPLICATION_JSON
            content = """{"status": "SUSPENDED"}"""
        }.andExpect { status { isNotFound() } }

        assertThat(setStatus(setId)).isEqualTo("ARCHIVED")
    }

    @Test
    fun `should delete a set that was never used`() {
        val setId = testData.flashcardSet(owner)

        remove(setId, owner).andExpect { status { isOk() } }

        assertThat(rowsOf(setId).values).containsOnly(0)
    }

    @Test
    fun `should not remove a set of another user`() {
        val setId = usedSet(flashcards = 2)
        val rows = rowsOf(setId)

        remove(setId, testData.user()).andExpect { status { isForbidden() } }

        assertThat(rowsOf(setId)).isEqualTo(rows)
        assertThat(setStatus(setId)).isEqualTo("ACTIVE")
        assertThat(setArchivedAt(setId)).isNull()
        assertThat(taskStatus(setId)).isEqualTo("ACTIVE")
        assertThat(taskArchivedAt(setId)).isNull()
    }

    private fun remove(setId: Long, by: User): ResultActionsDsl =
        mockMvc.delete("/api/flashcard-sets/$setId") { with(user(by)) }

    /** A set with rows in all 11 tables */
    private fun usedSet(flashcards: Int): Long {
        val setId = testData.flashcardSet(owner)
        val ids = testData.flashcards(owner, setId, flashcards)
        testData.audio(owner, setId, ids.first())
        testData.picture(owner, setId, ids.first())
        testData.launch(owner, setId, ids.take(1))
        testData.dayStreak(owner, setId)
        testData.reviewSession(owner, setId)
        testData.taskRun(testData.launchTask(owner, setId))
        return setId
    }

    private fun rowsOf(setId: Long): Map<String, Long> {
        val inSet = "flashcard_set_id = ?"
        val ofFlashcard = "flashcard_id IN (SELECT id FROM flashcard WHERE $inSet)"
        val ofTask = "user_task_id IN (SELECT id FROM user_task WHERE $inSet)"
        return mapOf(
            "flashcard_set" to "id = ?",
            "flashcard" to inSet,
            "flashcard_audio" to ofFlashcard,
            "flashcard_picture" to ofFlashcard,
            "flashcard_picture_thumbnail" to ofFlashcard,
            "chronoday" to inSet,
            "day_streak" to inSet,
            "review_session" to inSet,
            "user_task" to inSet,
            "user_task_state" to ofTask,
            "user_task_run" to ofTask,
        ).mapValues { (table, condition) -> testData.number("SELECT count(*) FROM $table WHERE $condition", setId) }
    }

    private fun setStatus(setId: Long) = testData.text("SELECT status FROM flashcard_set WHERE id = ?", setId)

    private fun setArchivedAt(setId: Long) =
        testData.text("SELECT archived_at FROM flashcard_set WHERE id = ?", setId)

    private fun taskStatus(setId: Long) = testData.text("SELECT status FROM user_task WHERE flashcard_set_id = ?", setId)

    private fun taskArchivedAt(setId: Long) =
        testData.text("SELECT archived_at FROM user_task WHERE flashcard_set_id = ?", setId)
}
