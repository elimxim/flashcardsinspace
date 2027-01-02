package com.github.elimxim.flashcardsinspace.flashcards

import com.github.elimxim.flashcardsinspace.IntegrationTest
import com.github.elimxim.flashcardsinspace.TestData
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpMethod
import org.springframework.http.MediaType
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.request

@IntegrationTest
class FlashcardDraftIntegrationTest @Autowired constructor(
    private val mockMvc: MockMvc,
    private val testData: TestData,
    private val flashcardService: FlashcardService,
    private val flashcardRepository: FlashcardRepository,
) {
    private val owner = testData.user()
    private val setId = testData.flashcardSet(owner)
    private val publishedId = testData.flashcards(setId, 1).single()
    private val draftId = flashcardService.add(
        setId, FlashcardCreationRequest(backSide = "The red one", stage = "WR", creationDate = "2026-12-01", draft = true)
    ).flashcard.id
    private val audioId = testData.audio(setId, draftId)
    private val pictureId = testData.picture(setId, draftId)

    @Test
    fun `should show a draft only after it is published, with its files`() {
        assertShown(publishedId)
        listOf("audio/$audioId", "picture/$pictureId", "audio?side=FRONT", "picture?side=FRONT").forEach { file ->
            send(HttpMethod.GET, "/flashcards/$draftId/$file").andExpect { status { isNotFound() } }
        }
        send(HttpMethod.GET, THUMBNAILS + draftId).andExpect { status { isNoContent() } }

        // a repeated request changes nothing
        repeat(2) {
            send(HttpMethod.PUT, "/flashcards/$draftId/publish").andExpect { status { isNoContent() } }
        }

        assertShown(publishedId, draftId)
        listOf("audio/$audioId", "picture/$pictureId").forEach { file ->
            send(HttpMethod.GET, "/flashcards/$draftId/$file").andExpect { status { isOk() } }
        }
        send(HttpMethod.GET, THUMBNAILS + draftId).andExpect { status { isOk() } }
        send(HttpMethod.GET, "/audios/metadata").andExpect { jsonPath("$[0].flashcardId") { value(draftId) } }
        send(HttpMethod.GET, "/pictures/metadata").andExpect { jsonPath("$[0].flashcardId") { value(draftId) } }
    }

    @Test
    fun `should not find a draft to launch, move, review or remove`() {
        val ids = """[{"id": "$draftId"}]"""
        val sessionId = testData.reviewSession(setId, type = "WAITING_ROOM")
        val review = """{"reviewDate": "2026-12-02", "fromStage": "WR", "toStage": "WR"}"""
        val session = """{"elapsedTime": 1000, "flashcardIds": $ids}"""
        val text = """{"frontSide": "Mars"}"""

        listOf(
            send(HttpMethod.POST, "/flashcards/launch", """{"ids": $ids}"""),
            send(HttpMethod.POST, "/flashcards/move-back", """{"ids": $ids, "reviewDate": "2026-12-02"}"""),
            send(HttpMethod.PATCH, "/flashcards/bulk", """{"items": [{"id": "$draftId", "contentRequest": $text}]}"""),
            send(HttpMethod.DELETE, "/flashcards/$draftId"),
            send(HttpMethod.DELETE, "/flashcards/bulk?ids=$draftId"),
            send(
                HttpMethod.PUT, "/review-sessions/$sessionId/flashcards/$draftId",
                """{"reviewRequest": $review, "sessionRequest": $session}""",
            ),
            send(
                HttpMethod.PUT, "/review-sessions/$sessionId/flashcards/bulk",
                """{"items": [{"id": "$draftId", "reviewRequest": $review}], "sessionRequest": $session}""",
            ),
        ).forEach { it.andExpect { jsonPath("$.errorCode") { value("FLA404") } } }

        assertThat(testData.number("SELECT count(*) FROM flashcard WHERE id = ? AND stage = 'WR' AND draft", draftId))
            .isEqualTo(1)
    }

    @Test
    fun `should not launch a draft by the schedule`() {
        val waiting = flashcardRepository.findSortKeysByFlashcardSetIdAndStage(setId, FlashcardStage.WR)

        assertThat(waiting.map { it.id }).containsExactly(publishedId)
        assertThat(flashcardRepository.countByFlashcardSetIdAndStageAndDraftFalse(setId, FlashcardStage.WR)).isEqualTo(1)
    }

    @Test
    fun `should count no flashcards in a set that has only drafts`() {
        flashcardService.remove(setId, publishedId)

        assertShown()
    }

    @Test
    fun `should not let another user publish a draft`() {
        val anotherUser = testData.user()
        val anotherSetId = testData.flashcardSet(anotherUser)

        listOf(owner to anotherSetId, anotherUser to setId).forEach { (by, setId) ->
            mockMvc.request(HttpMethod.PUT, "/api/flashcard-sets/$setId/flashcards/$draftId/publish") { with(user(by)) }
                .andExpect { status { isForbidden() } }
        }
        mockMvc.request(HttpMethod.PUT, "/api/flashcard-sets/$anotherSetId/flashcards/$draftId/publish") {
            with(user(anotherUser))
        }.andExpect { status { isNotFound() } }

        assertShown(publishedId)
    }

    @Test
    fun `should delete a set with its drafts, which don't count for archiving it`() {
        testData.flashcards(setId, 28)

        send(HttpMethod.DELETE, "").andExpect { status { isOk() } }

        assertThat(testData.number("SELECT count(*) FROM flashcard_set WHERE id = ?", setId)).isZero()
        listOf("flashcard_audio", "flashcard_picture", "flashcard_picture_thumbnail").forEach { table ->
            assertThat(testData.number("SELECT count(*) FROM $table WHERE flashcard_id = ?", draftId)).isZero()
        }
    }

    private fun assertShown(vararg ids: Long) {
        send(HttpMethod.GET, "/flashcards").andExpect {
            jsonPath("$.content.length()") { value(ids.size) }
            ids.forEachIndexed { index, id -> jsonPath("$.content[$index].id") { value(id) } }
        }
        mockMvc.request(HttpMethod.GET, "/api/flashcard-sets/extra") { with(user(owner)) }.andExpect {
            jsonPath("$[0].flashcardsNumber") { value(ids.size) }
        }
        val files = if (draftId in ids) 1 else 0
        send(HttpMethod.GET, "/audios/metadata").andExpect { jsonPath("$.length()") { value(files) } }
        send(HttpMethod.GET, "/pictures/metadata").andExpect { jsonPath("$.length()") { value(files) } }
    }

    private fun send(method: HttpMethod, path: String, json: String = ""): ResultActionsDsl =
        mockMvc.request(method, "/api/flashcard-sets/$setId$path") {
            with(user(owner))
            contentType = MediaType.APPLICATION_JSON
            content = json
        }
}

private const val THUMBNAILS = "/pictures/thumbnails?side=FRONT&ids="
