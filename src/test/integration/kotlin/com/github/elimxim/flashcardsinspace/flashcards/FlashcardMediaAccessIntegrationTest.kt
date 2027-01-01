package com.github.elimxim.flashcardsinspace.flashcards

import com.github.elimxim.flashcardsinspace.IntegrationTest
import com.github.elimxim.flashcardsinspace.TestData
import com.github.elimxim.flashcardsinspace.user.User
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpMethod
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request

@IntegrationTest
class FlashcardMediaAccessIntegrationTest @Autowired constructor(
    private val mockMvc: MockMvc,
    private val testData: TestData,
) {
    private val owner = testData.user()
    private val setId = testData.flashcardSet(owner)
    private val ids = testData.flashcards(setId, 2)
    private val audio = "audio/${testData.audio(setId, ids[0])}"
    private val picture = "picture/${testData.picture(setId, ids[0])}"

    @Test
    fun `should let the owner read and remove the files of a flashcard`() {
        listOf(audio, picture).forEach { file ->
            assertThat(status(HttpMethod.GET, setId, ids[0], file, owner)).describedAs("GET $file").isEqualTo(200)
            assertThat(status(HttpMethod.DELETE, setId, ids[0], file, owner)).describedAs("DELETE $file").isEqualTo(204)
        }

        assertThat(files()).isEqualTo("0 audio, 0 pictures, 0 thumbnails")
    }

    @Test
    fun `should not let another user reach a file through their own flashcard`() {
        val anotherUser = testData.user()
        val anotherSetId = testData.flashcardSet(anotherUser)
        val anotherId = testData.flashcards(anotherSetId, 1).single()

        assertNotFound(anotherSetId, anotherId, anotherUser)
    }

    @Test
    fun `should not find a file through another flashcard of the same set`() {
        assertNotFound(setId, ids[1], owner)
    }

    /** A removal answers as if the file was already gone, and must leave it where it is */
    private fun assertNotFound(setId: Long, flashcardId: Long, by: User) {
        listOf(audio, picture).forEach { file ->
            assertThat(status(HttpMethod.GET, setId, flashcardId, file, by)).describedAs("GET $file").isEqualTo(404)
            assertThat(status(HttpMethod.DELETE, setId, flashcardId, file, by)).describedAs("DELETE $file").isEqualTo(204)
        }
        assertThat(files()).isEqualTo("1 audio, 1 pictures, 1 thumbnails")
    }

    private fun status(method: HttpMethod, setId: Long, flashcardId: Long, file: String, by: User): Int =
        mockMvc.request(method, "/api/flashcard-sets/$setId/flashcards/$flashcardId/$file") {
            with(user(by))
        }.andReturn().response.status

    private fun files(): String {
        fun count(table: String) = testData.number("SELECT count(*) FROM $table WHERE flashcard_id = ?", ids[0])
        return "${count("flashcard_audio")} audio, ${count("flashcard_picture")} pictures, " +
            "${count("flashcard_picture_thumbnail")} thumbnails"
    }
}
