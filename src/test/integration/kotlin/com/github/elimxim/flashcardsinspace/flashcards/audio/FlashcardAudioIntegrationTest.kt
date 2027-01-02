package com.github.elimxim.flashcardsinspace.flashcards.audio

import com.github.elimxim.flashcardsinspace.IntegrationTest
import com.github.elimxim.flashcardsinspace.TestData
import com.github.elimxim.flashcardsinspace.simultaneously
import com.github.elimxim.flashcardsinspace.user.User
import com.jayway.jsonpath.JsonPath
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpMethod
import org.springframework.mock.web.MockMultipartFile
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.multipart
import org.springframework.test.web.servlet.request

@IntegrationTest
class FlashcardAudioIntegrationTest @Autowired constructor(
    private val mockMvc: MockMvc,
    private val testData: TestData,
) {
    private val owner = testData.user()
    private val setId = testData.flashcardSet(owner)
    private val flashcardId = testData.flashcards(setId, 1).single()
    private val audios = "/flashcards/$flashcardId/audio"

    @Test
    fun `should return an uploaded audio by its side and its id`() {
        val id = uploadedId("FRONT", byteArrayOf(1, 2, 3), "audio/webm;codecs=opus")

        listOf("$audios?side=FRONT", "$audios/$id").forEach { path ->
            get(path).andExpect {
                status { isOk() }
                content {
                    contentType("audio/webm;codecs=opus")
                    bytes(byteArrayOf(1, 2, 3))
                }
                header { string("X-Audio-Id", "$id") }
            }
        }
        get("$audios?side=BACK").andExpect { status { isNoContent() } }
    }

    @Test
    fun `should replace the audio of one side and keep the other`() {
        val frontId = uploadedId("FRONT", byteArrayOf(1))
        val backId = uploadedId("BACK", byteArrayOf(2))

        assertThat(uploadedId("FRONT", byteArrayOf(3, 4), "audio/mp4")).isEqualTo(frontId)

        get("$audios/$frontId").andExpect {
            content {
                contentType("audio/mp4")
                bytes(byteArrayOf(3, 4))
            }
        }
        get("$audios/$backId").andExpect { content { bytes(byteArrayOf(2)) } }
        assertThat(count()).isEqualTo(2)
    }

    @Test
    fun `should list the audio of one set`() {
        val id = uploadedId("BACK", byteArrayOf(1))
        val anotherSetId = testData.flashcardSet(owner)
        testData.audio(anotherSetId, testData.flashcards(anotherSetId, 1).single())

        get("/audios/metadata").andExpect {
            status { isOk() }
            jsonPath("$.length()") { value(1) }
            jsonPath("$[0].audioId") { value(id) }
            jsonPath("$[0].flashcardSide") { value("BACK") }
            jsonPath("$[0].flashcardId") { value(flashcardId) }
        }
    }

    @Test
    fun `should remove an audio`() {
        val frontId = uploadedId("FRONT", byteArrayOf(1))
        val backId = uploadedId("BACK", byteArrayOf(2))

        send(HttpMethod.DELETE, "$audios/$frontId").andExpect { status { isNoContent() } }
        send(HttpMethod.DELETE, "$audios/$frontId").andExpect {
            status { isNotFound() }
            jsonPath("$.errorCode") { value("FAU404") }
        }

        get("$audios/$frontId").andExpect { status { isNotFound() } }
        get("$audios?side=FRONT").andExpect { status { isNoContent() } }
        get("$audios/$backId").andExpect { status { isOk() } }
    }

    @Test
    fun `should save nothing for a wrong side or another user`() {
        upload("TOP", byteArrayOf(1)).andExpect {
            status { isBadRequest() }
            jsonPath("$.errorCode") { value("WFS400") }
        }
        upload("FRONT", byteArrayOf(1), by = testData.user()).andExpect { status { isForbidden() } }

        assertThat(count()).isZero()
    }

    @Test
    fun `should refuse a file that is not an audio and keep the old one`() {
        val id = uploadedId("FRONT", byteArrayOf(1))

        listOf("text/html", "nonsense", "audio/*", "", null).forEach { mimeType ->
            assertNotAudio(upload("FRONT", byteArrayOf(2), mimeType))
        }
        assertNotAudio(upload("FRONT", byteArrayOf()))

        get("$audios/$id").andExpect { content { bytes(byteArrayOf(1)) } }
    }

    @Test
    fun `should save one audio when several are uploaded at the same moment`() {
        val statuses = simultaneously(times = 5) { upload("FRONT", byteArrayOf(1)).andReturn().response.status }

        assertThat(statuses).containsOnly(201)
        assertThat(count()).isEqualTo(1)
    }

    private fun assertNotAudio(result: ResultActionsDsl) {
        result.andExpect {
            status { isBadRequest() }
            jsonPath("$.errorCode") { value("FAU400") }
        }
    }

    private fun uploadedId(side: String, data: ByteArray, mimeType: String = "audio/webm"): Long {
        val response = upload(side, data, mimeType).andExpect {
            status { isCreated() }
            jsonPath("$.side") { value(side) }
            jsonPath("$.audioSize") { value(data.size) }
        }.andReturn().response.contentAsString
        return JsonPath.read<Number>(response, "$.id").toLong()
    }

    private fun upload(side: String, data: ByteArray, mimeType: String? = "audio/webm", by: User = owner) =
        mockMvc.multipart("/api/flashcard-sets/$setId$audios") {
            with(user(by))
            param("side", side)
            file(MockMultipartFile("file", "audio", mimeType, data))
        }

    private fun get(path: String) = send(HttpMethod.GET, path)

    private fun send(method: HttpMethod, path: String): ResultActionsDsl =
        mockMvc.request(method, "/api/flashcard-sets/$setId$path") { with(user(owner)) }

    private fun count() = testData.number("SELECT count(*) FROM flashcard_audio WHERE flashcard_id = ?", flashcardId)
}
